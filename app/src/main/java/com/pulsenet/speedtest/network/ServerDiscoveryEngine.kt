package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.data.PulseCatalog
import com.pulsenet.speedtest.data.SpeedCategory
import com.pulsenet.speedtest.data.SpeedServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

data class ServerDiscoveryResult(
    val rawServers: List<SpeedServer>,
    val bestRawServer: SpeedServer,
    val cacheBdixServers: List<SpeedServer>,
    val bestCacheBdixServer: SpeedServer
)

/**
 * Discovers live dedicated ISP speedtest servers closest to the user's real IP
 * (matching their own ISP when available, across Bangladesh and worldwide) and
 * pings non-manual Raw servers with Singapore prioritized as the default BD Raw benchmark.
 */
class ServerDiscoveryEngine {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val browserUserAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    suspend fun discoverAndBenchmark(
        ispName: String,
        countryName: String,
        baseRawServers: List<SpeedServer>,
        baseCacheServers: List<SpeedServer>,
        isCellular: Boolean = false
    ): ServerDiscoveryResult = withContext(Dispatchers.IO) {
        val normalizedIsp = normalizeToken(ispName)
        val isBangladesh = countryName.equals("Bangladesh", ignoreCase = true) ||
            countryName.equals("BD", ignoreCase = true) ||
            countryName == "—" || countryName.isBlank()

        // 1. Fetch live closest ISP servers from public directory + targeted ISP query in parallel
        val liveDiscovered = coroutineScope {
            val nearbyDef = async { fetchLiveDirectoryServers(searchQuery = null, limit = 18) }
            val ispQuery = extractIspSearchKeyword(ispName)
            val ispDef = async {
                if (ispQuery != null) fetchLiveDirectoryServers(searchQuery = ispQuery, limit = 10)
                else emptyList()
            }
            (ispDef.await() + nearbyDef.await())
        }

        // Merge live discovered ISP servers + curated BD ISP fallback list (if in BD) + custom/Cloudflare servers
        val seenHosts = HashSet<String>()
        val mergedCacheCandidates = buildList {
            // Preserve custom servers at top
            baseCacheServers.filter { it.isCustom }.forEach { srv ->
                val key = hostKey(srv.downloadUrl)
                if (seenHosts.add(key)) add(srv)
            }
            // Add live discovered servers (prioritizing exact ISP matches)
            liveDiscovered.forEach { srv ->
                val key = hostKey(srv.downloadUrl)
                if (key.isNotBlank() && seenHosts.add(key)) {
                    val matched = matchesIsp(srv.sponsor.ifBlank { srv.name }, normalizedIsp)
                    add(srv.copy(isIspMatch = matched))
                }
            }
            // Add curated BD ISP servers & Cloudflare Dhaka edge as reliable fallback
            baseCacheServers.filterNot { it.isCustom }.forEach { srv ->
                if (!isBangladesh && srv.countryCode == "BD") return@forEach
                val key = hostKey(srv.downloadUrl)
                if (key.isNotBlank() && seenHosts.add(key)) {
                    val matched = matchesIsp(srv.sponsor.ifBlank { srv.name }, normalizedIsp)
                    add(srv.copy(isIspMatch = matched))
                }
            }
        }

        // 2. Benchmark local Cache/BDIX servers AND global Raw International servers concurrently (bounded to 8 sockets)
        val probeSemaphore = kotlinx.coroutines.sync.Semaphore(8)
        val (benchmarkedCache, benchmarkedRaw) = coroutineScope {
            val cacheToProbe = mergedCacheCandidates.take(18)
            val cacheRest = mergedCacheCandidates.drop(18)

            val cacheJob = async {
                val probed = cacheToProbe.map { srv ->
                    async {
                        val ms = probeSemaphore.acquire().let {
                            try {
                                probeServerTcpMs(srv)
                            } finally {
                                probeSemaphore.release()
                            }
                        }
                        srv.copy(measuredPingMs = ms ?: -1)
                    }
                }.awaitAll()
                (probed + cacheRest).sortedWith(
                    compareByDescending<SpeedServer> { it.isCustom }
                        .thenByDescending { it.measuredPingMs > 0 }
                        .thenByDescending { it.isIspMatch && it.measuredPingMs in 1..60 }
                        .thenBy { if (it.measuredPingMs > 0) it.measuredPingMs else Int.MAX_VALUE }
                )
            }

            val rawToProbe = baseRawServers.filter { it.isCustom || !it.manualOnly }
            val rawManualOnly = baseRawServers
                .filter { !it.isCustom && it.manualOnly }
                .map { it.copy(measuredPingMs = -1) }

            val rawJob = async {
                val probed = rawToProbe.map { srv ->
                    async {
                        val ms = probeSemaphore.acquire().let {
                            try {
                                probeServerTcpMs(srv)
                            } finally {
                                probeSemaphore.release()
                            }
                        }
                        srv.copy(measuredPingMs = ms ?: -1)
                    }
                }.awaitAll()
                probed to rawManualOnly
            }

            cacheJob.await() to rawJob.await()
        }

        val (probedRaw, manualOnlyRaw) = benchmarkedRaw
        val indiaFallbackIds = setOf("ovh_bom", "jio_bom", "tata_chn")

        val customRaw = probedRaw.filter { it.isCustom }
        val sgRaw = probedRaw
            .filter { !it.isCustom && it.countryCode == "SG" }
            .sortedWith(
                compareByDescending<SpeedServer> { it.measuredPingMs > 0 }
                    .thenBy { if (it.measuredPingMs > 0) it.measuredPingMs else Int.MAX_VALUE }
            )
        val indiaFallbackRaw = probedRaw
            .filter { !it.isCustom && it.id in indiaFallbackIds }
            .sortedWith(
                compareByDescending<SpeedServer> { it.measuredPingMs > 0 }
                    .thenBy { if (it.measuredPingMs > 0) it.measuredPingMs else Int.MAX_VALUE }
            )
        val otherRaw = probedRaw
            .filter { !it.isCustom && it.countryCode != "SG" && it.id !in indiaFallbackIds }
            .sortedWith(
                compareByDescending<SpeedServer> { it.measuredPingMs > 0 }
                    .thenBy { if (it.measuredPingMs > 0) it.measuredPingMs else Int.MAX_VALUE }
            )

        // Ordered cleanly: Custom -> Singapore -> India fallback -> Kolkata ITC / other -> manual-only long-haul
        val finalRaw = customRaw + sgRaw + indiaFallbackRaw + otherRaw + manualOnlyRaw

        // 3. Auto-select best local/BDIX server (Ookla-style: prefer user's own ISP if within +6ms of fastest!)
        val reachableCache = benchmarkedCache.filter { it.measuredPingMs > 0 }
        val minCachePing = reachableCache.minOfOrNull { it.measuredPingMs } ?: Int.MAX_VALUE
        val bestCache = benchmarkedCache.firstOrNull { it.isCustom && it.measuredPingMs > 0 }
            ?: reachableCache.firstOrNull { it.isIspMatch && it.measuredPingMs <= minCachePing + 6 }
            ?: reachableCache.minByOrNull { it.measuredPingMs }
            ?: benchmarkedCache.firstOrNull()
            ?: PulseCatalog.cacheBdixServers.first()

        // 4. Auto-select Raw benchmark strictly preferring Singapore (default BD Raw Intl submarine route).
        // Fall back to Mumbai (OVHcloud/Jio) or Chennai (Tata Play) ONLY if all SG servers are unreachable.
        val bestRaw = customRaw.firstOrNull { it.measuredPingMs > 0 }
            ?: sgRaw.firstOrNull { it.measuredPingMs > 0 }
            ?: indiaFallbackRaw.firstOrNull { it.measuredPingMs > 0 }
            ?: otherRaw.firstOrNull { it.measuredPingMs > 0 }
            ?: finalRaw.firstOrNull { it.countryCode == "SG" }
            ?: finalRaw.firstOrNull()
            ?: PulseCatalog.rawInternationalServers.first()

        ServerDiscoveryResult(
            rawServers = finalRaw,
            bestRawServer = bestRaw,
            cacheBdixServers = benchmarkedCache,
            bestCacheBdixServer = bestCache
        )
    }

    private fun fetchLiveDirectoryServers(searchQuery: String?, limit: Int): List<SpeedServer> {
        val url = buildString {
            append("https://www.speedtest.net/api/js/servers?engine=js&limit=")
            append(limit)
            if (!searchQuery.isNullOrBlank()) {
                append("&search=")
                append(URLEncoder.encode(searchQuery, "UTF-8"))
            }
        }
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", browserUserAgent)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string() ?: return@use emptyList()
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        val host = o.optString("host").trim()
                        val sponsor = o.optString("sponsor").trim()
                        val city = o.optString("name").trim()
                        val cc = o.optString("cc").trim().uppercase(Locale.US)
                        val country = o.optString("country").trim()
                        if (id.isBlank() || host.isBlank() || sponsor.isBlank()) continue
                        val cleanHost = host.removePrefix("https://").removePrefix("http://").substringBefore("/")
                        val locLabel = buildString {
                            append(city.ifBlank { country })
                            if (cc.isNotBlank() && !city.equals(country, ignoreCase = true)) {
                                append(" · ")
                                append(cc)
                            }
                        }
                        add(
                            SpeedServer(
                                id = "isp_$id",
                                name = sponsor,
                                location = locLabel.ifBlank { "Local ISP Server" },
                                category = SpeedCategory.CACHE_BDIX,
                                pingUrl = "https://$cleanHost/",
                                downloadUrl = "https://$cleanHost/download?size=25000000",
                                fallbackDownloadUrl = "http://$cleanHost/download?size=25000000",
                                uploadUrl = "https://$cleanHost/upload",
                                sponsor = sponsor,
                                countryCode = cc,
                                region = city,
                                isAutoDiscovered = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun probeServerTcpMs(server: SpeedServer): Int? {
        val parsed = server.downloadUrl.toHttpUrlOrNull() ?: server.pingUrl.toHttpUrlOrNull() ?: return null
        val host = parsed.host
        val primaryPort = parsed.port
        val addr = runCatching {
            val all = InetAddress.getAllByName(host)
            all.firstOrNull { it is Inet4Address } ?: all.firstOrNull()
        }.getOrNull() ?: return null

        var best: Double? = null
        repeat(2) {
            val rtt = runCatching {
                Socket().use { sock ->
                    val startNs = System.nanoTime()
                    sock.connect(InetSocketAddress(addr, primaryPort), 1400)
                    max((System.nanoTime() - startNs) / 1_000_000.0, 0.5)
                }
            }.getOrNull()
            val curBest = best
            if (rtt != null && (curBest == null || rtt < curBest)) {
                best = rtt
            }
        }
        return best?.roundToInt()?.coerceAtLeast(1)
    }

    private fun hostKey(url: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return url.lowercase(Locale.US)
        return "${parsed.host.lowercase(Locale.US)}:${parsed.port}"
    }

    private fun normalizeToken(raw: String): String =
        raw.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")

    private fun extractIspSearchKeyword(ispName: String): String? {
        val cleaned = ispName.trim()
        if (cleaned.isBlank() || cleaned.equals("Unknown ISP", true) || cleaned.equals("Offline", true) || cleaned.startsWith("Detecting")) {
            return null
        }
        val words = cleaned.split(Regex("\\s+")).filter { it.length >= 3 }
        if (words.isEmpty()) return null
        // Combine first two short words like "Sky View" -> "Skyview" if helpful, else first meaningful token
        return if (words.size >= 2 && words[0].length <= 4 && words[1].length <= 5) {
            "${words[0]}${words[1]}"
        } else {
            words.first()
        }
    }

    private fun matchesIsp(serverSponsor: String, normalizedUserIsp: String): Boolean {
        if (normalizedUserIsp.length < 4) return false
        val normSponsor = normalizeToken(serverSponsor)
        if (normSponsor.length < 4) return false
        val userPrefix = normalizedUserIsp.take(7)
        val sponsorPrefix = normSponsor.take(7)
        return normSponsor.contains(userPrefix) || normalizedUserIsp.contains(sponsorPrefix)
    }
}

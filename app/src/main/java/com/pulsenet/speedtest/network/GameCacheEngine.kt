package com.pulsenet.speedtest.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.os.Build
import android.os.CancellationSignal
import com.pulsenet.speedtest.data.GameCacheDomainDetail
import com.pulsenet.speedtest.data.GameCacheResult
import com.pulsenet.speedtest.data.GameCacheStatus
import com.pulsenet.speedtest.data.GameCacheTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Detects local Bangladesh ISP game caches (LanCache / ISP peering / local BD CDN edges)
 * for Steam, Epic Games, Riot/Valorant, and EA by:
 * 1. Resolving each domain via active-network ISP DNS (bypassing OS cache) AND public DoH
 * 2. Measuring minimum post-DNS TCP connect RTT across 2 probes (eliminating Wi-Fi jitter)
 * 3. Detecting:
 *    - ISP LanCache: RFC 1918 / RFC 6598 private IP hijack
 *    - ISP Local Cache: ISP DNS override IP distinct from DoH with RTT <= 28 ms (covers regional BD -> Dhaka BDIX)
 *    - BD Local Edge: Local Dhaka/BD CDN peering POP (e.g., Akamai/Cloudflare/SteamPipe) with RTT <= 22 ms
 * 4. Verifying the resolved endpoint responds cleanly to an HTTP/HTTPS HEAD probe (not 502/503/504).
 */
class GameCacheEngine(private val context: Context) {

    private val dohClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun checkAll(
        targets: List<GameCacheTarget>,
        onTargetUpdated: (GameCacheResult) -> Unit
    ): List<GameCacheResult> = withContext(Dispatchers.IO) {
        coroutineScope {
            targets.map { target ->
                async {
                    val result = checkTarget(target)
                    onTargetUpdated(result)
                    result
                }
            }.awaitAll()
        }
    }

    private suspend fun checkTarget(target: GameCacheTarget): GameCacheResult = coroutineScope {
        val details = target.domains.map { domain ->
            async { checkDomain(domain) }
        }.awaitAll()

        val best = details.filter { it.status == GameCacheStatus.CACHE_ACTIVE }
            .minByOrNull { if (it.isPrivateIp) -1.0 else it.tcpRttMs }
            ?: details.firstOrNull { it.status == GameCacheStatus.CACHE_UNREACHABLE }
            ?: details.filter { it.tcpRttMs > 0.0 }.minByOrNull { it.tcpRttMs }
            ?: details.firstOrNull()

        GameCacheResult(
            target = target,
            status = best?.status ?: GameCacheStatus.NO_LOCAL_CACHE,
            matchedDomain = best?.domain.orEmpty(),
            ispDnsIp = best?.ispDnsIp.orEmpty(),
            dohIp = best?.dohIp.orEmpty(),
            tcpRttMs = best?.tcpRttMs ?: -1.0,
            httpCode = best?.httpCode ?: -1,
            isPrivateIp = best?.isPrivateIp ?: false,
            cacheSource = best?.cacheSource.orEmpty(),
            domainDetails = details
        )
    }

    private suspend fun checkDomain(domain: String): GameCacheDomainDetail = coroutineScope {
        val ispDeferred = async { resolveViaActiveNetworkDns(domain) }
        val dohDeferred = async { resolveViaPublicDoh(domain) }
        val ispIps = ispDeferred.await()
        val dohIps = dohDeferred.await()

        val ispIp = ispIps.firstOrNull()
        val dohIp = dohIps.firstOrNull()

        val isPrivate = ispIp != null && isPrivateOrCgnatIp(ispIp)
        val isDifferentIp = ispIp != null && dohIps.isNotEmpty() && ispIp !in dohIps

        var tcpRttMs = -1.0
        var httpCode = -1
        var httpHealthy = false

        if (ispIp != null) {
            val ports = if (isPrivate) listOf(80, 443) else listOf(443, 80)
            tcpRttMs = measureBestTcpRttMs(ispIp, ports) ?: -1.0

            val headResult = verifyHttpHead(domain, ispIp, preferHttp = isPrivate)
            httpCode = headResult.first
            httpHealthy = headResult.second
        }

        // Physical RTT from Bangladesh to Singapore/Chennai is typically 35-55 ms;
        // <= 22 ms indicates a local BD edge POP, <= 28 ms with an ISP DNS override indicates ISP/BDIX cache.
        val isIspLanCache = isPrivate
        val isIspOverrideCache = !isPrivate && isDifferentIp && tcpRttMs in 0.1..28.0
        val isLocalBdEdge = !isPrivate && !isDifferentIp && tcpRttMs in 0.1..22.0

        val cacheSource = when {
            isIspLanCache -> "ISP LanCache"
            isIspOverrideCache -> "ISP Local Cache"
            isLocalBdEdge -> "BD Local Edge"
            ispIp != null -> "Intl CDN"
            else -> ""
        }

        val status = when {
            (isIspLanCache || isIspOverrideCache || isLocalBdEdge) && httpHealthy -> GameCacheStatus.CACHE_ACTIVE
            (isIspLanCache || isIspOverrideCache) && !httpHealthy -> GameCacheStatus.CACHE_UNREACHABLE
            else -> GameCacheStatus.NO_LOCAL_CACHE
        }

        GameCacheDomainDetail(
            domain = domain,
            ispDnsIp = ispIp.orEmpty(),
            dohIp = dohIp.orEmpty(),
            isPrivateIp = isPrivate,
            tcpRttMs = tcpRttMs,
            httpCode = httpCode,
            httpHealthy = httpHealthy,
            cacheSource = cacheSource,
            status = status
        )
    }

    private suspend fun resolveViaActiveNetworkDns(domain: String): List<String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && activeNetwork != null) {
            val resolved = withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine<List<String>> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        DnsResolver.getInstance().query(
                            activeNetwork,
                            domain,
                            DnsResolver.TYPE_A,
                            DnsResolver.FLAG_NO_CACHE_LOOKUP,
                            Dispatchers.IO.asExecutor(),
                            signal,
                            object : DnsResolver.Callback<List<InetAddress>> {
                                override fun onAnswer(answer: List<InetAddress>, rcode: Int) {
                                    if (cont.isActive) {
                                        val ips = answer.filterIsInstance<Inet4Address>()
                                            .mapNotNull { it.hostAddress }
                                        cont.resume(ips)
                                    }
                                }

                                override fun onError(error: DnsResolver.DnsException) {
                                    if (cont.isActive) cont.resume(emptyList())
                                }
                            }
                        )
                    }.onFailure {
                        if (cont.isActive) cont.resume(emptyList())
                    }
                }
            }
            if (!resolved.isNullOrEmpty()) return resolved
        }

        // Fallback for API 24-28 or if DnsResolver returned empty
        return runCatching {
            val addrs = activeNetwork?.getAllByName(domain) ?: InetAddress.getAllByName(domain)
            addrs.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }
        }.getOrDefault(emptyList())
    }

    private fun resolveViaPublicDoh(domain: String): Set<String> {
        val urls = listOf(
            "https://1.1.1.1/dns-query?name=$domain&type=A",
            "https://cloudflare-dns.com/dns-query?name=$domain&type=A",
            "https://dns.google/resolve?name=$domain&type=A"
        )
        for (url in urls) {
            val ips = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .header("Cache-Control", "no-cache")
                    .build()
                dohClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptySet()
                    val body = resp.body?.string() ?: return@use emptySet()
                    val answers = JSONObject(body).optJSONArray("Answer") ?: return@use emptySet()
                    val out = LinkedHashSet<String>()
                    for (i in 0 until answers.length()) {
                        val ans = answers.getJSONObject(i)
                        if (ans.optInt("type") == 1) {
                            val ip = ans.optString("data")
                            if (ip.isNotBlank()) out.add(ip)
                        }
                    }
                    out
                }
            }.getOrDefault(emptySet())
            if (ips.isNotEmpty()) return ips
        }
        return emptySet()
    }

    private fun isPrivateOrCgnatIp(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val a = parts[0].toIntOrNull() ?: return false
        val b = parts[1].toIntOrNull() ?: return false
        return when {
            a == 10 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 100 && b in 64..127 -> true
            else -> false
        }
    }

    private fun measureBestTcpRttMs(ip: String, ports: List<Int>, timeoutMs: Int = 1800): Double? {
        val addr = runCatching { InetAddress.getByName(ip) }.getOrNull() ?: return null
        var activePort: Int? = null
        var best: Double? = null
        for (port in ports) {
            val rtt = singleTcpConnectRttMs(addr, port, timeoutMs)
            if (rtt != null) {
                activePort = port
                best = rtt
                break
            }
        }
        val port = activePort ?: return null
        val second = singleTcpConnectRttMs(addr, port, timeoutMs)
        if (second != null && (best == null || second < best)) {
            best = second
        }
        return best
    }

    private fun singleTcpConnectRttMs(address: InetAddress, port: Int, timeoutMs: Int): Double? {
        return try {
            Socket().use { socket ->
                val startNs = System.nanoTime()
                socket.connect(InetSocketAddress(address, port), timeoutMs)
                val endNs = System.nanoTime()
                max((endNs - startNs) / 1_000_000.0, 0.5)
            }
        } catch (_: IOException) {
            null
        }
    }

    /**
     * Pins OkHttp DNS to the ISP-resolved IP and sends HEAD probes
     * to verify the cache/CDN server is alive and not returning 502/503/504.
     */
    private fun verifyHttpHead(domain: String, pinnedIp: String, preferHttp: Boolean): Pair<Int, Boolean> {
        val pinnedAddr = runCatching { InetAddress.getByName(pinnedIp) }.getOrNull()
            ?: return -1 to false

        val pinnedClient = dohClient.newBuilder()
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> = listOf(pinnedAddr)
            })
            .followRedirects(false)
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()

        val firstUrl = if (preferHttp) "http://$domain/" else "https://$domain/"
        val secondUrl = if (preferHttp) "https://$domain/" else "http://$domain/"

        val first = runHead(pinnedClient, firstUrl)
        if (first.second) return first

        val second = runHead(pinnedClient, secondUrl)
        return if (second.second || second.first > 0) second else first
    }

    private fun runHead(client: OkHttpClient, url: String): Pair<Int, Boolean> {
        return try {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("Connection", "close")
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(req).execute().use { resp ->
                val code = resp.code
                code to (code in 200..499)
            }
        } catch (_: IOException) {
            -1 to false
        }
    }
}

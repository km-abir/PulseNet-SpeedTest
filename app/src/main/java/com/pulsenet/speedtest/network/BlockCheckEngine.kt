package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.data.BlockStatus
import com.pulsenet.speedtest.data.SiteCheckResult
import com.pulsenet.speedtest.data.SiteTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLException
import kotlin.math.max

class BlockCheckEngine {

    private val browserUserAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val baseClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(false)
        .build()

    private val dohClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    // Specific block-page phrases (avoid bare "btrc" which false-positives on BD news articles!)
    private val blockKeywords = listOf(
        "blocked by btrc",
        "as per btrc",
        "btrc directive",
        "access denied by isp",
        "website is blocked",
        "site has been blocked",
        "blocked as per government",
        "restricted by telecom",
        "this site is not accessible"
    )

    suspend fun checkSite(target: SiteTarget): SiteCheckResult = withContext(Dispatchers.IO) {
        val host = target.host.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore(":")
            .lowercase()
        val now = System.currentTimeMillis()

        // 1. Parallel System DNS vs Public DoH comparison (prefer IPv4 for A-record comparison)
        val (resolvedAddr, systemIp, dohIp) = coroutineScope {
            val sysDef = async {
                runCatching {
                    val all = InetAddress.getAllByName(host)
                    all.firstOrNull { it is Inet4Address } ?: all.firstOrNull()
                }.getOrNull()
            }
            val dohDef = async { resolveViaDoh(host) }
            val addr = sysDef.await()
            Triple(addr, addr?.hostAddress, dohDef.await())
        }

        val isSinkhole = systemIp != null && isBogonOrSinkhole(systemIp)

        if (systemIp == null && dohIp != null) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = "Failed",
                dohIp = dohIp,
                detailEn = "ISP DNS failed while public DoH resolved $dohIp.",
                detailBn = "আইএসপির DNS কাজ করেনি, কিন্তু DoH-এ $dohIp পাওয়া গেছে।",
                checkedAtMs = now
            )
        }

        if (systemIp != null && isSinkhole && dohIp != null && !isBogonOrSinkhole(dohIp)) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = systemIp,
                dohIp = dohIp,
                detailEn = "DNS poisoning detected: ISP returned sinkhole IP ($systemIp) instead of $dohIp.",
                detailBn = "DNS পয়জনিং ধরা পড়েছে: আইএসপি আসল আইপি ($dohIp)-র বদলে $systemIp দিয়েছে।",
                checkedAtMs = now
            )
        }

        if (resolvedAddr == null) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = "NXDOMAIN",
                dohIp = dohIp ?: "—",
                detailEn = "Domain could not be resolved on current network DNS.",
                detailBn = "বর্তমান নেটওয়ার্কে এই ডোমেইন রিজলভ হয়নি।",
                checkedAtMs = now
            )
        }

        // 2. Pure TCP port 443 RTT probe directly to pre-resolved IP (zero DNS overhead)
        val tcpStart = System.nanoTime()
        try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(resolvedAddr, 443), 4500)
            }
        } catch (_: SocketTimeoutException) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.TIMEOUT,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "TCP 443 timed out after 4.5s — possible IP block or routing blackhole.",
                detailBn = "৪.৫ সেকেন্ডে কোনো রেসপন্স মেলেনি — আইপি ব্লক বা রাউটিং সমস্যা হতে পারে।",
                checkedAtMs = now
            )
        } catch (_: UnknownHostException) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = "NXDOMAIN",
                dohIp = dohIp ?: "—",
                detailEn = "Domain could not be resolved on current ISP DNS.",
                detailBn = "বর্তমান নেটওয়ার্কে এই ডোমেইন রিজলভ হয়নি।",
                checkedAtMs = now
            )
        } catch (e: IOException) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DPI_TLS_BLOCKED,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "TCP connection reset (${e.message ?: "RST"}) — active firewall/DPI block.",
                detailBn = "কানেকশন রিসেট হয়েছে — আইএসপি ফায়ারওয়াল/DPI ব্লক থাকতে পারে।",
                checkedAtMs = now
            )
        }
        val tcpMs = max(1L, (System.nanoTime() - tcpStart) / 1_000_000L)

        // 3. HTTPS GET with TLS handshake verification + proxy/redirect/block-page detection
        val tlsVerified = AtomicBoolean(false)
        val tracedClient = baseClient.newBuilder()
            .eventListener(object : EventListener() {
                override fun secureConnectEnd(call: Call, handshake: Handshake?) {
                    if (handshake != null) tlsVerified.set(true)
                }
            })
            .build()

        val httpStart = System.nanoTime()
        try {
            val req = Request.Builder()
                .url("https://$host/")
                .header("User-Agent", browserUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Cache-Control", "no-cache")
                .build()

            tracedClient.newCall(req).execute().use { resp ->
                val ttfbMs = max(1L, (System.nanoTime() - httpStart) / 1_000_000L)
                val code = resp.code
                val finalHost = resp.request.url.host.lowercase()

                // Read up to 32 KB to inspect for block pages & estimate fetch speed
                val readStart = System.nanoTime()
                val buf = ByteArray(8192)
                var totalRead = 0
                val textSample = StringBuilder()
                resp.body?.byteStream()?.use { stream ->
                    while (totalRead < 32 * 1024) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        if (totalRead < 4096) {
                            textSample.append(String(buf, 0, minOf(n, 4096 - totalRead)))
                        }
                        totalRead += n
                    }
                }
                val readSec = max((System.nanoTime() - readStart) / 1_000_000_000.0, 0.005)
                val speedKbps = if (totalRead >= 4096) (totalRead / 1024.0) / readSec else 0.0

                // Check HTTP 451 legal block
                if (code == 451) {
                    return@withContext SiteCheckResult(
                        target = target,
                        status = BlockStatus.HTTP_BLOCKED,
                        latencyMs = tcpMs,
                        sampleSpeedKbps = speedKbps,
                        httpCode = code,
                        systemDnsIp = systemIp ?: "—",
                        dohIp = dohIp ?: "—",
                        detailEn = "HTTP 451: Blocked for legal / regulatory reasons.",
                        detailBn = "HTTP 451: আইনি বা নিয়ন্ত্রক কারণে সাইটটি ব্লকড।",
                        checkedAtMs = now
                    )
                }

                // Only inspect small interstitial/error responses (< 24 KB) for ISP block-page text
                if (totalRead < 24 * 1024) {
                    val lowerBody = textSample.toString().lowercase()
                    val matchedKeyword = blockKeywords.firstOrNull { lowerBody.contains(it) }
                    if (matchedKeyword != null) {
                        return@withContext SiteCheckResult(
                            target = target,
                            status = BlockStatus.HTTP_BLOCKED,
                            latencyMs = tcpMs,
                            sampleSpeedKbps = speedKbps,
                            httpCode = code,
                            systemDnsIp = systemIp ?: "—",
                            dohIp = dohIp ?: "—",
                            detailEn = "ISP block page detected (\"$matchedKeyword\").",
                            detailBn = "আইএসপি ব্লক পেজ পাওয়া গেছে (\"$matchedKeyword\")।",
                            checkedAtMs = now
                        )
                    }
                }

                // Check suspicious proxy / captive redirect to private IP or unrelated block domain
                val isPrivateRedirect = isBogonOrSinkhole(finalHost)
                val rootOrig = registrableDomain(host)
                val rootFinal = registrableDomain(finalHost)
                val isDifferentDomainBlockRedirect = rootOrig != rootFinal && (
                    finalHost.contains("block") ||
                        finalHost.contains("captive") ||
                        finalHost.contains("btrc") ||
                        finalHost.contains("restricted")
                    )
                if (isPrivateRedirect || isDifferentDomainBlockRedirect) {
                    return@withContext SiteCheckResult(
                        target = target,
                        status = BlockStatus.PROXY_REDIRECT,
                        latencyMs = tcpMs,
                        sampleSpeedKbps = speedKbps,
                        httpCode = code,
                        systemDnsIp = systemIp ?: "—",
                        dohIp = dohIp ?: "—",
                        detailEn = "Redirected to unexpected host ($finalHost) — transparent proxy or ISP block.",
                        detailBn = "অপ্রত্যাশিত ঠিকানায় ($finalHost) রিডাইরেক্ট হয়েছে — প্রক্সি বা ব্লক।",
                        checkedAtMs = now
                    )
                }

                val isWafChallenge = code == 403 || code == 429 || code == 400
                val isSlow = tcpMs > 450L || (!isWafChallenge && ttfbMs > 3000L)
                val status = if (isSlow) BlockStatus.SLOW else BlockStatus.OPEN

                SiteCheckResult(
                    target = target,
                    status = status,
                    latencyMs = tcpMs,
                    sampleSpeedKbps = speedKbps,
                    httpCode = code,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = when {
                        isSlow -> "Reachable (HTTP $code · TCP ${tcpMs}ms), but slow response (${ttfbMs}ms)."
                        isWafChallenge -> "Accessible without VPN · TLS verified · TCP ${tcpMs}ms (WAF HTTP $code)"
                        else -> "Accessible without VPN · HTTP $code · TCP ${tcpMs}ms · TTFB ${ttfbMs}ms"
                    },
                    detailBn = when {
                        isSlow -> "খুলছে (HTTP $code · পিং ${tcpMs}ms), তবে রেসপন্স ধীর (${ttfbMs}ms)।"
                        isWafChallenge -> "ভিপিএন ছাড়াই চালু · TLS ভেরিফায়েড · পিং ${tcpMs}ms"
                        else -> "ভিপিএন ছাড়াই চালু · HTTP $code · পিং ${tcpMs}ms · রেসপন্স ${ttfbMs}ms"
                    },
                    checkedAtMs = now
                )
            }
        } catch (e: SSLException) {
            SiteCheckResult(
                target = target,
                status = BlockStatus.DPI_TLS_BLOCKED,
                latencyMs = tcpMs,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "TLS/SNI handshake blocked or reset (${e.javaClass.simpleName}).",
                detailBn = "TLS/SNI হ্যান্ডশেক ব্লক বা রিসেট হয়েছে — DPI ফিল্টারিং চালু আছে।",
                checkedAtMs = now
            )
        } catch (_: SocketTimeoutException) {
            if (tlsVerified.get()) {
                // TLS certificate verified — ISP did NOT drop SNI; origin server or WAF simply tarpitted/slow
                SiteCheckResult(
                    target = target,
                    status = BlockStatus.SLOW,
                    latencyMs = tcpMs,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = "Reachable (TLS verified · TCP ${tcpMs}ms), but origin HTTP response timed out.",
                    detailBn = "কানেক্ট ও TLS ভেরিফায়েড (পিং ${tcpMs}ms), তবে সার্ভারের রেসপন্স ধীর।",
                    checkedAtMs = now
                )
            } else {
                SiteCheckResult(
                    target = target,
                    status = BlockStatus.TIMEOUT,
                    latencyMs = -1L,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = "TLS handshake timed out after TCP connect — likely DPI SNI packet drop.",
                    detailBn = "TCP কানেক্ট হওয়ার পর TLS আটকে গেছে — DPI প্যাকেট ড্রপ হতে পারে।",
                    checkedAtMs = now
                )
            }
        } catch (e: IOException) {
            if (tlsVerified.get()) {
                SiteCheckResult(
                    target = target,
                    status = BlockStatus.SLOW,
                    latencyMs = tcpMs,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = "TLS verified (TCP ${tcpMs}ms), but connection closed by origin server.",
                    detailBn = "TLS ভেরিফায়েড (পিং ${tcpMs}ms), তবে সার্ভার কানেকশন বন্ধ করেছে।",
                    checkedAtMs = now
                )
            } else {
                SiteCheckResult(
                    target = target,
                    status = BlockStatus.DPI_TLS_BLOCKED,
                    latencyMs = tcpMs,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = "Connection reset during TLS handshake (${e.message ?: "reset"}).",
                    detailBn = "TLS হ্যান্ডশেকের সময় কানেকশন রিসেট হয়েছে — DPI ব্লক হতে পারে।",
                    checkedAtMs = now
                )
            }
        }
    }

    private fun resolveViaDoh(host: String): String? {
        val urls = listOf(
            "https://1.1.1.1/dns-query?name=$host&type=A",
            "https://cloudflare-dns.com/dns-query?name=$host&type=A",
            "https://dns.google/resolve?name=$host&type=A"
        )
        for (url in urls) {
            val ip = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                dohClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val answers = JSONObject(body).optJSONArray("Answer") ?: return@use null
                    for (i in 0 until answers.length()) {
                        val ans = answers.getJSONObject(i)
                        if (ans.optInt("type") == 1) {
                            val found = ans.optString("data")
                            if (found.isNotBlank()) return@use found
                        }
                    }
                    null
                }
            }.getOrNull()
            if (ip != null) return ip
        }
        return null
    }

    private fun registrableDomain(host: String): String {
        val parts = host.split(".").filter { it.isNotBlank() }
        if (parts.size <= 2) return host
        // Preserve 3-part country SLDs like .com.bd, .org.bd, .co.uk
        val secondLast = parts[parts.size - 2]
        return if (secondLast.length <= 3 && parts.last().length == 2 && parts.size >= 3) {
            parts.takeLast(3).joinToString(".")
        } else {
            parts.takeLast(2).joinToString(".")
        }
    }

    private fun isBogonOrSinkhole(ip: String): Boolean {
        if (ip == "0.0.0.0" || ip == "::" || ip == "::1") return true
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val a = parts[0].toIntOrNull() ?: return false
        val b = parts[1].toIntOrNull() ?: return false
        return when {
            a == 0 || a == 127 || a == 10 -> true
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 169 && b == 254 -> true
            else -> false
        }
    }
}

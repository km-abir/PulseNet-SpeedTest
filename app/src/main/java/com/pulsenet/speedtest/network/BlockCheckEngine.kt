package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.BuildConfig
import com.pulsenet.speedtest.data.BlockStatus
import com.pulsenet.speedtest.data.SiteCheckResult
import com.pulsenet.speedtest.data.SiteTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.math.max

class BlockCheckEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val blockKeywords = listOf(
        "btrc",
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
        val now = System.currentTimeMillis()

        // 1. System DNS vs Cloudflare DoH comparison
        val systemIp: String? = runCatching { InetAddress.getByName(host).hostAddress }.getOrNull()
        val dohIp: String? = resolveViaDoh(host)

        val isSinkhole = systemIp != null && isBogonOrSinkhole(systemIp)

        if (systemIp == null && dohIp != null) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = "Failed",
                dohIp = dohIp,
                detailEn = "System DNS failed while Cloudflare DoH resolved $dohIp.",
                detailBn = "আইএসপির DNS কাজ করেনি, কিন্তু Cloudflare DoH-এ $dohIp পাওয়া গেছে।",
                checkedAtMs = now
            )
        }

        if (isSinkhole && dohIp != null && !isBogonOrSinkhole(dohIp)) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.DNS_BLOCKED,
                systemDnsIp = systemIp ?: "",
                dohIp = dohIp,
                detailEn = "DNS poisoning detected: ISP returned sinkhole IP ($systemIp) instead of $dohIp.",
                detailBn = "DNS পয়জনিং ধরা পড়েছে: আইএসপি আসল আইপি ($dohIp)-র বদলে $systemIp দিয়েছে।",
                checkedAtMs = now
            )
        }

        // 2. TCP port 443 probe
        val tcpStart = System.nanoTime()
        try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(host, 443), 4000)
            }
        } catch (_: SocketTimeoutException) {
            return@withContext SiteCheckResult(
                target = target,
                status = BlockStatus.TIMEOUT,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "TCP 443 timed out after 4s — possible IP block or routing blackhole.",
                detailBn = "৪ সেকেন্ডে কোনো রেসপন্স মেলেনি — আইপি ব্লক বা রাউটিং সমস্যা হতে পারে।",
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
        val tcpMs = (System.nanoTime() - tcpStart) / 1_000_000L

        // 3. HTTPS GET + sample throughput + proxy/redirect/block-page detection
        val httpStart = System.nanoTime()
        try {
            val req = Request.Builder()
                .url("https://$host/")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) PulseNet/${BuildConfig.VERSION_NAME}")
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(req).execute().use { resp ->
                val ttfbMs = (System.nanoTime() - httpStart) / 1_000_000L
                val code = resp.code
                val finalHost = resp.request.url.host.lowercase()

                // Read up to 64 KB to sample fetch speed & inspect for block pages
                val readStart = System.nanoTime()
                val buf = ByteArray(8192)
                var totalRead = 0
                val textSample = StringBuilder()
                resp.body?.byteStream()?.use { stream ->
                    while (totalRead < 64 * 1024) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        if (totalRead < 4096) {
                            textSample.append(String(buf, 0, minOf(n, 4096 - totalRead)))
                        }
                        totalRead += n
                    }
                }
                val readSec = max((System.nanoTime() - readStart) / 1_000_000_000.0, 0.005)
                val speedKbps = if (totalRead > 0) (totalRead / 1024.0) / readSec else 0.0

                // Check HTTP 451 legal block
                if (code == 451) {
                    return@withContext SiteCheckResult(
                        target = target,
                        status = BlockStatus.HTTP_BLOCKED,
                        latencyMs = ttfbMs,
                        sampleSpeedKbps = speedKbps,
                        httpCode = code,
                        systemDnsIp = systemIp ?: "—",
                        dohIp = dohIp ?: "—",
                        detailEn = "HTTP 451: Blocked for legal / regulatory reasons.",
                        detailBn = "HTTP 451: আইনি বা নিয়ন্ত্রক কারণে সাইটটি ব্লকড।",
                        checkedAtMs = now
                    )
                }

                // Check ISP block page keywords
                val lowerBody = textSample.toString().lowercase()
                val matchedKeyword = blockKeywords.firstOrNull { lowerBody.contains(it) }
                if (matchedKeyword != null) {
                    return@withContext SiteCheckResult(
                        target = target,
                        status = BlockStatus.HTTP_BLOCKED,
                        latencyMs = ttfbMs,
                        sampleSpeedKbps = speedKbps,
                        httpCode = code,
                        systemDnsIp = systemIp ?: "—",
                        dohIp = dohIp ?: "—",
                        detailEn = "ISP block page detected (\"$matchedKeyword\").",
                        detailBn = "আইএসপি ব্লক পেজ পাওয়া গেছে (\"$matchedKeyword\")।",
                        checkedAtMs = now
                    )
                }

                // Check suspicious proxy / captive redirect to local IP or totally unrelated block domain
                val isUnexpectedLocalRedirect = finalHost.startsWith("192.168.") ||
                    finalHost.startsWith("10.") ||
                    finalHost.contains("block") ||
                    finalHost.contains("captive") ||
                    finalHost.contains("btrc")
                if (isUnexpectedLocalRedirect) {
                    return@withContext SiteCheckResult(
                        target = target,
                        status = BlockStatus.PROXY_REDIRECT,
                        latencyMs = ttfbMs,
                        sampleSpeedKbps = speedKbps,
                        httpCode = code,
                        systemDnsIp = systemIp ?: "—",
                        dohIp = dohIp ?: "—",
                        detailEn = "Redirected to unexpected host ($finalHost) — transparent proxy or ISP block.",
                        detailBn = "অপ্রত্যাশিত ঠিকানায় ($finalHost) রিডাইরেক্ট হয়েছে — প্রক্সি বা ব্লক।",
                        checkedAtMs = now
                    )
                }

                val isSlow = ttfbMs > 1500L || (totalRead >= 8192 && speedKbps < 35.0)
                val status = if (isSlow) BlockStatus.SLOW else BlockStatus.OPEN
                val speedText = if (speedKbps >= 1024) {
                    String.format(java.util.Locale.US, "%.1f MB/s", speedKbps / 1024.0)
                } else {
                    String.format(java.util.Locale.US, "%.0f KB/s", speedKbps)
                }

                SiteCheckResult(
                    target = target,
                    status = status,
                    latencyMs = ttfbMs,
                    sampleSpeedKbps = speedKbps,
                    httpCode = code,
                    systemDnsIp = systemIp ?: "—",
                    dohIp = dohIp ?: "—",
                    detailEn = if (isSlow) {
                        "Reachable (HTTP $code · TCP ${tcpMs}ms), but slow response (${ttfbMs}ms, $speedText)."
                    } else {
                        "Accessible without VPN · HTTP $code · TCP ${tcpMs}ms · Fetch $speedText"
                    },
                    detailBn = if (isSlow) {
                        "খুলছে (HTTP $code), তবে ধীর রেসপন্স (${ttfbMs}ms, $speedText) — থ্রটলিং হতে পারে।"
                    } else {
                        "ভিপিএন ছাড়াই চালু · HTTP $code · পিং ${tcpMs}ms · স্পিড $speedText"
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
            SiteCheckResult(
                target = target,
                status = BlockStatus.TIMEOUT,
                latencyMs = -1L,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "HTTPS timed out after TCP connect — likely DPI SNI packet drop.",
                detailBn = "TCP কানেক্ট হওয়ার পর HTTPS আটকে গেছে — DPI প্যাকেট ড্রপ হতে পারে।",
                checkedAtMs = now
            )
        } catch (e: IOException) {
            SiteCheckResult(
                target = target,
                status = BlockStatus.DPI_TLS_BLOCKED,
                latencyMs = tcpMs,
                systemDnsIp = systemIp ?: "—",
                dohIp = dohIp ?: "—",
                detailEn = "Connection reset during HTTPS request (${e.message ?: "reset"}).",
                detailBn = "HTTPS রিকোয়েস্টের সময় কানেকশন রিসেট হয়েছে।",
                checkedAtMs = now
            )
        }
    }

    private fun resolveViaDoh(host: String): String? = runCatching {
        val req = Request.Builder()
            .url("https://cloudflare-dns.com/dns-query?name=$host&type=A")
            .header("Accept", "application/dns-json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val answers = JSONObject(body).optJSONArray("Answer") ?: return null
            for (i in 0 until answers.length()) {
                val ans = answers.getJSONObject(i)
                if (ans.optInt("type") == 1) return ans.optString("data")
            }
            null
        }
    }.getOrNull()

    private fun isBogonOrSinkhole(ip: String): Boolean {
        return ip == "0.0.0.0" ||
            ip.startsWith("127.") ||
            ip.startsWith("10.") ||
            ip.startsWith("192.168.") ||
            ip.startsWith("169.254.")
    }
}

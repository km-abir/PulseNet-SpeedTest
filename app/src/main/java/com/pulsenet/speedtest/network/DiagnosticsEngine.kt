package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.data.BdixNodeStatus
import com.pulsenet.speedtest.data.DnsBenchmarkItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.random.Random

class DiagnosticsEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    /**
     * Apples-to-apples DNS benchmark running all 4 resolvers concurrently:
     * - Primary method: raw RFC 1035 UDP port-53 A-record queries (1 warm-up + 3 timed, median RTT)
     * - Fallback: warm-connection DoH query if ISP blocks UDP port 53 to public resolvers
     */
    suspend fun runDnsBenchmark(systemDnsServers: List<String> = emptyList()): List<DnsBenchmarkItem> =
        withContext(Dispatchers.IO) {
            val primarySysDns = systemDnsServers.firstOrNull { ip ->
                ip.isNotBlank() && !ip.startsWith("127.") && ip != "::1"
            }
            coroutineScope {
                val jobs = listOf(
                    async { benchmarkSystemDns(primarySysDns) },
                    async {
                        benchmarkPublicResolver(
                            name = "Cloudflare DNS",
                            serverIp = "1.1.1.1",
                            dohUrl = "https://1.1.1.1/dns-query?name=google.com&type=A"
                        )
                    },
                    async {
                        benchmarkPublicResolver(
                            name = "Google DNS",
                            serverIp = "8.8.8.8",
                            dohUrl = "https://dns.google/resolve?name=google.com&type=A"
                        )
                    },
                    async {
                        benchmarkPublicResolver(
                            name = "Quad9 DNS",
                            serverIp = "9.9.9.9",
                            dohUrl = "https://dns.quad9.net:5053/dns-query?name=google.com&type=A"
                        )
                    }
                )
                jobs.awaitAll()
                    .sortedWith(compareByDescending<DnsBenchmarkItem> { it.success }.thenBy { it.avgMs })
            }
        }

    private fun benchmarkSystemDns(systemDnsIp: String?): DnsBenchmarkItem {
        if (!systemDnsIp.isNullOrBlank()) {
            val udpMs = measureUdpDnsMedianMs(systemDnsIp)
            if (udpMs != null) {
                return DnsBenchmarkItem(
                    name = "ISP / System DNS",
                    endpoint = "$systemDnsIp · UDP 53",
                    avgMs = udpMs,
                    success = true,
                    isSystem = true
                )
            }
        }
        // Fallback: uncached random subdomains on system resolver
        val times = mutableListOf<Double>()
        val domains = listOf("google.com", "cloudflare.com", "github.com")
        for (d in domains) {
            runCatching {
                val start = System.nanoTime()
                InetAddress.getAllByName(d)
                times.add(max((System.nanoTime() - start) / 1_000_000.0, 0.5))
            }
        }
        val median = medianOf(times)
        return DnsBenchmarkItem(
            name = "ISP / System DNS",
            endpoint = systemDnsIp ?: "Default network DNS",
            avgMs = median ?: -1.0,
            success = median != null,
            isSystem = true
        )
    }

    private fun benchmarkPublicResolver(
        name: String,
        serverIp: String,
        dohUrl: String
    ): DnsBenchmarkItem {
        val udpMs = measureUdpDnsMedianMs(serverIp)
        if (udpMs != null) {
            return DnsBenchmarkItem(
                name = name,
                endpoint = "$serverIp · UDP 53",
                avgMs = udpMs,
                success = true
            )
        }
        // Fallback to warm-connection DoH if ISP blocks direct UDP 53
        val dohMs = measureWarmDohMedianMs(dohUrl)
        return DnsBenchmarkItem(
            name = name,
            endpoint = if (dohMs != null) "$serverIp · DoH" else serverIp,
            avgMs = dohMs ?: -1.0,
            success = dohMs != null
        )
    }

    private fun measureUdpDnsMedianMs(serverIp: String, timeoutMs: Int = 1800): Double? {
        val addr = runCatching { InetAddress.getByName(serverIp) }.getOrNull() ?: return null
        val queries = listOf("cloudflare.com", "google.com", "github.com", "wikipedia.org")
        val samples = mutableListOf<Double>()
        for ((idx, domain) in queries.withIndex()) {
            val rtt = sendSingleUdpDnsQuery(addr, domain, timeoutMs)
            // Drop first query if we get subsequent samples (warm-up absorbs local ARP/route setup)
            if (rtt != null && (idx > 0 || samples.isEmpty())) {
                if (idx == 1 && samples.size == 1) samples.clear()
                samples.add(rtt)
            }
        }
        return medianOf(samples)
    }

    private fun sendSingleUdpDnsQuery(serverAddr: InetAddress, domain: String, timeoutMs: Int): Double? {
        return runCatching {
            val txId = Random.nextInt(1, 65535)
            val query = buildDnsAQueryPacket(txId, domain)
            val respBuf = ByteArray(512)
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val outPkt = DatagramPacket(query, query.size, serverAddr, 53)
                val inPkt = DatagramPacket(respBuf, respBuf.size)
                val startNs = System.nanoTime()
                socket.send(outPkt)
                socket.receive(inPkt)
                val endNs = System.nanoTime()
                if (inPkt.length >= 12) {
                    val respId = ((respBuf[0].toInt() and 0xFF) shl 8) or (respBuf[1].toInt() and 0xFF)
                    if (respId == txId) {
                        max((endNs - startNs) / 1_000_000.0, 0.5)
                    } else null
                } else null
            }
        }.getOrNull()
    }

    private fun buildDnsAQueryPacket(txId: Int, domain: String): ByteArray {
        val out = ByteArrayOutputStream(64)
        // Header: ID, Flags (RD=1 -> 0x0100), QDCOUNT=1, AN/NS/AR=0
        out.write((txId shr 8) and 0xFF)
        out.write(txId and 0xFF)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        // QNAME labels
        for (label in domain.split(".")) {
            if (label.isEmpty()) continue
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size and 0xFF)
            out.write(bytes)
        }
        out.write(0x00) // terminator
        out.write(0x00); out.write(0x01) // QTYPE = A
        out.write(0x00); out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    private fun measureWarmDohMedianMs(url: String): Double? {
        val times = mutableListOf<Double>()
        // 1 warm-up (establishes TLS + keep-alive pool) + 2 timed queries
        repeat(3) { attempt ->
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .header("Cache-Control", "no-cache")
                    .build()
                val start = System.nanoTime()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.string()
                        val ms = max((System.nanoTime() - start) / 1_000_000.0, 0.5)
                        if (attempt > 0) times.add(ms)
                    }
                }
            }
        }
        return medianOf(times)
    }

    private fun medianOf(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }

    /**
     * Resolves a hostname to its preferred IPv4 (falling back to any InetAddress) outside timing scopes.
     */
    suspend fun resolvePreferredAddress(host: String): InetAddress? = withContext(Dispatchers.IO) {
        val cleaned = host.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
        if (cleaned.isBlank()) return@withContext null
        runCatching {
            val all = InetAddress.getAllByName(cleaned)
            all.firstOrNull { it is Inet4Address } ?: all.firstOrNull()
        }.getOrNull()
    }

    /**
     * Measures pure TCP SYN-ACK RTT to an already-resolved InetAddress (zero DNS overhead).
     */
    suspend fun pingAddressTcpMs(address: InetAddress, port: Int = 443, timeoutMs: Int = 1800): Double? =
        withContext(Dispatchers.IO) {
            singleTcpConnectMs(address, port, timeoutMs)
        }

    /**
     * Probes an already-resolved address across standard ports (443, 80, 53) or ICMP fallback
     * so Uptime Monitor works cleanly on both public hosts and local routers.
     */
    suspend fun pingAddressAdaptiveMs(address: InetAddress, preferredPort: Int? = null, timeoutMs: Int = 1800): Pair<Double, Int>? =
        withContext(Dispatchers.IO) {
            val ports = buildList {
                if (preferredPort != null) add(preferredPort)
                for (p in listOf(443, 80, 53)) {
                    if (p != preferredPort) add(p)
                }
            }
            for (p in ports) {
                if (p == -1) {
                    val icmp = singleIcmpMs(address, timeoutMs)
                    if (icmp != null) return@withContext icmp to -1
                } else {
                    val tcp = singleTcpConnectMs(address, p, timeoutMs)
                    if (tcp != null) return@withContext tcp to p
                }
            }
            if (preferredPort != -1) {
                val icmp = singleIcmpMs(address, timeoutMs)
                if (icmp != null) return@withContext icmp to -1
            }
            null
        }

    /**
     * Pre-resolves DNS first, then measures up to [samples] TCP connects and returns the minimum RTT
     * so cold DNS resolution and single-packet Wi-Fi jitter never inflate BDIX/GGC latency.
     */
    suspend fun pingHostTcpBestMs(
        host: String,
        ports: List<Int> = listOf(443, 80),
        samples: Int = 3,
        timeoutMs: Int = 1800
    ): Double? = withContext(Dispatchers.IO) {
        val addr = resolvePreferredAddress(host) ?: return@withContext null
        var workingPort: Int? = null
        var bestMs: Double? = null

        for (port in ports) {
            val first = singleTcpConnectMs(addr, port, timeoutMs)
            if (first != null) {
                workingPort = port
                bestMs = first
                break
            }
        }
        val port = workingPort ?: return@withContext null
        repeat((samples - 1).coerceAtLeast(0)) {
            val rtt = singleTcpConnectMs(addr, port, timeoutMs)
            val cur = bestMs
            if (rtt != null && (cur == null || rtt < cur)) {
                bestMs = rtt
            }
        }
        bestMs
    }

    private fun singleTcpConnectMs(address: InetAddress, port: Int, timeoutMs: Int): Double? {
        return runCatching {
            Socket().use { socket ->
                val start = System.nanoTime()
                socket.connect(InetSocketAddress(address, port), timeoutMs)
                val end = System.nanoTime()
                max((end - start) / 1_000_000.0, 0.5)
            }
        }.getOrNull()
    }

    private fun singleIcmpMs(address: InetAddress, timeoutMs: Int): Double? {
        return runCatching {
            val start = System.nanoTime()
            val ok = address.isReachable(timeoutMs)
            val end = System.nanoTime()
            if (ok) max((end - start) / 1_000_000.0, 0.5) else null
        }.getOrNull()
    }

    suspend fun checkBdixNodes(nodes: List<BdixNodeStatus>): List<BdixNodeStatus> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                nodes.map { node ->
                    async {
                        val ms = pingHostTcpBestMs(node.host, ports = listOf(443, 80), samples = 3, timeoutMs = 1800)
                        node.copy(
                            isOnline = ms != null,
                            pingMs = ms?.let { max(1L, it.toLong()) } ?: -1L,
                            checked = true
                        )
                    }
                }.awaitAll()
            }
        }
}

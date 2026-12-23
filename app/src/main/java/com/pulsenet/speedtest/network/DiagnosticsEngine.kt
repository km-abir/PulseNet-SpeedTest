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
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class DiagnosticsEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    suspend fun runDnsBenchmark(): List<DnsBenchmarkItem> = withContext(Dispatchers.IO) {
        val items = listOf(
            benchmarkSystemDns(),
            benchmarkDoh("Cloudflare DNS", "1.1.1.1", "https://cloudflare-dns.com/dns-query?name=google.com&type=A"),
            benchmarkDoh("Google DNS", "8.8.8.8", "https://dns.google/resolve?name=google.com&type=A"),
            benchmarkDoh("Quad9 DNS", "9.9.9.9", "https://dns.quad9.net:5053/dns-query?name=google.com&type=A")
        )
        items.sortedWith(compareByDescending<DnsBenchmarkItem> { it.success }.thenBy { it.avgMs })
    }

    private fun benchmarkSystemDns(): DnsBenchmarkItem {
        val domains = listOf("example.com", "wikipedia.org", "github.com")
        val times = mutableListOf<Double>()
        for (d in domains) {
            runCatching {
                val start = System.nanoTime()
                InetAddress.getAllByName(d)
                times.add((System.nanoTime() - start) / 1_000_000.0)
            }
        }
        return DnsBenchmarkItem(
            name = "ISP / System DNS",
            endpoint = "Default network DNS",
            avgMs = if (times.isNotEmpty()) times.average() else -1.0,
            success = times.isNotEmpty(),
            isSystem = true
        )
    }

    private fun benchmarkDoh(name: String, endpoint: String, url: String): DnsBenchmarkItem {
        val times = mutableListOf<Double>()
        repeat(2) {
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
                        times.add((System.nanoTime() - start) / 1_000_000.0)
                    }
                }
            }
        }
        return DnsBenchmarkItem(
            name = name,
            endpoint = endpoint,
            avgMs = if (times.isNotEmpty()) times.average() else -1.0,
            success = times.isNotEmpty()
        )
    }

    suspend fun pingHostTcpMs(host: String, port: Int = 443, timeoutMs: Int = 2000): Double? =
        withContext(Dispatchers.IO) {
            runCatching {
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                (System.nanoTime() - start) / 1_000_000.0
            }.getOrNull()
        }

    suspend fun checkBdixNodes(nodes: List<BdixNodeStatus>): List<BdixNodeStatus> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                nodes.map { node ->
                    async {
                        val ms = pingHostTcpMs(node.host, 443, 1800) ?: pingHostTcpMs(node.host, 80, 1800)
                        node.copy(
                            isOnline = ms != null,
                            pingMs = ms?.toLong() ?: -1L,
                            checked = true
                        )
                    }
                }.awaitAll()
            }
        }
}

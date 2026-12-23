package com.pulsenet.speedtest.network

import androidx.compose.runtime.Immutable
import com.pulsenet.speedtest.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
data class SpeedProgressUpdate(
    val phase: TestPhase,
    val currentMbps: Double = 0.0,
    val progressFraction: Float = 0f,
    val pingMs: Double = -1.0,
    val pingMinMs: Double = -1.0,
    val pingMaxMs: Double = -1.0,
    val jitterMs: Double = -1.0,
    val packetLossPercent: Double = -1.0,
    val loadedPingMs: Double = -1.0,
    val pingProbeFailed: Boolean = false,
    val loadedPingProbeFailed: Boolean = false,
    val bufferbloatGrade: String = "—",
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val downloadSamples: List<SpeedSample> = emptyList(),
    val uploadSamples: List<SpeedSample> = emptyList()
)

class SpeedTestEngine {

    private val throughputDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 16
    }

    // Force HTTP/1.1 so parallel workers open independent TCP sockets (no HTTP/2 single-socket HOL blocking)
    private val client = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .dispatcher(throughputDispatcher)
        .connectionPool(ConnectionPool(16, 30, TimeUnit.SECONDS))
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val pingClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(false)
        .build()

    private val browserUserAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val cancelled = AtomicBoolean(false)
    private val activeCalls = CopyOnWriteArrayList<Call>()

    private fun abortActiveCalls() {
        activeCalls.forEach { runCatching { it.cancel() } }
        activeCalls.clear()
    }

    fun cancel() {
        cancelled.set(true)
        abortActiveCalls()
    }

    private class SlidingWindowTracker(
        startNs: Long,
        private val windowNs: Long = 750_000_000L
    ) {
        private val samples = ArrayDeque<Pair<Long, Long>>().apply {
            addLast(startNs to 0L)
        }

        fun record(nowNs: Long, totalNow: Long): Double {
            samples.addLast(nowNs to totalNow)
            while (samples.size > 2 && nowNs - samples[1].first >= windowNs) {
                samples.removeFirst()
            }
            val anchor = samples.first()
            val windowSec = max((nowNs - anchor.first) / 1_000_000_000.0, 0.15)
            val deltaBytes = (totalNow - anchor.second).coerceAtLeast(0L)
            return (deltaBytes * 8.0) / windowSec / 1_000_000.0
        }
    }

    private fun computeTrimmedMean(
        steadyRates: List<Double>,
        totalBytes: Long,
        startNs: Long
    ): Double {
        return if (steadyRates.size >= 4) {
            val sorted = steadyRates.sorted()
            val trimLow = (sorted.size * 0.20).toInt()
            val trimHigh = max(trimLow + 1, sorted.size - (sorted.size * 0.10).toInt())
            sorted.subList(trimLow, trimHigh).average()
        } else if (steadyRates.isNotEmpty()) {
            steadyRates.average()
        } else {
            val totalSec = max((System.nanoTime() - startNs) / 1_000_000_000.0, 0.2)
            (totalBytes * 8.0) / totalSec / 1_000_000.0
        }
    }

    suspend fun runSpeedTest(
        server: SpeedServer,
        durationSec: Int,
        parallelThreads: Int,
        networkInfo: NetworkInfo,
        onUpdate: (SpeedProgressUpdate) -> Unit
    ): SpeedResult = withContext(Dispatchers.IO) {
        cancelled.set(false)
        val clampedDurationMs = durationSec.coerceIn(5, 15) * 1000L
        val threads = parallelThreads.coerceIn(1, 8)

        // Pre-verify download URL (must return HTTP 200..299 with real payload, otherwise cleanly fail over)
        val activeDownloadUrl = resolveWorkingDownloadUrl(server)
        val activePingUrl = if (activeDownloadUrl == server.downloadUrl) server.pingUrl else activeDownloadUrl

        // 1. IDLE PING, JITTER, PACKET LOSS (TCP connect RTT primary, ICMP + HTTP Range fallbacks)
        onUpdate(SpeedProgressUpdate(phase = TestPhase.PING, progressFraction = 0.05f))
        val pingStats = measurePingSeries(activePingUrl, count = 8)
        if (cancelled.get()) throw CancellationException("Cancelled")

        onUpdate(
            SpeedProgressUpdate(
                phase = TestPhase.PING,
                progressFraction = 0.14f,
                pingMs = pingStats.avgMs,
                pingMinMs = pingStats.minMs,
                pingMaxMs = pingStats.maxMs,
                jitterMs = pingStats.jitterMs,
                packetLossPercent = pingStats.lossPercent,
                pingProbeFailed = !pingStats.probeSucceeded,
                loadedPingProbeFailed = !pingStats.probeSucceeded
            )
        )

        // 2. DOWNLOAD + CONCURRENT LOADED PING (BUFFERBLOAT)
        val dlSamples = mutableListOf<SpeedSample>()
        val loadedPings = mutableListOf<Double>()
        val dlBytesTotal = AtomicLong(0L)
        val dlRunning = AtomicBoolean(true)
        val dlStartNs = System.nanoTime()
        val intervalRates = mutableListOf<Double>()

        val dlResultMbps = coroutineScope {
            val loadedPingJob = if (pingStats.probeSucceeded) {
                launch(Dispatchers.IO) {
                    delay(500)
                    repeat(8) {
                        if (cancelled.get() || !dlRunning.get()) return@launch
                        val p = probeOnce(pingStats, activePingUrl)
                        if (p != null) synchronized(loadedPings) { loadedPings.add(p) }
                        delay(750)
                    }
                }
            } else null

            val workers = (0 until threads).map { workerIdx ->
                async(Dispatchers.IO) {
                    if (workerIdx > 0) delay(workerIdx * 90L)
                    val buf = ByteArray(64 * 1024)
                    while (!cancelled.get() && dlRunning.get()) {
                        val elapsedMs = (System.nanoTime() - dlStartNs) / 1_000_000L
                        if (elapsedMs >= clampedDurationMs) break
                        var call: Call? = null
                        try {
                            val sep = if (activeDownloadUrl.contains("?")) "&" else "?"
                            val url = "${activeDownloadUrl}${sep}r=${System.nanoTime()}_$workerIdx"
                            val req = Request.Builder()
                                .url(url)
                                .header("User-Agent", browserUserAgent)
                                .header("Cache-Control", "no-cache, no-store")
                                .header("Accept-Encoding", "identity")
                                .build()
                            call = client.newCall(req)
                            activeCalls.add(call)
                            call.execute().use { resp ->
                                // Reject HTTP 403/404/5xx error pages so we NEVER count error HTML as throughput
                                if (!resp.isSuccessful) {
                                    delay(150)
                                    return@use
                                }
                                val stream = resp.body?.byteStream() ?: return@use
                                while (!cancelled.get() && dlRunning.get()) {
                                    val read = stream.read(buf)
                                    if (read <= 0) break
                                    dlBytesTotal.addAndGet(read.toLong())
                                    if ((System.nanoTime() - dlStartNs) / 1_000_000L >= clampedDurationMs) break
                                }
                            }
                        } catch (_: Exception) {
                            if (!dlRunning.get() || cancelled.get()) break
                            delay(90)
                        } finally {
                            if (call != null) activeCalls.remove(call)
                        }
                    }
                }
            }

            val dlTracker = SlidingWindowTracker(dlStartNs)
            var smoothedMbps = 0.0
            var hasNonZero = false
            var lastBucketMs = 0L
            var tick = 0
            val uiEmitIntervalMs = 67L // ~15 Hz throttle for smooth low-end CPU frame pacing

            while (isActive && !cancelled.get()) {
                delay(uiEmitIntervalMs)
                tick++
                val nowNs = System.nanoTime()
                val elapsedMs = (nowNs - dlStartNs) / 1_000_000L
                val totalNow = dlBytesTotal.get()

                val windowMbps = dlTracker.record(nowNs, totalNow)
                if (windowMbps > 0.0) {
                    smoothedMbps = if (!hasNonZero) {
                        hasNonZero = true
                        windowMbps
                    } else if (elapsedMs < 600L) {
                        smoothedMbps * 0.65 + windowMbps * 0.35
                    } else {
                        smoothedMbps * 0.78 + windowMbps * 0.22
                    }
                }

                if (elapsedMs >= 1000L && elapsedMs - lastBucketMs >= 250L && windowMbps > 0.0) {
                    intervalRates.add(windowMbps)
                    lastBucketMs = elapsedMs
                }
                if (tick % 2 == 0 || elapsedMs >= clampedDurationMs) {
                    dlSamples.add(SpeedSample(elapsedMs, smoothedMbps))
                }

                val fraction = 0.15f + (elapsedMs.toFloat() / clampedDurationMs.toFloat()).coerceIn(0f, 1f) * 0.42f
                val avgLoaded = if (pingStats.probeSucceeded) {
                    synchronized(loadedPings) {
                        if (loadedPings.isEmpty()) -1.0 else loadedPings.average()
                    }
                } else -1.0
                onUpdate(
                    SpeedProgressUpdate(
                        phase = if (elapsedMs > clampedDurationMs - 800) TestPhase.LOADED_PING else TestPhase.DOWNLOAD,
                        currentMbps = smoothedMbps,
                        progressFraction = fraction,
                        pingMs = pingStats.avgMs,
                        pingMinMs = pingStats.minMs,
                        pingMaxMs = pingStats.maxMs,
                        jitterMs = pingStats.jitterMs,
                        packetLossPercent = pingStats.lossPercent,
                        loadedPingMs = avgLoaded,
                        pingProbeFailed = !pingStats.probeSucceeded,
                        loadedPingProbeFailed = !pingStats.probeSucceeded,
                        bufferbloatGrade = "—",
                        downloadMbps = smoothedMbps,
                        downloadSamples = dlSamples.toList()
                    )
                )

                if (elapsedMs >= clampedDurationMs) break
            }

            dlRunning.set(false)
            loadedPingJob?.cancel()
            abortActiveCalls()
            workers.awaitAll()

            computeTrimmedMean(intervalRates, dlBytesTotal.get(), dlStartNs)
        }

        if (cancelled.get()) throw CancellationException("Cancelled")

        val consistencyPct = computeConsistencyPercent(intervalRates)
        val loadedOk = pingStats.probeSucceeded && synchronized(loadedPings) { loadedPings.isNotEmpty() }
        val loadedPingAvg = if (loadedOk) synchronized(loadedPings) { loadedPings.average() } else -1.0
        val bufferbloatGrade = if (pingStats.probeSucceeded && loadedOk) {
            QualityScorer.gradeBufferbloat(max(0.0, loadedPingAvg - pingStats.avgMs))
        } else {
            "N/A"
        }

        // 3. UPLOAD TEST
        val uploadTarget = server.uploadUrl ?: "https://speed.cloudflare.com/__up"
        val ulSamples = mutableListOf<SpeedSample>()
        val ulBytesTotal = AtomicLong(0L)
        val ulRunning = AtomicBoolean(true)
        val ulDurationMs = (clampedDurationMs * 0.85).toLong().coerceAtLeast(4500L)
        val ulStartNs = System.nanoTime()
        val ulThreads = min(threads, 4)

        val ulResultMbps = coroutineScope {
            // Single shared read-only 64 KB buffer reused across all upload chunks (zero per-write allocation)
            val payloadChunk = ByteArray(64 * 1024) { 0x5A }
            val chunkTargetBytes = 16 * 1024 * 1024L
            val flushBatchBytes = 256 * 1024L
            val octetMediaType = "application/octet-stream".toMediaType()

            val workers = (0 until ulThreads).map { workerIdx ->
                async(Dispatchers.IO) {
                    if (workerIdx > 0) delay(workerIdx * 140L)
                    val reusableBody = object : RequestBody() {
                        override fun contentType() = octetMediaType
                        override fun contentLength() = chunkTargetBytes
                        override fun writeTo(sink: BufferedSink) {
                            var sent = 0L
                            var pendingFlush = 0L
                            while (sent < chunkTargetBytes && !cancelled.get() && ulRunning.get()) {
                                val toWrite = min(payloadChunk.size.toLong(), chunkTargetBytes - sent).toInt()
                                sink.write(payloadChunk, 0, toWrite)
                                sent += toWrite
                                pendingFlush += toWrite
                                if (pendingFlush >= flushBatchBytes || sent >= chunkTargetBytes) {
                                    sink.flush()
                                    ulBytesTotal.addAndGet(pendingFlush)
                                    pendingFlush = 0L
                                }
                                if ((System.nanoTime() - ulStartNs) / 1_000_000L >= ulDurationMs) break
                            }
                            if (pendingFlush > 0L) {
                                sink.flush()
                                ulBytesTotal.addAndGet(pendingFlush)
                            }
                        }
                    }
                    while (!cancelled.get() && ulRunning.get()) {
                        val elapsedMs = (System.nanoTime() - ulStartNs) / 1_000_000L
                        if (elapsedMs >= ulDurationMs) break
                        var call: Call? = null
                        try {
                            val req = Request.Builder()
                                .url(uploadTarget)
                                .post(reusableBody)
                                .header("User-Agent", browserUserAgent)
                                .header("Cache-Control", "no-cache")
                                .build()
                            call = client.newCall(req)
                            activeCalls.add(call)
                            call.execute().use { resp -> resp.body?.close() }
                        } catch (_: Exception) {
                            if (!ulRunning.get() || cancelled.get()) break
                            delay(90)
                        } finally {
                            if (call != null) activeCalls.remove(call)
                        }
                    }
                }
            }

            val ulTracker = SlidingWindowTracker(ulStartNs)
            var smoothedMbps = 0.0
            var hasNonZero = false
            var lastBucketMs = 0L
            var tick = 0
            val ulRates = mutableListOf<Double>()
            val uiEmitIntervalMs = 67L // ~15 Hz throttle

            while (isActive && !cancelled.get()) {
                delay(uiEmitIntervalMs)
                tick++
                val nowNs = System.nanoTime()
                val elapsedMs = (nowNs - ulStartNs) / 1_000_000L
                val totalNow = ulBytesTotal.get()

                val windowMbps = ulTracker.record(nowNs, totalNow)
                if (windowMbps > 0.0) {
                    smoothedMbps = if (!hasNonZero) {
                        hasNonZero = true
                        windowMbps
                    } else if (elapsedMs < 600L) {
                        smoothedMbps * 0.65 + windowMbps * 0.35
                    } else {
                        smoothedMbps * 0.78 + windowMbps * 0.22
                    }
                }

                if (elapsedMs >= 1200L && elapsedMs - lastBucketMs >= 250L && windowMbps > 0.0) {
                    ulRates.add(windowMbps)
                    lastBucketMs = elapsedMs
                }
                if (tick % 2 == 0 || elapsedMs >= ulDurationMs) {
                    ulSamples.add(SpeedSample(elapsedMs, smoothedMbps))
                }

                val fraction = 0.58f + (elapsedMs.toFloat() / ulDurationMs.toFloat()).coerceIn(0f, 1f) * 0.40f
                onUpdate(
                    SpeedProgressUpdate(
                        phase = TestPhase.UPLOAD,
                        currentMbps = smoothedMbps,
                        progressFraction = fraction,
                        pingMs = pingStats.avgMs,
                        pingMinMs = pingStats.minMs,
                        pingMaxMs = pingStats.maxMs,
                        jitterMs = pingStats.jitterMs,
                        packetLossPercent = pingStats.lossPercent,
                        loadedPingMs = loadedPingAvg,
                        pingProbeFailed = !pingStats.probeSucceeded,
                        loadedPingProbeFailed = !loadedOk,
                        bufferbloatGrade = bufferbloatGrade,
                        downloadMbps = dlResultMbps,
                        uploadMbps = smoothedMbps,
                        downloadSamples = dlSamples.toList(),
                        uploadSamples = ulSamples.toList()
                    )
                )

                if (elapsedMs >= ulDurationMs) break
            }

            ulRunning.set(false)
            abortActiveCalls()
            workers.awaitAll()

            computeTrimmedMean(ulRates, ulBytesTotal.get(), ulStartNs)
        }

        val dlClean = dlResultMbps.coerceAtLeast(0.0)
        val ulClean = ulResultMbps.coerceAtLeast(0.0)
        val interrupted = (dlClean < 0.2 && ulClean >= 5.0) ||
            (ulClean < 0.05 && dlClean >= 20.0) ||
            (dlClean <= 0.05 && ulClean <= 0.05)
        val ts = System.currentTimeMillis()

        val preliminary = SpeedResult(
            id = UUID.randomUUID().toString(),
            timestampMs = ts,
            category = server.category,
            serverName = server.name,
            serverLocation = server.location,
            downloadMbps = dlClean,
            uploadMbps = ulClean,
            pingMs = pingStats.avgMs,
            pingMinMs = pingStats.minMs,
            pingMaxMs = pingStats.maxMs,
            jitterMs = pingStats.jitterMs,
            loadedPingMs = loadedPingAvg,
            packetLossPercent = pingStats.lossPercent,
            consistencyPercent = consistencyPct,
            bufferbloatGrade = bufferbloatGrade,
            ispName = networkInfo.ispName,
            publicIp = networkInfo.publicIp,
            connectionType = networkInfo.connectionType,
            wifiBand = if (networkInfo.isWifi) networkInfo.router.band else "",
            wifiLinkMbps = if (networkInfo.isWifi) networkInfo.router.linkSpeedMbps else 0,
            isCellular = networkInfo.isCellular,
            cellularGeneration = if (networkInfo.isCellular) networkInfo.cellular.shortGeneration else "",
            cellularBand = if (networkInfo.isCellular) networkInfo.cellular.bandDisplay else "",
            cellularCarrier = if (networkInfo.isCellular) networkInfo.cellular.carrierName else "",
            pingProbeFailed = !pingStats.probeSucceeded,
            loadedPingProbeFailed = !loadedOk,
            isInterrupted = interrupted,
            isPeakHour = isPeakHourLocal(ts)
        )

        val score = QualityScorer.compute(
            rawResult = if (server.category == SpeedCategory.RAW_INTL) preliminary else null,
            cacheBdixResult = if (server.category == SpeedCategory.CACHE_BDIX) preliminary else null,
            routerScore = networkInfo.router.routerQualityScore.takeIf { it > 0 },
            unblockRate = null
        )

        val finalResult = preliminary.copy(
            qualityScore = score.overallScore,
            qualityGrade = score.grade
        )

        onUpdate(
            SpeedProgressUpdate(
                phase = TestPhase.DONE,
                currentMbps = dlClean,
                progressFraction = 1f,
                pingMs = pingStats.avgMs,
                pingMinMs = pingStats.minMs,
                pingMaxMs = pingStats.maxMs,
                jitterMs = pingStats.jitterMs,
                packetLossPercent = pingStats.lossPercent,
                loadedPingMs = loadedPingAvg,
                pingProbeFailed = !pingStats.probeSucceeded,
                loadedPingProbeFailed = !loadedOk,
                bufferbloatGrade = bufferbloatGrade,
                downloadMbps = dlClean,
                uploadMbps = ulClean,
                downloadSamples = dlSamples.toList(),
                uploadSamples = ulSamples.toList()
            )
        )

        finalResult
    }

    /**
     * Probes the primary download URL with a tiny byte-range GET; if it fails or returns
     * non-2xx (like a 403 or tiny HTML error), automatically switches to the verified fallback.
     */
    private fun resolveWorkingDownloadUrl(server: SpeedServer): String {
        val candidates = listOfNotNull(
            server.downloadUrl,
            server.fallbackDownloadUrl,
            if (server.category == SpeedCategory.RAW_INTL) "https://sgp.download.datapacket.com/100mb.bin"
            else "https://speed.cloudflare.com/__down?bytes=100000000"
        ).distinct()

        for (url in candidates) {
            val ok = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", browserUserAgent)
                    .header("Range", "bytes=0-65535")
                    .header("Accept-Encoding", "identity")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (contentType.startsWith("text/html")) return@use false
                    val contentRangeTotal = resp.header("Content-Range")
                        ?.substringAfter('/', "")
                        ?.toLongOrNull()
                    val totalSize = contentRangeTotal ?: if (resp.code != 206) {
                        resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    } else -1L
                    if (totalSize in 0L until 1_000_000L) return@use false
                    val buf = ByteArray(4096)
                    val read = resp.body?.byteStream()?.read(buf) ?: 0
                    read >= 512
                }
            }.getOrDefault(false)
            if (ok) return url
        }
        return server.downloadUrl
    }

    private fun computeConsistencyPercent(rates: List<Double>): Int {
        if (rates.size < 3) return 85
        val mean = rates.average()
        if (mean <= 0.1) return 0
        val variance = rates.map { (it - mean) * (it - mean) }.average()
        val cv = sqrt(variance) / mean
        return ((1.0 - cv.coerceIn(0.0, 1.0)) * 100.0).roundToInt().coerceIn(10, 100)
    }

    private enum class ProbeMethod {
        TCP_PRIMARY,
        TCP_ALT,
        ICMP,
        HTTP_RANGE
    }

    private data class PingStats(
        val avgMs: Double,
        val minMs: Double,
        val maxMs: Double,
        val jitterMs: Double,
        val lossPercent: Double,
        val probeSucceeded: Boolean,
        val address: InetAddress? = null,
        val method: ProbeMethod? = null,
        val primaryPort: Int = 443,
        val altPort: Int = 80
    )

    private suspend fun measurePingSeries(url: String, count: Int): PingStats {
        val parsed = url.toHttpUrlOrNull()
        val host = parsed?.host
        val primaryPort = parsed?.port ?: if (url.startsWith("https://", ignoreCase = true)) 443 else 80
        val altPort = if (primaryPort == 443) 80 else 443

        // Pre-resolve IP once so DNS latency never inflates RTT or causes false losses
        val address = if (!host.isNullOrBlank()) {
            runCatching { InetAddress.getByName(host) }.getOrNull()
        } else null

        val method = selectProbeMethod(address, primaryPort, altPort, url)
            ?: return PingStats(
                avgMs = -1.0,
                minMs = -1.0,
                maxMs = -1.0,
                jitterMs = -1.0,
                lossPercent = -1.0,
                probeSucceeded = false,
                address = address,
                method = null,
                primaryPort = primaryPort,
                altPort = altPort
            )

        val prototype = PingStats(
            avgMs = -1.0,
            minMs = -1.0,
            maxMs = -1.0,
            jitterMs = -1.0,
            lossPercent = -1.0,
            probeSucceeded = true,
            address = address,
            method = method,
            primaryPort = primaryPort,
            altPort = altPort
        )

        val samples = mutableListOf<Double>()
        var failures = 0
        repeat(count) { i ->
            if (cancelled.get()) return@repeat
            val rtt = probeOnce(prototype, url)
            if (rtt != null) samples.add(rtt) else failures++
            if (i < count - 1 && !cancelled.get()) delay(75)
        }

        if (samples.isEmpty()) {
            return PingStats(
                avgMs = -1.0,
                minMs = -1.0,
                maxMs = -1.0,
                jitterMs = -1.0,
                lossPercent = -1.0,
                probeSucceeded = false,
                address = address,
                method = method,
                primaryPort = primaryPort,
                altPort = altPort
            )
        }

        val total = samples.size + failures
        val loss = if (total > 0) (failures * 100.0) / total else 0.0
        val jitter = if (samples.size > 1) samples.zipWithNext { a, b -> abs(b - a) }.average() else 0.0
        return PingStats(
            avgMs = samples.average(),
            minMs = samples.minOrNull() ?: -1.0,
            maxMs = samples.maxOrNull() ?: -1.0,
            jitterMs = jitter,
            lossPercent = loss,
            probeSucceeded = true,
            address = address,
            method = method,
            primaryPort = primaryPort,
            altPort = altPort
        )
    }

    private fun selectProbeMethod(
        address: InetAddress?,
        primaryPort: Int,
        altPort: Int,
        url: String
    ): ProbeMethod? {
        if (address != null) {
            if (singleTcpConnectRttMs(address, primaryPort) != null) return ProbeMethod.TCP_PRIMARY
            if (singleTcpConnectRttMs(address, altPort) != null) return ProbeMethod.TCP_ALT
            if (singleIcmpPingMs(address) != null) return ProbeMethod.ICMP
        }
        if (singleHttpRangePingMs(url) != null) return ProbeMethod.HTTP_RANGE
        return null
    }

    private fun probeOnce(stats: PingStats, url: String): Double? {
        val addr = stats.address
        return when (stats.method) {
            ProbeMethod.TCP_PRIMARY -> addr?.let { singleTcpConnectRttMs(it, stats.primaryPort) }
            ProbeMethod.TCP_ALT -> addr?.let { singleTcpConnectRttMs(it, stats.altPort) }
            ProbeMethod.ICMP -> addr?.let { singleIcmpPingMs(it) }
            ProbeMethod.HTTP_RANGE -> singleHttpRangePingMs(url)
            null -> null
        }
    }

    private fun singleTcpConnectRttMs(address: InetAddress, port: Int, timeoutMs: Int = 2200): Double? {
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

    private fun singleIcmpPingMs(address: InetAddress, timeoutMs: Int = 1800): Double? {
        return try {
            val startNs = System.nanoTime()
            val ok = address.isReachable(timeoutMs)
            val endNs = System.nanoTime()
            if (ok) max((endNs - startNs) / 1_000_000.0, 0.5) else null
        } catch (_: IOException) {
            null
        }
    }

    private fun singleHttpRangePingMs(url: String): Double? {
        val sep = if (url.contains("?")) "&" else "?"
        val probeUrl = "${url}${sep}p=${System.nanoTime()}"
        return try {
            val req = Request.Builder()
                .url(probeUrl)
                .get()
                .header("Range", "bytes=0-0")
                .header("Connection", "close")
                .header("User-Agent", browserUserAgent)
                .header("Cache-Control", "no-cache")
                .build()
            val startNs = System.nanoTime()
            pingClient.newCall(req).execute().use { resp ->
                val endNs = System.nanoTime()
                if (resp.code in 200..499) max((endNs - startNs) / 1_000_000.0, 0.5) else null
            }
        } catch (_: IOException) {
            try {
                val headReq = Request.Builder()
                    .url(probeUrl)
                    .head()
                    .header("Connection", "close")
                    .header("User-Agent", browserUserAgent)
                    .header("Cache-Control", "no-cache")
                    .build()
                val startNs = System.nanoTime()
                pingClient.newCall(headReq).execute().use { resp ->
                    val endNs = System.nanoTime()
                    if (resp.code in 200..499) max((endNs - startNs) / 1_000_000.0, 0.5) else null
                }
            } catch (_: IOException) {
                null
            }
        }
    }
}

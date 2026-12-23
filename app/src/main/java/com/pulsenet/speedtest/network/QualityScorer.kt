package com.pulsenet.speedtest.network

import com.pulsenet.speedtest.data.QualityScoreBreakdown
import com.pulsenet.speedtest.data.SpeedResult
import com.pulsenet.speedtest.data.VideoCapability
import kotlin.math.roundToInt

object QualityScorer {

    fun gradeBufferbloat(deltaMs: Double): String = when {
        deltaMs <= 5.0 -> "A+"
        deltaMs <= 15.0 -> "A"
        deltaMs <= 35.0 -> "B"
        deltaMs <= 70.0 -> "C"
        deltaMs <= 130.0 -> "D"
        else -> "F"
    }

    fun scoreToGrade(score: Int): String = when {
        score >= 92 -> "A+"
        score >= 82 -> "A"
        score >= 70 -> "B"
        score >= 55 -> "C"
        score >= 40 -> "D"
        else -> "F"
    }

    /**
     * Evaluates the real-world maximum smooth video streaming resolution (YouTube / Reels / OTT)
     * based on sustained throughput, packet loss, and jitter stability.
     */
    fun evaluateVideoCapability(
        downloadMbps: Double,
        jitterMs: Double,
        packetLossPct: Double
    ): VideoCapability {
        val safeLoss = packetLossPct.coerceAtLeast(0.0)
        val safeJitter = jitterMs.coerceAtLeast(0.0)
        // Penalize effective streaming headroom if line has severe packet loss or wild jitter
        val penaltyFactor = when {
            safeLoss >= 5.0 || safeJitter > 60.0 -> 0.55
            safeLoss >= 2.0 || safeJitter > 30.0 -> 0.78
            else -> 1.0
        }
        val effectiveMbps = downloadMbps * penaltyFactor

        return when {
            effectiveMbps >= 35.0 -> VideoCapability(
                resolutionLabel = "4K Ultra HD · 60fps HDR",
                badgeShort = "4K 60fps",
                descEn = "Instant 4K HDR playback on YouTube, Netflix & Reels across multiple devices with zero buffering.",
                descBn = "একাধিক ডিভাইসে কোনো বাফারিং ছাড়াই YouTube, Netflix ও Reels-এ 4K 60fps HDR স্মুথলি চলবে।",
                reelsSmoothEn = "Ultra Smooth · Instant Load",
                reelsSmoothBn = "আল্ট্রা স্মুথ · সাথে সাথে লোড",
                tierLevel = 5
            )
            effectiveMbps >= 20.0 -> VideoCapability(
                resolutionLabel = "4K Ultra HD · 30fps",
                badgeShort = "4K UHD",
                descEn = "Smooth 4K video streaming on YouTube/OTT and crisp zero-lag Reels & Shorts scrolling.",
                descBn = "YouTube ও OTT-তে স্মুথ 4K ভিডিও এবং ল্যাগ ছাড়াই Reels ও Shorts দেখতে পারবেন।",
                reelsSmoothEn = "Very Smooth · Zero Buffer",
                reelsSmoothBn = "খুবই স্মুথ · বাফারিং নেই",
                tierLevel = 4
            )
            effectiveMbps >= 12.0 -> VideoCapability(
                resolutionLabel = "1440p QHD · 60fps",
                badgeShort = "2K 1440p",
                descEn = "Rock-solid 1440p 60fps and 1080p Full HD streaming, fast Reels & smooth video calls.",
                descBn = "1440p 60fps ও 1080p Full HD স্ট্রিমিং, Reels এবং ভিডিও কল একদম স্মুথ চলবে।",
                reelsSmoothEn = "Smooth · Fast Reels",
                reelsSmoothBn = "স্মুথ · ফাস্ট Reels",
                tierLevel = 4
            )
            effectiveMbps >= 6.0 -> VideoCapability(
                resolutionLabel = "1080p Full HD · 60fps",
                badgeShort = "1080p FHD",
                descEn = "Clean 1080p Full HD on YouTube, Facebook Reels & TikTok on 1–2 devices simultaneously.",
                descBn = "1–2টি ফোনে একসাথে 1080p Full HD YouTube, Facebook Reels ও TikTok ভালোভাবে চলবে।",
                reelsSmoothEn = "Good · Stable HD",
                reelsSmoothBn = "ভালো · স্টেবল HD",
                tierLevel = 3
            )
            effectiveMbps >= 2.8 -> VideoCapability(
                resolutionLabel = "720p HD",
                badgeShort = "720p HD",
                descEn = "Plays 720p HD reliably on one device; 1080p may occasionally pause during peak hours.",
                descBn = "একটি ফোনে 720p HD ভালোভাবে চলবে; পিক আওয়ারে 1080p-তে মাঝে মাঝে বাফার হতে পারে।",
                reelsSmoothEn = "Moderate · Occasional Pause",
                reelsSmoothBn = "মোটামুটি · মাঝে মাঝে বাফার",
                tierLevel = 2
            )
            effectiveMbps >= 1.2 -> VideoCapability(
                resolutionLabel = "480p SD",
                badgeShort = "480p SD",
                descEn = "Suitable for 480p standard video and messaging; HD streaming will buffer frequently.",
                descBn = "শুধু 480p ভিডিও ও মেসেজিংয়ের জন্য উপযোগী; HD ভিডিওতে বারবার বাফারিং হবে।",
                reelsSmoothEn = "Slow · Buffering Likely",
                reelsSmoothBn = "ধীর · বাফারিং হবে",
                tierLevel = 1
            )
            else -> VideoCapability(
                resolutionLabel = "360p Low · Unstable",
                badgeShort = "360p Low",
                descEn = "Very low throughput — expect frequent buffering on YouTube, Reels & video calls.",
                descBn = "খুবই কম স্পিড — YouTube, Reels ও ভিডিও কলে বারবার আটকে যাবে।",
                reelsSmoothEn = "Buffering Risk",
                reelsSmoothBn = "বাফারিং ঝুঁকি বেশি",
                tierLevel = 1
            )
        }
    }

    fun compute(
        rawResult: SpeedResult?,
        cacheBdixResult: SpeedResult?,
        routerScore: Int?,
        unblockRate: Double?
    ): QualityScoreBreakdown {
        val primary = rawResult ?: cacheBdixResult
        val dl = primary?.downloadMbps ?: 0.0
        val ul = primary?.uploadMbps ?: 0.0
        val hasValidPing = primary != null && primary.hasValidPing
        val hasValidLoaded = primary != null && primary.hasValidLoadedPing

        val rawScore = when {
            dl >= 80 -> 100
            dl >= 40 -> 90
            dl >= 20 -> 78
            dl >= 10 -> 64
            dl >= 5 -> 45
            dl > 0 -> 24
            else -> 0
        }

        val ulScore = when {
            ul >= 50 -> 100
            ul >= 25 -> 88
            ul >= 12 -> 74
            ul >= 6 -> 58
            ul > 0 -> 32
            else -> 0
        }

        val finalRouterScore = (routerScore ?: 78).coerceIn(0, 100)
        val openWebScore = unblockRate?.let { (it * 100).roundToInt().coerceIn(0, 100) } ?: 82
        val cacheBonus = if ((cacheBdixResult?.downloadMbps ?: 0.0) >= 80.0) 5 else 0

        val gamingScore: Int
        val videoCallScore: Int
        val overall: Int

        if (primary == null) {
            gamingScore = 0
            videoCallScore = 0
            overall = 0
        } else if (hasValidPing) {
            val ping = primary.pingMs
            val jitter = primary.jitterMs.coerceAtLeast(0.0)
            val loss = primary.packetLossPercent.coerceAtLeast(0.0)

            val pingScore = when {
                ping <= 35 -> 100
                ping <= 65 -> 88
                ping <= 100 -> 72
                ping <= 145 -> 54
                else -> 28
            }
            val jitterScore = when {
                jitter <= 5 -> 100
                jitter <= 12 -> 86
                jitter <= 24 -> 68
                else -> 40
            }
            val lossScore = when {
                loss <= 0.1 -> 100
                loss <= 1.0 -> 82
                loss <= 3.0 -> 52
                else -> 20
            }
            val bloatScore = if (hasValidLoaded) {
                val loadedDelta = (primary.loadedPingMs - primary.pingMs).coerceAtLeast(0.0)
                when {
                    loadedDelta <= 10 -> 100
                    loadedDelta <= 28 -> 84
                    loadedDelta <= 60 -> 66
                    else -> 38
                }
            } else {
                pingScore
            }

            gamingScore = (pingScore * 0.40 + jitterScore * 0.25 + lossScore * 0.20 + bloatScore * 0.15).roundToInt()
            videoCallScore = (ulScore * 0.35 + jitterScore * 0.25 + pingScore * 0.20 + bloatScore * 0.20).roundToInt()
            overall = ((rawScore * 0.30 + gamingScore * 0.25 + videoCallScore * 0.15 + finalRouterScore * 0.15 + openWebScore * 0.15) + cacheBonus)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            // Latency probes were blocked; exclude gaming latency from weighted average instead of penalizing with fake 0/100%
            gamingScore = 0
            videoCallScore = ulScore
            overall = ((rawScore * 0.40 + videoCallScore * 0.20 + finalRouterScore * 0.20 + openWebScore * 0.20) + cacheBonus)
                .roundToInt()
                .coerceIn(0, 100)
        }

        val (bottleneckEn, bottleneckBn) = if (primary == null) {
            "" to ""
        } else if (overall >= 95 && hasValidPing) {
            "Well-balanced connection — no major bottlenecks." to "সব দিক থেকেই ব্যালান্সড কানেকশন — বড় কোনো সমস্যা নেই।"
        } else {
            val candidates = mutableListOf(
                "raw" to rawScore,
                "video" to videoCallScore
            )
            if (hasValidPing) candidates.add("gaming" to gamingScore)
            if (routerScore != null) candidates.add("router" to finalRouterScore)
            if (unblockRate != null) candidates.add("openWeb" to openWebScore)

            val lowest = candidates.minByOrNull { it.second }
            if (!hasValidPing && (lowest == null || lowest.second >= 75)) {
                "Latency probes blocked — gaming score excluded" to "Latency প্রোব ব্লকড — গেমিং স্কোর বাদ দেওয়া হয়েছে"
            } else {
                when (lowest?.first) {
                    "raw" ->
                        "Score lowered by low raw international speed ($rawScore/100)" to
                            "মূল সমস্যা: আন্তর্জাতিক Raw স্পিড কম ($rawScore/100)"
                    "gaming" ->
                        "Score lowered by high gaming latency/loss ($gamingScore/100)" to
                            "মূল সমস্যা: গেমিং Ping/Jitter বা Loss বেশি ($gamingScore/100)"
                    "video" ->
                        "Score lowered by upload speed or bufferbloat ($videoCallScore/100)" to
                            "মূল সমস্যা: আপলোড স্পিড বা Bufferbloat সমস্যা ($videoCallScore/100)"
                    "router" ->
                        "Score lowered by Wi-Fi signal/channel bottleneck ($finalRouterScore/100)" to
                            "মূল সমস্যা: Wi-Fi সিগন্যাল বা Channel ভিড় ($finalRouterScore/100)"
                    "openWeb" ->
                        "Score lowered by blocked or slow BD apps/sites ($openWebScore/100)" to
                            "মূল সমস্যা: জনপ্রিয় অ্যাপ/সাইট ব্লকড বা স্লো ($openWebScore/100)"
                    else ->
                        "Well-balanced connection — no major bottlenecks." to
                            "সব দিক থেকেই ব্যালান্সড কানেকশন — বড় কোনো সমস্যা নেই।"
                }
            }
        }

        return QualityScoreBreakdown(
            overallScore = overall,
            grade = if (primary == null) "—" else scoreToGrade(overall),
            rawScore = rawScore,
            gamingScore = gamingScore,
            videoCallScore = videoCallScore,
            routerScore = finalRouterScore,
            openWebScore = openWebScore,
            gamingMeasured = hasValidPing || primary == null,
            bottleneckEn = bottleneckEn,
            bottleneckBn = bottleneckBn
        )
    }
}

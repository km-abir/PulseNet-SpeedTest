package com.pulsenet.speedtest.data

import android.content.Context
import com.pulsenet.speedtest.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("pulsenet_prefs_v2", Context.MODE_PRIVATE)

    fun loadSettings(defaultParallelThreads: Int = 4): AppSettings {
        val lang = prefs.getString("language", AppLanguage.EN.name) ?: AppLanguage.EN.name
        val theme = prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val unit = prefs.getString("speed_unit", SpeedUnit.MBPS.name) ?: SpeedUnit.MBPS.name
        val vfx = prefs.getString("visual_effects_mode", VisualEffectsMode.AUTO.name) ?: VisualEffectsMode.AUTO.name
        return AppSettings(
            language = runCatching { AppLanguage.valueOf(lang) }.getOrDefault(AppLanguage.EN),
            themeMode = runCatching { ThemeMode.valueOf(theme) }.getOrDefault(ThemeMode.DARK),
            speedUnit = runCatching { SpeedUnit.valueOf(unit) }.getOrDefault(SpeedUnit.MBPS),
            testDurationSec = prefs.getInt("test_duration_sec", 8).coerceIn(5, 15),
            userOverrodeDuration = prefs.getBoolean("user_overrode_duration", false),
            parallelThreads = prefs.getInt("parallel_threads", defaultParallelThreads).coerceIn(1, 8),
            customRawUrl = prefs.getString("custom_raw_url", "") ?: "",
            customBdixUrl = prefs.getString("custom_bdix_url", "") ?: "",
            uptimeHost = prefs.getString("uptime_host", "1.1.1.1") ?: "1.1.1.1",
            onboardingCompleted = prefs.getBoolean("onboarding_completed", false),
            pureAmoled = prefs.getBoolean("pure_amoled", false),
            visualEffectsMode = runCatching { VisualEffectsMode.valueOf(vfx) }.getOrDefault(VisualEffectsMode.AUTO)
        )
    }

    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putString("language", s.language.name)
            .putString("theme_mode", s.themeMode.name)
            .putString("speed_unit", s.speedUnit.name)
            .putInt("test_duration_sec", s.testDurationSec)
            .putBoolean("user_overrode_duration", s.userOverrodeDuration)
            .putInt("parallel_threads", s.parallelThreads)
            .putString("custom_raw_url", s.customRawUrl.trim())
            .putString("custom_bdix_url", s.customBdixUrl.trim())
            .putString("uptime_host", s.uptimeHost.trim().ifEmpty { "1.1.1.1" })
            .putBoolean("onboarding_completed", s.onboardingCompleted)
            .putBoolean("pure_amoled", s.pureAmoled)
            .putString("visual_effects_mode", s.visualEffectsMode.name)
            .apply()
    }

    fun loadHistory(): List<SpeedResult> {
        val raw = prefs.getString("speed_history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val catStr = o.optString("category")
                    val cat = when (catStr) {
                        "RAW_INTL" -> SpeedCategory.RAW_INTL
                        "CACHE_BDIX", "CDN_CACHE", "BDIX" -> SpeedCategory.CACHE_BDIX
                        "AUTO", "FULL_AUDIT" -> SpeedCategory.AUTO
                        else -> SpeedCategory.RAW_INTL
                    }
                    val ts = o.optLong("timestampMs")
                    val pingMs = o.optDouble("pingMs", -1.0)
                    val loadedPingMs = o.optDouble("loadedPingMs", -1.0)
                    val pingFailed = if (o.has("pingProbeFailed")) {
                        o.optBoolean("pingProbeFailed", false)
                    } else {
                        pingMs <= 0.0
                    }
                    val loadedFailed = if (o.has("loadedPingProbeFailed")) {
                        o.optBoolean("loadedPingProbeFailed", false)
                    } else {
                        pingFailed || loadedPingMs <= 0.0
                    }
                    val rawBloat = o.optString("bufferbloatGrade", "N/A")
                    val normalizedBloat = if (
                        pingFailed || loadedFailed ||
                        (rawBloat == "A+" && (pingMs <= 0.0 || loadedPingMs <= 0.0))
                    ) {
                        "N/A"
                    } else {
                        rawBloat
                    }
                    val isPeak = if (o.has("isPeakHour")) o.optBoolean("isPeakHour") else isPeakHourLocal(ts)
                    val isInterrupted = o.optBoolean("isInterrupted", false)
                    val connType = o.optString("connectionType", "Wi-Fi")
                    val isCellular = if (o.has("isCellular")) {
                        o.optBoolean("isCellular", false)
                    } else {
                        connType.contains("Mobile", ignoreCase = true) || connType.contains("Cellular", ignoreCase = true)
                    }
                    add(
                        SpeedResult(
                            id = o.optString("id"),
                            timestampMs = ts,
                            category = cat,
                            serverName = o.optString("serverName"),
                            serverLocation = o.optString("serverLocation"),
                            downloadMbps = o.optDouble("downloadMbps", 0.0),
                            uploadMbps = o.optDouble("uploadMbps", 0.0),
                            pingMs = if (pingFailed) -1.0 else pingMs,
                            pingMinMs = if (pingFailed) -1.0 else o.optDouble("pingMinMs", -1.0),
                            pingMaxMs = if (pingFailed) -1.0 else o.optDouble("pingMaxMs", -1.0),
                            jitterMs = if (pingFailed) -1.0 else o.optDouble("jitterMs", -1.0),
                            loadedPingMs = if (loadedFailed) -1.0 else loadedPingMs,
                            packetLossPercent = if (pingFailed) -1.0 else o.optDouble("packetLossPercent", -1.0),
                            consistencyPercent = o.optInt("consistencyPercent", 0),
                            bufferbloatGrade = normalizedBloat,
                            ispName = o.optString("ispName", "Unknown ISP"),
                            publicIp = o.optString("publicIp", "—"),
                            connectionType = connType,
                            wifiBand = o.optString("wifiBand", ""),
                            wifiLinkMbps = o.optInt("wifiLinkMbps", 0),
                            isCellular = isCellular,
                            cellularGeneration = o.optString("cellularGeneration", ""),
                            cellularBand = o.optString("cellularBand", ""),
                            cellularCarrier = o.optString("cellularCarrier", ""),
                            qualityScore = o.optInt("qualityScore", 0),
                            qualityGrade = o.optString("qualityGrade", "—"),
                            pingProbeFailed = pingFailed,
                            loadedPingProbeFailed = loadedFailed,
                            isInterrupted = isInterrupted,
                            isPeakHour = isPeak
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(history: List<SpeedResult>) {
        val arr = JSONArray()
        history.take(100).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("timestampMs", r.timestampMs)
                    put("category", r.category.name)
                    put("serverName", r.serverName)
                    put("serverLocation", r.serverLocation)
                    put("downloadMbps", r.downloadMbps)
                    put("uploadMbps", r.uploadMbps)
                    put("pingMs", r.pingMs)
                    put("pingMinMs", r.pingMinMs)
                    put("pingMaxMs", r.pingMaxMs)
                    put("jitterMs", r.jitterMs)
                    put("loadedPingMs", r.loadedPingMs)
                    put("packetLossPercent", r.packetLossPercent)
                    put("consistencyPercent", r.consistencyPercent)
                    put("bufferbloatGrade", r.bufferbloatGrade)
                    put("ispName", r.ispName)
                    put("publicIp", r.publicIp)
                    put("connectionType", r.connectionType)
                    put("wifiBand", r.wifiBand)
                    put("wifiLinkMbps", r.wifiLinkMbps)
                    put("isCellular", r.isCellular)
                    put("cellularGeneration", r.cellularGeneration)
                    put("cellularBand", r.cellularBand)
                    put("cellularCarrier", r.cellularCarrier)
                    put("qualityScore", r.qualityScore)
                    put("qualityGrade", r.qualityGrade)
                    put("pingProbeFailed", r.pingProbeFailed)
                    put("loadedPingProbeFailed", r.loadedPingProbeFailed)
                    put("isInterrupted", r.isInterrupted)
                    put("isPeakHour", r.isPeakHour)
                }
            )
        }
        prefs.edit().putString("speed_history", arr.toString()).apply()
    }

    fun loadCustomSites(): List<SiteTarget> {
        val raw = prefs.getString("custom_sites", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val host = o.optString("host")
                    if (host.isNotBlank()) {
                        add(
                            SiteTarget(
                                id = o.optString("id", "custom_$host"),
                                name = o.optString("name", host),
                                host = host,
                                category = AppCategory.CUSTOM,
                                noteEn = "Custom domain added by you",
                                noteBn = "আপনার যোগ করা কাস্টম ডোমেইন",
                                isCustom = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomSites(sites: List<SiteTarget>) {
        val arr = JSONArray()
        sites.filter { it.isCustom }.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("host", s.host)
                }
            )
        }
        prefs.edit().putString("custom_sites", arr.toString()).apply()
    }
}

package com.pulsenet.speedtest.data

import androidx.compose.runtime.Immutable
import com.pulsenet.speedtest.i18n.AppLanguage
import java.util.Calendar
import kotlin.math.roundToInt

fun isPeakHourLocal(timestampMs: Long): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    return hour in 20..22 // 8:00 PM – 10:59 PM (shown as 8 PM – 11 PM)
}

fun formatLatencyMs(ms: Double, naLabel: String = "N/A"): String {
    if (ms <= 0.0) return naLabel
    if (ms < 1.0) return "<1 ms"
    return "${ms.roundToInt()} ms"
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class VisualEffectsMode {
    AUTO,
    LIQUID_GLASS,
    SOLID_LOW_RAM
}

enum class SpeedUnit(val label: String, val multiplierFromMbps: Double) {
    MBPS("Mbps", 1.0),
    MB_S("MB/s", 0.125)
}

enum class SpeedCategory {
    AUTO,
    RAW_INTL,
    CACHE_BDIX
}

enum class TestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    LOADED_PING,
    UPLOAD,
    DONE,
    ERROR
}

enum class SsidStatus {
    AVAILABLE,
    PERMISSION_DENIED,
    LOCATION_SERVICES_OFF,
    HIDDEN_NETWORK
}

enum class ActiveTransport {
    WIFI,
    CELLULAR,
    ETHERNET,
    VPN_ONLY,
    OFFLINE,
    OTHER
}

enum class SignalQuality {
    GREAT,
    GOOD,
    FAIR,
    WEAK,
    UNKNOWN
}

enum class PrivateDnsMode {
    OFF,
    AUTOMATIC,
    CUSTOM,
    UNSUPPORTED
}

enum class NatStatus {
    UNKNOWN,
    BEHIND_ROUTER_NAT,
    CGNAT_SHARED,
    DIRECT_PUBLIC_IP
}

@Immutable
data class SpeedServer(
    val id: String,
    val name: String,
    val location: String,
    val category: SpeedCategory,
    val pingUrl: String,
    val downloadUrl: String,
    val fallbackDownloadUrl: String? = null,
    val uploadUrl: String? = null,
    val sponsor: String = "",
    val countryCode: String = "",
    val region: String = "",
    val measuredPingMs: Int = -1,
    val isIspMatch: Boolean = false,
    val isAutoDiscovered: Boolean = false,
    val isCustom: Boolean = false,
    val manualOnly: Boolean = false
)

@Immutable
data class SpeedSample(
    val elapsedMs: Long,
    val mbps: Double
)

@Immutable
data class SpeedResult(
    val id: String,
    val timestampMs: Long,
    val category: SpeedCategory,
    val serverName: String,
    val serverLocation: String,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val pingMinMs: Double,
    val pingMaxMs: Double,
    val jitterMs: Double,
    val loadedPingMs: Double,
    val packetLossPercent: Double,
    val consistencyPercent: Int,
    val bufferbloatGrade: String,
    val ispName: String,
    val publicIp: String,
    val connectionType: String,
    val wifiBand: String = "",
    val wifiLinkMbps: Int = 0,
    val isCellular: Boolean = false,
    val cellularGeneration: String = "",
    val cellularBand: String = "",
    val cellularCarrier: String = "",
    val qualityScore: Int = 0,
    val qualityGrade: String = "—",
    val pingProbeFailed: Boolean = false,
    val loadedPingProbeFailed: Boolean = false,
    val isInterrupted: Boolean = false,
    val isPeakHour: Boolean = isPeakHourLocal(timestampMs)
) {
    val hasValidPing: Boolean
        get() = !pingProbeFailed && pingMs > 0.0

    val hasValidLoadedPing: Boolean
        get() = hasValidPing && !loadedPingProbeFailed && loadedPingMs > 0.0

    val connectionBadgeLabel: String
        get() = when {
            isCellular -> if (cellularGeneration.isNotBlank()) "Cellular ($cellularGeneration)" else "Cellular"
            connectionType.equals("Ethernet", ignoreCase = true) -> "Ethernet"
            connectionType.equals("VPN", ignoreCase = true) -> "VPN"
            else -> "Wi-Fi"
        }
}

fun SpeedResult.isInterruptedAnomaly(): Boolean =
    isInterrupted ||
        (downloadMbps < 0.2 && uploadMbps >= 5.0) ||
        (uploadMbps < 0.05 && downloadMbps >= 20.0) ||
        (downloadMbps <= 0.05 && uploadMbps <= 0.05)

@Immutable
data class VideoCapability(
    val resolutionLabel: String,
    val badgeShort: String,
    val descEn: String,
    val descBn: String,
    val reelsSmoothEn: String,
    val reelsSmoothBn: String,
    val tierLevel: Int // 1..5
)

@Immutable
data class TestPopupSummary(
    val modeUsed: SpeedCategory,
    val primaryResult: SpeedResult,
    val rawResult: SpeedResult?,
    val cacheBdixResult: SpeedResult?,
    val score: Int,
    val grade: String,
    val video: VideoCapability
)

@Immutable
data class ChannelUsage(
    val channel: Int,
    val count: Int,
    val strongestRssi: Int,
    val isCurrent: Boolean,
    val isRecommended: Boolean
)

@Immutable
data class WifiRouterAnalysis(
    val isWifiConnected: Boolean = false,
    val ssid: String = "—",
    val bssid: String = "—",
    val standard: String = "—",
    val band: String = "—",
    val frequencyMhz: Int = 0,
    val currentChannel: Int = 0,
    val channelWidthMhz: Int = 0,
    val linkSpeedMbps: Int = 0,
    val rxLinkSpeedMbps: Int = 0,
    val rssiDbm: Int = 0,
    val signalPercent: Int = 0,
    val gatewayPingMs: Double = -1.0,
    val nearbyTotalCount: Int = 0,
    val sameChannelOverlap: Int = 0,
    val recommendedChannel: Int = 0,
    val channelUsages: List<ChannelUsage> = emptyList(),
    val routerQualityScore: Int = 0,
    val routerGrade: String = "—",
    val isGigabitReady: Boolean = false,
    val scanAvailable: Boolean = false,
    val ssidStatus: SsidStatus = SsidStatus.AVAILABLE,
    val locationPermissionGranted: Boolean = false,
    val locationServicesEnabled: Boolean = true
)

@Immutable
data class CellularInfo(
    val isAvailable: Boolean = false,
    val isCellularActive: Boolean = false,
    val carrierName: String = "—",
    val mccMnc: String = "—",
    val simSlotLabel: String = "",
    val networkGeneration: String = "—",
    val shortGeneration: String = "",
    val isCarrierAggregation: Boolean = false,
    val bandDisplay: String = "—",
    val bandBandwidthMhz: Int? = null,
    val channelLabel: String = "EARFCN",
    val channelNumber: Int? = null,
    val primarySignalLabel: String = "RSRP",
    val primarySignalDbm: Int? = null,
    val secondarySignalLabel: String = "RSRQ",
    val secondarySignalDb: Int? = null,
    val sinrLabel: String = "SINR",
    val sinrDb: Double? = null,
    val signalQuality: SignalQuality = SignalQuality.UNKNOWN,
    val cellIdLabel: String = "Cell ID",
    val cellIdDisplay: String = "—",
    val pciLabel: String = "PCI",
    val pciDisplay: String = "—",
    val tacLabel: String = "TAC",
    val tacDisplay: String = "—",
    val timingAdvance: Int? = null,
    val estimatedDistanceMeters: Int? = null,
    val hasPhoneStatePermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val locationServicesEnabled: Boolean = true,
    val cellInfoAvailable: Boolean = false
)

@Immutable
data class NetworkInfo(
    val connectionType: String = "Checking…",
    val activeTransport: ActiveTransport = ActiveTransport.OFFLINE,
    val isConnected: Boolean = false,
    val isVpnActive: Boolean = false,
    val isProxyActive: Boolean = false,
    val proxyAddress: String = "",
    val publicIp: String = "—",
    val ispName: String = "Detecting…",
    val asn: String = "—",
    val city: String = "—",
    val country: String = "—",
    val localIp: String = "—",
    val gateway: String = "—",
    val dnsServers: List<String> = emptyList(),
    val natStatus: NatStatus = NatStatus.UNKNOWN,
    val hasIpv6: Boolean = false,
    val dohReachable: Boolean? = null,
    val privateDnsMode: PrivateDnsMode = PrivateDnsMode.OFF,
    val privateDnsHost: String = "",
    val router: WifiRouterAnalysis = WifiRouterAnalysis(),
    val cellular: CellularInfo = CellularInfo()
) {
    val isWifi: Boolean
        get() = activeTransport == ActiveTransport.WIFI

    val isCellular: Boolean
        get() = activeTransport == ActiveTransport.CELLULAR
}

@Immutable
data class DnsBenchmarkItem(
    val name: String,
    val endpoint: String,
    val avgMs: Double,
    val success: Boolean,
    val isSystem: Boolean = false
)

@Immutable
data class UptimePoint(
    val timestampMs: Long,
    val latencyMs: Double?,
    val host: String
)

@Immutable
data class UptimeStats(
    val totalProbes: Int = 0,
    val successProbes: Int = 0,
    val disconnectCount: Int = 0,
    val uptimePercent: Double = 100.0,
    val minMs: Double = 0.0,
    val avgMs: Double = 0.0,
    val maxMs: Double = 0.0,
    val p95Ms: Double = 0.0,
    val jitterMs: Double = 0.0,
    val packetLossPercent: Double = 0.0,
    val points: List<UptimePoint> = emptyList()
)

enum class AppCategory {
    SOCIAL_VOIP,
    AI_SEARCH,
    STREAMING,
    GAMING,
    FINTECH_SHOP,
    NEWS_LOCAL,
    CUSTOM
}

enum class BlockStatus {
    QUEUED,
    CHECKING,
    OPEN,
    SLOW,
    DNS_BLOCKED,
    DPI_TLS_BLOCKED,
    PROXY_REDIRECT,
    HTTP_BLOCKED,
    TIMEOUT
}

@Immutable
data class SiteTarget(
    val id: String,
    val name: String,
    val host: String,
    val category: AppCategory,
    val noteEn: String = "",
    val noteBn: String = "",
    val isCustom: Boolean = false
)

@Immutable
data class SiteCheckResult(
    val target: SiteTarget,
    val status: BlockStatus = BlockStatus.QUEUED,
    val latencyMs: Long = -1L,
    val sampleSpeedKbps: Double = 0.0,
    val httpCode: Int = -1,
    val systemDnsIp: String = "",
    val dohIp: String = "",
    val detailEn: String = "",
    val detailBn: String = "",
    val checkedAtMs: Long = 0L
)

@Immutable
data class BdixNodeStatus(
    val name: String,
    val host: String,
    val category: String,
    val isOnline: Boolean = false,
    val pingMs: Long = -1L,
    val checked: Boolean = false
)

@Immutable
data class QualityScoreBreakdown(
    val overallScore: Int,
    val grade: String,
    val rawScore: Int,
    val gamingScore: Int,
    val videoCallScore: Int,
    val routerScore: Int,
    val openWebScore: Int,
    val gamingMeasured: Boolean = true,
    val bottleneckEn: String = "",
    val bottleneckBn: String = ""
)

enum class VerificationStatus {
    UNTESTED,
    PASSED,
    SLOW,
    FAILED,
    NOT_APPLICABLE
}

@Immutable
data class VerificationCheckItem(
    val status: VerificationStatus = VerificationStatus.UNTESTED,
    val detail: String = ""
)

@Immutable
data class AutoVerificationState(
    val youtubeGgc: VerificationCheckItem = VerificationCheckItem(),
    val playStoreGgc: VerificationCheckItem = VerificationCheckItem(),
    val bdixFtp: VerificationCheckItem = VerificationCheckItem(),
    val movieCdn: VerificationCheckItem = VerificationCheckItem(),
    val gameCache: VerificationCheckItem = VerificationCheckItem()
)

enum class GameCacheStatus {
    UNTESTED,
    CHECKING,
    CACHE_ACTIVE,
    NO_LOCAL_CACHE,
    CACHE_UNREACHABLE
}

@Immutable
data class GameCacheTarget(
    val id: String,
    val platform: String,
    val domains: List<String>
)

@Immutable
data class GameCacheDomainDetail(
    val domain: String,
    val ispDnsIp: String = "",
    val dohIp: String = "",
    val isPrivateIp: Boolean = false,
    val tcpRttMs: Double = -1.0,
    val httpCode: Int = -1,
    val httpHealthy: Boolean = false,
    val cacheSource: String = "",
    val status: GameCacheStatus = GameCacheStatus.UNTESTED
)

@Immutable
data class GameCacheResult(
    val target: GameCacheTarget,
    val status: GameCacheStatus = GameCacheStatus.UNTESTED,
    val matchedDomain: String = "",
    val ispDnsIp: String = "",
    val dohIp: String = "",
    val tcpRttMs: Double = -1.0,
    val httpCode: Int = -1,
    val isPrivateIp: Boolean = false,
    val cacheSource: String = "",
    val domainDetails: List<GameCacheDomainDetail> = emptyList()
)

@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val speedUnit: SpeedUnit = SpeedUnit.MBPS,
    val testDurationSec: Int = 8,
    val userOverrodeDuration: Boolean = false,
    val parallelThreads: Int = 4,
    val customRawUrl: String = "",
    val customBdixUrl: String = "",
    val uptimeHost: String = "1.1.1.1",
    val onboardingCompleted: Boolean = false,
    val visualEffectsMode: VisualEffectsMode = VisualEffectsMode.AUTO
)

enum class UpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    FAILED
}

@Immutable
data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val changelogItems: List<String>,
    val releasePageUrl: String,
    val apkDownloadUrl: String? = null
)

package com.pulsenet.speedtest.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn")
}

@Immutable
interface AppStrings {
    val appTitle: String
    val tabSpeed: String
    val tabQuality: String
    val tabApps: String
    val tabReport: String
    val tabSettings: String

    // Onboarding
    val welcomeTitle: String
    val welcomeSubtitle: String
    val permLocationTitle: String
    val permLocationDesc: String
    val permWifiTitle: String
    val permWifiDesc: String
    val permNotifTitle: String
    val permNotifDesc: String
    val grantAllPermissions: String
    val continueWithoutAll: String
    val allPermissionsReady: String
    val granted: String
    val required: String
    val optional: String

    // Speed screen (Simplified 3-mode: Auto | Raw | Cache / BDIX)
    val modeAuto: String
    val modeRaw: String
    val modeCacheBdix: String
    val phaseReady: String
    val phasePing: String
    val phaseDownload: String
    val phaseLoadedPing: String
    val phaseUpload: String
    val phaseDone: String
    val phaseError: String
    val btnGo: String
    val btnStop: String
    val download: String
    val upload: String
    val ping: String
    val jitter: String
    val loadedPing: String
    val packetLoss: String
    val bufferbloat: String
    val consistency: String
    val ispProvider: String
    val testServer: String
    val changeServer: String
    val vpnActiveWarning: String
    val fastComTip: String
    val rawVsCacheTitle: String
    val liveThroughput: String
    val selectServerTitle: String
    val customUrlHint: String
    val close: String
    val dismiss: String
    val autoStep1: String
    val autoStep2: String

    // Post-test Summary Popup
    val popupTitle: String
    val popupVideoTitle: String
    val popupReelsLabel: String
    val popupGamingLabel: String
    val popupCallsLabel: String
    val popupGamingGreat: String
    val popupGamingOk: String
    val popupGamingLag: String
    val popupCallsClear: String
    val popupCallsFair: String
    val popupDoneBtn: String
    val popupShareBtn: String

    // Quality & Router Screen
    val qualityTitle: String
    val qualitySubtitle: String
    val overallGrade: String
    val notScoredYet: String
    val runSpeedToScore: String
    val scoreRawBw: String
    val scoreGaming: String
    val scoreVideoCall: String
    val scoreRouter: String
    val scoreOpenWeb: String
    val verdictExcellent: String
    val verdictGood: String
    val verdictAverage: String
    val verdictWeak: String
    val verdictPoor: String

    // Router & Channel Analyzer
    val routerTitle: String
    val routerSubtitle: String
    val scanChannels: String
    val scanning: String
    val routerScore: String
    val currentChannel: String
    val preferredChannel: String
    val channelCongestion: String
    val nearbyNetworks: String
    val wifiBand: String
    val linkSpeed: String
    val signalStrength: String
    val routerPing: String
    val channelWidth: String
    val gigabitReady: String
    val gigabitNotReady: String
    val gigabitGuideTitle: String
    val wifiRequiredNote: String
    val grantLocationForChannels: String
    val switchTo5GhzTip: String
    val channelCleanTip: String
    val channelCrowdedTip: String

    // Uptime Monitor
    val uptimeTitle: String
    val uptimeSubtitle: String
    val startMonitor: String
    val stopMonitor: String
    val uptimeHint: String
    val uptimePct: String
    val avgMs: String
    val p95Ms: String
    val drops: String

    // Network & DNS & BDIX Nodes
    val networkDetailsTitle: String
    val publicIp: String
    val asn: String
    val location: String
    val connection: String
    val natStatus: String
    val natCgnat: String
    val natRouter: String
    val natRealIp: String
    val ipv6Support: String
    val supported: String
    val ipv4Only: String
    val proxyStatus: String
    val proxyNone: String
    val proxyDetected: String
    val localIpGateway: String
    val systemDns: String
    val dnsBenchTitle: String
    val testDns: String
    val dnsBenchHint: String
    val bdixNodesTitle: String
    val pingAll: String
    val offline: String

    // BD Apps & Block Check Screen
    val appsTitle: String
    val appsSubtitle: String
    val scanAllApps: String
    val stopScan: String
    val checkedLabel: String
    val openLabel: String
    val slowLabel: String
    val blockedLabel: String
    val customSitePlaceholder: String
    val checkBtn: String
    val retestBtn: String
    val removeBtn: String
    val filterAll: String
    val filterBlocked: String
    val filterSlow: String
    val filterOpen: String
    val catSocial: String
    val catAiSearch: String
    val catStreaming: String
    val catGaming: String
    val catFintechShop: String
    val catNewsGov: String
    val catCustom: String
    val statusQueued: String
    val statusChecking: String
    val statusOpen: String
    val statusSlow: String
    val statusDnsBlocked: String
    val statusDpiBlocked: String
    val statusProxyRedirect: String
    val statusHttpBlocked: String
    val statusTimeout: String
    val dohStatusLabel: String
    val dohWorking: String
    val dohBlocked: String
    val tipDnsFix: String
    val tipDpiFix: String
    val tipProxyFix: String
    val tipSlowFix: String

    // Report & History Screen
    val reportTitle: String
    val reportSubtitle: String
    val connectionChecklistTitle: String
    val shareReport: String
    val converterTitle: String
    val converterSubtitle: String
    val ispAveragesTitle: String
    val testsCount: String
    val noHistoryYet: String
    val noHistoryDesc: String
    val clearHistoryTitle: String
    val clearHistoryBody: String
    val clearBtn: String
    val cancelBtn: String
    val deleteBtn: String
    val testDetailsTitle: String
    val checkYoutube: String
    val checkPlayStore: String
    val checkFtp: String
    val checkMovieCdn: String

    // Settings Screen
    val settingsTitle: String
    val settingsSubtitle: String
    val languageTitle: String
    val appearanceTitle: String
    val themeDarkAmoled: String
    val themeLight: String
    val themeSystem: String
    val testConfigTitle: String
    val speedUnitLabel: String
    val testDurationLabel: String
    val threadsLabel: String
    val customEndpointsTitle: String
    val customRawUrlLabel: String
    val customBdixUrlLabel: String
    val uptimeHostLabel: String
    val saveBtn: String
    val permissionsCardTitle: String
    val buyingGuideTitle: String
    val aboutDesc: String
    val invalidUrlToast: String
    val broadbandGuideRowTitle: String
    val broadbandGuideRowSubtitle: String
    val settingSavedToast: String
    val tapToExpand: String
    val nodesCountSuffix: String

    // Phase 2: telemetry accuracy, verification, peak hours & game cache
    val naLabel: String
    val probeBlockedLabel: String
    val interruptedBadge: String
    val peakBadge: String
    val peakFullLabel: String
    val offPeakBadge: String
    val enableLocationToggle: String
    val locationOffChannelsHint: String
    val privateDnsLabel: String
    val privateDnsOff: String
    val privateDnsAuto: String
    val privateDnsCustomPrefix: String
    val privateDnsUnsupported: String
    val appsNotScannedTitle: String
    val appsNotScannedHint: String
    val resetBtn: String
    val statusNotScanned: String
    val untestedLabel: String
    val passedLabel: String
    val slowHighRttLabel: String
    val failedLabel: String
    val verifyBtn: String
    val gameCacheTitle: String
    val gameCacheSubtitle: String
    val gameCacheCheckBtn: String
    val gameCacheActive: String
    val gameCacheNone: String
    val gameCacheUnreachable: String
    val detailsToggleLabel: String
    val privateDnsGameCacheWarning: String

    // Visual Effects / Hybrid Liquid Glass
    val visualEffectsTitle: String
    val visualEffectsAuto: String
    val visualEffectsGlass: String
    val visualEffectsSolid: String
    val loadMoreBtn: String

    // Cellular Data & Radio Diagnostics
    val permPhoneTitle: String
    val permPhoneDesc: String
    val mobileDataWarning: String
    val mobileDataModePill: String
    val cellularCardTitle: String
    val cellularCardSubtitle: String
    val cellularRefreshBtn: String
    val cellularGrantPermRow: String
    val cellularLocationOffRow: String
    val cellularCarrierLabel: String
    val cellularNetworkTypeLabel: String
    val cellularBandLabel: String
    val cellularSignalQualityLabel: String
    val cellularTowerDistanceLabel: String
    val cellularUnavailableModem: String
    val cellularHiddenByModem: String
    val signalGreat: String
    val signalGood: String
    val signalFair: String
    val signalWeak: String
    val naMobileDataLabel: String
    val checkGameCache: String
    val filterWifi: String
    val filterCellular: String
    val durationAutoCellularNote: String

    // Flagship Speed Hero & Live Server Picker
    val autoBestServer: String
    val autoBestServerDesc: String
    val autoRawServerDesc: String
    val autoRawFallbackTag: String
    val searchServersPlaceholder: String
    val yourIspBadge: String
    val localBdixTab: String
    val intlRawTab: String
    val capWeb: String
    val capGaming: String
    val capVideo: String
    val capCalls: String
    val serversDiscovering: String
    val noServersFound: String
    val bdixShort: String

    // In-App GitHub Release Updater
    val updateRequiredTitle: String
    val updateRequiredDesc: String
    val updateChangelogTitle: String
    val updateDownloadBtn: String
    val updateReleasePageBtn: String
    val updateMandatoryNote: String
    val updateDefaultBullet1: String
    val updateDefaultBullet2: String
    val checkForUpdatesBtn: String
    val checkingUpdatesLabel: String
    val upToDateLabel: String
    val updateCheckFailedLabel: String
}

object EnglishStrings : AppStrings {
    override val appTitle = "PulseNet-SpeedTest"
    override val tabSpeed = "Speed"
    override val tabQuality = "Quality"
    override val tabApps = "Apps"
    override val tabReport = "Report"
    override val tabSettings = "Settings"

    override val welcomeTitle = "PulseNet-SpeedTest"
    override val welcomeSubtitle = "Raw speed, Cache/BDIX, Wi-Fi channels, Cellular radio & BD app checks."
    override val permLocationTitle = "Location (Wi-Fi & Cell Tower)"
    override val permLocationDesc = "Reads Wi-Fi SSID, nearby channels, and cellular tower bands."
    override val permWifiTitle = "Nearby Wi-Fi Devices"
    override val permWifiDesc = "Scans 2.4 GHz & 5 GHz congestion to suggest the cleanest channel."
    override val permNotifTitle = "Notifications"
    override val permNotifDesc = "Optional alerts for long uptime checks."
    override val grantAllPermissions = "Grant All Permissions"
    override val continueWithoutAll = "Continue"
    override val allPermissionsReady = "All permissions granted"
    override val granted = "Granted"
    override val required = "Recommended"
    override val optional = "Optional"

    override val modeAuto = "Auto"
    override val modeRaw = "Raw Speed"
    override val modeCacheBdix = "Cache Speed / BDIX"
    override val phaseReady = "Ready"
    override val phasePing = "Measuring latency…"
    override val phaseDownload = "Testing download…"
    override val phaseLoadedPing = "Measuring bufferbloat…"
    override val phaseUpload = "Testing upload…"
    override val phaseDone = "Completed"
    override val phaseError = "Connection error"
    override val btnGo = "GO"
    override val btnStop = "STOP"
    override val download = "Download"
    override val upload = "Upload"
    override val ping = "Ping"
    override val jitter = "Jitter"
    override val loadedPing = "Loaded"
    override val packetLoss = "Loss"
    override val bufferbloat = "Bloat"
    override val consistency = "Stability"
    override val ispProvider = "ISP Provider"
    override val testServer = "Test Server"
    override val changeServer = "Change"
    override val vpnActiveWarning = "VPN active — turn off VPN for accurate ISP speed & block tests."
    override val fastComTip = "Raw measures your real international plan; Cache/BDIX measures local BD peering & CDN speeds."
    override val rawVsCacheTitle = "Raw Speed vs Cache / BDIX"
    override val liveThroughput = "Live Throughput"
    override val selectServerTitle = "Select Test Server"
    override val customUrlHint = "Custom test URLs can be added in Settings."
    override val close = "Close"
    override val dismiss = "Dismiss"
    override val autoStep1 = "Step 1/2 · Raw Speed…"
    override val autoStep2 = "Step 2/2 · Cache Speed / BDIX…"

    override val popupTitle = "Speed Test Result"
    override val popupVideoTitle = "Max Smooth Video Streaming"
    override val popupReelsLabel = "YouTube & Reels"
    override val popupGamingLabel = "Gaming Ping"
    override val popupCallsLabel = "Video Calls"
    override val popupGamingGreat = "Tournament Ready"
    override val popupGamingOk = "Smooth Playable"
    override val popupGamingLag = "High Ping Risk"
    override val popupCallsClear = "HD Crystal Clear"
    override val popupCallsFair = "May Stutter"
    override val popupDoneBtn = "Done"
    override val popupShareBtn = "Share"

    override val qualityTitle = "Quality & Router"
    override val qualitySubtitle = "Router channels, uptime, DNS & BDIX"
    override val overallGrade = "OVERALL ISP SCORE"
    override val notScoredYet = "Not tested yet"
    override val runSpeedToScore = "Run a speed test to calculate your score."
    override val scoreRawBw = "Raw International Speed"
    override val scoreGaming = "Gaming (Ping / Jitter / Loss)"
    override val scoreVideoCall = "Video Calls (Upload / Bloat)"
    override val scoreRouter = "Wi-Fi Router & Channel"
    override val scoreOpenWeb = "Open Web (Unblocked Apps)"
    override val verdictExcellent = "Excellent connection — great for 4K, work & gaming."
    override val verdictGood = "Good connection — solid for streaming & gaming."
    override val verdictAverage = "Average connection — check peak hours & blocked apps."
    override val verdictWeak = "Below average — expect lag or router bottlenecks."
    override val verdictPoor = "Poor connection — check router setup or ISP line."

    override val routerTitle = "Wi-Fi Router & Channels"
    override val routerSubtitle = "Signal, link speed & channel congestion"
    override val scanChannels = "Scan"
    override val scanning = "Scanning…"
    override val routerScore = "Router"
    override val currentChannel = "Current"
    override val preferredChannel = "Best Ch"
    override val channelCongestion = "Channel Congestion"
    override val nearbyNetworks = "Nearby APs"
    override val wifiBand = "Band & Standard"
    override val linkSpeed = "Phone Link Speed"
    override val signalStrength = "Signal Strength"
    override val routerPing = "Router Gateway Ping"
    override val channelWidth = "Channel Width"
    override val gigabitReady = "Gigabit / 100+ Mbps Ready"
    override val gigabitNotReady = "Wi-Fi Bottleneck (<100 Mbps)"
    override val gigabitGuideTitle = "Gigabit Hardware Requirements (100–1000 Mbps)"
    override val wifiRequiredNote = "Connect to Wi-Fi to inspect router channel & quality."
    override val grantLocationForChannels = "Grant Location permission in Settings to scan Wi-Fi channels."
    override val switchTo5GhzTip = "On 2.4 GHz (~30–50 Mbps practical cap). Switch to 5 GHz for 100+ Mbps speeds."
    override val channelCleanTip = "Low interference on your current channel."
    override val channelCrowdedTip = "Channel is crowded — switch to the recommended channel."

    override val uptimeTitle = "Live Uptime Monitor"
    override val uptimeSubtitle = "1-sec stability probe"
    override val startMonitor = "Start"
    override val stopMonitor = "Stop"
    override val uptimeHint = "Run for 1–5 minutes to catch latency spikes or micro-drops."
    override val uptimePct = "Uptime"
    override val avgMs = "Avg"
    override val p95Ms = "P95"
    override val drops = "Drops"

    override val networkDetailsTitle = "ISP & Network Telemetry"
    override val publicIp = "Public IP"
    override val asn = "ASN"
    override val location = "GeoIP / POP Location"
    override val connection = "Connection"
    override val natStatus = "NAT / IP Type"
    override val natCgnat = "Carrier NAT (CGNAT)"
    override val natRouter = "Behind Router NAT"
    override val natRealIp = "Direct Public IP"
    override val ipv6Support = "IPv6 Support"
    override val supported = "Supported"
    override val ipv4Only = "IPv4 Only"
    override val proxyStatus = "System Proxy"
    override val proxyNone = "Direct (No Proxy)"
    override val proxyDetected = "Proxy Active"
    override val localIpGateway = "Local IP / Gateway"
    override val systemDns = "Active DNS"
    override val dnsBenchTitle = "DNS Speed Benchmark"
    override val testDns = "Test DNS"
    override val dnsBenchHint = "Compare ISP DNS vs Cloudflare (1.1.1.1), Google (8.8.8.8) & Quad9."
    override val bdixNodesTitle = "BDIX, Cache & FTP Check"
    override val pingAll = "Ping All"
    override val offline = "Offline"

    override val appsTitle = "BD Apps & Blocks"
    override val appsSubtitle = "41 BD apps · Latency, DNS & blocks"
    override val scanAllApps = "Scan All"
    override val stopScan = "Stop"
    override val checkedLabel = "Checked"
    override val openLabel = "Open"
    override val slowLabel = "Slow"
    override val blockedLabel = "Blocked"
    override val customSitePlaceholder = "Test any domain (e.g. reddit.com)"
    override val checkBtn = "Check"
    override val retestBtn = "Retest"
    override val removeBtn = "Remove"
    override val filterAll = "All"
    override val filterBlocked = "Blocked"
    override val filterSlow = "Slow"
    override val filterOpen = "Open"
    override val catSocial = "Social & VoIP"
    override val catAiSearch = "AI & Search"
    override val catStreaming = "Streaming"
    override val catGaming = "Gaming"
    override val catFintechShop = "Fintech & Shop"
    override val catNewsGov = "News & Local"
    override val catCustom = "Custom"
    override val statusQueued = "Queued"
    override val statusChecking = "Testing…"
    override val statusOpen = "Open"
    override val statusSlow = "Slow"
    override val statusDnsBlocked = "DNS Blocked"
    override val statusDpiBlocked = "DPI / TLS Block"
    override val statusProxyRedirect = "Proxy / Redirect"
    override val statusHttpBlocked = "HTTP Blocked"
    override val statusTimeout = "Blocked / Timeout"
    override val dohStatusLabel = "Cloudflare DoH"
    override val dohWorking = "Reachable"
    override val dohBlocked = "Blocked"
    override val tipDnsFix = "ISP DNS blocked or poisoned. Try Private DNS: 1dot1dot1dot1.cloudflare-dns.com"
    override val tipDpiFix = "TLS/SNI reset detected — ISP DPI block active."
    override val tipProxyFix = "Transparent proxy or ISP redirect detected."
    override val tipSlowFix = "Reachable, but slow response — possible throttling or distant route."

    override val reportTitle = "Report & History"
    override val reportSubtitle = "Verification checklist & saved tests"
    override val connectionChecklistTitle = "Connection Verification"
    override val shareReport = "Share Report"
    override val converterTitle = "Mbps ↔ MB/s Converter"
    override val converterSubtitle = "Mbps ÷ 8 = real download MB/s"
    override val ispAveragesTitle = "ISP Averages"
    override val testsCount = "tests"
    override val noHistoryYet = "No saved tests yet"
    override val noHistoryDesc = "Run a speed test to save and compare ISPs."
    override val clearHistoryTitle = "Clear all history?"
    override val clearHistoryBody = "This deletes all saved speed test records from this phone."
    override val clearBtn = "Clear"
    override val cancelBtn = "Cancel"
    override val deleteBtn = "Delete"
    override val testDetailsTitle = "Speed Test Details"
    override val checkYoutube = "YouTube 1080p/4K (GGC)"
    override val checkPlayStore = "Play Store downloads (GGC)"
    override val checkFtp = "BDIX FTP local peering"
    override val checkMovieCdn = "Cache / CDN throughput"

    override val settingsTitle = "Settings"
    override val settingsSubtitle = "Language, theme & test engine"
    override val languageTitle = "Language / ভাষা"
    override val appearanceTitle = "Appearance"
    override val themeDarkAmoled = "Dark"
    override val themeLight = "Light"
    override val themeSystem = "System"
    override val testConfigTitle = "Speed Test Engine"
    override val speedUnitLabel = "Speed Unit"
    override val testDurationLabel = "Test Duration"
    override val threadsLabel = "Parallel Connections"
    override val customEndpointsTitle = "Custom Endpoints"
    override val customRawUrlLabel = "Custom Raw File URL"
    override val customBdixUrlLabel = "Custom BDIX / Cache URL"
    override val uptimeHostLabel = "Uptime Monitor Host"
    override val saveBtn = "Save"
    override val permissionsCardTitle = "App Permissions"
    override val buyingGuideTitle = "BD Broadband & Hardware Guide"
    override val aboutDesc = "Native Android network diagnostics for Bangladesh broadband & mobile data — Raw vs Cache/BDIX speed, Wi-Fi channels, cellular radio, game cache & block checks."
    override val invalidUrlToast = "Enter a valid http:// or https:// URL"
    override val broadbandGuideRowTitle = "Broadband & Hardware Guide"
    override val broadbandGuideRowSubtitle = "Raw vs Cache, Gigabit router, ONU & Cat6"
    override val settingSavedToast = "Settings saved"
    override val tapToExpand = "Tap to expand"
    override val nodesCountSuffix = "nodes"

    override val naLabel = "N/A"
    override val probeBlockedLabel = "Probe Blocked"
    override val interruptedBadge = "Interrupted"
    override val peakBadge = "Peak"
    override val peakFullLabel = "Peak (8 PM – 11 PM)"
    override val offPeakBadge = "Off-Peak"
    override val enableLocationToggle = "Enable Location Toggle"
    override val locationOffChannelsHint = "Location (GPS) toggle is off — tap to enable and scan nearby Wi-Fi channels."
    override val privateDnsLabel = "Private DNS"
    override val privateDnsOff = "Off"
    override val privateDnsAuto = "Automatic"
    override val privateDnsCustomPrefix = "Custom: "
    override val privateDnsUnsupported = "Off (Android <9)"
    override val appsNotScannedTitle = "Not Scanned"
    override val appsNotScannedHint = "Tap 'Scan All' to check reachability, DNS & DPI blocks."
    override val resetBtn = "Reset"
    override val statusNotScanned = "Not Scanned"
    override val untestedLabel = "Untested"
    override val passedLabel = "Passed"
    override val slowHighRttLabel = "Slow (High RTT)"
    override val failedLabel = "Failed / Blocked"
    override val verifyBtn = "Verify"
    override val gameCacheTitle = "Game Cache Check (BD)"
    override val gameCacheSubtitle = "Steam, Epic, Riot/Valorant & EA local ISP cache"
    override val gameCacheCheckBtn = "Check"
    override val gameCacheActive = "Cache Active"
    override val gameCacheNone = "No Cache (CDN Normal)"
    override val gameCacheUnreachable = "Cache Error"
    override val detailsToggleLabel = "Details"
    override val privateDnsGameCacheWarning = "Private DNS is active — this may bypass your ISP's local Game Cache."
    override val visualEffectsTitle = "Visual Effects"
    override val visualEffectsAuto = "Auto"
    override val visualEffectsGlass = "Liquid Glass"
    override val visualEffectsSolid = "Solid / Low-RAM"
    override val loadMoreBtn = "Load More"

    override val permPhoneTitle = "Phone State (Cellular 5G/4G & SIM)"
    override val permPhoneDesc = "Reads your active data SIM, carrier MCC-MNC, and live 5G/4G/3G/2G network generation."
    override val mobileDataWarning = "Mobile Data active — test may use ~50–250 MB"
    override val mobileDataModePill = "Mobile Data · Raw International"
    override val cellularCardTitle = "Cellular Network & Tower Info"
    override val cellularCardSubtitle = "Live carrier, 5G/4G band, signal & tower telemetry"
    override val cellularRefreshBtn = "Refresh"
    override val cellularGrantPermRow = "Grant Phone/Location Permission for bands & Cell ID"
    override val cellularLocationOffRow = "Enable Location toggle for bands & Cell ID"
    override val cellularCarrierLabel = "Carrier (MCC-MNC)"
    override val cellularNetworkTypeLabel = "Network Generation"
    override val cellularBandLabel = "Active Band"
    override val cellularSignalQualityLabel = "Signal Quality"
    override val cellularTowerDistanceLabel = "Est. Tower Distance"
    override val cellularUnavailableModem = "Unavailable (hidden by modem)"
    override val cellularHiddenByModem = "Hidden by modem"
    override val signalGreat = "Great"
    override val signalGood = "Good"
    override val signalFair = "Fair"
    override val signalWeak = "Weak"
    override val naMobileDataLabel = "N/A (Mobile Data)"
    override val checkGameCache = "Local ISP Game Cache (Steam / Epic / Riot / EA)"
    override val filterWifi = "Wi-Fi"
    override val filterCellular = "Cellular"
    override val durationAutoCellularNote = "Wi-Fi: 8s · Mobile Data: 5s (tap to override)"

    override val autoBestServer = "Auto — Best Server"
    override val autoBestServerDesc = "Picks fastest server for your ISP & region"
    override val autoRawServerDesc = "Auto (Singapore Raw Intl) · Submarine Route"
    override val autoRawFallbackTag = "Regional Fallback"
    override val searchServersPlaceholder = "Search ISP, city or server…"
    override val yourIspBadge = "Your ISP"
    override val localBdixTab = "Cache / BDIX"
    override val intlRawTab = "Raw Speed"
    override val capWeb = "Web"
    override val capGaming = "Gaming"
    override val capVideo = "Video"
    override val capCalls = "Calls"
    override val serversDiscovering = "Finding best server…"
    override val noServersFound = "No matching servers"
    override val bdixShort = "Cache/BDIX"

    override val updateRequiredTitle = "Update Required"
    override val updateRequiredDesc = "A newer version of PulseNet-SpeedTest is available with bug fixes, security improvements, and stability updates. Please update to continue."
    override val updateChangelogTitle = "What's New"
    override val updateDownloadBtn = "Update Now · Download APK"
    override val updateReleasePageBtn = "Open GitHub Release Page"
    override val updateMandatoryNote = "Mandatory update · Direct download from GitHub Releases"
    override val updateDefaultBullet1 = "Important bug fixes and stability improvements"
    override val updateDefaultBullet2 = "Security updates and server routing enhancements"
    override val checkForUpdatesBtn = "Check Update"
    override val checkingUpdatesLabel = "Checking…"
    override val upToDateLabel = "Up to date"
    override val updateCheckFailedLabel = "Could not check — check internet"
}

object BanglaStrings : AppStrings {
    override val appTitle = "PulseNet-SpeedTest"
    override val tabSpeed = "স্পিড"
    override val tabQuality = "মান"
    override val tabApps = "অ্যাপস"
    override val tabReport = "রিপোর্ট"
    override val tabSettings = "সেটিংস"

    override val welcomeTitle = "PulseNet-SpeedTest"
    override val welcomeSubtitle = "Raw স্পিড, Cache/BDIX, Wi-Fi Channel, Cellular রেডিও ও BD অ্যাপ চেক।"
    override val permLocationTitle = "লোকেশন (Wi-Fi ও সেল টাওয়ার)"
    override val permLocationDesc = "Wi-Fi নাম (SSID), আশেপাশের Channel ও মোবাইল টাওয়ারের ব্যান্ড দেখতে ব্যবহৃত হয়।"
    override val permWifiTitle = "আশেপাশের Wi-Fi স্ক্যান"
    override val permWifiDesc = "2.4 GHz ও 5 GHz ভিড় দেখে সবচেয়ে ফাঁকা Channel সাজেস্ট করে।"
    override val permNotifTitle = "নোটিফিকেশন"
    override val permNotifDesc = "আপটাইম মনিটরের জন্য ঐচ্ছিক অ্যালার্ট।"
    override val grantAllPermissions = "সব পারমিশন দিন"
    override val continueWithoutAll = "এগিয়ে যান"
    override val allPermissionsReady = "সব পারমিশন চালু আছে"
    override val granted = "চালু আছে"
    override val required = "প্রয়োজনীয়"
    override val optional = "ঐচ্ছিক"

    override val modeAuto = "Auto"
    override val modeRaw = "Raw Speed"
    override val modeCacheBdix = "Cache Speed / BDIX"
    override val phaseReady = "প্রস্তুত"
    override val phasePing = "Ping মাপা হচ্ছে…"
    override val phaseDownload = "ডাউনলোড টেস্ট হচ্ছে…"
    override val phaseLoadedPing = "Bufferbloat যাচাই হচ্ছে…"
    override val phaseUpload = "আপলোড টেস্ট হচ্ছে…"
    override val phaseDone = "সম্পন্ন হয়েছে"
    override val phaseError = "কানেকশন সমস্যা"
    override val btnGo = "শুরু"
    override val btnStop = "থামান"
    override val download = "ডাউনলোড"
    override val upload = "আপলোড"
    override val ping = "Ping"
    override val jitter = "Jitter"
    override val loadedPing = "Loaded"
    override val packetLoss = "Loss"
    override val bufferbloat = "Bloat"
    override val consistency = "স্থায়িত্ব"
    override val ispProvider = "ISP"
    override val testServer = "টেস্ট সার্ভার"
    override val changeServer = "বদলান"
    override val vpnActiveWarning = "VPN চালু আছে — সঠিক ISP স্পিড ও ব্লক চেক করতে VPN বন্ধ করুন।"
    override val fastComTip = "Raw আপনার আসল আন্তর্জাতিক প্যাকেজ স্পিড এবং Cache/BDIX লোকাল পিয়ারিং স্পিড মাপে।"
    override val rawVsCacheTitle = "Raw Speed বনাম Cache / BDIX"
    override val liveThroughput = "লাইভ স্পিড গ্রাফ"
    override val selectServerTitle = "টেস্ট সার্ভার বেছে নিন"
    override val customUrlHint = "কাস্টম URL যোগ করতে Settings দেখুন।"
    override val close = "বন্ধ করুন"
    override val dismiss = "বাদ দিন"
    override val autoStep1 = "ধাপ 1/2 · Raw Speed টেস্ট…"
    override val autoStep2 = "ধাপ 2/2 · Cache Speed / BDIX…"

    override val popupTitle = "স্পিড টেস্ট ফলাফল"
    override val popupVideoTitle = "সর্বোচ্চ স্মুথ ভিডিও রেজোলিউশন"
    override val popupReelsLabel = "YouTube ও Reels"
    override val popupGamingLabel = "গেমিং Ping"
    override val popupCallsLabel = "ভিডিও কল"
    override val popupGamingGreat = "দারুণ স্মুথ গেমিং"
    override val popupGamingOk = "ভালোভাবে খেলা যাবে"
    override val popupGamingLag = "ল্যাগ হতে পারে"
    override val popupCallsClear = "একদম ক্লিয়ার HD"
    override val popupCallsFair = "মাঝে মাঝে আটকাবে"
    override val popupDoneBtn = "ঠিক আছে"
    override val popupShareBtn = "শেয়ার"

    override val qualityTitle = "মান ও রাউটার"
    override val qualitySubtitle = "রাউটার Channel, আপটাইম, DNS ও BDIX"
    override val overallGrade = "ISP কোয়ালিটি স্কোর"
    override val notScoredYet = "এখনো টেস্ট হয়নি"
    override val runSpeedToScore = "স্কোর দেখতে প্রথমে একটি স্পিড টেস্ট চালান।"
    override val scoreRawBw = "Raw প্যাকেজ স্পিড"
    override val scoreGaming = "গেমিং (Ping / Jitter / Loss)"
    override val scoreVideoCall = "ভিডিও কল (আপলোড / Bloat)"
    override val scoreRouter = "Wi-Fi রাউটার ও Channel"
    override val scoreOpenWeb = "ওপেন ইন্টারনেট (আনব্লকড সাইট)"
    override val verdictExcellent = "অসাধারণ সংযোগ — 4K, কাজ ও গেমিংয়ের জন্য দারুণ।"
    override val verdictGood = "ভালো সংযোগ — স্ট্রিমিং ও গেমিংয়ের জন্য উপযুক্ত।"
    override val verdictAverage = "মোটামুটি সংযোগ — পিক আওয়ার ও ব্লকড অ্যাপস চেক করুন।"
    override val verdictWeak = "দুর্বল মান — ল্যাগ বা রাউটারের সমস্যা হতে পারে।"
    override val verdictPoor = "খুবই দুর্বল সংযোগ — রাউটার বা ISP লাইন চেক করুন।"

    override val routerTitle = "Wi-Fi রাউটার ও Channel"
    override val routerSubtitle = "সিগন্যাল, Link Speed ও Channel ভিড়"
    override val scanChannels = "স্ক্যান"
    override val scanning = "স্ক্যান হচ্ছে…"
    override val routerScore = "রাউটার"
    override val currentChannel = "বর্তমান"
    override val preferredChannel = "সেরা Ch"
    override val channelCongestion = "Channel ভিড়"
    override val nearbyNetworks = "আশেপাশের Wi-Fi"
    override val wifiBand = "ব্যান্ড ও স্ট্যান্ডার্ড"
    override val linkSpeed = "ফোনের Link Speed"
    override val signalStrength = "সিগন্যাল শক্তি"
    override val routerPing = "রাউটার Gateway Ping"
    override val channelWidth = "Channel Width"
    override val gigabitReady = "Gigabit / 100+ Mbps উপযোগী"
    override val gigabitNotReady = "Wi-Fi লিমিট (<100 Mbps)"
    override val gigabitGuideTitle = "Gigabit স্পিডের হার্ডওয়্যার রিকোয়ারমেন্ট (100–1000 Mbps)"
    override val wifiRequiredNote = "রাউটারের মান ও Channel দেখতে Wi-Fi-এ কানেক্ট করুন।"
    override val grantLocationForChannels = "Wi-Fi Channel স্ক্যান করতে Settings থেকে লোকেশন পারমিশন দিন।"
    override val switchTo5GhzTip = "আপনি 2.4 GHz-এ আছেন (~30–50 Mbps লিমিট)। 100+ Mbps স্পিডের জন্য 5 GHz ব্যবহার করুন।"
    override val channelCleanTip = "বর্তমান Channel-এ ইন্টারফেয়ারেন্স কম।"
    override val channelCrowdedTip = "এই Channel-এ ভিড় বেশি — সাজেস্টেড Ch-এ বদলে নিন।"

    override val uptimeTitle = "লাইভ আপটাইম মনিটর"
    override val uptimeSubtitle = "প্রতি 1 সেকেন্ডে স্টেবিলিটি প্রোব"
    override val startMonitor = "শুরু"
    override val stopMonitor = "থামান"
    override val uptimeHint = "1–5 মিনিট চালিয়ে লাইনে স্পাইক বা মাইক্রো-ডিসকানেক্ট ধরুন।"
    override val uptimePct = "আপটাইম"
    override val avgMs = "গড়"
    override val p95Ms = "P95"
    override val drops = "ড্রপ"

    override val networkDetailsTitle = "ISP ও নেটওয়ার্ক টেলিমেট্রি"
    override val publicIp = "Public IP"
    override val asn = "ASN নম্বর"
    override val location = "GeoIP / POP লোকেশন"
    override val connection = "কানেকশন ধরন"
    override val natStatus = "NAT / IP ধরন"
    override val natCgnat = "ক্যারিয়ার NAT (CGNAT)"
    override val natRouter = "রাউটার NAT (হোম Wi-Fi)"
    override val natRealIp = "ডাইরেক্ট Public IP"
    override val ipv6Support = "IPv6 সাপোর্ট"
    override val supported = "চালু আছে"
    override val ipv4Only = "শুধু IPv4"
    override val proxyStatus = "System Proxy"
    override val proxyNone = "ডাইরেক্ট (প্রক্সি নেই)"
    override val proxyDetected = "প্রক্সি চালু আছে"
    override val localIpGateway = "Local IP / Gateway"
    override val systemDns = "অ্যাক্টিভ DNS"
    override val dnsBenchTitle = "DNS স্পিড বেঞ্চমার্ক"
    override val testDns = "DNS টেস্ট"
    override val dnsBenchHint = "ISP DNS-এর সাথে Cloudflare (1.1.1.1), Google (8.8.8.8) ও Quad9 তুলনা করুন।"
    override val bdixNodesTitle = "BDIX, Cache ও FTP চেক"
    override val pingAll = "সব Ping করুন"
    override val offline = "অফলাইন"

    override val appsTitle = "BD অ্যাপ ও ব্লক চেক"
    override val appsSubtitle = "41টি BD অ্যাপ · Ping, DNS ও ব্লক"
    override val scanAllApps = "সব স্ক্যান"
    override val stopScan = "থামান"
    override val checkedLabel = "চেকড"
    override val openLabel = "চালু"
    override val slowLabel = "স্লো"
    override val blockedLabel = "ব্লকড"
    override val customSitePlaceholder = "যেকোনো সাইট লিখুন (যেমন: reddit.com)"
    override val checkBtn = "চেক"
    override val retestBtn = "আবার চেক"
    override val removeBtn = "মুছুন"
    override val filterAll = "সব"
    override val filterBlocked = "ব্লকড"
    override val filterSlow = "স্লো"
    override val filterOpen = "চালু"
    override val catSocial = "সোশ্যাল ও কল"
    override val catAiSearch = "AI ও সার্চ"
    override val catStreaming = "স্ট্রিমিং"
    override val catGaming = "গেমিং"
    override val catFintechShop = "ফিনটেক ও শপ"
    override val catNewsGov = "নিউজ ও লোকাল"
    override val catCustom = "কাস্টম"
    override val statusQueued = "অপেক্ষায়"
    override val statusChecking = "চেক হচ্ছে…"
    override val statusOpen = "চালু আছে"
    override val statusSlow = "স্লো"
    override val statusDnsBlocked = "DNS ব্লকড"
    override val statusDpiBlocked = "DPI / TLS ব্লক"
    override val statusProxyRedirect = "Proxy / রিডাইরেক্ট"
    override val statusHttpBlocked = "HTTP ব্লকড"
    override val statusTimeout = "ব্লকড / টাইমআউট"
    override val dohStatusLabel = "Cloudflare DoH"
    override val dohWorking = "সচল"
    override val dohBlocked = "ব্লকড"
    override val tipDnsFix = "ISP DNS ব্লক বা পয়জনিং। Private DNS দিন: 1dot1dot1dot1.cloudflare-dns.com"
    override val tipDpiFix = "TLS/SNI DPI ব্লক ধরা পড়েছে।"
    override val tipProxyFix = "ISP রিডাইরেক্ট বা Proxy ইন্টারসেপশন পাওয়া গেছে।"
    override val tipSlowFix = "সাইট খুলছে, তবে রেসপন্স ধীর — থ্রটলিং বা দূরবর্তী রাউট হতে পারে।"

    override val reportTitle = "রিপোর্ট ও হিস্ট্রি"
    override val reportSubtitle = "ভেরিফিকেশন চেকলিস্ট ও সেভড টেস্ট"
    override val connectionChecklistTitle = "কানেকশন ভেরিফিকেশন"
    override val shareReport = "রিপোর্ট শেয়ার"
    override val converterTitle = "Mbps ↔ MB/s কনভার্টার"
    override val converterSubtitle = "Mbps ÷ 8 = আসল ডাউনলোড MB/s"
    override val ispAveragesTitle = "ISP গড় স্পিড"
    override val testsCount = "টি টেস্ট"
    override val noHistoryYet = "এখনো কোনো টেস্ট সেভ হয়নি"
    override val noHistoryDesc = "ISP তুলনা করতে একটি স্পিড টেস্ট চালান।"
    override val clearHistoryTitle = "সব হিস্ট্রি মুছবেন?"
    override val clearHistoryBody = "এই ফোনে সেভ থাকা সব স্পিড টেস্টের রেকর্ড মুছে যাবে।"
    override val clearBtn = "মুছুন"
    override val cancelBtn = "বাতিল"
    override val deleteBtn = "মুছে ফেলুন"
    override val testDetailsTitle = "স্পিড টেস্টের বিস্তারিত"
    override val checkYoutube = "YouTube 1080p/4K (GGC)"
    override val checkPlayStore = "Play Store ডাউনলোড (GGC)"
    override val checkFtp = "BDIX FTP লোকাল পিয়ারিং"
    override val checkMovieCdn = "Cache / CDN স্পিড"

    override val settingsTitle = "সেটিংস"
    override val settingsSubtitle = "ভাষা, থিম ও টেস্ট ইঞ্জিন"
    override val languageTitle = "ভাষা / Language"
    override val appearanceTitle = "থিম ও লুক"
    override val themeDarkAmoled = "ডার্ক"
    override val themeLight = "লাইট"
    override val themeSystem = "সিস্টেম"
    override val testConfigTitle = "স্পিড টেস্ট সেটিংস"
    override val speedUnitLabel = "স্পিড ইউনিট"
    override val testDurationLabel = "টেস্টের সময়কাল"
    override val threadsLabel = "প্যারালাল কানেকশন"
    override val customEndpointsTitle = "কাস্টম URL ও হোস্ট"
    override val customRawUrlLabel = "কাস্টম Raw ফাইল URL"
    override val customBdixUrlLabel = "কাস্টম BDIX / Cache URL"
    override val uptimeHostLabel = "আপটাইম মনিটর হোস্ট"
    override val saveBtn = "সেভ করুন"
    override val permissionsCardTitle = "অ্যাপ পারমিশন"
    override val buyingGuideTitle = "BD ব্রডব্যান্ড ও হার্ডওয়্যার গাইড"
    override val aboutDesc = "বাংলাদেশের ব্রডব্যান্ড ও মোবাইল ডেটার জন্য নেটিভ Android নেটওয়ার্ক ডায়াগনস্টিক টুলকিট — Raw বনাম Cache/BDIX স্পিড, Wi-Fi Channel, Cellular রেডিও, Game Cache ও ব্লক চেক।"
    override val invalidUrlToast = "সঠিক http:// অথবা https:// লিংক দিন"
    override val broadbandGuideRowTitle = "ব্রডব্যান্ড ও হার্ডওয়্যার গাইড"
    override val broadbandGuideRowSubtitle = "Raw vs Cache, Gigabit রাউটার, ONU ও CAT6"
    override val settingSavedToast = "সেটিংস সেভ হয়েছে"
    override val tapToExpand = "দেখতে চাপ দিন"
    override val nodesCountSuffix = "টি নোড"

    override val naLabel = "N/A"
    override val probeBlockedLabel = "প্রোব ব্লকড"
    override val interruptedBadge = "অসম্পূর্ণ"
    override val peakBadge = "পিক"
    override val peakFullLabel = "পিক আওয়ার (8 PM – 11 PM)"
    override val offPeakBadge = "অফ-পিক"
    override val enableLocationToggle = "Location টগল চালু করুন"
    override val locationOffChannelsHint = "ফোনের Location (GPS) টগল বন্ধ আছে — আশেপাশের Wi-Fi Channel স্ক্যান করতে চালু করুন।"
    override val privateDnsLabel = "Private DNS"
    override val privateDnsOff = "Off"
    override val privateDnsAuto = "Automatic"
    override val privateDnsCustomPrefix = "Custom: "
    override val privateDnsUnsupported = "Off (Android <9)"
    override val appsNotScannedTitle = "স্ক্যান হয়নি"
    override val appsNotScannedHint = "অ্যাপ/সাইট চালু না ব্লকড দেখতে 'সব স্ক্যান' চাপ দিন।"
    override val resetBtn = "রিসেট"
    override val statusNotScanned = "স্ক্যান হয়নি"
    override val untestedLabel = "অপরীক্ষিত"
    override val passedLabel = "পাস"
    override val slowHighRttLabel = "ধীর (High RTT)"
    override val failedLabel = "ব্যর্থ / ব্লকড"
    override val verifyBtn = "যাচাই"
    override val gameCacheTitle = "Game Cache চেক (BD)"
    override val gameCacheSubtitle = "Steam, Epic, Riot/Valorant ও EA লোকাল ISP Cache"
    override val gameCacheCheckBtn = "চেক"
    override val gameCacheActive = "Cache চালু"
    override val gameCacheNone = "Cache নেই (CDN স্বাভাবিক)"
    override val gameCacheUnreachable = "Cache ত্রুটি"
    override val detailsToggleLabel = "বিস্তারিত"
    override val privateDnsGameCacheWarning = "Private DNS চালু আছে — এতে আপনার ISP-এর লোকাল Game Cache বাইপাস হয়ে যেতে পারে।"
    override val visualEffectsTitle = "ভিজ্যুয়াল ইফেক্ট"
    override val visualEffectsAuto = "Auto"
    override val visualEffectsGlass = "Liquid Glass"
    override val visualEffectsSolid = "Solid / Low-RAM"
    override val loadMoreBtn = "আরও দেখুন"

    override val permPhoneTitle = "ফোন স্টেট (Cellular 5G/4G ও SIM)"
    override val permPhoneDesc = "অ্যাক্টিভ ডেটা SIM, অপারেটর MCC-MNC ও লাইভ 5G/4G/3G/2G নেটওয়ার্ক দেখতে ব্যবহৃত হয়।"
    override val mobileDataWarning = "Mobile Data চালু — টেস্টে ~50–250 MB ডেটা খরচ হতে পারে"
    override val mobileDataModePill = "Mobile Data · Raw ইন্টারন্যাশনাল"
    override val cellularCardTitle = "সেলুলার নেটওয়ার্ক ও টাওয়ার তথ্য"
    override val cellularCardSubtitle = "অপারেটর, 5G/4G ব্যান্ড, সিগন্যাল ও টাওয়ার টেলিমেট্রি"
    override val cellularRefreshBtn = "রিফ্রেশ"
    override val cellularGrantPermRow = "ব্যান্ড ও Cell ID দেখতে Phone/Location পারমিশন দিন"
    override val cellularLocationOffRow = "ব্যান্ড ও Cell ID দেখতে ফোনের Location চালু করুন"
    override val cellularCarrierLabel = "অপারেটর (MCC-MNC)"
    override val cellularNetworkTypeLabel = "নেটওয়ার্ক জেনারেশন"
    override val cellularBandLabel = "অ্যাক্টিভ ব্যান্ড"
    override val cellularSignalQualityLabel = "সিগন্যাল মান"
    override val cellularTowerDistanceLabel = "আনুমানিক টাওয়ার দূরত্ব"
    override val cellularUnavailableModem = "পাওয়া যায়নি (মডেম থেকে হাইড)"
    override val cellularHiddenByModem = "মডেম থেকে হাইড"
    override val signalGreat = "দারুণ"
    override val signalGood = "ভালো"
    override val signalFair = "মোটামুটি"
    override val signalWeak = "দুর্বল"
    override val naMobileDataLabel = "প্রযোজ্য নয় (Mobile Data)"
    override val checkGameCache = "লোকাল ISP Game Cache (Steam / Epic / Riot / EA)"
    override val filterWifi = "Wi-Fi"
    override val filterCellular = "Cellular"
    override val durationAutoCellularNote = "Wi-Fi: 8s · Mobile Data: 5s (বদলাতে ট্যাপ করুন)"

    override val autoBestServer = "Auto — সেরা সার্ভার"
    override val autoBestServerDesc = "আপনার ISP ও লোকেশনের সবচেয়ে দ্রুত সার্ভার বেছে নেয়"
    override val autoRawServerDesc = "Auto (Singapore Raw Intl) · সাবমেরিন রুট"
    override val autoRawFallbackTag = "রিজিওনাল ফলব্যাক"
    override val searchServersPlaceholder = "ISP, শহর বা সার্ভার খুঁজুন…"
    override val yourIspBadge = "আপনার ISP"
    override val localBdixTab = "Cache / BDIX"
    override val intlRawTab = "Raw Speed"
    override val capWeb = "ওয়েব"
    override val capGaming = "গেমিং"
    override val capVideo = "ভিডিও"
    override val capCalls = "কল"
    override val serversDiscovering = "সেরা সার্ভার খোঁজা হচ্ছে…"
    override val noServersFound = "কোনো সার্ভার পাওয়া যায়নি"
    override val bdixShort = "Cache/BDIX"

    override val updateRequiredTitle = "নতুন আপডেট প্রয়োজন"
    override val updateRequiredDesc = "বাগ ফিক্স, সিকিউরিটি আপডেট ও আরও ভালো স্টেবিলিটির জন্য PulseNet-SpeedTest-এর নতুন ভার্সন এসেছে। অ্যাপ ব্যবহার চালিয়ে যেতে অনুগ্রহ করে আপডেট করুন।"
    override val updateChangelogTitle = "নতুন আপডেটে যা থাকছে"
    override val updateDownloadBtn = "আপডেট করুন · APK ডাউনলোড"
    override val updateReleasePageBtn = "GitHub রিলিজ পেজ দেখুন"
    override val updateMandatoryNote = "বাধ্যতামূলক আপডেট · সরাসরি GitHub Releases থেকে ডাউনলোড"
    override val updateDefaultBullet1 = "গুরুত্বপূর্ণ বাগ ফিক্স ও স্টেবিলিটি উন্নতি"
    override val updateDefaultBullet2 = "সিকিউরিটি আপডেট ও সার্ভার রাউটিং উন্নতি"
    override val checkForUpdatesBtn = "আপডেট চেক"
    override val checkingUpdatesLabel = "চেক হচ্ছে…"
    override val upToDateLabel = "সর্বশেষ ভার্সন চালু আছে"
    override val updateCheckFailedLabel = "চেক করা যায়নি — ইন্টারনেট দেখুন"
}

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.BN -> BanglaStrings
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

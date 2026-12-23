package com.pulsenet.speedtest.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulsenet.speedtest.data.*
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.network.*
import com.pulsenet.speedtest.util.DeviceHardwareProfile
import com.pulsenet.speedtest.util.DevicePerformanceDetector
import com.pulsenet.speedtest.util.DevicePerformanceTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val hardwareProfile: DeviceHardwareProfile = DeviceHardwareProfile(),
    val autoVerification: AutoVerificationState = AutoVerificationState(),
    val networkInfo: NetworkInfo = NetworkInfo(),
    val isRefreshingNetwork: Boolean = false,
    val isRefreshingCellular: Boolean = false,
    val isScanningChannels: Boolean = false,
    val selectedCategory: SpeedCategory = SpeedCategory.AUTO,
    val selectedRawServer: SpeedServer = PulseCatalog.rawInternationalServers.first(),
    val selectedCacheBdixServer: SpeedServer = PulseCatalog.cacheBdixServers.first(),
    val isTesting: Boolean = false,
    val activeAutoStep: Int = 0, // 0=single, 1=Raw Intl, 2=Cache/BDIX
    val phase: TestPhase = TestPhase.IDLE,
    val liveMbps: Double = 0.0,
    val progress: Float = 0f,
    val livePingMs: Double = -1.0,
    val liveJitterMs: Double = -1.0,
    val liveLoadedPingMs: Double = -1.0,
    val livePacketLoss: Double = -1.0,
    val livePingProbeFailed: Boolean = false,
    val liveLoadedPingProbeFailed: Boolean = false,
    val liveBufferbloatGrade: String = "—",
    val liveDownloadMbps: Double = 0.0,
    val liveUploadMbps: Double = 0.0,
    val downloadSamples: List<SpeedSample> = emptyList(),
    val uploadSamples: List<SpeedSample> = emptyList(),
    val lastRawResult: SpeedResult? = null,
    val lastCacheBdixResult: SpeedResult? = null,
    val popupSummary: TestPopupSummary? = null,
    val dnsBenchmarks: List<DnsBenchmarkItem> = emptyList(),
    val isBenchmarkingDns: Boolean = false,
    val bdixNodes: List<BdixNodeStatus> = PulseCatalog.bdixAndCacheNodes,
    val isCheckingBdixNodes: Boolean = false,
    val gameCacheResults: List<GameCacheResult> = PulseCatalog.gameCacheTargets.map { GameCacheResult(target = it) },
    val isCheckingGameCache: Boolean = false,
    val isMonitoringUptime: Boolean = false,
    val uptimeStats: UptimeStats = UptimeStats(),
    val siteResults: List<SiteCheckResult> = emptyList(),
    val isScanningSites: Boolean = false,
    val scanProgress: Float = 0f,
    val history: List<SpeedResult> = emptyList(),
    val qualityBreakdown: QualityScoreBreakdown = QualityScorer.compute(null, null, null, null),
    val errorMessage: String? = null
)

class PulseNetViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val networkProvider = NetworkInfoProvider(application)
    private val speedEngine = SpeedTestEngine()
    private val diagnosticsEngine = DiagnosticsEngine()
    private val blockCheckEngine = BlockCheckEngine()
    private val gameCacheEngine = GameCacheEngine(application)
    private val detectedHardware: DeviceHardwareProfile = DevicePerformanceDetector.detect(application)

    private val _uiState = MutableStateFlow(MainUiState(hardwareProfile = detectedHardware))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var speedJob: Job? = null
    private var networkJob: Job? = null
    private var cellularJob: Job? = null
    private var transportDebounceJob: Job? = null
    private var dnsJob: Job? = null
    private var bdixNodesJob: Job? = null
    private var gameCacheJob: Job? = null
    private var uptimeJob: Job? = null
    private var blockScanJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastObservedTransport: ActiveTransport? = null
    private var hasBootstrappedAfterFirstFrame = false

    init {
        // Low-RAM (<= 3GB) devices default to 2 parallel connections to prevent CPU/socket choking
        val defaultThreads = if (detectedHardware.autoTier == DevicePerformanceTier.SOLID_LOW_RAM) 2 else 4
        val loadedSettings = prefs.loadSettings(defaultParallelThreads = defaultThreads)
        val initialDefaultSites = PulseCatalog.defaultBdAppsList.map { SiteCheckResult(target = it) }

        // Keep init ultra-light so Compose draws Frame 1 immediately; history JSON & GeoIP are deferred
        _uiState.value = MainUiState(
            settings = loadedSettings,
            hardwareProfile = detectedHardware,
            siteResults = initialDefaultSites
        )
    }

    /**
     * Called once after the first Compose frame renders so cold start stays instant on 2GB–4GB phones.
     * Loads persisted history/custom sites and kicks off GeoIP/ASN/Wi-Fi/Cellular inspection on Dispatchers.IO.
     */
    fun onFirstFrameDrawn() {
        if (hasBootstrappedAfterFirstFrame) return
        hasBootstrappedAfterFirstFrame = true

        viewModelScope.launch {
            val (loadedHistory, customSites) = withContext(Dispatchers.IO) {
                prefs.loadHistory().take(100) to prefs.loadCustomSites()
            }
            val allSites = PulseCatalog.defaultBdAppsList + customSites
            val initialSites = allSites.map { SiteCheckResult(target = it) }
            val lastRaw = loadedHistory.firstOrNull { it.category == SpeedCategory.RAW_INTL && !it.isInterruptedAnomaly() }
                ?: loadedHistory.firstOrNull { it.category == SpeedCategory.RAW_INTL }
            val lastCache = loadedHistory.firstOrNull { it.category == SpeedCategory.CACHE_BDIX && !it.isInterruptedAnomaly() }
                ?: loadedHistory.firstOrNull { it.category == SpeedCategory.CACHE_BDIX }

            _uiState.update { st ->
                st.copy(
                    history = loadedHistory,
                    lastRawResult = lastRaw,
                    lastCacheBdixResult = lastCache,
                    siteResults = initialSites,
                    autoVerification = computeAutoVerification(
                        cacheResult = lastCache,
                        nodes = st.bdixNodes,
                        sites = initialSites,
                        gameCaches = st.gameCacheResults,
                        latestHistory = loadedHistory.firstOrNull(),
                        isCellularNow = st.networkInfo.isCellular
                    ),
                    qualityBreakdown = recomputeQuality(
                        lastRaw,
                        lastCache,
                        st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                        initialSites
                    )
                )
            }
            startNetworkObserver()
            refreshNetworkInfo(triggerWifiScan = false)
        }
    }

    @SuppressLint("MissingPermission")
    fun startNetworkObserver() {
        if (networkCallback != null) return
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        lastObservedTransport = networkProvider.detectActiveTransport()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                handleTransportChanged()
            }

            override fun onLost(network: Network) {
                handleTransportChanged()
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        }
    }

    fun stopNetworkObserver() {
        transportDebounceJob?.cancel()
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun handleTransportChanged() {
        val next = networkProvider.detectActiveTransport()
        if (next == lastObservedTransport) return
        lastObservedTransport = next
        transportDebounceJob?.cancel()
        transportDebounceJob = viewModelScope.launch {
            delay(650)
            if (!_uiState.value.isTesting) {
                refreshNetworkInfo(triggerWifiScan = false)
            }
        }
    }

    fun availableServersFor(category: SpeedCategory): List<SpeedServer> {
        val s = _uiState.value.settings
        return when (category) {
            SpeedCategory.RAW_INTL, SpeedCategory.AUTO -> {
                val list = PulseCatalog.rawInternationalServers.toMutableList()
                if (s.customRawUrl.startsWith("http")) {
                    list.add(
                        0,
                        SpeedServer(
                            id = "custom_raw",
                            name = "Custom Raw Web URL",
                            location = s.customRawUrl.removePrefix("https://").removePrefix("http://").substringBefore("/"),
                            category = SpeedCategory.RAW_INTL,
                            pingUrl = s.customRawUrl,
                            downloadUrl = s.customRawUrl,
                            fallbackDownloadUrl = "https://sgp.download.datapacket.com/100mb.bin",
                            uploadUrl = "https://speed.cloudflare.com/__up",
                            isCustom = true
                        )
                    )
                }
                list
            }
            SpeedCategory.CACHE_BDIX -> {
                val list = PulseCatalog.cacheBdixServers.toMutableList()
                if (s.customBdixUrl.startsWith("http")) {
                    list.add(
                        0,
                        SpeedServer(
                            id = "custom_bdix",
                            name = "Custom BDIX Server",
                            location = s.customBdixUrl.removePrefix("https://").removePrefix("http://").substringBefore("/"),
                            category = SpeedCategory.CACHE_BDIX,
                            pingUrl = s.customBdixUrl,
                            downloadUrl = s.customBdixUrl,
                            fallbackDownloadUrl = "https://speed.cloudflare.com/__down?bytes=50000000",
                            uploadUrl = "https://speed.cloudflare.com/__up",
                            isCustom = true
                        )
                    )
                }
                list
            }
        }
    }

    fun completeOnboarding() {
        updateSettings { it.copy(onboardingCompleted = true) }
        refreshNetworkInfo(triggerWifiScan = true)
    }

    fun refreshNetworkInfo(triggerWifiScan: Boolean = false) {
        networkJob?.cancel()
        networkJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isRefreshingNetwork = true, isScanningChannels = triggerWifiScan)
            }
            val info = networkProvider.fetchNetworkInfo(triggerWifiScan = triggerWifiScan)
            lastObservedTransport = info.activeTransport
            _uiState.update { st ->
                st.copy(
                    networkInfo = info,
                    isRefreshingNetwork = false,
                    isScanningChannels = false,
                    autoVerification = computeAutoVerification(
                        cacheResult = st.lastCacheBdixResult,
                        nodes = st.bdixNodes,
                        sites = st.siteResults,
                        gameCaches = st.gameCacheResults,
                        latestHistory = st.history.firstOrNull(),
                        isCellularNow = info.isCellular
                    ),
                    qualityBreakdown = recomputeQuality(
                        st.lastRawResult,
                        st.lastCacheBdixResult,
                        info.router.routerQualityScore.takeIf { it > 0 },
                        st.siteResults
                    )
                )
            }
        }
    }

    fun refreshCellularInfo() {
        cellularJob?.cancel()
        cellularJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingCellular = true) }
            val cell = networkProvider.refreshCellularOnly()
            _uiState.update { st ->
                st.copy(
                    networkInfo = st.networkInfo.copy(cellular = cell),
                    isRefreshingCellular = false
                )
            }
        }
    }

    fun effectiveTestDurationSec(
        info: NetworkInfo = _uiState.value.networkInfo,
        settings: AppSettings = _uiState.value.settings
    ): Int {
        return if (info.isCellular && !settings.userOverrodeDuration) 5 else settings.testDurationSec
    }

    fun setLanguage(lang: AppLanguage) = updateSettings { it.copy(language = lang) }
    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setPureAmoled(enabled: Boolean) = updateSettings { it.copy(pureAmoled = enabled) }
    fun setVisualEffectsMode(mode: VisualEffectsMode) = updateSettings { it.copy(visualEffectsMode = mode) }
    fun setSpeedUnit(unit: SpeedUnit) = updateSettings { it.copy(speedUnit = unit) }
    fun setTestDuration(sec: Int) = updateSettings {
        it.copy(testDurationSec = sec.coerceIn(5, 15), userOverrodeDuration = true)
    }
    fun setParallelThreads(threads: Int) = updateSettings { it.copy(parallelThreads = threads.coerceIn(1, 8)) }

    fun saveCustomEndpoints(rawUrl: String, bdixUrl: String, uptimeHost: String) {
        updateSettings {
            it.copy(
                customRawUrl = rawUrl.trim(),
                customBdixUrl = bdixUrl.trim(),
                uptimeHost = uptimeHost.trim().ifEmpty { "1.1.1.1" }
            )
        }
        availableServersFor(SpeedCategory.RAW_INTL).firstOrNull()?.let { srv ->
            if (srv.isCustom) _uiState.update { it.copy(selectedRawServer = srv) }
        }
        availableServersFor(SpeedCategory.CACHE_BDIX).firstOrNull()?.let { srv ->
            if (srv.isCustom) _uiState.update { it.copy(selectedCacheBdixServer = srv) }
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        prefs.saveSettings(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun selectCategory(cat: SpeedCategory) {
        if (!_uiState.value.isTesting) {
            _uiState.update { it.copy(selectedCategory = cat) }
        }
    }

    fun selectServer(server: SpeedServer) {
        _uiState.update { st ->
            when (server.category) {
                SpeedCategory.CACHE_BDIX -> st.copy(selectedCacheBdixServer = server)
                else -> st.copy(selectedRawServer = server)
            }
        }
    }

    fun dismissResultPopup() {
        _uiState.update { it.copy(popupSummary = null) }
    }

    fun startOrStopSpeedTest() {
        if (_uiState.value.isTesting) {
            speedEngine.cancel()
            speedJob?.cancel()
            _uiState.update {
                it.copy(isTesting = false, activeAutoStep = 0, phase = TestPhase.IDLE)
            }
            return
        }

        val state = _uiState.value
        val initialStep = if (state.selectedCategory == SpeedCategory.AUTO && !state.networkInfo.isCellular) 1 else 0
        speedJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTesting = true,
                    activeAutoStep = initialStep,
                    phase = TestPhase.PING,
                    progress = 0.02f,
                    liveMbps = 0.0,
                    livePingMs = -1.0,
                    liveJitterMs = -1.0,
                    liveLoadedPingMs = -1.0,
                    livePacketLoss = -1.0,
                    livePingProbeFailed = false,
                    liveLoadedPingProbeFailed = false,
                    liveBufferbloatGrade = "—",
                    liveDownloadMbps = 0.0,
                    liveUploadMbps = 0.0,
                    downloadSamples = emptyList(),
                    uploadSamples = emptyList(),
                    popupSummary = null,
                    errorMessage = null
                )
            }

            try {
                val info = networkProvider.fetchNetworkInfo(triggerWifiScan = false)
                lastObservedTransport = info.activeTransport
                _uiState.update { it.copy(networkInfo = info) }

                val durationSec = effectiveTestDurationSec(info, _uiState.value.settings)
                var runRaw: SpeedResult? = null
                var runCache: SpeedResult? = null
                val effectiveMode: SpeedCategory

                if (info.isCellular) {
                    // Mobile Data: automatically skip BDIX/Cache test and run Raw International only
                    effectiveMode = SpeedCategory.RAW_INTL
                    _uiState.update { it.copy(activeAutoStep = 0) }
                    val res = runSingleServerTest(state.selectedRawServer, info, durationSec)
                    runRaw = res
                    recordResult(res)
                } else {
                    effectiveMode = state.selectedCategory
                    when (state.selectedCategory) {
                        SpeedCategory.RAW_INTL -> {
                            val res = runSingleServerTest(state.selectedRawServer, info, durationSec)
                            runRaw = res
                            recordResult(res)
                        }
                        SpeedCategory.CACHE_BDIX -> {
                            val res = runSingleServerTest(state.selectedCacheBdixServer, info, durationSec)
                            runCache = res
                            recordResult(res)
                        }
                        SpeedCategory.AUTO -> {
                            _uiState.update { it.copy(activeAutoStep = 1) }
                            val rawRes = runSingleServerTest(state.selectedRawServer, info, durationSec)
                            runRaw = rawRes
                            recordResult(rawRes)

                            delay(400)
                            _uiState.update {
                                it.copy(activeAutoStep = 2, downloadSamples = emptyList(), uploadSamples = emptyList())
                            }
                            val cacheRes = runSingleServerTest(state.selectedCacheBdixServer, info, durationSec)
                            runCache = cacheRes
                            recordResult(cacheRes)
                        }
                    }
                }

                val primary = runRaw ?: runCache!!
                val cur = _uiState.value
                val quality = recomputeQuality(
                    runRaw ?: cur.lastRawResult,
                    if (info.isCellular) null else (runCache ?: cur.lastCacheBdixResult),
                    info.router.routerQualityScore.takeIf { it > 0 },
                    cur.siteResults
                )
                val effectiveVideoDl = when {
                    runRaw != null && runCache != null -> maxOf(runRaw.downloadMbps, runCache.downloadMbps * 0.65)
                    else -> primary.downloadMbps
                }
                val videoCap = QualityScorer.evaluateVideoCapability(
                    downloadMbps = effectiveVideoDl,
                    jitterMs = if (primary.hasValidPing) primary.jitterMs else 0.0,
                    packetLossPct = if (primary.hasValidPing) primary.packetLossPercent else 0.0
                )

                val popup = TestPopupSummary(
                    modeUsed = effectiveMode,
                    primaryResult = primary,
                    rawResult = runRaw,
                    cacheBdixResult = runCache,
                    score = quality.overallScore,
                    grade = quality.grade,
                    video = videoCap
                )

                _uiState.update {
                    it.copy(
                        isTesting = false,
                        activeAutoStep = 0,
                        phase = TestPhase.DONE,
                        progress = 1f,
                        qualityBreakdown = quality,
                        popupSummary = popup
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isTesting = false, activeAutoStep = 0, phase = TestPhase.IDLE) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTesting = false,
                        activeAutoStep = 0,
                        phase = TestPhase.ERROR,
                        errorMessage = e.message ?: "Speed test failed"
                    )
                }
            }
        }
    }

    private suspend fun runSingleServerTest(
        server: SpeedServer,
        info: NetworkInfo,
        durationSec: Int
    ): SpeedResult {
        val s = _uiState.value.settings
        return speedEngine.runSpeedTest(
            server = server,
            durationSec = durationSec,
            parallelThreads = s.parallelThreads,
            networkInfo = info
        ) { upd ->
            _uiState.update {
                it.copy(
                    phase = upd.phase,
                    liveMbps = upd.currentMbps,
                    progress = upd.progressFraction,
                    livePingMs = upd.pingMs,
                    liveJitterMs = upd.jitterMs,
                    liveLoadedPingMs = upd.loadedPingMs,
                    livePacketLoss = upd.packetLossPercent,
                    livePingProbeFailed = upd.pingProbeFailed,
                    liveLoadedPingProbeFailed = upd.loadedPingProbeFailed,
                    liveBufferbloatGrade = upd.bufferbloatGrade,
                    liveDownloadMbps = upd.downloadMbps,
                    liveUploadMbps = upd.uploadMbps,
                    downloadSamples = upd.downloadSamples,
                    uploadSamples = upd.uploadSamples
                )
            }
        }
    }

    private fun recordResult(result: SpeedResult) {
        var snapshotToSave: List<SpeedResult> = emptyList()
        val isAnomaly = result.isInterruptedAnomaly()
        _uiState.update { st ->
            val newHistory = listOf(result) + st.history
            snapshotToSave = newHistory
            val newRaw = if (result.category == SpeedCategory.RAW_INTL && (!isAnomaly || st.lastRawResult == null)) {
                result
            } else st.lastRawResult
            val newCache = if (result.category == SpeedCategory.CACHE_BDIX && (!isAnomaly || st.lastCacheBdixResult == null)) {
                result
            } else st.lastCacheBdixResult
            st.copy(
                history = newHistory,
                lastRawResult = newRaw,
                lastCacheBdixResult = newCache,
                autoVerification = computeAutoVerification(
                    cacheResult = newCache,
                    nodes = st.bdixNodes,
                    sites = st.siteResults,
                    gameCaches = st.gameCacheResults,
                    latestHistory = newHistory.firstOrNull(),
                    isCellularNow = st.networkInfo.isCellular
                ),
                qualityBreakdown = recomputeQuality(
                    newRaw,
                    if (st.networkInfo.isCellular) null else newCache,
                    st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                    st.siteResults
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveHistory(snapshotToSave)
        }
    }

    fun deleteHistoryItem(id: String) {
        var updatedSnapshot: List<SpeedResult> = emptyList()
        _uiState.update { st ->
            val updated = st.history.filterNot { it.id == id }
            updatedSnapshot = updated
            st.copy(
                history = updated,
                autoVerification = computeAutoVerification(
                    cacheResult = st.lastCacheBdixResult,
                    nodes = st.bdixNodes,
                    sites = st.siteResults,
                    gameCaches = st.gameCacheResults,
                    latestHistory = updated.firstOrNull(),
                    isCellularNow = st.networkInfo.isCellular
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveHistory(updatedSnapshot)
        }
    }

    fun clearHistory() {
        _uiState.update { st ->
            st.copy(
                history = emptyList(),
                autoVerification = computeAutoVerification(
                    cacheResult = st.lastCacheBdixResult,
                    nodes = st.bdixNodes,
                    sites = st.siteResults,
                    gameCaches = st.gameCacheResults,
                    latestHistory = null,
                    isCellularNow = st.networkInfo.isCellular
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveHistory(emptyList())
        }
    }

    fun runDnsBenchmark() {
        dnsJob?.cancel()
        dnsJob = viewModelScope.launch {
            _uiState.update { it.copy(isBenchmarkingDns = true) }
            val results = diagnosticsEngine.runDnsBenchmark()
            _uiState.update { it.copy(dnsBenchmarks = results, isBenchmarkingDns = false) }
        }
    }

    fun checkBdixNodes() {
        if (_uiState.value.networkInfo.isCellular) {
            _uiState.update { st ->
                st.copy(
                    isCheckingBdixNodes = false,
                    autoVerification = computeAutoVerification(
                        cacheResult = st.lastCacheBdixResult,
                        nodes = st.bdixNodes,
                        sites = st.siteResults,
                        gameCaches = st.gameCacheResults,
                        latestHistory = st.history.firstOrNull(),
                        isCellularNow = true
                    )
                )
            }
            return
        }
        bdixNodesJob?.cancel()
        bdixNodesJob = viewModelScope.launch {
            _uiState.update { it.copy(isCheckingBdixNodes = true) }
            val checked = diagnosticsEngine.checkBdixNodes(_uiState.value.bdixNodes)
            _uiState.update { st ->
                st.copy(
                    bdixNodes = checked,
                    isCheckingBdixNodes = false,
                    autoVerification = computeAutoVerification(
                        cacheResult = st.lastCacheBdixResult,
                        nodes = checked,
                        sites = st.siteResults,
                        gameCaches = st.gameCacheResults,
                        latestHistory = st.history.firstOrNull(),
                        isCellularNow = st.networkInfo.isCellular
                    )
                )
            }
        }
    }

    fun checkGameCaches() {
        if (_uiState.value.networkInfo.isCellular) return
        gameCacheJob?.cancel()
        gameCacheJob = viewModelScope.launch {
            val targets = PulseCatalog.gameCacheTargets
            _uiState.update {
                it.copy(
                    isCheckingGameCache = true,
                    gameCacheResults = targets.map { t ->
                        GameCacheResult(target = t, status = GameCacheStatus.CHECKING)
                    }
                )
            }
            gameCacheEngine.checkAll(targets) { updated ->
                _uiState.update { st ->
                    val list = st.gameCacheResults.map { cur ->
                        if (cur.target.id == updated.target.id) updated else cur
                    }
                    st.copy(
                        gameCacheResults = list,
                        autoVerification = computeAutoVerification(
                            cacheResult = st.lastCacheBdixResult,
                            nodes = st.bdixNodes,
                            sites = st.siteResults,
                            gameCaches = list,
                            latestHistory = st.history.firstOrNull(),
                            isCellularNow = st.networkInfo.isCellular
                        )
                    )
                }
            }
            _uiState.update { it.copy(isCheckingGameCache = false) }
        }
    }

    fun stopQualityProbes() {
        uptimeJob?.cancel()
        dnsJob?.cancel()
        bdixNodesJob?.cancel()
        gameCacheJob?.cancel()
        cellularJob?.cancel()
        _uiState.update {
            it.copy(
                isMonitoringUptime = false,
                isBenchmarkingDns = false,
                isCheckingBdixNodes = false,
                isCheckingGameCache = false,
                isRefreshingCellular = false
            )
        }
    }

    fun stopSiteScanIfRunning() {
        if (blockScanJob?.isActive == true) {
            blockScanJob?.cancel()
            _uiState.update { it.copy(isScanningSites = false) }
        }
    }

    /**
     * Called on Lifecycle ON_STOP. Tears down every live socket test, the 1-second uptime monitor,
     * site scans, transport callbacks and in-flight GeoIP/Wi-Fi/Cellular inspection so nothing
     * keeps the radio/CPU busy off-screen.
     */
    fun onAppBackgrounded() {
        val wasTesting = _uiState.value.isTesting
        if (wasTesting) speedEngine.cancel()
        stopNetworkObserver()
        speedJob?.cancel()
        networkJob?.cancel()
        cellularJob?.cancel()
        uptimeJob?.cancel()
        dnsJob?.cancel()
        bdixNodesJob?.cancel()
        gameCacheJob?.cancel()
        blockScanJob?.cancel()
        _uiState.update {
            it.copy(
                isTesting = false,
                activeAutoStep = if (wasTesting) 0 else it.activeAutoStep,
                phase = if (wasTesting) TestPhase.IDLE else it.phase,
                isRefreshingCellular = false,
                isMonitoringUptime = false,
                isBenchmarkingDns = false,
                isCheckingBdixNodes = false,
                isCheckingGameCache = false,
                isScanningSites = false
            )
        }
    }

    fun resetSiteChecks() {
        blockScanJob?.cancel()
        _uiState.update { st ->
            val resetList = st.siteResults.map { SiteCheckResult(target = it.target) }
            st.copy(
                isScanningSites = false,
                scanProgress = 0f,
                siteResults = resetList,
                autoVerification = computeAutoVerification(
                    cacheResult = st.lastCacheBdixResult,
                    nodes = st.bdixNodes,
                    sites = resetList,
                    gameCaches = st.gameCacheResults,
                    latestHistory = st.history.firstOrNull(),
                    isCellularNow = st.networkInfo.isCellular
                ),
                qualityBreakdown = recomputeQuality(
                    st.lastRawResult,
                    st.lastCacheBdixResult,
                    st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                    resetList
                )
            )
        }
    }

    fun toggleUptimeMonitor() {
        if (_uiState.value.isMonitoringUptime) {
            uptimeJob?.cancel()
            _uiState.update { it.copy(isMonitoringUptime = false) }
            return
        }

        val host = _uiState.value.settings.uptimeHost.ifBlank { "1.1.1.1" }
        _uiState.update { it.copy(isMonitoringUptime = true, uptimeStats = UptimeStats()) }

        uptimeJob = viewModelScope.launch {
            val points = mutableListOf<UptimePoint>()
            var disconnects = 0
            var wasDown = false

            while (isActive) {
                val rtt = diagnosticsEngine.pingHostTcpMs(host, 443, 1800)
                val isDown = rtt == null
                if (isDown && !wasDown) disconnects++
                wasDown = isDown

                points.add(UptimePoint(System.currentTimeMillis(), rtt, host))
                if (points.size > 100) points.removeAt(0)

                val computed = withContext(Dispatchers.Default) {
                    val ok = points.mapNotNull { it.latencyMs }
                    val total = points.size
                    val uptimePct = if (total > 0) (ok.size * 100.0) / total else 100.0
                    val sorted = ok.sorted()
                    val p95 = if (sorted.isNotEmpty()) sorted[((sorted.size - 1) * 0.95).roundToInt()] else 0.0
                    val jitter = if (ok.size > 1) ok.zipWithNext { a, b -> abs(b - a) }.average() else 0.0
                    UptimeStats(
                        totalProbes = total,
                        successProbes = ok.size,
                        disconnectCount = disconnects,
                        uptimePercent = uptimePct,
                        minMs = sorted.firstOrNull() ?: 0.0,
                        avgMs = if (ok.isNotEmpty()) ok.average() else 0.0,
                        maxMs = sorted.lastOrNull() ?: 0.0,
                        p95Ms = p95,
                        jitterMs = jitter,
                        packetLossPercent = 100.0 - uptimePct,
                        points = points.toList()
                    )
                }

                _uiState.update { it.copy(uptimeStats = computed) }
                delay(1000)
            }
        }
    }

    fun scanAllSites() {
        if (_uiState.value.isScanningSites) {
            blockScanJob?.cancel()
            _uiState.update { it.copy(isScanningSites = false) }
            return
        }

        blockScanJob = viewModelScope.launch {
            val targets = _uiState.value.siteResults.map { it.target }
            _uiState.update { st ->
                st.copy(
                    isScanningSites = true,
                    scanProgress = 0f,
                    siteResults = targets.map { SiteCheckResult(target = it, status = BlockStatus.QUEUED) }
                )
            }

            val sem = Semaphore(5)
            var done = 0
            val total = targets.size.coerceAtLeast(1)

            coroutineScope {
                targets.mapIndexed { idx, target ->
                    async {
                        sem.withPermit {
                            _uiState.update { st ->
                                val list = st.siteResults.toMutableList()
                                list[idx] = list[idx].copy(status = BlockStatus.CHECKING)
                                st.copy(siteResults = list)
                            }
                            val res = blockCheckEngine.checkSite(target)
                            done++
                            _uiState.update { st ->
                                val list = st.siteResults.toMutableList()
                                list[idx] = res
                                st.copy(
                                    siteResults = list,
                                    scanProgress = done.toFloat() / total.toFloat(),
                                    autoVerification = computeAutoVerification(
                                        cacheResult = st.lastCacheBdixResult,
                                        nodes = st.bdixNodes,
                                        sites = list,
                                        gameCaches = st.gameCacheResults,
                                        latestHistory = st.history.firstOrNull(),
                                        isCellularNow = st.networkInfo.isCellular
                                    ),
                                    qualityBreakdown = recomputeQuality(
                                        st.lastRawResult,
                                        st.lastCacheBdixResult,
                                        st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                                        list
                                    )
                                )
                            }
                        }
                    }
                }.awaitAll()
            }

            _uiState.update { it.copy(isScanningSites = false, scanProgress = 1f) }
        }
    }

    fun addAndCheckCustomSite(rawDomain: String) {
        val cleaned = rawDomain.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .lowercase()
        if (cleaned.isBlank() || !cleaned.contains(".")) return

        if (_uiState.value.siteResults.any { it.target.host.equals(cleaned, ignoreCase = true) }) {
            recheckSingleSite(cleaned)
            return
        }

        val target = SiteTarget(
            id = "custom_$cleaned",
            name = cleaned,
            host = cleaned,
            category = AppCategory.CUSTOM,
            noteEn = "Custom domain added by you",
            noteBn = "আপনার যোগ করা কাস্টম ডোমেইন",
            isCustom = true
        )

        val customOnly = (_uiState.value.siteResults.map { it.target } + target).filter { it.isCustom }
        prefs.saveCustomSites(customOnly)

        _uiState.update { st ->
            st.copy(siteResults = listOf(SiteCheckResult(target, BlockStatus.CHECKING)) + st.siteResults)
        }

        viewModelScope.launch {
            val res = blockCheckEngine.checkSite(target)
            _uiState.update { st ->
                val list = st.siteResults.map { if (it.target.id == target.id) res else it }
                st.copy(
                    siteResults = list,
                    autoVerification = computeAutoVerification(
                        cacheResult = st.lastCacheBdixResult,
                        nodes = st.bdixNodes,
                        sites = list,
                        gameCaches = st.gameCacheResults,
                        latestHistory = st.history.firstOrNull(),
                        isCellularNow = st.networkInfo.isCellular
                    ),
                    qualityBreakdown = recomputeQuality(
                        st.lastRawResult,
                        st.lastCacheBdixResult,
                        st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                        list
                    )
                )
            }
        }
    }

    fun recheckSingleSite(host: String) {
        val idx = _uiState.value.siteResults.indexOfFirst { it.target.host.equals(host, ignoreCase = true) }
        if (idx < 0) return
        val target = _uiState.value.siteResults[idx].target
        _uiState.update { st ->
            val list = st.siteResults.toMutableList()
            list[idx] = list[idx].copy(status = BlockStatus.CHECKING)
            st.copy(siteResults = list)
        }
        viewModelScope.launch {
            val res = blockCheckEngine.checkSite(target)
            _uiState.update { st ->
                val list = st.siteResults.toMutableList()
                val curIdx = list.indexOfFirst { it.target.id == target.id }
                if (curIdx >= 0) list[curIdx] = res
                st.copy(
                    siteResults = list,
                    autoVerification = computeAutoVerification(
                        cacheResult = st.lastCacheBdixResult,
                        nodes = st.bdixNodes,
                        sites = list,
                        gameCaches = st.gameCacheResults,
                        latestHistory = st.history.firstOrNull(),
                        isCellularNow = st.networkInfo.isCellular
                    ),
                    qualityBreakdown = recomputeQuality(
                        st.lastRawResult,
                        st.lastCacheBdixResult,
                        st.networkInfo.router.routerQualityScore.takeIf { it > 0 },
                        list
                    )
                )
            }
        }
    }

    fun removeCustomSite(id: String) {
        _uiState.update { st ->
            val list = st.siteResults.filterNot { it.target.id == id }
            prefs.saveCustomSites(list.map { it.target })
            st.copy(
                siteResults = list,
                autoVerification = computeAutoVerification(
                    cacheResult = st.lastCacheBdixResult,
                    nodes = st.bdixNodes,
                    sites = list,
                    gameCaches = st.gameCacheResults,
                    latestHistory = st.history.firstOrNull(),
                    isCellularNow = st.networkInfo.isCellular
                )
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun computeAutoVerification(
        cacheResult: SpeedResult?,
        nodes: List<BdixNodeStatus>,
        sites: List<SiteCheckResult>,
        gameCaches: List<GameCacheResult>,
        latestHistory: SpeedResult?,
        isCellularNow: Boolean
    ): AutoVerificationState {
        val latestIsCellular = latestHistory?.isCellular == true || (latestHistory == null && isCellularNow)

        val ytNode = if (latestIsCellular) null else nodes.firstOrNull { it.host == "www.youtube.com" && it.checked }
        val ytSite = sites.firstOrNull {
            it.target.id == "v_yt" && it.status != BlockStatus.QUEUED && it.status != BlockStatus.CHECKING
        }
        val youtubeGgc = when {
            ytNode != null -> {
                when {
                    ytNode.isOnline && ytNode.pingMs in 0..80 ->
                        VerificationCheckItem(VerificationStatus.PASSED, "${ytNode.pingMs} ms")
                    ytNode.isOnline ->
                        VerificationCheckItem(VerificationStatus.SLOW, "${ytNode.pingMs} ms")
                    else ->
                        VerificationCheckItem(VerificationStatus.FAILED)
                }
            }
            ytSite != null -> {
                when (ytSite.status) {
                    BlockStatus.OPEN -> {
                        val d = if (ytSite.latencyMs > 0) "${ytSite.latencyMs} ms" else "Open"
                        VerificationCheckItem(VerificationStatus.PASSED, d)
                    }
                    BlockStatus.SLOW -> {
                        val d = if (ytSite.latencyMs > 0) "${ytSite.latencyMs} ms" else ""
                        VerificationCheckItem(VerificationStatus.SLOW, d)
                    }
                    else -> VerificationCheckItem(VerificationStatus.FAILED)
                }
            }
            else -> VerificationCheckItem(VerificationStatus.UNTESTED)
        }

        if (latestIsCellular) {
            val mobileNa = VerificationCheckItem(VerificationStatus.NOT_APPLICABLE)
            return AutoVerificationState(
                youtubeGgc = youtubeGgc,
                playStoreGgc = mobileNa,
                bdixFtp = mobileNa,
                movieCdn = mobileNa,
                gameCache = mobileNa
            )
        }

        val psNode = nodes.firstOrNull { it.host == "dl.google.com" && it.checked }
        val playStoreGgc = if (psNode != null) {
            when {
                psNode.isOnline && psNode.pingMs in 0..80 ->
                    VerificationCheckItem(VerificationStatus.PASSED, "${psNode.pingMs} ms")
                psNode.isOnline ->
                    VerificationCheckItem(VerificationStatus.SLOW, "${psNode.pingMs} ms")
                else ->
                    VerificationCheckItem(VerificationStatus.FAILED)
            }
        } else {
            VerificationCheckItem(VerificationStatus.UNTESTED)
        }

        val ftpNodes = nodes.filter { it.category == "BDIX FTP" && it.checked }
        val bdixFtp = if (ftpNodes.isNotEmpty()) {
            val best = ftpNodes.filter { it.isOnline }.minByOrNull { it.pingMs }
            when {
                best != null && best.pingMs in 0..80 ->
                    VerificationCheckItem(VerificationStatus.PASSED, "${best.name} · ${best.pingMs} ms")
                best != null ->
                    VerificationCheckItem(VerificationStatus.SLOW, "${best.name} · ${best.pingMs} ms")
                else ->
                    VerificationCheckItem(VerificationStatus.FAILED)
            }
        } else {
            VerificationCheckItem(VerificationStatus.UNTESTED)
        }

        val validCache = cacheResult?.takeIf { !it.isInterruptedAnomaly() }
        val cdnNodes = nodes.filter {
            (it.category == "Movie CDN / BDIX" || it.host == "speed.cloudflare.com") && it.checked
        }
        val movieCdn = when {
            validCache != null -> {
                val speedStr = String.format(
                    Locale.US,
                    if (validCache.downloadMbps >= 100.0) "%.0f Mbps" else "%.1f Mbps",
                    validCache.downloadMbps
                )
                when {
                    validCache.downloadMbps >= 30.0 ->
                        VerificationCheckItem(VerificationStatus.PASSED, speedStr)
                    validCache.downloadMbps >= 10.0 ->
                        VerificationCheckItem(VerificationStatus.SLOW, speedStr)
                    else ->
                        VerificationCheckItem(VerificationStatus.FAILED, speedStr)
                }
            }
            cdnNodes.isNotEmpty() -> {
                val best = cdnNodes.filter { it.isOnline }.minByOrNull { it.pingMs }
                when {
                    best != null && best.pingMs in 0..80 ->
                        VerificationCheckItem(VerificationStatus.PASSED, "${best.name} · ${best.pingMs} ms")
                    best != null ->
                        VerificationCheckItem(VerificationStatus.SLOW, "${best.name} · ${best.pingMs} ms")
                    else ->
                        VerificationCheckItem(VerificationStatus.FAILED)
                }
            }
            else -> VerificationCheckItem(VerificationStatus.UNTESTED)
        }

        val checkedGameCaches = gameCaches.filter {
            it.status != GameCacheStatus.UNTESTED && it.status != GameCacheStatus.CHECKING
        }
        val gameCache = when {
            checkedGameCaches.isEmpty() -> VerificationCheckItem(VerificationStatus.UNTESTED)
            checkedGameCaches.any { it.status == GameCacheStatus.CACHE_ACTIVE } -> {
                val active = checkedGameCaches.count { it.status == GameCacheStatus.CACHE_ACTIVE }
                VerificationCheckItem(VerificationStatus.PASSED, "$active/${gameCaches.size}")
            }
            checkedGameCaches.any { it.status == GameCacheStatus.CACHE_UNREACHABLE } ->
                VerificationCheckItem(VerificationStatus.SLOW)
            else -> VerificationCheckItem(VerificationStatus.NOT_APPLICABLE, "CDN Normal")
        }

        return AutoVerificationState(
            youtubeGgc = youtubeGgc,
            playStoreGgc = playStoreGgc,
            bdixFtp = bdixFtp,
            movieCdn = movieCdn,
            gameCache = gameCache
        )
    }

    private fun recomputeQuality(
        raw: SpeedResult?,
        cacheBdix: SpeedResult?,
        routerScore: Int?,
        sites: List<SiteCheckResult>
    ): QualityScoreBreakdown {
        val checkedSites = sites.filter {
            it.status != BlockStatus.QUEUED && it.status != BlockStatus.CHECKING
        }
        val unblockRate = if (checkedSites.isNotEmpty()) {
            val openCount = checkedSites.count { it.status == BlockStatus.OPEN || it.status == BlockStatus.SLOW }
            openCount.toDouble() / checkedSites.size.toDouble()
        } else null

        return QualityScorer.compute(raw, cacheBdix, routerScore, unblockRate)
    }

    override fun onCleared() {
        super.onCleared()
        stopNetworkObserver()
        speedEngine.cancel()
        speedJob?.cancel()
        networkJob?.cancel()
        cellularJob?.cancel()
        dnsJob?.cancel()
        bdixNodesJob?.cancel()
        gameCacheJob?.cancel()
        uptimeJob?.cancel()
        blockScanJob?.cancel()
    }
}

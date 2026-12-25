package com.pulsenet.speedtest

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsenet.speedtest.data.SpeedCategory
import com.pulsenet.speedtest.data.SpeedUnit
import com.pulsenet.speedtest.data.ThemeMode
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.i18n.stringsFor
import com.pulsenet.speedtest.ui.components.FloatingNavBottomMargin
import com.pulsenet.speedtest.ui.components.FloatingNavPillHeight
import com.pulsenet.speedtest.ui.components.FloatingNavScrollClearance
import com.pulsenet.speedtest.ui.components.MandatoryUpdateDialog
import com.pulsenet.speedtest.ui.components.NavItem
import com.pulsenet.speedtest.ui.components.PulseBottomNavBar
import com.pulsenet.speedtest.ui.components.TestResultPopupOverlay
import com.pulsenet.speedtest.ui.components.optionalHazeSource
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.screens.*
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.ui.theme.PulseNetTheme
import com.pulsenet.speedtest.util.DevicePerformanceDetector
import com.pulsenet.speedtest.util.DevicePerformanceTier
import com.pulsenet.speedtest.viewmodel.MainUiState
import com.pulsenet.speedtest.viewmodel.PulseNetViewModel
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private val AppleEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

class MainActivity : ComponentActivity() {

    private var permissionTriggerCounter = mutableIntStateOf(0)

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionTriggerCounter.intValue += 1
    }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    private fun isGranted(perm: String): Boolean =
        ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: PulseNetViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val permTick = permissionTriggerCounter.intValue
            val lifecycleOwner = LocalLifecycleOwner.current
            var pausedOnce by remember { mutableStateOf(false) }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            if (vm.uiState.value.settings.onboardingCompleted) {
                                vm.startNetworkObserver()
                            }
                        }
                        Lifecycle.Event.ON_PAUSE -> pausedOnce = true
                        Lifecycle.Event.ON_STOP -> vm.onAppBackgrounded()
                        Lifecycle.Event.ON_RESUME -> {
                            if (pausedOnce) {
                                if (vm.uiState.value.settings.onboardingCompleted) {
                                    vm.refreshNetworkInfo(triggerWifiScan = false)
                                }
                                vm.checkForAppUpdate(manual = false)
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Defer history JSON, GeoIP/ASN and Wi-Fi/Cellular inspection until Frame 1 is on screen
            LaunchedEffect(Unit) {
                withFrameNanos { }
                vm.onFirstFrameDrawn()
            }

            val hasLocation = remember(permTick) { isGranted(Manifest.permission.ACCESS_FINE_LOCATION) }
            val hasPhoneState = remember(permTick) { isGranted(Manifest.permission.READ_PHONE_STATE) }
            val hasNearbyWifi = remember(permTick) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    isGranted(Manifest.permission.NEARBY_WIFI_DEVICES)
                } else hasLocation
            }
            val hasNotifications = remember(permTick) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    isGranted(Manifest.permission.POST_NOTIFICATIONS)
                } else true
            }

            LaunchedEffect(permTick) {
                if (permTick > 0) {
                    vm.refreshNetworkInfo(triggerWifiScan = true)
                }
            }

            val isDarkEffective = when (state.settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDarkEffective) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkEffective) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkEffective) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            val strings = remember(state.settings.language) { stringsFor(state.settings.language) }

            PulseNetTheme(
                themeMode = state.settings.themeMode,
                language = state.settings.language
            ) {
                CompositionLocalProvider(LocalStrings provides strings) {
                    AnimatedContent(
                        targetState = state.settings.onboardingCompleted,
                        transitionSpec = {
                            (fadeIn(tween(320)) + scaleIn(tween(340, easing = AppleEaseOut), initialScale = 0.95f))
                                .togetherWith(fadeOut(tween(200)) + scaleOut(tween(220), targetScale = 1.03f))
                        },
                        label = "onboarding_transition"
                    ) { completed ->
                        if (!completed) {
                            OnboardingScreen(
                                language = state.settings.language,
                                hasLocation = hasLocation,
                                hasPhoneState = hasPhoneState,
                                hasNearbyWifi = hasNearbyWifi,
                                hasNotifications = hasNotifications,
                                onSelectLanguage = vm::setLanguage,
                                onRequestAllPermissions = { permLauncher.launch(requiredPermissions()) },
                                onContinue = vm::completeOnboarding
                            )
                        } else {
                            MainAppShell(
                                vm = vm,
                                state = state,
                                hasLocation = hasLocation,
                                hasPhoneState = hasPhoneState,
                                hasNearbyWifi = hasNearbyWifi,
                                hasNotifications = hasNotifications,
                                onRequestPermissions = { permLauncher.launch(requiredPermissions()) }
                            )
                        }
                    }

                    state.availableUpdate?.let { updateInfo ->
                        MandatoryUpdateDialog(updateInfo = updateInfo)
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    vm: PulseNetViewModel,
    state: MainUiState,
    hasLocation: Boolean,
    hasPhoneState: Boolean,
    hasNearbyWifi: Boolean,
    hasNotifications: Boolean,
    onRequestPermissions: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val effectiveTier = remember(state.settings.visualEffectsMode, state.hardwareProfile) {
        DevicePerformanceDetector.resolveEffectiveTier(state.settings.visualEffectsMode, state.hardwareProfile)
    }
    val hazePerformanceMode = remember(effectiveTier) {
        DevicePerformanceDetector.hazePerformanceModeFor(effectiveTier)
    }
    val isLiteGlass = effectiveTier == DevicePerformanceTier.LITE_GLASS
    // On SOLID_LOW_RAM devices hazeState stays null — zero offscreen GraphicsLayers or shaders allocated
    val hazeState = if (hazePerformanceMode != null) rememberHazeState() else null

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenPadding = PaddingValues(
        bottom = navBarBottom + FloatingNavScrollClearance
    )

    val navItems = remember(s) {
        listOf(
            NavItem(s.tabSpeed, PulseIcons.Speed),
            NavItem(s.tabQuality, PulseIcons.Quality),
            NavItem(s.tabApps, PulseIcons.AppsShield),
            NavItem(s.tabReport, PulseIcons.Report),
            NavItem(s.tabSettings, PulseIcons.Settings)
        )
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        // Single stable hazeSource wrapping all tab content so the backdrop layer survives tab switches smoothly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .optionalHazeSource(hazeState, key = "main_content")
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(260, easing = AppleEaseOut)) +
                        slideInHorizontally(tween(320, easing = AppleEaseOut)) { w ->
                            if (forward) (w * 0.11f).toInt() else -(w * 0.11f).toInt()
                        } +
                        scaleIn(tween(320, easing = AppleEaseOut), initialScale = 0.955f))
                        .togetherWith(
                            fadeOut(tween(185)) +
                                slideOutHorizontally(tween(240, easing = AppleEaseOut)) { w ->
                                    if (forward) -(w * 0.06f).toInt() else (w * 0.06f).toInt()
                                } +
                                scaleOut(tween(220, easing = AppleEaseOut), targetScale = 0.98f)
                        )
                },
                label = "tab_transition",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    0 -> SpeedScreen(
                        state = state,
                        rawServers = vm.availableServersFor(SpeedCategory.RAW_INTL),
                        cacheBdixServers = vm.availableServersFor(SpeedCategory.CACHE_BDIX),
                        contentPadding = screenPadding,
                        onSelectCategory = vm::selectCategory,
                        onSelectServer = vm::selectServer,
                        onEnableAutoServer = vm::enableAutoServer,
                        onRefreshServers = { vm.discoverBestServers() },
                        onStartOrStop = vm::startOrStopSpeedTest,
                        onToggleUnit = {
                            val next = if (state.settings.speedUnit == SpeedUnit.MBPS) SpeedUnit.MB_S else SpeedUnit.MBPS
                            vm.setSpeedUnit(next)
                        },
                        onRefreshNetwork = { vm.refreshNetworkInfo(triggerWifiScan = false) },
                        onDismissError = vm::clearError
                    )

                    1 -> QualityScreen(
                        state = state,
                        contentPadding = screenPadding,
                        onRefreshNetwork = { vm.refreshNetworkInfo(triggerWifiScan = false) },
                        onRefreshCellular = vm::refreshCellularInfo,
                        onScanWifiChannels = { vm.refreshNetworkInfo(triggerWifiScan = true) },
                        onRunDnsBenchmark = vm::runDnsBenchmark,
                        onToggleUptime = vm::toggleUptimeMonitor,
                        onCheckBdixNodes = vm::checkBdixNodes,
                        onCheckGameCaches = vm::checkGameCaches,
                        onRequestPermissions = onRequestPermissions,
                        onDisposeProbes = vm::stopQualityProbes
                    )

                    2 -> AppsScreen(
                        state = state,
                        contentPadding = screenPadding,
                        onScanAll = vm::scanAllSites,
                        onResetSites = vm::resetSiteChecks,
                        onAddCustomSite = vm::addAndCheckCustomSite,
                        onRecheckSite = vm::recheckSingleSite,
                        onRemoveCustomSite = vm::removeCustomSite,
                        onDisposeScan = vm::stopSiteScanIfRunning
                    )

                    3 -> ReportScreen(
                        state = state,
                        contentPadding = screenPadding,
                        isVerifyingChecklist = state.isCheckingBdixNodes || state.isCheckingGameCache,
                        onVerifyChecklist = vm::verifyConnectionChecklist,
                        onDeleteHistory = vm::deleteHistoryItem,
                        onClearHistory = vm::clearHistory
                    )

                    else -> SettingsScreen(
                        state = state,
                        contentPadding = screenPadding,
                        hasLocation = hasLocation,
                        hasPhoneState = hasPhoneState,
                        hasNearbyWifi = hasNearbyWifi,
                        hasNotifications = hasNotifications,
                        onSetLanguage = vm::setLanguage,
                        onSetTheme = vm::setThemeMode,
                        onSetVisualEffects = vm::setVisualEffectsMode,
                        onSetUnit = vm::setSpeedUnit,
                        onSetDuration = vm::setTestDuration,
                        onSetThreads = vm::setParallelThreads,
                        onSaveCustomEndpoints = vm::saveCustomEndpoints,
                        onRequestPermissions = onRequestPermissions,
                        onCheckUpdate = { vm.checkForAppUpdate(manual = true) },
                        onShowMessage = showMessage
                    )
                }
            }
        }

        // SnackbarHost positioned cleanly above the floating nav pill (outside hazeSource)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = FloatingNavPillHeight + FloatingNavBottomMargin + 12.dp)
        ) { data ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = p.surfaceNested,
                contentColor = p.primaryText,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Snackbar(
                    snackbarData = data,
                    containerColor = p.surfaceNested,
                    contentColor = p.primaryText,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        // Floating Hybrid Liquid Glass bottom navigation pill (outside hazeSource)
        PulseBottomNavBar(
            items = navItems,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            hazeState = hazeState,
            performanceMode = hazePerformanceMode,
            isLiteGlass = isLiteGlass,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Solid matte post-test result summary overlay above everything (outside hazeSource)
        TestResultPopupOverlay(
            summary = state.popupSummary,
            language = state.settings.language,
            unit = state.settings.speedUnit,
            onDismiss = vm::dismissResultPopup
        )
    }
}

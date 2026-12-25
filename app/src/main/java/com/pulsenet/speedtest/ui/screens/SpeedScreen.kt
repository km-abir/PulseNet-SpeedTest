package com.pulsenet.speedtest.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsenet.speedtest.data.*
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.*
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.viewmodel.MainUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedScreen(
    state: MainUiState,
    rawServers: List<SpeedServer>,
    cacheBdixServers: List<SpeedServer>,
    contentPadding: PaddingValues,
    onSelectCategory: (SpeedCategory) -> Unit,
    onSelectServer: (SpeedServer) -> Unit,
    onEnableAutoServer: (SpeedCategory) -> Unit,
    onRefreshServers: () -> Unit,
    onStartOrStop: () -> Unit,
    onToggleUnit: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onDismissError: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    var showServerSheet by remember { mutableStateOf(false) }
    var showFastComTip by remember { mutableStateOf(false) }

    val isCellular = state.networkInfo.isCellular
    val cellular = state.networkInfo.cellular
    val effectiveCategory = if (isCellular) SpeedCategory.RAW_INTL else state.selectedCategory
    val activeDurationSec = if (isCellular && !state.settings.userOverrodeDuration) 5 else state.settings.testDurationSec

    val unit = state.settings.speedUnit
    val activeCategory = when {
        isCellular -> SpeedCategory.RAW_INTL
        effectiveCategory == SpeedCategory.AUTO && state.activeAutoStep == 2 -> SpeedCategory.CACHE_BDIX
        effectiveCategory == SpeedCategory.AUTO -> SpeedCategory.RAW_INTL
        else -> effectiveCategory
    }

    val activeServer = when (activeCategory) {
        SpeedCategory.CACHE_BDIX -> state.selectedCacheBdixServer
        else -> state.selectedRawServer
    }

    // For idle display on Auto mode (Wi-Fi), highlight the discovered local/ISP server or Raw server cleanly
    val primaryDisplayServer = when {
        isCellular -> state.selectedRawServer
        effectiveCategory == SpeedCategory.CACHE_BDIX -> state.selectedCacheBdixServer
        effectiveCategory == SpeedCategory.RAW_INTL -> state.selectedRawServer
        state.isTesting && state.activeAutoStep == 2 -> state.selectedCacheBdixServer
        state.isTesting && state.activeAutoStep == 1 -> state.selectedRawServer
        else -> state.selectedCacheBdixServer
    }
    val isPrimaryAuto = when {
        isCellular || effectiveCategory == SpeedCategory.RAW_INTL -> state.autoSelectRaw
        effectiveCategory == SpeedCategory.CACHE_BDIX -> state.autoSelectCache
        else -> state.autoSelectCache && state.autoSelectRaw
    }

    val displayedMbps = if (state.isTesting) {
        state.liveMbps
    } else {
        when (effectiveCategory) {
            SpeedCategory.CACHE_BDIX -> state.lastCacheBdixResult?.downloadMbps ?: 0.0
            else -> state.lastRawResult?.downloadMbps ?: if (isCellular) 0.0 else (state.lastCacheBdixResult?.downloadMbps ?: 0.0)
        }
    }

    val phaseText = when {
        state.isTesting && state.activeAutoStep == 1 -> s.autoStep1
        state.isTesting && state.activeAutoStep == 2 -> s.autoStep2
        state.phase == TestPhase.PING -> s.phasePing
        state.phase == TestPhase.DOWNLOAD -> s.phaseDownload
        state.phase == TestPhase.LOADED_PING -> s.phaseLoadedPing
        state.phase == TestPhase.UPLOAD -> s.phaseUpload
        state.phase == TestPhase.DONE -> s.phaseDone
        state.phase == TestPhase.ERROR -> s.phaseError
        else -> s.phaseReady
    }

    val shortGaugePhase = when (state.phase) {
        TestPhase.PING -> s.ping
        TestPhase.DOWNLOAD -> s.download
        TestPhase.LOADED_PING -> s.loadedPing
        TestPhase.UPLOAD -> s.upload
        TestPhase.DONE -> s.phaseDone
        TestPhase.ERROR -> s.phaseError
        else -> s.phaseReady
    }

    val idleModeCaption = when {
        isCellular -> if (cellular.shortGeneration.isNotBlank()) "${cellular.shortGeneration} · ${s.modeRaw}" else s.modeRaw
        effectiveCategory == SpeedCategory.AUTO -> "${s.modeAuto} · Raw + Cache"
        effectiveCategory == SpeedCategory.CACHE_BDIX -> s.modeCacheBdix
        else -> s.modeRaw
    }

    val shownResult = when (effectiveCategory) {
        SpeedCategory.CACHE_BDIX -> state.lastCacheBdixResult
        else -> state.lastRawResult ?: if (isCellular) null else state.lastCacheBdixResult
    }
    val dlVal = if (state.isTesting || state.phase == TestPhase.DONE) state.liveDownloadMbps else (shownResult?.downloadMbps ?: 0.0)
    val ulVal = if (state.isTesting || state.phase == TestPhase.DONE) state.liveUploadMbps else (shownResult?.uploadMbps ?: 0.0)
    val pingVal = if (state.isTesting || state.phase == TestPhase.DONE) state.livePingMs else (shownResult?.pingMs ?: -1.0)
    val jitterVal = if (state.isTesting || state.phase == TestPhase.DONE) state.liveJitterMs else (shownResult?.jitterMs ?: -1.0)
    val loadedVal = if (state.isTesting || state.phase == TestPhase.DONE) state.liveLoadedPingMs else (shownResult?.loadedPingMs ?: -1.0)
    val lossVal = if (state.isTesting || state.phase == TestPhase.DONE) state.livePacketLoss else (shownResult?.packetLossPercent ?: -1.0)
    val pingFailed = if (state.isTesting || state.phase == TestPhase.DONE) {
        state.livePingProbeFailed
    } else {
        shownResult?.pingProbeFailed == true || (shownResult != null && shownResult.pingMs <= 0.0)
    }
    val loadedFailed = if (state.isTesting || state.phase == TestPhase.DONE) {
        state.liveLoadedPingProbeFailed
    } else {
        shownResult?.loadedPingProbeFailed == true || (shownResult != null && shownResult.loadedPingMs <= 0.0)
    }
    val bloatText = when {
        state.isTesting -> "—"
        pingFailed || loadedFailed -> s.naLabel
        state.phase == TestPhase.DONE -> state.liveBufferbloatGrade.takeIf { it.isNotBlank() && it != "—" } ?: "—"
        shownResult != null -> shownResult.bufferbloatGrade.takeIf { it.isNotBlank() && it != "—" } ?: "—"
        else -> "—"
    }

    val modeOptions = remember(s) { listOf(s.modeAuto, s.modeRaw, s.modeCacheBdix) }
    val modeWeights = remember { listOf(0.68f, 1.04f, 1.58f) }
    val selectedModeIndex = SpeedCategory.entries.indexOf(state.selectedCategory).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        // Minimalist borderless top bar — solid background prevents any status bar collision
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PulseNet",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = p.primaryText,
                    maxLines = 1
                )

                // Subtle 1-tap unit capsule (Mbps / MB/s)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(p.surface)
                        .tactileClick(pressedScale = 0.93f, onClick = onToggleUnit)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = unit.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = p.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isCellular) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(p.surface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        PulseIcons.Cellular,
                        contentDescription = null,
                        tint = p.downloadAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = buildString {
                            append(s.mobileDataModePill)
                            if (cellular.networkGeneration != "—") append(" · ${cellular.networkGeneration}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${activeDurationSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = p.accent
                    )
                }
            } else {
                MinimalModeTabStrip(
                    options = modeOptions,
                    selectedIndex = selectedModeIndex,
                    enabled = !state.isTesting,
                    onSelect = { idx -> onSelectCategory(SpeedCategory.entries[idx]) },
                    modifier = Modifier.fillMaxWidth(),
                    weights = modeWeights
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = p.divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = contentPadding.calculateBottomPadding()
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Borderless Ookla-inspired Top Download / Upload Dual Readout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroSpeedMetric(
                    label = s.download,
                    value = if (dlVal > 0.0) formatNum(dlVal * unit.multiplierFromMbps) else "—",
                    unitLabel = unit.label,
                    icon = PulseIcons.ArrowDownCircle,
                    tint = p.downloadAccent,
                    active = state.phase == TestPhase.DOWNLOAD || dlVal > 0.0,
                    onClick = onToggleUnit,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(44.dp)
                        .background(p.divider)
                )

                HeroSpeedMetric(
                    label = s.upload,
                    value = if (ulVal > 0.0) formatNum(ulVal * unit.multiplierFromMbps) else "—",
                    unitLabel = unit.label,
                    icon = PulseIcons.ArrowUpCircle,
                    tint = p.accentSecondary,
                    active = state.phase == TestPhase.UPLOAD || ulVal > 0.0,
                    onClick = onToggleUnit,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Borderless symmetrical 5-column Latency · Loaded · Jitter · Loss · Bloat ribbon
            val pingStr = when {
                pingFailed -> s.naLabel
                pingVal.isFinite() && pingVal > 0.0 && pingVal < 1.0 -> "<1 ms"
                pingVal.isFinite() && pingVal >= 1.0 -> "${pingVal.roundToInt()} ms"
                else -> "—"
            }
            val loadedStr = when {
                loadedVal.isFinite() && loadedVal > 0.0 -> formatLatencyMs(loadedVal, s.naLabel)
                pingFailed || loadedFailed -> s.naLabel
                else -> "—"
            }
            val jitterStr = when {
                pingFailed -> s.naLabel
                pingVal.isFinite() && pingVal > 0.0 && jitterVal.isFinite() && jitterVal >= 0.0 ->
                    String.format(Locale.US, "%.1f ms", jitterVal)
                else -> "—"
            }
            val lossStr = when {
                pingFailed -> s.naLabel
                lossVal.isFinite() && lossVal >= 0.0 -> "${lossVal.roundToInt()}%"
                else -> "—"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.surface)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineTelemetryItem(
                    label = s.ping,
                    value = pingStr,
                    accent = if (!pingFailed && pingVal in 0.1..25.0) p.downloadAccent else p.primaryText,
                    modifier = Modifier.weight(1f)
                )
                InlineTelemetryItem(
                    label = s.loadedPing,
                    value = loadedStr,
                    modifier = Modifier.weight(1f)
                )
                InlineTelemetryItem(
                    label = s.jitter,
                    value = jitterStr,
                    modifier = Modifier.weight(1f)
                )
                InlineTelemetryItem(
                    label = s.packetLoss,
                    value = lossStr,
                    accent = if (!pingFailed && lossVal > 2.0) p.statusBad else p.primaryText,
                    modifier = Modifier.weight(1f)
                )
                InlineTelemetryItem(
                    label = s.bufferbloat,
                    value = bloatText,
                    accent = if (bloatText == "A+" || bloatText == "A") p.statusGood else p.primaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            // Compact non-blocking Cellular warning
            AnimatedVisibility(
                visible = isCellular && !state.isTesting,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.statusWarn.copy(alpha = 0.11f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusDot(p.statusWarn, 6.dp)
                    Text(
                        text = s.mobileDataWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Compact VPN warning
            AnimatedVisibility(
                visible = state.networkInfo.isVpnActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.statusWarn.copy(alpha = 0.11f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusDot(p.statusWarn, 6.dp)
                    Text(
                        text = s.vpnActiveWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.primaryText
                    )
                }
            }

            // Dismissible error capsule
            AnimatedVisibility(
                visible = state.errorMessage != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.statusBad.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.statusBad,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = s.dismiss,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.92f, onClick = onDismissError)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Full descriptive status pill cleanly above the gauge so text never crosses the arc
            AnimatedVisibility(
                visible = state.isTesting,
                enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 340f)) + fadeIn(tween(200)),
                exit = shrinkVertically() + fadeOut(tween(150))
            ) {
                val dotColor = when (state.phase) {
                    TestPhase.UPLOAD -> p.accentSecondary
                    TestPhase.PING, TestPhase.LOADED_PING -> p.accent
                    else -> p.downloadAccent
                }
                Row(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(p.surface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusDot(dotColor, 7.dp)
                    Text(
                        text = phaseText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Iconic Ookla × Apple morphing GO orb / calibrated Precision Speed Gauge + live waveform + progress + STOP
            OoklaAppleSpeedHero(
                isTesting = state.isTesting,
                mbps = displayedMbps,
                progress = state.progress,
                unit = unit,
                phase = state.phase,
                goLabel = s.btnGo,
                modeCaption = idleModeCaption,
                phaseText = shortGaugePhase,
                stopLabel = s.btnStop,
                downloadSamples = state.downloadSamples,
                uploadSamples = state.uploadSamples,
                onStartOrStop = onStartOrStop,
                onTapUnit = onToggleUnit
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 4-Icon Ookla-style real-world capability dot strip (Web · Gaming · Video · Calls)
            val hasStats = !state.isTesting && dlVal > 0.0
            AnimatedVisibility(
                visible = hasStats,
                enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 320f)) + fadeIn(tween(260)),
                exit = shrinkVertically() + fadeOut(tween(160))
            ) {
                CapabilityRatingStrip(
                    downloadMbps = dlVal,
                    uploadMbps = ulVal,
                    pingMs = if (pingFailed) -1.0 else pingVal,
                    jitterMs = if (pingFailed) -1.0 else jitterVal,
                    lossPct = if (pingFailed) -1.0 else lossVal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            // Symmetrical stacked ISP & Server card (full-width rows avoid truncation on narrow screens)
            MatteCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Top row: ISP & active link (tap to refresh network info)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .tactileClick(pressedScale = 0.98f, onClick = onRefreshNetwork)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceNested),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCellular) PulseIcons.Cellular else PulseIcons.Wifi,
                            contentDescription = null,
                            tint = p.downloadAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.networkInfo.ispName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = p.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (state.networkInfo.router.isWifiConnected) {
                                    append(state.networkInfo.router.band)
                                    if (state.networkInfo.router.currentChannel > 0) {
                                        append(" · Ch ${state.networkInfo.router.currentChannel}")
                                    }
                                } else if (isCellular) {
                                    if (cellular.networkGeneration != "—") append(cellular.networkGeneration)
                                    else append(state.networkInfo.connectionType)
                                    if (cellular.bandDisplay != "—" && cellular.bandDisplay != "Hidden by modem") {
                                        append(" · ${cellular.bandDisplay.substringBefore(" ")}")
                                    }
                                } else {
                                    append(state.networkInfo.publicIp)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = p.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = s.ispProvider,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.tertiaryText,
                        maxLines = 1
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = p.divider,
                    modifier = Modifier.padding(start = 46.dp, top = 8.dp, bottom = 8.dp)
                )

                // Bottom row: Active / Auto-selected Server (tap to open Server Picker sheet)
                val cityOnly = primaryDisplayServer.location
                    .substringBefore("·")
                    .substringBefore(",")
                    .trim()
                val serverSubtitle = when {
                    isPrimaryAuto && primaryDisplayServer.category == SpeedCategory.RAW_INTL &&
                        primaryDisplayServer.countryCode == "SG" -> {
                        if (primaryDisplayServer.measuredPingMs > 0) {
                            "Auto (Singapore Raw Intl) · ${primaryDisplayServer.measuredPingMs} ms"
                        } else {
                            "Auto (Singapore Raw Intl)"
                        }
                    }
                    isPrimaryAuto -> buildString {
                        append("Auto · ")
                        append(cityOnly)
                        if (primaryDisplayServer.measuredPingMs > 0) {
                            append(" · ${primaryDisplayServer.measuredPingMs} ms")
                        }
                    }
                    else -> buildString {
                        append(cityOnly)
                        if (primaryDisplayServer.measuredPingMs > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${primaryDisplayServer.measuredPingMs} ms")
                        }
                    }
                }
                val resolvedServerLabel = primaryDisplayServer.name
                    .ifBlank { primaryDisplayServer.sponsor }
                    .ifBlank { s.serversDiscovering }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .tactileClick(enabled = !state.isTesting, pressedScale = 0.98f) { showServerSheet = true }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceNested),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPrimaryAuto) PulseIcons.Bolt else PulseIcons.Server,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolvedServerLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = p.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = serverSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (primaryDisplayServer.measuredPingMs in 1..25) p.downloadAccent else p.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.isDiscoveringServers) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.8.dp,
                            color = p.accent
                        )
                    } else if (!state.isTesting) {
                        Icon(
                            imageVector = PulseIcons.ChevronRight,
                            contentDescription = s.changeServer,
                            tint = p.tertiaryText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Compact borderless Raw vs BDIX/Cache comparison (Wi-Fi only)
            if (!isCellular) {
                Spacer(modifier = Modifier.height(12.dp))
                val raw = state.lastRawResult
                val cache = state.lastCacheBdixResult
                MatteCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = s.rawVsCacheTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = p.primaryText
                            )
                            Icon(
                                imageVector = PulseIcons.Info,
                                contentDescription = "Info",
                                tint = if (showFastComTip) p.accent else p.tertiaryText,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .tactileClick(pressedScale = 0.88f) { showFastComTip = !showFastComTip }
                            )
                        }
                        if (raw != null && cache != null && raw.downloadMbps > 0.5) {
                            val mult = cache.downloadMbps / raw.downloadMbps
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(p.accentSubtle)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f×", mult),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = p.accent
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showFastComTip,
                        enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 340f)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceNested)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = s.fastComTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.secondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompareHalf(
                            title = s.intlRawTab,
                            mbps = raw?.downloadMbps,
                            pingMs = raw?.pingMs,
                            accent = p.accent,
                            unit = unit,
                            serverName = state.selectedRawServer.name,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(42.dp)
                                .background(p.divider)
                        )
                        CompareHalf(
                            title = s.localBdixTab,
                            mbps = cache?.downloadMbps,
                            pingMs = cache?.pingMs,
                            accent = p.downloadAccent,
                            unit = unit,
                            serverName = state.selectedCacheBdixServer.name,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showServerSheet) {
        ServerPickerBottomSheet(
            isCellular = isCellular,
            initialCategory = if (isCellular || effectiveCategory == SpeedCategory.RAW_INTL) {
                SpeedCategory.RAW_INTL
            } else {
                SpeedCategory.CACHE_BDIX
            },
            rawServers = rawServers,
            cacheBdixServers = cacheBdixServers,
            selectedRawServer = state.selectedRawServer,
            selectedCacheBdixServer = state.selectedCacheBdixServer,
            autoSelectRaw = state.autoSelectRaw,
            autoSelectCache = state.autoSelectCache,
            isDiscovering = state.isDiscoveringServers,
            onSelectServer = { srv ->
                onSelectServer(srv)
                showServerSheet = false
            },
            onEnableAuto = { cat ->
                onEnableAutoServer(cat)
                showServerSheet = false
            },
            onRefreshServers = onRefreshServers,
            onDismiss = { showServerSheet = false }
        )
    }
}

@Composable
private fun HeroSpeedMetric(
    label: String,
    value: String,
    unitLabel: String,
    icon: ImageVector,
    tint: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val valueColor by animateColorAsState(
        targetValue = if (active) p.primaryText else p.tertiaryText,
        animationSpec = tween(220, easing = PulseEaseOut),
        label = "hero_metric_color"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .tactileClick(pressedScale = 0.96f, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = p.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.labelSmall,
                color = p.tertiaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp, lineHeight = 36.sp),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InlineTelemetryItem(
    label: String,
    value: String,
    accent: Color = LocalPulsePalette.current.primaryText,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = p.tertiaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CapabilityRatingStrip(
    downloadMbps: Double,
    uploadMbps: Double,
    pingMs: Double,
    jitterMs: Double,
    lossPct: Double,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current

    val webDots = when {
        downloadMbps >= 40 && (pingMs <= 0 || pingMs <= 60) -> 5
        downloadMbps >= 20 -> 4
        downloadMbps >= 8 -> 3
        downloadMbps >= 3 -> 2
        else -> 1
    }
    val gameDots = when {
        pingMs <= 0 -> if (downloadMbps >= 20) 3 else 2
        pingMs <= 35 && jitterMs <= 8 && lossPct <= 0.5 -> 5
        pingMs <= 65 && jitterMs <= 18 && lossPct <= 1.5 -> 4
        pingMs <= 105 && lossPct <= 3.0 -> 3
        pingMs <= 160 -> 2
        else -> 1
    }
    val videoDots = when {
        downloadMbps >= 35 -> 5 // 4K HDR
        downloadMbps >= 16 -> 4 // 1440p
        downloadMbps >= 8 -> 3  // 1080p
        downloadMbps >= 4 -> 2  // 720p
        else -> 1
    }
    val callDots = when {
        uploadMbps >= 15 && (jitterMs < 0 || jitterMs <= 15) -> 5
        uploadMbps >= 8 -> 4
        uploadMbps >= 4 -> 3
        uploadMbps >= 1.5 -> 2
        else -> 1
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(p.surface)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CapabilityCell(PulseIcons.Globe, s.capWeb, webDots, Modifier.weight(1f))
        CapabilityCell(PulseIcons.Gamepad, s.capGaming, gameDots, Modifier.weight(1f))
        CapabilityCell(PulseIcons.Video, s.capVideo, videoDots, Modifier.weight(1f))
        CapabilityCell(PulseIcons.PhoneCall, s.capCalls, callDots, Modifier.weight(1f))
    }
}

@Composable
private fun CapabilityCell(
    icon: ImageVector,
    label: String,
    rating: Int,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val fillCol = when {
        rating >= 4 -> p.downloadAccent
        rating == 3 -> p.accent
        rating == 2 -> p.statusWarn
        else -> p.statusBad
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = p.secondaryText,
            modifier = Modifier.size(16.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 1..5) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (i <= rating) fillCol else p.surfaceNested)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = p.tertiaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompareHalf(
    title: String,
    mbps: Double?,
    pingMs: Double?,
    accent: Color,
    unit: SpeedUnit,
    serverName: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    Column(modifier = modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = p.tertiaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (mbps != null && mbps > 0) formatSpeedPair(mbps, unit) else "—",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (mbps != null && mbps > 0) accent else p.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (mbps != null && mbps > 0) {
            Spacer(modifier = Modifier.height(2.dp))
            val pingTxt = if (pingMs != null && pingMs > 0.0) formatLatencyMs(pingMs, s.naLabel) else s.naLabel
            Text(
                text = "${formatNum(mbps * 0.125)} MB/s · $pingTxt",
                style = MaterialTheme.typography.labelSmall,
                color = p.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!serverName.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = serverName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = p.tertiaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerPickerBottomSheet(
    isCellular: Boolean,
    initialCategory: SpeedCategory,
    rawServers: List<SpeedServer>,
    cacheBdixServers: List<SpeedServer>,
    selectedRawServer: SpeedServer,
    selectedCacheBdixServer: SpeedServer,
    autoSelectRaw: Boolean,
    autoSelectCache: Boolean,
    isDiscovering: Boolean,
    onSelectServer: (SpeedServer) -> Unit,
    onEnableAuto: (SpeedCategory) -> Unit,
    onRefreshServers: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    var activeTab by remember(initialCategory, isCellular) {
        mutableStateOf(if (isCellular) SpeedCategory.RAW_INTL else initialCategory)
    }
    var searchQuery by remember { mutableStateOf("") }

    val serversForTab = if (activeTab == SpeedCategory.CACHE_BDIX) cacheBdixServers else rawServers
    val activeSelected = if (activeTab == SpeedCategory.CACHE_BDIX) selectedCacheBdixServer else selectedRawServer
    val isAutoActive = if (activeTab == SpeedCategory.CACHE_BDIX) autoSelectCache else autoSelectRaw

    val filteredServers = remember(serversForTab, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) serversForTab
        else serversForTab.filter { srv ->
            srv.name.lowercase(Locale.US).contains(q) ||
                srv.sponsor.lowercase(Locale.US).contains(q) ||
                srv.location.lowercase(Locale.US).contains(q) ||
                srv.region.lowercase(Locale.US).contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = p.surface,
        contentColor = p.primaryText,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(p.tertiaryText.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.selectServerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.primaryText
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(p.surfaceNested)
                        .tactileClick(enabled = !isDiscovering, pressedScale = 0.9f, onClick = onRefreshServers),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDiscovering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = p.accent
                        )
                    } else {
                        Icon(
                            imageVector = PulseIcons.Refresh,
                            contentDescription = "Refresh",
                            tint = p.primaryText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (!isCellular) {
                Spacer(modifier = Modifier.height(12.dp))
                val tabOptions = remember(s) { listOf(s.localBdixTab, s.intlRawTab) }
                PulseSegmentedBar(
                    options = tabOptions,
                    selectedIndex = if (activeTab == SpeedCategory.CACHE_BDIX) 0 else 1,
                    onSelect = { idx ->
                        activeTab = if (idx == 0) SpeedCategory.CACHE_BDIX else SpeedCategory.RAW_INTL
                        searchQuery = ""
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Borderless Apple-style Search capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(p.surfaceNested)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = PulseIcons.Search,
                    contentDescription = null,
                    tint = p.tertiaryText,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = s.searchServersPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.tertiaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.primaryText),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = PulseIcons.Close,
                        contentDescription = "Clear",
                        tint = p.secondaryText,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .tactileClick(pressedScale = 0.85f) { searchQuery = "" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pinned Auto — Best Server row
            if (searchQuery.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isAutoActive) p.accentSubtle else p.surfaceNested)
                        .tactileClick(pressedScale = 0.98f) { onEnableAuto(activeTab) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isAutoActive) p.accent else p.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = PulseIcons.Bolt,
                            contentDescription = null,
                            tint = if (isAutoActive) p.onAccent else p.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.autoBestServer,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = p.primaryText
                        )
                        val autoSubtitle = if (activeTab == SpeedCategory.RAW_INTL) {
                            if (isAutoActive && activeSelected.measuredPingMs > 0) {
                                if (activeSelected.countryCode == "SG") {
                                    "Auto (Singapore Raw Intl) · ${activeSelected.sponsor.ifBlank { activeSelected.name }} · ${activeSelected.measuredPingMs} ms"
                                } else {
                                    "${s.autoRawFallbackTag} · ${activeSelected.name} · ${activeSelected.measuredPingMs} ms"
                                }
                            } else {
                                s.autoRawServerDesc
                            }
                        } else {
                            if (isAutoActive && activeSelected.measuredPingMs > 0) {
                                "${activeSelected.name} · ${activeSelected.measuredPingMs} ms"
                            } else {
                                s.autoBestServerDesc
                            }
                        }
                        Text(
                            text = autoSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAutoActive) {
                        Icon(
                            imageVector = PulseIcons.Check,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Live benchmarked server list
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                if (filteredServers.isEmpty()) {
                    item(key = "empty_servers", contentType = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.noServersFound,
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.tertiaryText
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredServers,
                        key = { it.id },
                        contentType = { "server_row" }
                    ) { srv ->
                        val isSelected = !isAutoActive && srv.id == activeSelected.id
                        val isCurrentlyUsed = srv.id == activeSelected.id
                        val pingMs = srv.measuredPingMs
                        val pingColor = when {
                            pingMs <= 0 -> p.tertiaryText
                            pingMs <= 25 -> p.downloadAccent
                            pingMs <= 80 -> p.accent
                            else -> p.statusWarn
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) p.accentSubtle else Color.Transparent)
                                .tactileClick(pressedScale = 0.98f) { onSelectServer(srv) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = srv.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isCurrentlyUsed) FontWeight.Bold else FontWeight.Medium,
                                        color = p.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (srv.isIspMatch) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(p.downloadAccent.copy(alpha = 0.16f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = s.yourIspBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = p.downloadAccent
                                            )
                                        }
                                    } else if (srv.isCustom) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(p.accentSubtle)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = s.catCustom,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = p.accent
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(srv.location)
                                        if (srv.category == SpeedCategory.CACHE_BDIX &&
                                            srv.region.isNotBlank() &&
                                            !srv.location.contains(srv.region, ignoreCase = true)
                                        ) {
                                            append(" · ${srv.region}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (pingMs > 0) "$pingMs ms" else "—",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pingColor
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = PulseIcons.Check,
                                        contentDescription = null,
                                        tint = p.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "custom_hint", contentType = "footer") {
                    Text(
                        text = s.customUrlHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.tertiaryText,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                }
            }
        }
    }
}

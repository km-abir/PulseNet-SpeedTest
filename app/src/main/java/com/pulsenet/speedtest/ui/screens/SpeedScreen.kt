package com.pulsenet.speedtest.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.data.*
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.*
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.viewmodel.MainUiState
import java.util.Locale

@Composable
fun SpeedScreen(
    state: MainUiState,
    rawServers: List<SpeedServer>,
    cacheBdixServers: List<SpeedServer>,
    contentPadding: PaddingValues,
    onSelectCategory: (SpeedCategory) -> Unit,
    onSelectServer: (SpeedServer) -> Unit,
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

    val gaugeBadge = when (state.phase) {
        TestPhase.DOWNLOAD -> s.download
        TestPhase.UPLOAD -> s.upload
        TestPhase.PING -> s.ping
        TestPhase.LOADED_PING -> s.loadedPing
        else -> when {
            isCellular -> if (cellular.shortGeneration.isNotBlank()) "${cellular.shortGeneration} · ${s.modeRaw}" else s.modeRaw
            activeCategory == SpeedCategory.CACHE_BDIX -> s.modeCacheBdix
            else -> if (effectiveCategory == SpeedCategory.AUTO) s.modeAuto else s.modeRaw
        }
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
    val selectedModeIndex = SpeedCategory.entries.indexOf(state.selectedCategory).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed, opaque top header so status bar and mode controls never bleed over scrolled gauge or GO button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = s.appTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = p.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (isCellular) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surface)
                        .border(BorderStroke(1.dp, p.border), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(PulseIcons.Cellular, contentDescription = null, tint = p.accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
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
                }
            } else {
                PulseSegmentedBar(
                    options = modeOptions,
                    selectedIndex = selectedModeIndex,
                    enabled = !state.isTesting,
                    onSelect = { idx -> onSelectCategory(SpeedCategory.entries[idx]) }
                )
            }
        }
        HorizontalDivider(color = p.divider.copy(alpha = 0.55f))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding()
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Non-blocking Mobile Data usage warning banner before starting a test
            AnimatedVisibility(visible = isCellular && !state.isTesting, enter = fadeIn(), exit = fadeOut()) {
                MatteCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusDot(p.statusWarn, 7.dp)
                        Text(
                            text = s.mobileDataWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.surfaceNested)
                                .border(BorderStroke(1.dp, p.border), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${activeDurationSec}s",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = p.secondaryText
                            )
                        }
                    }
                }
            }

            // VPN warning banner if active
            AnimatedVisibility(visible = state.networkInfo.isVpnActive, enter = fadeIn(), exit = fadeOut()) {
            MatteCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusDot(p.statusWarn, 7.dp)
                    Text(
                        text = s.vpnActiveWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.primaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // High-precision flat matte radial gauge
        PrecisionSpeedGauge(
            mbps = displayedMbps,
            unit = unit,
            phaseLabel = gaugeBadge,
            phase = state.phase,
            onTapUnit = onToggleUnit
        )

        Text(
            text = phaseText,
            style = MaterialTheme.typography.bodySmall,
            color = p.secondaryText
        )

        AnimatedVisibility(visible = state.isTesting) {
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .padding(top = 6.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = p.accent,
                trackColor = p.surfaceNested
            )
        }

        if (state.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            MatteCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.statusBad,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError) {
                        Text(s.dismiss, color = p.primaryText)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Flat solid matte GO / STOP button
        PulseActionButton(
            label = if (state.isTesting) s.btnStop else s.btnGo,
            isTesting = state.isTesting,
            icon = if (state.isTesting) PulseIcons.Stop else PulseIcons.Play,
            onClick = onStartOrStop
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Compact 4-Metric Telemetry Card
        MatteCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatCell(
                    label = s.download,
                    value = if (dlVal > 0) formatNum(dlVal * unit.multiplierFromMbps) else "—",
                    unit = unit.label,
                    valueColor = if (dlVal > 0) p.accent else p.primaryText,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    label = s.upload,
                    value = if (ulVal > 0) formatNum(ulVal * unit.multiplierFromMbps) else "—",
                    unit = unit.label,
                    valueColor = p.primaryText,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    label = s.ping,
                    value = when {
                        pingFailed -> s.naLabel
                        pingVal > 0.0 && pingVal < 1.0 -> "<1"
                        pingVal >= 1.0 -> String.format(Locale.US, "%.0f", pingVal)
                        else -> "—"
                    },
                    unit = if (pingFailed) "" else "ms",
                    valueColor = p.primaryText,
                    modifier = Modifier.weight(1f)
                )
                StatCell(
                    label = s.jitter,
                    value = when {
                        pingFailed -> s.naLabel
                        pingVal > 0.0 && jitterVal >= 0.0 -> String.format(Locale.US, "%.1f", jitterVal)
                        else -> "—"
                    },
                    unit = if (pingFailed) "" else "ms",
                    valueColor = p.primaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = p.divider)
            Spacer(modifier = Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val loadedText = when {
                    loadedVal > 0.0 -> formatLatencyMs(loadedVal, s.naLabel)
                    pingFailed || loadedFailed -> s.naLabel
                    else -> "—"
                }
                val lossText = when {
                    pingFailed -> s.probeBlockedLabel
                    lossVal >= 0.0 -> String.format(Locale.US, "%.0f%%", lossVal)
                    else -> "—"
                }
                Text("${s.loadedPing}: $loadedText", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                Text("${s.bufferbloat}: $bloatText", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                Text("${s.packetLoss}: $lossText", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ISP Provider & Test Server Card
        MatteCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileClick(pressedScale = 0.985f, onClick = onRefreshNetwork),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.surfaceNested)
                            .border(BorderStroke(1.dp, p.border), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCellular) PulseIcons.Cellular else PulseIcons.Wifi,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.ispProvider.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                        Text(
                            text = state.networkInfo.ispName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(state.networkInfo.publicIp)
                                if (state.networkInfo.router.isWifiConnected) {
                                    append(" · ${state.networkInfo.router.band}")
                                    if (state.networkInfo.router.currentChannel > 0) append(" Ch ${state.networkInfo.router.currentChannel}")
                                } else if (isCellular) {
                                    if (cellular.networkGeneration != "—") append(" · ${cellular.networkGeneration}")
                                    else append(" · ${state.networkInfo.connectionType}")
                                    if (cellular.bandDisplay != "—" && cellular.bandDisplay != "Hidden by modem") {
                                        append(" · ${cellular.bandDisplay}")
                                    }
                                } else {
                                    append(" · ${state.networkInfo.connectionType}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(PulseIcons.Refresh, contentDescription = "Refresh", tint = p.secondaryText, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = p.divider)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileClick(enabled = !state.isTesting, pressedScale = 0.985f) { showServerSheet = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.surfaceNested)
                            .border(BorderStroke(1.dp, p.border), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(PulseIcons.Globe, contentDescription = null, tint = p.accentSecondary, modifier = Modifier.size(18.dp))
                    }
                    AnimatedContent(
                        targetState = if (!isCellular && effectiveCategory == SpeedCategory.AUTO) {
                            "auto_${state.selectedRawServer.id}"
                        } else {
                            "${effectiveCategory.name}_${activeServer.id}"
                        },
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 4 })
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "server_card_transition",
                        modifier = Modifier.weight(1f)
                    ) { _ ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(s.testServer.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                            Text(
                                text = if (!isCellular && effectiveCategory == SpeedCategory.AUTO) {
                                    "${state.selectedRawServer.name}  +  ${s.modeCacheBdix}"
                                } else activeServer.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = p.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeServer.location,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = s.changeServer,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accent
                )
            }
        }

        // Live Throughput Sparkline
        AnimatedVisibility(visible = state.downloadSamples.isNotEmpty() || state.uploadSamples.isNotEmpty()) {
            MatteCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.liveThroughput, style = MaterialTheme.typography.labelMedium, color = p.secondaryText)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusDot(p.accent, 6.dp)
                            Text(s.download, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusDot(p.accentSecondary, 6.dp)
                            Text(s.upload, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SpeedSparkline(
                    downloadSamples = state.downloadSamples,
                    uploadSamples = state.uploadSamples,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                )
            }
        }

        // Compact Raw vs Cache / BDIX card (hidden on Cellular because BD mobile carriers do not run ISP BDIX/Cache)
        if (!isCellular) {
            Spacer(modifier = Modifier.height(12.dp))
            val raw = state.lastRawResult
            val cache = state.lastCacheBdixResult
            MatteCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(16.dp)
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
                                .size(18.dp)
                                .clip(CircleShape)
                                .tactileClick(pressedScale = 0.9f) { showFastComTip = !showFastComTip }
                        )
                    }
                    if (raw != null && cache != null && raw.downloadMbps > 0.5) {
                        val mult = cache.downloadMbps / raw.downloadMbps
                        Text(
                            text = String.format(Locale.US, "%.1f× Boost", mult),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = p.accent
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showFastComTip,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.surfaceNested)
                            .border(BorderStroke(1.dp, p.border), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = s.fastComTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.secondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CompareHalf(s.modeRaw, raw?.downloadMbps, raw?.pingMs, unit, Modifier.weight(1f))
                    CompareHalf(s.modeCacheBdix, cache?.downloadMbps, cache?.pingMs, unit, Modifier.weight(1f))
                }
            }
        }
        }
    }

    if (showServerSheet) {
        val list = if (!isCellular && effectiveCategory == SpeedCategory.CACHE_BDIX) cacheBdixServers else rawServers
        AlertDialog(
            onDismissRequest = { showServerSheet = false },
            containerColor = p.surface,
            tonalElevation = 0.dp,
            title = { Text(s.selectServerTitle, color = p.primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { srv ->
                        val selected = srv.id == activeServer.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) p.accent else p.surfaceNested)
                                .border(BorderStroke(1.dp, if (selected) p.accent else p.border), RoundedCornerShape(12.dp))
                                .tactileClick(pressedScale = 0.97f) {
                                    onSelectServer(srv)
                                    showServerSheet = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = srv.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) p.onAccent else p.primaryText
                                )
                                Text(
                                    text = srv.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) p.onAccent.copy(alpha = 0.8f) else p.secondaryText
                                )
                            }
                            if (selected) {
                                Icon(PulseIcons.Check, contentDescription = null, tint = p.onAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(s.customUrlHint, style = MaterialTheme.typography.bodySmall, color = p.tertiaryText)
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerSheet = false }) {
                    Text(s.close, color = p.accent)
                }
            }
        )
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1)
        if (unit.isNotBlank()) {
            Text(unit, style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
        }
    }
}

@Composable
private fun CompareHalf(title: String, mbps: Double?, pingMs: Double?, unit: SpeedUnit, modifier: Modifier = Modifier) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = if (mbps != null && mbps > 0) formatSpeedPair(mbps, unit) else "—",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = p.primaryText
        )
        if (mbps != null && mbps > 0) {
            val pingTxt = if (pingMs != null && pingMs > 0.0) formatLatencyMs(pingMs, s.naLabel) else s.naLabel
            Text(
                text = "${formatNum(mbps * 0.125)} MB/s · $pingTxt",
                style = MaterialTheme.typography.labelSmall,
                color = p.secondaryText
            )
        }
    }
}

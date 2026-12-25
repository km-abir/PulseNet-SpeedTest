package com.pulsenet.speedtest.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.data.CellularInfo
import com.pulsenet.speedtest.data.GameCacheResult
import com.pulsenet.speedtest.data.GameCacheStatus
import com.pulsenet.speedtest.data.NatStatus
import com.pulsenet.speedtest.data.PrivateDnsMode
import com.pulsenet.speedtest.data.PulseCatalog
import com.pulsenet.speedtest.data.SignalQuality
import com.pulsenet.speedtest.data.SsidStatus
import com.pulsenet.speedtest.data.formatLatencyMs
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.*
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.viewmodel.MainUiState
import java.util.Locale

@Composable
fun QualityScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    onRefreshNetwork: () -> Unit,
    onRefreshCellular: () -> Unit,
    onScanWifiChannels: () -> Unit,
    onRunDnsBenchmark: () -> Unit,
    onToggleUptime: () -> Unit,
    onCheckBdixNodes: () -> Unit,
    onCheckGameCaches: () -> Unit,
    onRequestPermissions: () -> Unit,
    onDisposeProbes: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val isBn = state.settings.language == AppLanguage.BN
    val score = state.qualityBreakdown
    val net = state.networkInfo
    val router = net.router
    val cellular = net.cellular
    val isCellular = net.isCellular
    var showGigabitGuide by remember { mutableStateOf(false) }
    var telemetryExpanded by remember { mutableStateOf(false) }
    var cellularCollapsedOnWifi by remember { mutableStateOf(false) }
    var gameCacheExpanded by remember { mutableStateOf(true) }
    var expandedGameId by remember { mutableStateOf<String?>(null) }
    var bdixExpanded by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onDisposeProbes() }
    }

    val openLocationSettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
    }

    val verdict = when {
        score.overallScore == 0 -> s.runSpeedToScore
        score.overallScore >= 88 -> s.verdictExcellent
        score.overallScore >= 74 -> s.verdictGood
        score.overallScore >= 58 -> s.verdictAverage
        score.overallScore >= 42 -> s.verdictWeak
        else -> s.verdictPoor
    }

    val privateDnsText = when (net.privateDnsMode) {
        PrivateDnsMode.OFF -> s.privateDnsOff
        PrivateDnsMode.AUTOMATIC -> s.privateDnsAuto
        PrivateDnsMode.CUSTOM -> "${s.privateDnsCustomPrefix}${net.privateDnsHost.ifBlank { "Custom" }}"
        PrivateDnsMode.UNSUPPORTED -> s.privateDnsUnsupported
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed opaque top bar with statusBarsPadding() so scrolled cards never collide with clock/battery icons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.qualityTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (isCellular) s.cellularCardSubtitle else s.qualitySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onRefreshNetwork) {
                    if (state.isRefreshingNetwork) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = p.accent)
                    } else {
                        Icon(PulseIcons.Refresh, contentDescription = "Refresh", tint = p.primaryText, modifier = Modifier.size(20.dp))
                    }
                }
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
                    top = 12.dp,
                    bottom = contentPadding.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // 1. OVERALL ISP QUALITY SCORECARD (Always visible)
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.overallGrade, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (score.overallScore > 0) "${score.overallScore} / 100" else s.notScoredYet,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(verdict, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = score.grade,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.onAccent
                    )
                }
            }

            if (score.overallScore > 0) {
                val bottleneckText = if (isBn) score.bottleneckBn else score.bottleneckEn
                if (bottleneckText.isNotBlank()) {
                    val minMeasured = listOfNotNull(
                        score.rawScore,
                        score.videoCallScore,
                        score.gamingScore.takeIf { score.gamingMeasured },
                        score.routerScore.takeIf { !isCellular },
                        score.openWebScore
                    ).minOrNull() ?: score.overallScore
                    val dotColor = when {
                        score.overallScore >= 95 && score.gamingMeasured -> p.statusGood
                        minMeasured < 50 -> p.statusBad
                        else -> p.statusWarn
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.surfaceNested)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusDot(dotColor, 7.dp)
                        Text(
                            text = bottleneckText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = p.primaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ScoreRow(s.scoreRawBw, score.rawScore)
                ScoreRow(s.scoreGaming, score.gamingScore, measured = score.gamingMeasured, naLabel = s.naLabel)
                ScoreRow(s.scoreVideoCall, score.videoCallScore)
                if (!isCellular) {
                    ScoreRow(s.scoreRouter, score.routerScore)
                }
                ScoreRow(s.scoreOpenWeb, score.openWebScore)
            }
        }

        // 2A. CELLULAR NETWORK & TOWER INFO (Prominent right below ISP Score when on Mobile Data)
        if (isCellular) {
            CellularNetworkTowerCard(
                cellular = cellular,
                isRefreshing = state.isRefreshingCellular,
                onRefresh = onRefreshCellular,
                onRequestPermissions = onRequestPermissions,
                onOpenLocationSettings = openLocationSettings
            )
        }

        // 2B. WI-FI ROUTER QUALITY & CHANNEL ANALYZER (Shown on Wi-Fi / non-cellular; unchanged on Wi-Fi)
        if (!isCellular) {
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.routerTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                    Text(s.routerSubtitle, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                PulseChip(
                    text = if (state.isScanningChannels) s.scanning else s.scanChannels,
                    selected = true,
                    onClick = onScanWifiChannels
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!router.isWifiConnected) {
                Text(s.wifiRequiredNote, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RouterHighlightTile(
                        label = s.routerScore,
                        value = "${router.routerQualityScore}/100",
                        sub = router.routerGrade,
                        accent = if (router.routerQualityScore >= 75) p.statusGood else p.statusWarn,
                        modifier = Modifier.weight(1f)
                    )
                    RouterHighlightTile(
                        label = s.currentChannel,
                        value = if (router.currentChannel > 0) "Ch ${router.currentChannel}" else "—",
                        sub = if (router.frequencyMhz > 0) "${router.frequencyMhz} MHz" else router.band,
                        accent = p.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    RouterHighlightTile(
                        label = s.preferredChannel,
                        value = if (router.recommendedChannel > 0) "Ch ${router.recommendedChannel}" else "—",
                        sub = router.band,
                        accent = p.statusGood,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (router.scanAvailable && router.channelUsages.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.channelCongestion} (${router.band})",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.secondaryText
                        )
                        Text(
                            text = "${s.nearbyNetworks}: ${router.nearbyTotalCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.tertiaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ChannelCongestionChart(channels = router.channelUsages)
                    Spacer(modifier = Modifier.height(8.dp))
                    val tip = when {
                        router.band == "2.4 GHz" -> s.switchTo5GhzTip
                        router.sameChannelOverlap >= 2 && router.recommendedChannel != router.currentChannel ->
                            "${s.channelCrowdedTip} (Ch ${router.recommendedChannel})"
                        else -> s.channelCleanTip
                    }
                    Text(tip, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                } else if (router.locationPermissionGranted && !router.locationServicesEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.statusWarn.copy(alpha = 0.11f))
                            .tactileClick(pressedScale = 0.985f, onClick = openLocationSettings)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusDot(p.statusWarn, 7.dp)
                        Text(
                            text = s.locationOffChannelsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(PulseIcons.ChevronRight, contentDescription = null, tint = p.statusWarn, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Text(s.grantLocationForChannels, style = MaterialTheme.typography.bodySmall, color = p.tertiaryText)
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))

                // Wi-Fi SSID row with tappable Location Settings action when GPS toggle is OFF
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wi-Fi SSID", style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                    Spacer(modifier = Modifier.width(12.dp))
                    if (router.ssidStatus == SsidStatus.LOCATION_SERVICES_OFF) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.statusWarn.copy(alpha = 0.16f))
                                .tactileClick(pressedScale = 0.96f, onClick = openLocationSettings)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = s.enableLocationToggle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = p.statusWarn
                            )
                        }
                    } else {
                        Text(
                            text = router.ssid,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = p.primaryText
                        )
                    }
                }

                DetailRow(s.wifiBand, "${router.band} · ${router.standard}")
                DetailRow(s.linkSpeed, "${router.linkSpeedMbps} Mbps (Rx ${router.rxLinkSpeedMbps})")
                DetailRow(s.signalStrength, "${router.rssiDbm} dBm (${router.signalPercent}%)")
                DetailRow(s.channelWidth, "${router.channelWidthMhz} MHz")
                DetailRow(
                    s.routerPing,
                    if (router.gatewayPingMs >= 0) String.format(Locale.US, "%.1f ms", router.gatewayPingMs) else "—"
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceNested)
                        .tactileClick(pressedScale = 0.985f) { showGigabitGuide = !showGigabitGuide }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusDot(if (router.isGigabitReady) p.statusGood else p.statusWarn, 8.dp)
                        Text(
                            text = if (router.isGigabitReady) s.gigabitReady else s.gigabitNotReady,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = p.primaryText
                        )
                    }
                    Icon(
                        imageVector = PulseIcons.ChevronDown,
                        contentDescription = null,
                        tint = p.secondaryText,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = if (showGigabitGuide) 180f else 0f }
                    )
                }

                if (showGigabitGuide) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = s.gigabitGuideTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val hwTips = if (isBn) PulseCatalog.gigabitHardwareTipsBn else PulseCatalog.gigabitHardwareTipsEn
                    hwTips.forEach { (title, body) ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text("• $title", style = MaterialTheme.typography.labelMedium, color = p.primaryText)
                            Text(body, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                        }
                    }
                }
            }
        }
        }

        // 3. LIVE UPTIME & STABILITY MONITOR
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.uptimeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                    Text("${s.uptimeSubtitle} (${state.settings.uptimeHost})", style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                PulseChip(
                    text = if (state.isMonitoringUptime) s.stopMonitor else s.startMonitor,
                    selected = true,
                    onClick = onToggleUptime
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val stats = state.uptimeStats
            if (stats.points.isNotEmpty()) {
                LatencyBarsChart(
                    latenciesMs = stats.points.map { it.latencyMs },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SmallStat(s.uptimePct, String.format(Locale.US, "%.1f%%", stats.uptimePercent))
                    SmallStat(s.avgMs, String.format(Locale.US, "%.0f ms", stats.avgMs))
                    SmallStat(s.p95Ms, String.format(Locale.US, "%.0f ms", stats.p95Ms))
                    SmallStat(s.jitter, String.format(Locale.US, "%.1f ms", stats.jitterMs))
                    SmallStat(s.drops, "${stats.disconnectCount}")
                }
            } else {
                Text(s.uptimeHint, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
            }
        }

        // 4. DNS BENCHMARK
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.dnsBenchTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                PulseChip(
                    text = if (state.isBenchmarkingDns) "…" else s.testDns,
                    selected = true,
                    onClick = { if (!state.isBenchmarkingDns) onRunDnsBenchmark() }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (state.dnsBenchmarks.isEmpty()) {
                Text(s.dnsBenchHint, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
            } else {
                state.dnsBenchmarks.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("#${idx + 1}  ${item.name}", style = MaterialTheme.typography.titleSmall, color = p.primaryText)
                            Text(item.endpoint, style = MaterialTheme.typography.bodySmall, color = p.tertiaryText)
                        }
                        Text(
                            text = if (item.success) String.format(Locale.US, "%.0f ms", item.avgMs) else "Failed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!item.success) p.statusBad else if (idx == 0) p.statusGood else p.primaryText
                        )
                    }
                }
            }
        }

        // 5. COLLAPSIBLE: ISP & NETWORK TELEMETRY (CGNAT, IPv6, Proxy, Private DNS, DoH)
        CollapsibleMatteCard(
            title = s.networkDetailsTitle,
            summary = "${net.ispName} · ${net.connectionType} · ${if (net.hasIpv6) "IPv6" else "IPv4"}",
            expanded = telemetryExpanded,
            onToggle = { telemetryExpanded = !telemetryExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            DetailRow(s.ispProvider, net.ispName)
            DetailRow(s.publicIp, net.publicIp)
            DetailRow(s.asn, net.asn)
            DetailRow(s.location, if (net.city != "—") "${net.city}, ${net.country}" else "—")
            DetailRow(s.connection, net.connectionType)
            DetailRow(
                s.natStatus,
                when (net.natStatus) {
                    NatStatus.CGNAT_SHARED -> s.natCgnat
                    NatStatus.BEHIND_ROUTER_NAT -> s.natRouter
                    NatStatus.DIRECT_PUBLIC_IP -> s.natRealIp
                    NatStatus.UNKNOWN -> "—"
                }
            )
            DetailRow(s.ipv6Support, if (net.hasIpv6) s.supported else s.ipv4Only)
            DetailRow(
                s.proxyStatus,
                if (net.isProxyActive) "${s.proxyDetected} (${net.proxyAddress})" else s.proxyNone
            )
            DetailRow(s.systemDns, if (net.dnsServers.isNotEmpty()) net.dnsServers.joinToString(", ") else "—")
            DetailRow(s.privateDnsLabel, privateDnsText)
            DetailRow(
                s.dohStatusLabel,
                when (net.dohReachable) {
                    true -> s.dohWorking
                    false -> s.dohBlocked
                    null -> "—"
                }
            )
            DetailRow(s.localIpGateway, "${net.localIp} / ${net.gateway}")
        }

        // Optional collapsed Cellular Tower card while on Wi-Fi so users can still inspect standby SIM/radio
        if (!isCellular && cellular.isAvailable) {
            val cellSummary = buildString {
                if (cellular.carrierName != "—") append(cellular.carrierName) else append(s.cellularCardSubtitle)
                if (cellular.networkGeneration != "—") append(" · ${cellular.networkGeneration}")
                if (cellular.primarySignalDbm != null) append(" · ${cellular.primarySignalDbm} dBm")
            }
            CollapsibleMatteCard(
                title = s.cellularCardTitle,
                summary = cellSummary,
                expanded = cellularCollapsedOnWifi,
                onToggle = { cellularCollapsedOnWifi = !cellularCollapsedOnWifi },
                modifier = Modifier.fillMaxWidth(),
                trailingAction = {
                    PulseChip(
                        text = if (state.isRefreshingCellular) "…" else s.cellularRefreshBtn,
                        selected = true,
                        onClick = {
                            cellularCollapsedOnWifi = true
                            if (!state.isRefreshingCellular) onRefreshCellular()
                        }
                    )
                }
            ) {
                CellularCardBody(
                    cellular = cellular,
                    onRequestPermissions = onRequestPermissions,
                    onOpenLocationSettings = openLocationSettings
                )
            }
        }

        // 6 & 7: BANGLADESH GAME CACHE CHECK + BDIX / FTP NODES (Hidden & skipped on Mobile Data)
        if (!isCellular) {
            val activeCaches = state.gameCacheResults.count { it.status == GameCacheStatus.CACHE_ACTIVE }
            val checkedCaches = state.gameCacheResults.count {
                it.status != GameCacheStatus.UNTESTED && it.status != GameCacheStatus.CHECKING
            }
            CollapsibleMatteCard(
                title = s.gameCacheTitle,
                summary = if (checkedCaches > 0) "$activeCaches/${state.gameCacheResults.size} ${s.gameCacheActive}" else s.gameCacheSubtitle,
                expanded = gameCacheExpanded,
                onToggle = { gameCacheExpanded = !gameCacheExpanded },
                modifier = Modifier.fillMaxWidth(),
                trailingAction = {
                    PulseChip(
                        text = if (state.isCheckingGameCache) "…" else s.gameCacheCheckBtn,
                        selected = true,
                        onClick = {
                            gameCacheExpanded = true
                            if (!state.isCheckingGameCache) onCheckGameCaches()
                        }
                    )
                }
            ) {
                if (net.privateDnsMode == PrivateDnsMode.CUSTOM) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.statusWarn.copy(alpha = 0.11f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusDot(p.statusWarn, 7.dp)
                        Text(
                            text = s.privateDnsGameCacheWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.primaryText
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.gameCacheResults.forEach { res ->
                        GameCachePlatformRow(
                            result = res,
                            expanded = expandedGameId == res.target.id,
                            onToggle = {
                                expandedGameId = if (expandedGameId == res.target.id) null else res.target.id
                            }
                        )
                    }
                }
            }

            // 7. COLLAPSIBLE: BDIX, CACHE (GGC / FNA) & FTP NODES
            CollapsibleMatteCard(
                title = s.bdixNodesTitle,
                summary = "${state.bdixNodes.size} ${s.nodesCountSuffix} · ${s.tapToExpand}",
                expanded = bdixExpanded,
                onToggle = { bdixExpanded = !bdixExpanded },
                modifier = Modifier.fillMaxWidth(),
                trailingAction = {
                    PulseChip(
                        text = if (state.isCheckingBdixNodes) "…" else s.pingAll,
                        selected = true,
                        onClick = {
                            bdixExpanded = true
                            if (!state.isCheckingBdixNodes) onCheckBdixNodes()
                        }
                    )
                }
            ) {
                state.bdixNodes.forEach { node ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            StatusDot(
                                color = when {
                                    !node.checked -> p.tertiaryText
                                    node.isOnline && node.pingMs <= 40 -> p.statusGood
                                    node.isOnline -> p.statusWarn
                                    else -> p.secondaryText
                                }
                            )
                            Column {
                                Text(node.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = p.primaryText)
                                Text("${node.category} · ${node.host}", style = MaterialTheme.typography.bodySmall, color = p.tertiaryText)
                            }
                        }
                        Text(
                            text = when {
                                !node.checked -> "—"
                                node.isOnline -> "${node.pingMs} ms"
                                else -> s.probeBlockedLabel
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                !node.checked -> p.tertiaryText
                                node.isOnline && node.pingMs <= 40 -> p.statusGood
                                node.isOnline -> p.statusWarn
                                else -> p.secondaryText
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CellularNetworkTowerCard(
    cellular: CellularInfo,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenLocationSettings: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current

    MatteCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = s.cellularCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (cellular.simSlotLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.surfaceNested)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = cellular.simSlotLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = p.secondaryText
                            )
                        }
                    }
                }
                Text(
                    text = s.cellularCardSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            PulseChip(
                text = if (isRefreshing) "…" else s.cellularRefreshBtn,
                selected = true,
                onClick = { if (!isRefreshing) onRefresh() }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        CellularCardBody(
            cellular = cellular,
            onRequestPermissions = onRequestPermissions,
            onOpenLocationSettings = onOpenLocationSettings
        )
    }
}

@Composable
private fun CellularCardBody(
    cellular: CellularInfo,
    onRequestPermissions: () -> Unit,
    onOpenLocationSettings: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current

    val (signalColor, signalRatingLabel) = when (cellular.signalQuality) {
        SignalQuality.GREAT -> p.statusGood to s.signalGreat
        SignalQuality.GOOD -> p.accent to s.signalGood
        SignalQuality.FAIR -> p.statusWarn to s.signalFair
        SignalQuality.WEAK -> p.statusBad to s.signalWeak
        SignalQuality.UNKNOWN -> p.secondaryText to "—"
    }

    // Graceful permission / Location Services prompt row
    if (!cellular.hasPhoneStatePermission || !cellular.hasLocationPermission) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.statusWarn.copy(alpha = 0.11f))
                .tactileClick(pressedScale = 0.985f, onClick = onRequestPermissions)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusDot(p.statusWarn, 7.dp)
            Text(
                text = s.cellularGrantPermRow,
                style = MaterialTheme.typography.bodySmall,
                color = p.primaryText,
                modifier = Modifier.weight(1f)
            )
            Icon(PulseIcons.ChevronRight, contentDescription = null, tint = p.statusWarn, modifier = Modifier.size(16.dp))
        }
    } else if (!cellular.locationServicesEnabled) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.statusWarn.copy(alpha = 0.11f))
                .tactileClick(pressedScale = 0.985f, onClick = onOpenLocationSettings)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusDot(p.statusWarn, 7.dp)
            Text(
                text = s.cellularLocationOffRow,
                style = MaterialTheme.typography.bodySmall,
                color = p.primaryText,
                modifier = Modifier.weight(1f)
            )
            Icon(PulseIcons.ChevronRight, contentDescription = null, tint = p.statusWarn, modifier = Modifier.size(16.dp))
        }
    }

    // Top 3 Highlight Tiles: Generation | Signal Quality | Active Band
    val bandShort = when {
        cellular.bandDisplay == "—" || cellular.bandDisplay == "Hidden by modem" -> "—"
        cellular.bandDisplay.contains(" · ") -> cellular.bandDisplay.substringBefore(" · ")
        else -> cellular.bandDisplay
    }
    val bandSub = when {
        cellular.bandDisplay == "Hidden by modem" -> s.cellularHiddenByModem
        cellular.bandDisplay.contains(" · ") -> {
            val freqPart = cellular.bandDisplay.substringAfter(" · ")
            if (cellular.bandBandwidthMhz != null) "$freqPart (${cellular.bandBandwidthMhz}M)" else freqPart
        }
        cellular.channelNumber != null -> "${cellular.channelLabel} ${cellular.channelNumber}"
        else -> "—"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RouterHighlightTile(
            label = s.connection,
            value = cellular.shortGeneration.ifBlank { cellular.networkGeneration },
            sub = if (cellular.networkGeneration != "—") cellular.networkGeneration else "—",
            accent = p.accent,
            modifier = Modifier.weight(1f)
        )
        RouterHighlightTile(
            label = cellular.primarySignalLabel,
            value = cellular.primarySignalDbm?.let { "$it dBm" } ?: "—",
            sub = signalRatingLabel,
            accent = signalColor,
            modifier = Modifier.weight(1f)
        )
        RouterHighlightTile(
            label = s.cellularBandLabel,
            value = bandShort,
            sub = bandSub,
            accent = p.primaryText,
            modifier = Modifier.weight(1f)
        )
    }

    // 4G/5G RSRP / RSRQ / SINR inline strip when available
    if (cellular.secondarySignalLabel.isNotBlank() || cellular.sinrLabel.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.surfaceNested)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallStat(
                label = cellular.primarySignalLabel,
                value = cellular.primarySignalDbm?.let { "$it dBm" } ?: "—"
            )
            SmallStat(
                label = cellular.secondarySignalLabel.ifBlank { "RSRQ" },
                value = cellular.secondarySignalDb?.let { "$it dB" } ?: "—"
            )
            SmallStat(
                label = cellular.sinrLabel.ifBlank { "SINR" },
                value = cellular.sinrDb?.let {
                    if (it % 1.0 == 0.0) "${it.toInt()} dB" else String.format(Locale.US, "%.1f dB", it)
                } ?: "—"
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(signalColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = signalRatingLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = signalColor
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    HorizontalDivider(thickness = 0.5.dp, color = p.divider)
    Spacer(modifier = Modifier.height(8.dp))

    val carrierCombined = buildString {
        append(cellular.carrierName)
        if (cellular.mccMnc != "—") append(" · ${cellular.mccMnc}")
    }
    val bandDetail = when {
        cellular.bandDisplay == "Hidden by modem" -> s.cellularHiddenByModem
        cellular.bandBandwidthMhz != null && cellular.bandDisplay != "—" ->
            "${cellular.bandDisplay} (${cellular.bandBandwidthMhz} MHz)"
        else -> cellular.bandDisplay
    }
    val distanceText = when {
        cellular.estimatedDistanceMeters != null && cellular.timingAdvance != null -> {
            val m = cellular.estimatedDistanceMeters
            when {
                m == 0 -> "<78 m (TA 0)"
                m < 1000 -> "~$m m (TA ${cellular.timingAdvance})"
                else -> String.format(Locale.US, "~%.2f km (TA %d)", m / 1000.0, cellular.timingAdvance)
            }
        }
        else -> s.cellularUnavailableModem
    }

    DetailRow(s.cellularCarrierLabel, carrierCombined)
    DetailRow(s.cellularNetworkTypeLabel, cellular.networkGeneration)
    DetailRow(s.cellularBandLabel, bandDetail)
    DetailRow(cellular.channelLabel, cellular.channelNumber?.toString() ?: "—")
    MonoDetailRow(cellular.cellIdLabel, cellular.cellIdDisplay)
    MonoDetailRow("${cellular.pciLabel} / ${cellular.tacLabel}", "${cellular.pciDisplay} / ${cellular.tacDisplay}")
    DetailRow(s.cellularTowerDistanceLabel, distanceText)
}

@Composable
private fun MonoDetailRow(label: String, value: String) {
    val p = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.SemiBold,
            color = p.primaryText
        )
    }
}

@Composable
private fun GameCachePlatformRow(
    result: GameCacheResult,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val hasDetails = result.status != GameCacheStatus.UNTESTED &&
        result.status != GameCacheStatus.CHECKING &&
        result.domainDetails.isNotEmpty()

    val activeBadgeText = when {
        result.cacheSource.isNotBlank() && result.tcpRttMs > 0.0 ->
            "${result.cacheSource} · ${formatLatencyMs(result.tcpRttMs, s.naLabel)}"
        result.cacheSource.isNotBlank() -> result.cacheSource
        else -> s.gameCacheActive
    }
    val (badgeColor, badgeText) = when (result.status) {
        GameCacheStatus.UNTESTED -> p.tertiaryText to s.untestedLabel
        GameCacheStatus.CHECKING -> p.accent to s.statusChecking
        GameCacheStatus.CACHE_ACTIVE -> p.statusGood to activeBadgeText
        GameCacheStatus.CACHE_UNREACHABLE -> p.statusWarn to s.gameCacheUnreachable
        GameCacheStatus.NO_LOCAL_CACHE -> p.secondaryText to s.gameCacheNone
    }
    val chevronRotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "game_cache_chevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceNested)
            .tactileClick(enabled = hasDetails, pressedScale = 0.985f, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                StatusDot(badgeColor, 7.dp)
                Column {
                    Text(
                        text = result.target.platform,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasDetails) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = s.detailsToggleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.tertiaryText
                            )
                            Icon(
                                imageVector = PulseIcons.ChevronDown,
                                contentDescription = null,
                                tint = p.tertiaryText,
                                modifier = Modifier
                                    .size(12.dp)
                                    .graphicsLayer { rotationZ = chevronRotationState.value }
                            )
                        }
                    } else {
                        Text(
                            text = result.target.domains.firstOrNull().orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.tertiaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            if (result.status == GameCacheStatus.CHECKING) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = p.accent)
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && hasDetails,
            enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) + fadeIn(tween(180)),
            exit = shrinkVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                Spacer(modifier = Modifier.height(6.dp))
                result.domainDetails.forEach { d ->
                    val ipPart = buildString {
                        append("ISP ${d.ispDnsIp.ifBlank { "—" }}")
                        if (d.cacheSource.isNotBlank()) append(" (${d.cacheSource})")
                        append(" · DoH ${d.dohIp.ifBlank { "—" }}")
                    }
                    val probePart = buildString {
                        if (d.tcpRttMs > 0.0) append(formatLatencyMs(d.tcpRttMs, s.naLabel))
                        if (d.httpCode > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("HTTP ${d.httpCode}")
                        }
                    }
                    Column(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(
                            text = d.domain,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = p.primaryText
                        )
                        Text(
                            text = if (probePart.isNotEmpty()) "$ipPart · $probePart" else ipPart,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = p.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(
    label: String,
    value: Int,
    measured: Boolean = true,
    naLabel: String = "N/A"
) {
    val p = LocalPulsePalette.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
            Text(
                text = if (measured) "$value" else naLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (measured) p.primaryText else p.tertiaryText
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { if (measured) (value / 100f).coerceIn(0f, 1f) else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = p.accent,
            trackColor = p.surfaceNested,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun RouterHighlightTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceNested)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = p.tertiaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = p.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmallStat(label: String, value: String) {
    val p = LocalPulsePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = p.primaryText)
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val p = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = p.primaryText,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

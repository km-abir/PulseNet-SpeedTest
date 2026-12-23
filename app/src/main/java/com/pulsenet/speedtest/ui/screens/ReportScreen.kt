package com.pulsenet.speedtest.ui.screens

import android.content.Intent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.data.*
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.MatteCard
import com.pulsenet.speedtest.ui.components.PulseChip
import com.pulsenet.speedtest.ui.components.StatusDot
import com.pulsenet.speedtest.ui.components.formatNum
import com.pulsenet.speedtest.ui.components.formatSpeedPair
import com.pulsenet.speedtest.ui.components.tactileClick
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val HISTORY_PAGE_SIZE = 50

private val ReportBlockedStatuses = setOf(
    BlockStatus.DNS_BLOCKED,
    BlockStatus.DPI_TLS_BLOCKED,
    BlockStatus.PROXY_REDIRECT,
    BlockStatus.HTTP_BLOCKED,
    BlockStatus.TIMEOUT
)

@Composable
fun ReportScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    isVerifyingChecklist: Boolean,
    onVerifyChecklist: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val isBn = state.settings.language == AppLanguage.BN
    val context = LocalContext.current
    val unit = state.settings.speedUnit
    val dateFmt = remember { SimpleDateFormat("dd MMM · hh:mm a", Locale.US) }

    var historyFilter by remember { mutableStateOf("ALL") }
    var mbpsInput by remember { mutableStateOf("40") }
    var showConverterTable by remember { mutableStateOf(false) }
    var selectedDetail by remember { mutableStateOf<SpeedResult?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val filteredHistory = remember(state.history, historyFilter) {
        state.history.filter {
            when (historyFilter) {
                "RAW" -> it.category == SpeedCategory.RAW_INTL
                "CACHE" -> it.category == SpeedCategory.CACHE_BDIX
                "WIFI" -> !it.isCellular
                "CELLULAR" -> it.isCellular
                "PEAK" -> it.isPeakHour
                "OFF_PEAK" -> !it.isPeakHour
                else -> true
            }
        }
    }
    var historyLimit by remember(historyFilter) { mutableIntStateOf(HISTORY_PAGE_SIZE) }
    val pagedHistory = remember(filteredHistory, historyLimit) {
        if (filteredHistory.size > historyLimit) filteredHistory.take(historyLimit) else filteredHistory
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed opaque top bar with statusBarsPadding() so scrolled report cards never touch status bar icons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.reportTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = s.reportSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = {
                        val txt = buildFullVerificationReport(state, isBn, dateFmt)
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "PulseNet-SpeedTest ISP Report")
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(share, s.shareReport))
                    }) {
                        Icon(PulseIcons.Share, contentDescription = s.shareReport, tint = p.primaryText, modifier = Modifier.size(20.dp))
                    }
                    if (state.history.isNotEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(PulseIcons.Trash, contentDescription = s.clearBtn, tint = p.secondaryText, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = p.divider.copy(alpha = 0.55f))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Auto-populated Connection Verification Checklist Card
        item(key = "checklist", contentType = "checklist") {
            val isCellularNow = state.networkInfo.isCellular
            val latestWasCellular = state.history.firstOrNull()?.isCellular == true || (state.history.isEmpty() && isCellularNow)
            MatteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.connectionChecklistTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.qualityBreakdown.grade,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.accent
                    )
                    if (!isCellularNow) {
                        Spacer(modifier = Modifier.width(8.dp))
                        PulseChip(
                            text = if (isVerifyingChecklist) "…" else s.verifyBtn,
                            selected = true,
                            onClick = { if (!isVerifyingChecklist) onVerifyChecklist() }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                ReportMetricLine(s.ispProvider, "${state.networkInfo.ispName} (${state.networkInfo.publicIp})")
                ReportMetricLine(
                    s.modeRaw,
                    state.lastRawResult?.let { "${formatNum(it.downloadMbps)} Mbps (${formatNum(it.downloadMbps / 8.0)} MB/s)" } ?: "—"
                )
                ReportMetricLine(
                    s.modeCacheBdix,
                    if (latestWasCellular) s.naMobileDataLabel
                    else state.lastCacheBdixResult?.let { "${formatNum(it.downloadMbps)} Mbps (${formatNum(it.downloadMbps / 8.0)} MB/s)" } ?: "—"
                )
                ReportMetricLine(
                    s.linkSpeed,
                    when {
                        state.networkInfo.router.isWifiConnected ->
                            "${state.networkInfo.router.linkSpeedMbps} Mbps (${state.networkInfo.router.band} · Ch ${state.networkInfo.router.currentChannel})"
                        state.networkInfo.isCellular -> {
                            val c = state.networkInfo.cellular
                            buildString {
                                append(if (c.networkGeneration != "—") c.networkGeneration else state.networkInfo.connectionType)
                                if (c.bandDisplay != "—" && c.bandDisplay != "Hidden by modem") append(" · ${c.bandDisplay}")
                            }
                        }
                        else -> state.networkInfo.connectionType
                    }
                )
                val blockedCount = state.siteResults.count {
                    it.status in ReportBlockedStatuses
                }
                val checkedCount = state.siteResults.count { it.status != BlockStatus.QUEUED && it.status != BlockStatus.CHECKING }
                ReportMetricLine(
                    s.appsTitle,
                    if (checkedCount > 0) "$blockedCount ${s.blockedLabel} / $checkedCount ${s.checkedLabel}" else s.statusNotScanned
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(6.dp))

                AutoVerificationRow(s.checkYoutube, state.autoVerification.youtubeGgc)
                AutoVerificationRow(s.checkPlayStore, state.autoVerification.playStoreGgc)
                AutoVerificationRow(s.checkFtp, state.autoVerification.bdixFtp)
                AutoVerificationRow(s.checkMovieCdn, state.autoVerification.movieCdn)
                AutoVerificationRow(s.checkGameCache, state.autoVerification.gameCache)
            }
        }

        // Interactive Mbps <-> MB/s Converter
        item(key = "converter", contentType = "converter") {
            MatteCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.converterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                Text(s.converterSubtitle, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                Spacer(modifier = Modifier.height(10.dp))

                val parsed = mbpsInput.toDoubleOrNull() ?: 0.0
                val mbs = parsed / 8.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = mbpsInput,
                        onValueChange = { if (it.length <= 6) mbpsInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Mbps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            focusedContainerColor = p.surfaceNested,
                            unfocusedContainerColor = p.surfaceNested,
                            focusedTextColor = p.primaryText,
                            unfocusedTextColor = p.primaryText,
                            cursorColor = p.accent
                        )
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.surfaceNested)
                            .border(BorderStroke(1.dp, p.border), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (mbs >= 1.0) String.format(Locale.US, "%.2f MB/s", mbs)
                            else String.format(Locale.US, "%.0f KB/s", mbs * 1024.0),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.accent
                        )
                        Text("Real Download", style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileClick(pressedScale = 0.985f) { showConverterTable = !showConverterTable }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "প্যাকেজ স্পিড চার্ট (1 – 1000 Mbps)" else "Quick Package Chart (1 – 1000 Mbps)",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.secondaryText
                    )
                    Icon(
                        PulseIcons.ChevronDown,
                        contentDescription = null,
                        tint = p.secondaryText,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = if (showConverterTable) 180f else 0f }
                    )
                }

                if (showConverterTable) {
                    Spacer(modifier = Modifier.height(6.dp))
                    PulseCatalog.speedConversionRows.forEach { (pkgMbps, dlStr) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$pkgMbps Mbps", style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                            Text(dlStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
                        }
                    }
                }
            }
        }

        // ISP Averages Comparison (excludes Interrupted anomalies)
        val ispGroups = state.history.groupBy { it.ispName }
        if (ispGroups.isNotEmpty()) {
            item(key = "averages", contentType = "averages") {
                MatteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(s.ispAveragesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                    Spacer(modifier = Modifier.height(8.dp))
                    ispGroups.entries.take(5).forEach { (isp, results) ->
                        val validResults = results.filterNot { it.isInterruptedAnomaly() }
                        val rawValid = validResults.filter { it.category == SpeedCategory.RAW_INTL }
                        val avgRaw = rawValid.map { it.downloadMbps }.takeIf { it.isNotEmpty() }?.average()
                        val avgCache = validResults.filter { it.category == SpeedCategory.CACHE_BDIX }.map { it.downloadMbps }.takeIf { it.isNotEmpty() }?.average()
                        val avgPeakRaw = rawValid.filter { it.isPeakHour }.map { it.downloadMbps }.takeIf { it.isNotEmpty() }?.average()
                        val avgOffPeakRaw = rawValid.filter { !it.isPeakHour }.map { it.downloadMbps }.takeIf { it.isNotEmpty() }?.average()
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(isp, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
                                    Text("${validResults.size} ${s.testsCount}", style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (avgRaw != null) {
                                        Text("Raw ${formatSpeedPair(avgRaw, unit)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = p.accent)
                                    }
                                    if (avgCache != null) {
                                        Text("Cache/BDIX ${formatSpeedPair(avgCache, unit)}", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                                    }
                                }
                            }
                            if (avgPeakRaw != null && avgOffPeakRaw != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${s.peakBadge}: ${formatSpeedPair(avgPeakRaw, unit)} · ${s.offPeakBadge}: ${formatSpeedPair(avgOffPeakRaw, unit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.tertiaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "history_filters", contentType = "history_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to s.filterAll,
                    "WIFI" to s.filterWifi,
                    "CELLULAR" to s.filterCellular,
                    "RAW" to s.modeRaw,
                    "CACHE" to s.modeCacheBdix,
                    "PEAK" to s.peakBadge,
                    "OFF_PEAK" to s.offPeakBadge
                ).forEach { (key, label) ->
                    PulseChip(
                        text = label,
                        selected = historyFilter == key,
                        onClick = { historyFilter = key }
                    )
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                MatteCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.noHistoryYet, style = MaterialTheme.typography.titleMedium, color = p.primaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(s.noHistoryDesc, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                    }
                }
            }
        } else {
            items(items = pagedHistory, key = { it.id }, contentType = { "history_row" }) { res ->
                val isCache = res.category == SpeedCategory.CACHE_BDIX
                val tag = if (isCache) "CACHE" else "RAW"
                val interrupted = res.isInterruptedAnomaly()
                MatteCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = tween(220),
                            fadeOutSpec = tween(150),
                            placementSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
                        ),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { selectedDetail = res }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isCache) p.accentSecondary else p.accent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCache) Color.White else p.onAccent
                                )
                            }
                            // Connection transport badge: Wi-Fi or Cellular (5G/4G/3G/2G)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (res.isCellular) p.accentSecondary.copy(alpha = 0.16f)
                                        else p.surfaceNested
                                    )
                                    .border(
                                        BorderStroke(
                                            0.75.dp,
                                            if (res.isCellular) p.accentSecondary.copy(alpha = 0.45f) else p.border
                                        ),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = res.connectionBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (res.isCellular) p.accentSecondary else p.secondaryText,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (res.isPeakHour) p.statusWarn.copy(alpha = 0.16f) else p.surfaceNested)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (res.isPeakHour) s.peakBadge else s.offPeakBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (res.isPeakHour) p.statusWarn else p.secondaryText,
                                    maxLines = 1
                                )
                            }
                            if (interrupted) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.statusBad.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = s.interruptedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = p.statusBad,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dateFmt.format(Date(res.timestampMs)), style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(res.ispName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("↓ ${formatSpeedPair(res.downloadMbps, unit)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = p.primaryText)
                        Text("↑ ${formatSpeedPair(res.uploadMbps, unit)}", style = MaterialTheme.typography.bodyMedium, color = p.secondaryText)
                        Text(if (res.hasValidPing) formatLatencyMs(res.pingMs, s.naLabel) else s.naLabel, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                        Text(if (interrupted) "—" else res.qualityGrade, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (interrupted) p.statusBad else p.accent)
                    }
                }
            }
            if (filteredHistory.size > historyLimit) {
                item(key = "load_more", contentType = "load_more") {
                    MatteCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
                        onClick = { historyLimit += HISTORY_PAGE_SIZE }
                    ) {
                        Text(
                            text = "${s.loadMoreBtn} (${filteredHistory.size - historyLimit})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = p.accent,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        }
    }

    selectedDetail?.let { r ->
        val pingStr = if (r.hasValidPing) {
            String.format(
                Locale.US,
                "%s (min %s / max %s)",
                formatLatencyMs(r.pingMs, s.naLabel),
                formatLatencyMs(r.pingMinMs, s.naLabel),
                formatLatencyMs(r.pingMaxMs, s.naLabel)
            )
        } else s.probeBlockedLabel
        val jitterLossStr = if (r.hasValidPing) {
            String.format(Locale.US, "${s.jitter}: %.1f ms · ${s.packetLoss}: %.1f%%", r.jitterMs.coerceAtLeast(0.0), r.packetLossPercent.coerceAtLeast(0.0))
        } else {
            "${s.jitter}: ${s.naLabel} · ${s.packetLoss}: ${s.probeBlockedLabel}"
        }
        val bloatStr = if (r.hasValidLoadedPing) {
            "${r.bufferbloatGrade} (${formatLatencyMs(r.loadedPingMs, s.naLabel)})"
        } else s.naLabel
        val connDetail = buildString {
            append(r.connectionBadgeLabel)
            if (r.isCellular) {
                if (r.cellularCarrier.isNotBlank() && r.cellularCarrier != "—") append(" · ${r.cellularCarrier}")
                if (r.cellularBand.isNotBlank() && r.cellularBand != "—" && r.cellularBand != "Hidden by modem") {
                    append(" · ${r.cellularBand}")
                }
            } else if (r.wifiBand.isNotBlank() && r.wifiBand != "—") {
                append(" · ${r.wifiBand}")
            }
        }

        AlertDialog(
            onDismissRequest = { selectedDetail = null },
            containerColor = p.surface,
            tonalElevation = 0.dp,
            title = { Text(s.testDetailsTitle, color = p.primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${r.ispName} (${r.publicIp})", style = MaterialTheme.typography.titleSmall, color = p.primaryText)
                    Text("${r.serverName} · ${r.serverLocation}", style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                    Text(
                        text = if (r.isPeakHour) s.peakFullLabel else s.offPeakBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (r.isPeakHour) p.statusWarn else p.secondaryText
                    )
                    if (r.isInterruptedAnomaly()) {
                        Text(
                            text = "${s.interruptedBadge} — excluded from ISP averages",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.statusBad
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = p.divider)
                    Text("${s.download}: ${formatNum(r.downloadMbps)} Mbps (${formatNum(r.downloadMbps / 8.0)} MB/s)", color = p.primaryText)
                    Text("${s.upload}: ${formatNum(r.uploadMbps)} Mbps (${formatNum(r.uploadMbps / 8.0)} MB/s)", color = p.primaryText)
                    Text("${s.ping}: $pingStr", color = p.secondaryText)
                    Text(jitterLossStr, color = p.secondaryText)
                    Text("${s.bufferbloat}: $bloatStr · ${s.consistency}: ${r.consistencyPercent}%", color = p.secondaryText)
                    Text("${s.connection}: $connDetail", color = p.secondaryText)
                }
            },
            confirmButton = { TextButton(onClick = { selectedDetail = null }) { Text(s.close, color = p.accent) } },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteHistory(r.id)
                    selectedDetail = null
                }) { Text(s.deleteBtn, color = p.statusBad) }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.surface,
            tonalElevation = 0.dp,
            title = { Text(s.clearHistoryTitle, color = p.primaryText) },
            text = { Text(s.clearHistoryBody, color = p.secondaryText) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text(s.clearBtn, color = p.statusBad) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(s.cancelBtn, color = p.primaryText) } }
        )
    }
}

@Composable
private fun ReportMetricLine(label: String, value: String) {
    val p = LocalPulsePalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
    }
}

@Composable
private fun AutoVerificationRow(label: String, item: VerificationCheckItem) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val (color, statusLabel) = when (item.status) {
        VerificationStatus.PASSED -> p.statusGood to s.passedLabel
        VerificationStatus.SLOW -> p.statusWarn to s.slowHighRttLabel
        VerificationStatus.FAILED -> p.statusBad to s.failedLabel
        VerificationStatus.NOT_APPLICABLE -> p.secondaryText to (if (item.detail.isNotBlank()) item.detail else s.naMobileDataLabel)
        VerificationStatus.UNTESTED -> p.tertiaryText to s.untestedLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (item.status == VerificationStatus.PASSED) p.statusGood else p.surfaceNested)
                .border(
                    BorderStroke(
                        1.dp,
                        when (item.status) {
                            VerificationStatus.PASSED -> p.statusGood
                            VerificationStatus.SLOW -> p.statusWarn
                            VerificationStatus.FAILED -> p.statusBad
                            VerificationStatus.NOT_APPLICABLE, VerificationStatus.UNTESTED -> p.border
                        }
                    ),
                    RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            when (item.status) {
                VerificationStatus.PASSED -> Icon(PulseIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                VerificationStatus.SLOW -> StatusDot(p.statusWarn, 7.dp)
                VerificationStatus.FAILED -> StatusDot(p.statusBad, 7.dp)
                VerificationStatus.NOT_APPLICABLE -> Text("—", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                VerificationStatus.UNTESTED -> Unit
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (item.status == VerificationStatus.UNTESTED || item.status == VerificationStatus.NOT_APPLICABLE) p.secondaryText else p.primaryText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (item.status != VerificationStatus.NOT_APPLICABLE && item.detail.isNotBlank()) {
                    "$statusLabel · ${item.detail}"
                } else {
                    statusLabel
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

private fun buildFullVerificationReport(
    state: MainUiState,
    isBn: Boolean,
    fmt: SimpleDateFormat
): String {
    val net = state.networkInfo
    val raw = state.lastRawResult
    val cache = state.lastCacheBdixResult
    val blocked = state.siteResults.filter {
        it.status in ReportBlockedStatuses
    }
    return buildString {
        appendLine("PulseNet-SpeedTest — ${if (isBn) "ISP কানেকশন রিপোর্ট" else "ISP Verification Report"}")
        appendLine("======================================")
        appendLine("ISP: ${net.ispName} (${net.asn}) · IP: ${net.publicIp}")
        appendLine("Connection: ${net.connectionType}")
        appendLine("Date: ${fmt.format(Date())}")
        appendLine("Overall Grade: ${state.qualityBreakdown.grade} (${state.qualityBreakdown.overallScore}/100)")
        appendLine()
        val rawStr = raw?.let {
            val pingTxt = if (it.hasValidPing) formatLatencyMs(it.pingMs) else "Probe Blocked"
            val bloatTxt = if (it.hasValidLoadedPing) it.bufferbloatGrade else "N/A"
            val windowTxt = if (it.isPeakHour) "Peak (8 PM - 11 PM)" else "Off-Peak"
            "${formatNum(it.downloadMbps)} Mbps (${formatNum(it.downloadMbps / 8)} MB/s) · ${it.connectionBadgeLabel} · Ping $pingTxt · Bloat $bloatTxt · $windowTxt"
        } ?: "Not tested"
        appendLine("Raw International: $rawStr")
        if (net.isCellular) {
            val c = net.cellular
            appendLine("Cache / BDIX Speed: N/A (Mobile Data)")
            appendLine("Cellular Radio: ${c.carrierName} (${c.mccMnc}) · ${c.networkGeneration} · ${c.bandDisplay}${c.primarySignalDbm?.let { " · ${c.primarySignalLabel} $it dBm" } ?: ""}")
        } else {
            appendLine("Cache / BDIX Speed: ${cache?.let { "${formatNum(it.downloadMbps)} Mbps (${formatNum(it.downloadMbps / 8)} MB/s)" } ?: "Not tested"}")
        }
        if (net.router.isWifiConnected) {
            appendLine("Wi-Fi Router: ${net.router.band} · Ch ${net.router.currentChannel} (Best Ch ${net.router.recommendedChannel}) · Link ${net.router.linkSpeedMbps} Mbps · Score ${net.router.routerQualityScore}/100")
        }
        appendLine("Blocked Apps/Sites: ${if (blocked.isEmpty()) "None detected" else blocked.joinToString(", ") { it.target.name }}")
    }
}

package com.pulsenet.speedtest.ui.screens

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.data.AppCategory
import com.pulsenet.speedtest.data.BlockStatus
import com.pulsenet.speedtest.data.SiteCheckResult
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.AppStrings
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.MatteCard
import com.pulsenet.speedtest.ui.components.PulseChip
import com.pulsenet.speedtest.ui.components.StatusDot
import com.pulsenet.speedtest.ui.components.tactileClick
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.viewmodel.MainUiState
import java.util.Locale

private enum class AppFilter {
    ALL, BLOCKED, SLOW, OPEN, SOCIAL, AI, STREAMING, GAMING, FINTECH, NEWS
}

private val AppsBlockedStatuses = setOf(
    BlockStatus.DNS_BLOCKED,
    BlockStatus.DPI_TLS_BLOCKED,
    BlockStatus.PROXY_REDIRECT,
    BlockStatus.HTTP_BLOCKED,
    BlockStatus.TIMEOUT
)

@Composable
fun AppsScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    onScanAll: () -> Unit,
    onResetSites: () -> Unit,
    onAddCustomSite: (String) -> Unit,
    onRecheckSite: (String) -> Unit,
    onRemoveCustomSite: (String) -> Unit,
    onDisposeScan: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val isBn = state.settings.language == AppLanguage.BN

    var selectedFilter by remember { mutableStateOf(AppFilter.ALL) }
    var customDomain by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onDisposeScan() }
    }

    val checkedCount = remember(state.siteResults) {
        state.siteResults.count { it.status != BlockStatus.QUEUED && it.status != BlockStatus.CHECKING }
    }
    val openCount = remember(state.siteResults) {
        state.siteResults.count { it.status == BlockStatus.OPEN }
    }
    val slowCount = remember(state.siteResults) {
        state.siteResults.count { it.status == BlockStatus.SLOW }
    }
    val blockedCount = remember(state.siteResults) {
        state.siteResults.count {
            it.status == BlockStatus.DNS_BLOCKED ||
                it.status == BlockStatus.DPI_TLS_BLOCKED ||
                it.status == BlockStatus.PROXY_REDIRECT ||
                it.status == BlockStatus.HTTP_BLOCKED ||
                it.status == BlockStatus.TIMEOUT
        }
    }

    val filtered = remember(state.siteResults, selectedFilter) {
        state.siteResults.filter { item ->
            when (selectedFilter) {
                AppFilter.ALL -> true
                AppFilter.BLOCKED -> item.status in AppsBlockedStatuses
                AppFilter.SLOW -> item.status == BlockStatus.SLOW
                AppFilter.OPEN -> item.status == BlockStatus.OPEN
                AppFilter.SOCIAL -> item.target.category == AppCategory.SOCIAL_VOIP
                AppFilter.AI -> item.target.category == AppCategory.AI_SEARCH
                AppFilter.STREAMING -> item.target.category == AppCategory.STREAMING
                AppFilter.GAMING -> item.target.category == AppCategory.GAMING
                AppFilter.FINTECH -> item.target.category == AppCategory.FINTECH_SHOP
                AppFilter.NEWS -> item.target.category == AppCategory.NEWS_LOCAL
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed opaque top bar with Scan All / Stop / Reset actions so no floating FAB ever covers list rows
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
                        text = s.appsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.appsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (checkedCount > 0 || state.isScanningSites) {
                        PulseChip(
                            text = s.resetBtn,
                            selected = false,
                            onClick = onResetSites
                        )
                    }
                    PulseChip(
                        text = if (state.isScanningSites) s.stopScan else s.scanAllApps,
                        selected = true,
                        selectedBg = if (state.isScanningSites) p.statusBad else p.accent,
                        selectedFg = if (state.isScanningSites) Color.White else p.onAccent,
                        onClick = onScanAll
                    )
                }
            }
            if (state.isScanningSites) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { state.scanProgress.coerceIn(0f, 1f) },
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
        HorizontalDivider(thickness = 0.5.dp, color = p.divider)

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

        // Summary + Proxy / DoH integrity strip
        item(key = "summary", contentType = "summary") {
            MatteCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                if (checkedCount == 0 && !state.isScanningSites) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusDot(p.tertiaryText, 8.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.appsNotScannedTitle} (${state.siteResults.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.primaryText
                            )
                            Text(
                                text = s.appsNotScannedHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.secondaryText
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AppCounter(s.checkedLabel, "$checkedCount/${state.siteResults.size}", p.primaryText)
                        AppCounter(s.openLabel, "$openCount", p.statusGood)
                        AppCounter(s.slowLabel, "$slowCount", if (slowCount > 0) p.statusWarn else p.tertiaryText)
                        AppCounter(s.blockedLabel, "$blockedCount", if (blockedCount > 0) p.statusBad else p.tertiaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.proxyStatus}: ${if (state.networkInfo.isProxyActive) s.proxyDetected else s.proxyNone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.networkInfo.isProxyActive) p.statusWarn else p.secondaryText
                    )
                    Text(
                        text = "${s.dohStatusLabel}: ${
                            when (state.networkInfo.dohReachable) {
                                true -> s.dohWorking
                                false -> s.dohBlocked
                                null -> "—"
                            }
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.networkInfo.dohReachable == false) p.statusBad else p.secondaryText
                    )
                }
            }
        }

        // Custom domain quick check input
        item(key = "custom_input", contentType = "custom_input") {
            MatteCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDomain,
                        onValueChange = { customDomain = it },
                        placeholder = { Text(s.customSitePlaceholder, style = MaterialTheme.typography.bodySmall, color = p.tertiaryText) },
                        singleLine = true,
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
                    PulseChip(
                        text = s.checkBtn,
                        selected = true,
                        onClick = {
                            if (customDomain.isNotBlank()) {
                                onAddCustomSite(customDomain)
                                customDomain = ""
                            }
                        }
                    )
                }
            }
        }

        // Filter chips bar
        item(key = "filters", contentType = "filters") {
            val filterList = remember(s) { listOf(
                AppFilter.ALL to s.filterAll,
                AppFilter.BLOCKED to s.filterBlocked,
                AppFilter.SLOW to s.filterSlow,
                AppFilter.OPEN to s.filterOpen,
                AppFilter.SOCIAL to s.catSocial,
                AppFilter.AI to s.catAiSearch,
                AppFilter.STREAMING to s.catStreaming,
                AppFilter.GAMING to s.catGaming,
                AppFilter.FINTECH to s.catFintechShop,
                AppFilter.NEWS to s.catNewsGov
            ) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                filterList.forEach { (f, label) ->
                    PulseChip(
                        text = label,
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f }
                    )
                }
            }
        }

        items(items = filtered, key = { it.target.id }, contentType = { "app_row" }) { item ->
            AppCheckCard(
                item = item,
                isBn = isBn,
                isScanning = state.isScanningSites,
                strings = s,
                isExpanded = expandedId == item.target.id,
                onToggleExpand = {
                    expandedId = if (expandedId == item.target.id) null else item.target.id
                },
                onRecheck = { onRecheckSite(item.target.host) },
                onRemove = if (item.target.isCustom) { { onRemoveCustomSite(item.target.id) } } else null,
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(220),
                    fadeOutSpec = tween(150),
                    placementSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
                )
            )
        }
        }
    }
}

@Composable
private fun AppCounter(label: String, value: String, color: Color) {
    val p = LocalPulsePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
    }
}

@Composable
private fun AppCheckCard(
    item: SiteCheckResult,
    isBn: Boolean,
    isScanning: Boolean,
    strings: AppStrings,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRecheck: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val statusColor = when (item.status) {
        BlockStatus.OPEN -> p.statusGood
        BlockStatus.SLOW -> p.statusWarn
        BlockStatus.DNS_BLOCKED,
        BlockStatus.DPI_TLS_BLOCKED,
        BlockStatus.PROXY_REDIRECT,
        BlockStatus.HTTP_BLOCKED,
        BlockStatus.TIMEOUT -> p.statusBad
        BlockStatus.CHECKING -> p.accent
        BlockStatus.QUEUED -> p.tertiaryText
    }

    val statusText = when (item.status) {
        BlockStatus.QUEUED -> if (isScanning) strings.statusQueued else strings.statusNotScanned
        BlockStatus.CHECKING -> strings.statusChecking
        BlockStatus.OPEN -> if (item.latencyMs > 0) "${strings.statusOpen} · ${item.latencyMs}ms" else strings.statusOpen
        BlockStatus.SLOW -> if (item.latencyMs > 0) "${strings.statusSlow} · ${item.latencyMs}ms" else strings.statusSlow
        BlockStatus.DNS_BLOCKED -> strings.statusDnsBlocked
        BlockStatus.DPI_TLS_BLOCKED -> strings.statusDpiBlocked
        BlockStatus.PROXY_REDIRECT -> strings.statusProxyRedirect
        BlockStatus.HTTP_BLOCKED -> strings.statusHttpBlocked
        BlockStatus.TIMEOUT -> strings.statusTimeout
    }

    val categoryLabel = when (item.target.category) {
        AppCategory.SOCIAL_VOIP -> strings.catSocial
        AppCategory.AI_SEARCH -> strings.catAiSearch
        AppCategory.STREAMING -> strings.catStreaming
        AppCategory.GAMING -> strings.catGaming
        AppCategory.FINTECH_SHOP -> strings.catFintechShop
        AppCategory.NEWS_LOCAL -> strings.catNewsGov
        AppCategory.CUSTOM -> strings.catCustom
    }

    MatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onToggleExpand
    ) {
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
                        text = item.target.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText
                    )
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.tertiaryText
                    )
                }
                Text(
                    text = buildString {
                        append(item.target.host)
                        if (item.sampleSpeedKbps > 1.0) {
                            val sp = if (item.sampleSpeedKbps >= 1024) {
                                String.format(Locale.US, " · %.1f MB/s", item.sampleSpeedKbps / 1024.0)
                            } else {
                                String.format(Locale.US, " · %.0f KB/s", item.sampleSpeedKbps)
                            }
                            append(sp)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.secondaryText
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (item.status == BlockStatus.CHECKING) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = p.accent)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    StatusDot(statusColor, 6.dp)
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }
        }

        if (isExpanded) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = p.divider)
            Spacer(modifier = Modifier.height(8.dp))

            val note = if (isBn) item.target.noteBn else item.target.noteEn
            if (note.isNotBlank()) {
                Text(note, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
            }

            val detail = if (isBn) item.detailBn else item.detailEn
            if (detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = p.primaryText)
            }

            if (item.systemDnsIp.isNotBlank() || item.dohIp.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ISP DNS: ${item.systemDnsIp.ifBlank { "—" }}  ·  DoH (1.1.1.1): ${item.dohIp.ifBlank { "—" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.tertiaryText
                )
            }

            val fixTip = when (item.status) {
                BlockStatus.DNS_BLOCKED -> strings.tipDnsFix
                BlockStatus.DPI_TLS_BLOCKED, BlockStatus.HTTP_BLOCKED, BlockStatus.TIMEOUT -> strings.tipDpiFix
                BlockStatus.PROXY_REDIRECT -> strings.tipProxyFix
                BlockStatus.SLOW -> strings.tipSlowFix
                else -> ""
            }
            if (fixTip.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(fixTip, style = MaterialTheme.typography.bodySmall, color = p.statusWarn)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PulseChip(text = strings.retestBtn, selected = false, onClick = onRecheck)
                if (onRemove != null) {
                    PulseChip(text = strings.removeBtn, selected = false, onClick = onRemove)
                }
            }
        }
    }
}

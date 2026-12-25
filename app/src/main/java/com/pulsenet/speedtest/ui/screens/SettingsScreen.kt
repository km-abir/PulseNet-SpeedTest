package com.pulsenet.speedtest.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.BuildConfig
import com.pulsenet.speedtest.data.PulseCatalog
import com.pulsenet.speedtest.data.SpeedUnit
import com.pulsenet.speedtest.data.ThemeMode
import com.pulsenet.speedtest.data.UpdateCheckStatus
import com.pulsenet.speedtest.data.VisualEffectsMode
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.MatteCard
import com.pulsenet.speedtest.ui.components.PulseChip
import com.pulsenet.speedtest.ui.components.PulseSegmentedBar
import com.pulsenet.speedtest.ui.components.StatusDot
import com.pulsenet.speedtest.ui.components.tactileClick
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import com.pulsenet.speedtest.util.DevicePerformanceDetector
import com.pulsenet.speedtest.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    contentPadding: PaddingValues,
    hasLocation: Boolean,
    hasPhoneState: Boolean,
    hasNearbyWifi: Boolean,
    hasNotifications: Boolean,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetVisualEffects: (VisualEffectsMode) -> Unit,
    onSetUnit: (SpeedUnit) -> Unit,
    onSetDuration: (Int) -> Unit,
    onSetThreads: (Int) -> Unit,
    onSaveCustomEndpoints: (String, String, String) -> Boolean,
    onRequestPermissions: () -> Unit,
    onCheckUpdate: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val cfg = state.settings
    val isBn = cfg.language == AppLanguage.BN

    var rawUrl by remember(cfg.customRawUrl) { mutableStateOf(cfg.customRawUrl) }
    var bdixUrl by remember(cfg.customBdixUrl) { mutableStateOf(cfg.customBdixUrl) }
    var uptimeHost by remember(cfg.uptimeHost) { mutableStateOf(cfg.uptimeHost) }
    var showGuideSheet by remember { mutableStateOf(false) }

    val activeTierCaption = remember(cfg.visualEffectsMode, state.hardwareProfile, isBn) {
        DevicePerformanceDetector.formatActiveTierCaption(cfg.visualEffectsMode, state.hardwareProfile, isBn)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed opaque top bar with statusBarsPadding() — full-width single-line header so Bangla 'সেটিংস' never wraps
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            Text(
                text = s.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = p.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = s.settingsSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = p.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = p.divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = contentPadding.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        // Language Switcher (English / Bangladeshi Bangla)
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Text(s.languageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            PulseSegmentedBar(
                options = listOf("English", "বাংলা (বাংলাদেশ)"),
                selectedIndex = if (cfg.language == AppLanguage.EN) 0 else 1,
                onSelect = { idx ->
                    onSetLanguage(if (idx == 0) AppLanguage.EN else AppLanguage.BN)
                    onShowMessage(s.settingSavedToast)
                }
            )
        }

        // Appearance (AMOLED Dark / Light / System + Visual Effects)
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Text(s.appearanceTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            PulseSegmentedBar(
                options = listOf(s.themeDarkAmoled, s.themeLight, s.themeSystem),
                selectedIndex = when (cfg.themeMode) {
                    ThemeMode.DARK -> 0
                    ThemeMode.LIGHT -> 1
                    ThemeMode.SYSTEM -> 2
                },
                onSelect = { idx ->
                    onSetTheme(
                        when (idx) {
                            0 -> ThemeMode.DARK
                            1 -> ThemeMode.LIGHT
                            else -> ThemeMode.SYSTEM
                        }
                    )
                    onShowMessage(s.settingSavedToast)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = p.divider)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = s.visualEffectsTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = p.primaryText
            )
            Spacer(modifier = Modifier.height(8.dp))
            PulseSegmentedBar(
                options = listOf(s.visualEffectsAuto, s.visualEffectsGlass, s.visualEffectsSolid),
                selectedIndex = when (cfg.visualEffectsMode) {
                    VisualEffectsMode.AUTO -> 0
                    VisualEffectsMode.LIQUID_GLASS -> 1
                    VisualEffectsMode.SOLID_LOW_RAM -> 2
                },
                onSelect = { idx ->
                    onSetVisualEffects(
                        when (idx) {
                            0 -> VisualEffectsMode.AUTO
                            1 -> VisualEffectsMode.LIQUID_GLASS
                            else -> VisualEffectsMode.SOLID_LOW_RAM
                        }
                    )
                    onShowMessage(s.settingSavedToast)
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = activeTierCaption,
                style = MaterialTheme.typography.labelSmall,
                color = p.secondaryText
            )
        }

        // Speed Engine Config
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Text(s.testConfigTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
            Spacer(modifier = Modifier.height(10.dp))

            Text(s.speedUnitLabel, style = MaterialTheme.typography.labelMedium, color = p.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeedUnit.entries.forEach { u ->
                    PulseChip(
                        text = u.label,
                        selected = cfg.speedUnit == u,
                        onClick = {
                            onSetUnit(u)
                            onShowMessage(s.settingSavedToast)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("${s.testDurationLabel}: ${cfg.testDurationSec}s", style = MaterialTheme.typography.labelMedium, color = p.secondaryText)
            if (!cfg.userOverrodeDuration) {
                Text(s.durationAutoCellularNote, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 8, 12, 15).forEach { sec ->
                    PulseChip(
                        text = "${sec}s",
                        selected = cfg.testDurationSec == sec,
                        onClick = {
                            onSetDuration(sec)
                            onShowMessage(s.settingSavedToast)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("${s.threadsLabel}: ${cfg.parallelThreads}", style = MaterialTheme.typography.labelMedium, color = p.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 4, 8).forEach { t ->
                    PulseChip(
                        text = "$t",
                        selected = cfg.parallelThreads == t,
                        onClick = {
                            onSetThreads(t)
                            onShowMessage(s.settingSavedToast)
                        }
                    )
                }
            }
        }

        // Custom Raw & BDIX Endpoints (with docked full-width Save button inside the card)
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Text(s.customEndpointsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                focusedContainerColor = p.surfaceNested,
                unfocusedContainerColor = p.surfaceNested,
                focusedTextColor = p.primaryText,
                unfocusedTextColor = p.primaryText,
                focusedLabelColor = p.accent,
                unfocusedLabelColor = p.secondaryText,
                cursorColor = p.accent
            )
            OutlinedTextField(
                value = rawUrl,
                onValueChange = { rawUrl = it },
                label = { Text(s.customRawUrlLabel, style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("https://example.com/100MB.bin", color = p.tertiaryText) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = bdixUrl,
                onValueChange = { bdixUrl = it },
                label = { Text(s.customBdixUrlLabel, style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("http://your-isp-ftp/test.bin", color = p.tertiaryText) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uptimeHost,
                onValueChange = { uptimeHost = it },
                label = { Text(s.uptimeHostLabel, style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("1.1.1.1", color = p.tertiaryText) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    val saved = onSaveCustomEndpoints(rawUrl, bdixUrl, uptimeHost)
                    onShowMessage(if (saved) s.settingSavedToast else s.invalidUrlToast)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = p.onAccent
                )
            ) {
                Text(
                    text = s.saveBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Permissions Status Card
        MatteCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.permissionsCardTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = p.primaryText)
                PulseChip(
                    text = s.grantAllPermissions,
                    selected = !(hasLocation && hasPhoneState && hasNearbyWifi),
                    onClick = onRequestPermissions
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            PermStatusLine(s.permLocationTitle, hasLocation, s.granted, s.required)
            PermStatusLine(s.permPhoneTitle, hasPhoneState, s.granted, s.required)
            PermStatusLine(s.permWifiTitle, hasNearbyWifi, s.granted, s.required)
            PermStatusLine(s.permNotifTitle, hasNotifications, s.granted, s.optional)
        }

        // Single-row launcher for dedicated Broadband Testing & Hardware Guide modal bottom sheet
        MatteCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            onClick = { showGuideSheet = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceNested),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(PulseIcons.Book, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.broadbandGuideRowTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = p.primaryText
                    )
                    Text(
                        text = s.broadbandGuideRowSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.secondaryText
                    )
                }
                Icon(PulseIcons.ChevronRight, contentDescription = null, tint = p.secondaryText, modifier = Modifier.size(18.dp))
            }
        }

        // About & In-App Update Check
        MatteCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            val isCheckingUpdate = state.updateCheckStatus == UpdateCheckStatus.CHECKING
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PulseNet-SpeedTest · v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = p.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(p.accentSubtle)
                        .tactileClick(enabled = !isCheckingUpdate, pressedScale = 0.94f, onClick = onCheckUpdate)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCheckingUpdate) s.checkingUpdatesLabel else s.checkForUpdatesBtn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = p.accent,
                        maxLines = 1
                    )
                }
            }
            if (state.updateCheckStatus == UpdateCheckStatus.UP_TO_DATE ||
                state.updateCheckStatus == UpdateCheckStatus.FAILED
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ok = state.updateCheckStatus == UpdateCheckStatus.UP_TO_DATE
                    StatusDot(if (ok) p.statusGood else p.statusWarn, 6.dp)
                    Text(
                        text = if (ok) s.upToDateLabel else s.updateCheckFailedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ok) p.statusGood else p.statusWarn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(s.aboutDesc, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
        }
        }
    }

    if (showGuideSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGuideSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = p.surface,
            contentColor = p.primaryText,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.buyingGuideTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.primaryText
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.divider)

                val guideItems = if (isBn) PulseCatalog.fullGuideBn else PulseCatalog.fullGuideEn
                guideItems.forEachIndexed { idx, (title, body) ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(body, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                    }
                    if (idx < guideItems.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = s.gigabitGuideTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = p.accent
                )
                val hwTips = if (isBn) PulseCatalog.gigabitHardwareTipsBn else PulseCatalog.gigabitHardwareTipsEn
                hwTips.forEach { (title, body) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceNested)
                            .padding(14.dp)
                    ) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = p.primaryText)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(body, style = MaterialTheme.typography.bodySmall, color = p.secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermStatusLine(label: String, granted: Boolean, grantedText: String, missingText: String) {
    val p = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusDot(if (granted) p.statusGood else p.statusWarn)
            Text(label, style = MaterialTheme.typography.bodySmall, color = p.primaryText)
        }
        Text(
            text = if (granted) grantedText else missingText,
            style = MaterialTheme.typography.labelSmall,
            color = if (granted) p.statusGood else p.secondaryText
        )
    }
}

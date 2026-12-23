package com.pulsenet.speedtest.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.MatteCard
import com.pulsenet.speedtest.ui.components.PulseChip
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    hasLocation: Boolean,
    hasPhoneState: Boolean,
    hasNearbyWifi: Boolean,
    hasNotifications: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRequestAllPermissions: () -> Unit,
    onContinue: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quick language picker right on welcome screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PulseChip(
                    text = "English",
                    selected = language == AppLanguage.EN,
                    onClick = { onSelectLanguage(AppLanguage.EN) }
                )
                PulseChip(
                    text = "বাংলা",
                    selected = language == AppLanguage.BN,
                    onClick = { onSelectLanguage(AppLanguage.BN) }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Crisp matte accent badge icon
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(p.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PulseIcons.Speed,
                contentDescription = null,
                tint = p.onAccent,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = s.welcomeTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = p.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = s.welcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = p.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Permission cards
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PermissionRowCard(
                icon = PulseIcons.Wifi,
                title = s.permLocationTitle,
                desc = s.permLocationDesc,
                badge = if (hasLocation) s.granted else s.required,
                isGranted = hasLocation
            )
            PermissionRowCard(
                icon = PulseIcons.Cellular,
                title = s.permPhoneTitle,
                desc = s.permPhoneDesc,
                badge = if (hasPhoneState) s.granted else s.required,
                isGranted = hasPhoneState
            )
            PermissionRowCard(
                icon = PulseIcons.Quality,
                title = s.permWifiTitle,
                desc = s.permWifiDesc,
                badge = if (hasNearbyWifi) s.granted else s.required,
                isGranted = hasNearbyWifi
            )
            PermissionRowCard(
                icon = PulseIcons.AppsShield,
                title = s.permNotifTitle,
                desc = s.permNotifDesc,
                badge = if (hasNotifications) s.granted else s.optional,
                isGranted = hasNotifications
            )
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRequestAllPermissions,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = p.accent,
                contentColor = p.onAccent
            )
        ) {
            Text(
                text = s.grantAllPermissions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = s.continueWithoutAll,
                style = MaterialTheme.typography.labelLarge,
                color = p.secondaryText
            )
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    desc: String,
    badge: String,
    isGranted: Boolean
) {
    val p = LocalPulsePalette.current
    MatteCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                    imageVector = if (isGranted) PulseIcons.Check else icon,
                    contentDescription = null,
                    tint = if (isGranted) p.statusGood else p.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGranted) p.statusGood else p.secondaryText
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.secondaryText
                )
            }
        }
    }
}

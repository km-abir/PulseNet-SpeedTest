package com.pulsenet.speedtest.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.components.MatteCard
import com.pulsenet.speedtest.ui.components.PulseChip
import com.pulsenet.speedtest.ui.components.tactileClick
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
    val allCoreGranted = hasLocation && hasPhoneState && hasNearbyWifi
    val allGranted = allCoreGranted && hasNotifications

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

        // Clean electric-blue brand badge
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(p.accent, Color(0xFF00B4FF))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = PulseIcons.Speed,
                contentDescription = null,
                tint = Color.White,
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
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

        Spacer(modifier = Modifier.height(24.dp))

        if (!allCoreGranted) {
            // Step 1: Primary action is Grant Permissions
            Button(
                onClick = onRequestAllPermissions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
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

            // Clearly highlighted Continue capsule so users never miss it
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(p.accentSubtle)
                    .tactileClick(pressedScale = 0.97f, onClick = onContinue),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = s.continueWithoutAll,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accent
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = PulseIcons.ChevronRight,
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            // Permissions granted -> elevate Continue into the vivid hero gradient CTA capsule!
            if (!allGranted) {
                TextButton(
                    onClick = onRequestAllPermissions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.grantAllPermissions,
                        style = MaterialTheme.typography.labelLarge,
                        color = p.secondaryText
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = PulseIcons.Check,
                        contentDescription = null,
                        tint = p.statusGood,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.allPermissionsReady,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = p.statusGood
                    )
                }
            }

            val ctaGradient = Brush.horizontalGradient(
                colors = listOf(p.downloadAccent, p.accent)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(ctaGradient)
                    .tactileClick(pressedScale = 0.965f, onClick = onContinue),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = s.continueWithoutAll,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = PulseIcons.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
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
    val badgeColor by animateColorAsState(
        targetValue = if (isGranted) p.statusGood else p.secondaryText,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "perm_badge_color"
    )
    MatteCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isGranted) p.statusGood.copy(alpha = 0.14f) else p.surfaceNested),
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
                        fontWeight = if (isGranted) FontWeight.SemiBold else FontWeight.Medium,
                        color = badgeColor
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

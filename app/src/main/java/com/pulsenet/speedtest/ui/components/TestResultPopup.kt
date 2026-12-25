package com.pulsenet.speedtest.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsenet.speedtest.data.SpeedCategory
import com.pulsenet.speedtest.data.SpeedUnit
import com.pulsenet.speedtest.data.TestPopupSummary
import com.pulsenet.speedtest.data.formatLatencyMs
import com.pulsenet.speedtest.i18n.AppLanguage
import com.pulsenet.speedtest.i18n.LocalStrings
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import java.util.Locale

@Composable
fun TestResultPopupOverlay(
    summary: TestPopupSummary?,
    language: AppLanguage,
    unit: SpeedUnit,
    onDismiss: () -> Unit
) {
    val p = LocalPulsePalette.current
    val s = LocalStrings.current
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current

    AnimatedVisibility(
        visible = summary != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        val backdropInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (p.isDark) 0.76f else 0.48f))
                .clickable(interactionSource = backdropInteraction, indication = null) { onDismiss() }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (summary != null) {
                val cardInteraction = remember { MutableInteractionSource() }
                val r = summary.primaryResult
                val video = summary.video
                val verdict = when {
                    summary.score >= 88 -> s.verdictExcellent
                    summary.score >= 74 -> s.verdictGood
                    summary.score >= 58 -> s.verdictAverage
                    summary.score >= 42 -> s.verdictWeak
                    else -> s.verdictPoor
                }

                val gamingTag = when {
                    !r.hasValidPing -> s.probeBlockedLabel
                    r.pingMs <= 55 && r.jitterMs <= 12 && r.packetLossPercent <= 0.5 -> s.popupGamingGreat
                    r.pingMs <= 105 && r.packetLossPercent <= 2.0 -> s.popupGamingOk
                    else -> s.popupGamingLag
                }
                val callsTag = if (r.uploadMbps >= 5.0 && (!r.hasValidPing || r.jitterMs <= 18)) s.popupCallsClear else s.popupCallsFair
                val pingLabelText = if (r.hasValidPing) formatLatencyMs(r.pingMs, s.naLabel) else s.naLabel
                val bloatLabelText = if (r.hasValidLoadedPing) r.bufferbloatGrade else s.naLabel
                val jitterLabelText = if (r.hasValidPing && r.jitterMs >= 0.0) {
                    "${s.jitter} ${String.format(Locale.US, "%.1f", r.jitterMs)}ms"
                } else {
                    "${s.jitter} ${s.naLabel}"
                }

                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(
                        initialScale = 0.92f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(tween(160)),
                    exit = scaleOut(targetScale = 0.95f, animationSpec = tween(130)) + fadeOut(tween(130))
                ) {
                    MatteCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = cardInteraction, indication = null) {},
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        // Top Row: Title + ISP Grade Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.popupTitle.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.tertiaryText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = r.ispName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = p.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.accent)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = summary.grade,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = p.onAccent
                                    )
                                    Text(
                                        text = "${summary.score}/100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.onAccent.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = verdict,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.secondaryText
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // HERO: Video Streaming Resolution Capability Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(p.surfaceNested)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = s.popupVideoTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.tertiaryText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (i in 1..5) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 12.dp, height = 5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (i <= video.tierLevel) {
                                                        when {
                                                            video.tierLevel >= 4 -> p.downloadAccent
                                                            video.tierLevel == 3 -> p.accent
                                                            else -> p.statusWarn
                                                        }
                                                    } else p.divider
                                                )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = video.resolutionLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.primaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isBn) video.descBn else video.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.secondaryText
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 3-Up Experience Strip: Reels | Gaming | Calls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopupTagCell(
                                label = s.popupReelsLabel,
                                value = if (isBn) video.reelsSmoothBn else video.reelsSmoothEn,
                                modifier = Modifier.weight(1f)
                            )
                            PopupTagCell(
                                label = s.popupGamingLabel,
                                value = gamingTag,
                                modifier = Modifier.weight(1f)
                            )
                            PopupTagCell(
                                label = s.popupCallsLabel,
                                value = callsTag,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (summary.modeUsed == SpeedCategory.AUTO && summary.rawResult != null && summary.cacheBdixResult != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PopupSpeedCol(s.modeRaw, summary.rawResult.downloadMbps, unit, Modifier.weight(1f), p.accent)
                                PopupSpeedCol(s.bdixShort, summary.cacheBdixResult.downloadMbps, unit, Modifier.weight(1f), p.downloadAccent)
                                PopupSpeedCol(s.upload, summary.primaryResult.uploadMbps, unit, Modifier.weight(1f), p.accentSecondary)
                                Column(modifier = Modifier.weight(0.8f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(s.ping, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                                    Text(pingLabelText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = p.primaryText)
                                    Text("${s.bufferbloat} $bloatLabelText", style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PopupSpeedCol(s.download, r.downloadMbps, unit, Modifier.weight(1f), p.downloadAccent)
                                PopupSpeedCol(s.upload, r.uploadMbps, unit, Modifier.weight(1f), p.accentSecondary)
                                Column(modifier = Modifier.weight(0.9f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(s.ping, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText)
                                    Text(pingLabelText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = p.primaryText)
                                    Text(jitterLabelText, style = MaterialTheme.typography.labelSmall, color = p.secondaryText)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons: Share + Done
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .background(p.surfaceNested)
                                    .tactileClick {
                                        val shareText = buildString {
                                            appendLine("PulseNet-SpeedTest · ${r.ispName}")
                                            appendLine("Score: ${summary.score}/100 (Grade ${summary.grade})")
                                            appendLine("Video Streaming: ${video.resolutionLabel}")
                                            if (summary.rawResult != null) {
                                                appendLine("Raw Speed: ${formatNum(summary.rawResult.downloadMbps)} Mbps (${formatNum(summary.rawResult.downloadMbps / 8)} MB/s)")
                                            }
                                            if (summary.cacheBdixResult != null) {
                                                appendLine("Cache/BDIX: ${formatNum(summary.cacheBdixResult.downloadMbps)} Mbps (${formatNum(summary.cacheBdixResult.downloadMbps / 8)} MB/s)")
                                            }
                                            appendLine("Upload: ${formatNum(r.uploadMbps)} Mbps · Ping: $pingLabelText · $jitterLabelText")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, s.popupShareBtn))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(PulseIcons.Share, contentDescription = null, tint = p.primaryText, modifier = Modifier.size(16.dp))
                                    Text(s.popupShareBtn, style = MaterialTheme.typography.labelLarge, color = p.primaryText)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .background(p.accent)
                                    .tactileClick { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.popupDoneBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = p.onAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupTagCell(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalPulsePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceNested)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = p.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PopupSpeedCol(
    label: String,
    mbps: Double,
    unit: SpeedUnit,
    modifier: Modifier = Modifier,
    valueColor: Color = LocalPulsePalette.current.primaryText
) {
    val p = LocalPulsePalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.tertiaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(formatSpeedPair(mbps, unit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${formatNum(mbps * 0.125)} MB/s", style = MaterialTheme.typography.labelSmall, color = p.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

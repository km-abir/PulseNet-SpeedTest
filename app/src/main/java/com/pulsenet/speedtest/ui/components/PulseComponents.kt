package com.pulsenet.speedtest.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsenet.speedtest.data.ChannelUsage
import com.pulsenet.speedtest.data.SpeedSample
import com.pulsenet.speedtest.data.SpeedUnit
import com.pulsenet.speedtest.data.TestPhase
import com.pulsenet.speedtest.ui.icons.PulseIcons
import com.pulsenet.speedtest.ui.theme.LocalPulsePalette
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

val FloatingNavPillHeight = 64.dp
val FloatingNavBottomMargin = 12.dp
val FloatingNavScrollClearance = FloatingNavPillHeight + FloatingNavBottomMargin + 32.dp

val PulseEaseOut = CubicBezierEasing(0.18f, 0.92f, 0.24f, 1f)

/**
 * Conditionally attaches [Modifier.hazeSource] ONLY when [state] is non-null.
 * On SOLID_LOW_RAM devices [state] is null so zero offscreen GraphicsLayer buffers are allocated.
 */
fun Modifier.optionalHazeSource(state: HazeState?, key: Any? = null): Modifier =
    if (state != null) this.hazeSource(state = state, key = key) else this

/**
 * Apple-tuned Liquid Glass style for the floating navigation capsule only (strict two-layer rule).
 */
@Composable
fun rememberPulseGlassStyle(
    shape: ContinuousRoundedCornerShape,
    isLiteGlass: Boolean = false
): GlassStyle {
    val p = LocalPulsePalette.current
    val baseTint = if (p.isDark) {
        Color(0xFF090C12).copy(alpha = 0.88f)
    } else {
        Color(0xFFF8FAFC).copy(alpha = 0.88f)
    }
    val fallback = if (p.isDark) {
        Color(0xFF0C1018).copy(alpha = 0.97f)
    } else {
        Color.White.copy(alpha = 0.97f)
    }
    val blurDp = if (isLiteGlass) 24.dp else 32.dp
    val specular = if (p.isDark) 0.12f else 0.26f
    val ambient = if (p.isDark) 0.04f else 0.09f
    val whitePt = if (p.isDark) -0.26f else 0.20f
    val contrastVal = if (p.isDark) 0.06f else 0.04f
    val rimIntensity = if (p.isDark) 0.14f else 0.38f
    val rimWidth = 0.75.dp
    val outlineColor = if (p.isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color.Black.copy(alpha = 0.09f)
    }
    val topBottomOutline = if (p.isDark) 0.24f else 0.32f
    val bgColor = p.background

    return remember(
        shape,
        isLiteGlass,
        baseTint,
        fallback,
        blurDp,
        specular,
        ambient,
        whitePt,
        contrastVal,
        rimIntensity,
        rimWidth,
        outlineColor,
        topBottomOutline,
        bgColor,
        p.isDark
    ) {
        GlassStyle.regular.then {
            shape(shape)
            backgroundColor(bgColor)
            tint(baseTint)
            fallbackColor(fallback)
            optics {
                copy(blurRadius = OpticalSizeValue.Fixed(blurDp))
            }
            specularIntensity(specular)
            ambientResponse(ambient)
            whitePoint(whitePt)
            contrast(contrastVal)
            chromaticAberrationStrength(0f)
            rimHighlight(rimIntensity, rimWidth, 0f)
            edgeOutline(outlineColor, 0.75.dp, topAndBottomStrength = topBottomOutline)
        }
    }
}

/**
 * Fluid Apple-inspired press physics: instant damped press-down + lively spring release + haptic tick.
 */
fun Modifier.tactileClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = if (pressed && enabled) {
            tween(durationMillis = 80, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.56f, stiffness = 420f)
        },
        label = "tactile_scale"
    )
    val haptics = LocalHapticFeedback.current
    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled
        ) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/**
 * Borderless, sculpted Apple-style tonal surface group.
 * Eliminates harsh grey outlines ("box soup") in favor of clean tonal depth on pure AMOLED #000000
 * and crisp pure white on light canvas.
 */
@Composable
fun MatteCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPulsePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .clip(shape)
        .background(p.surface)
        .let { m ->
            if (onClick != null) m.tactileClick(pressedScale = 0.98f, onClick = onClick) else m
        }

    Column(
        modifier = base.padding(contentPadding),
        content = content
    )
}

/**
 * Collapsible borderless Apple-style grouped disclosure surface with fluid spring reveal.
 */
@Composable
fun CollapsibleMatteCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPulsePalette.current
    val chevronRotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
        label = "accordion_chevron"
    )

    MatteCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tactileClick(pressedScale = 0.985f, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = p.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!expanded && summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingAction()
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = PulseIcons.ChevronDown,
                contentDescription = null,
                tint = p.tertiaryText,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotationState.value }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 320f)) + fadeIn(tween(220)),
            exit = shrinkVertically(spring(dampingRatio = 0.84f, stiffness = 360f)) + fadeOut(tween(150))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.5.dp, color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

/**
 * Clean full-capsule pill button/filter — zero boxy rectangular outlines.
 */
@Composable
fun PulseChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color? = null,
    selectedFg: Color? = null
) {
    val p = LocalPulsePalette.current
    val activeBg = selectedBg ?: p.accent
    val activeFg = selectedFg ?: p.onAccent
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else p.surfaceNested,
        animationSpec = tween(220, easing = PulseEaseOut),
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeFg else p.secondaryText,
        animationSpec = tween(220, easing = PulseEaseOut),
        label = "chip_fg"
    )
    val chipScaleState = animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 420f),
        label = "chip_select_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val sc = chipScaleState.value
                scaleX = sc
                scaleY = sc
            }
            .clip(CircleShape)
            .background(bg)
            .tactileClick(pressedScale = 0.93f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Apple iOS / macOS borderless capsule segmented control with spring-sliding active pill.
 */
@Composable
fun PulseSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(p.surfaceNested)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segWidth = maxWidth / count
        val safeIdx = selectedIndex.coerceIn(0, count - 1)
        val indicatorOffsetState = animateDpAsState(
            targetValue = segWidth * safeIdx,
            animationSpec = spring(
                dampingRatio = 0.74f,
                stiffness = 340f
            ),
            label = "seg_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                .width(segWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(p.accent)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIdx
                val textColor by animateColorAsState(
                    targetValue = if (selected) p.onAccent else p.secondaryText,
                    animationSpec = tween(220, easing = PulseEaseOut),
                    label = "seg_text_$idx"
                )
                val labelScaleState = animateFloatAsState(
                    targetValue = if (selected) 1.03f else 0.97f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                    label = "seg_scale_$idx"
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled
                        ) {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            val sc = labelScaleState.value
                            scaleX = sc
                            scaleY = sc
                        }
                    )
                }
            }
        }
    }
}

/**
 * Ultra-minimal borderless typographic mode switcher (Auto · Raw · BDIX) with a crisp
 * spring-sliding underline — inspired by Apple Music & Google Pixel stock top tabs.
 */
@Composable
fun MinimalModeTabStrip(
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    weights: List<Float>? = null
) {
    val p = LocalPulsePalette.current
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = modifier.height(34.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val safeIdx = selectedIndex.coerceIn(0, count - 1)
        val resolvedWeights = if (weights != null && weights.size == options.size) weights else List(count) { 1f }
        val totalWeight = resolvedWeights.sum().coerceAtLeast(1f)
        val startFraction = resolvedWeights.take(safeIdx).sum() / totalWeight
        val slotWidth = maxWidth * (resolvedWeights[safeIdx] / totalWeight)
        val targetUnderlineWidth = (slotWidth * 0.44f).coerceIn(26.dp, 56.dp)
        val targetOffset = (maxWidth * startFraction + (slotWidth - targetUnderlineWidth) / 2f).coerceAtLeast(0.dp)
        val offsetState = animateDpAsState(
            targetValue = targetOffset,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "mode_underline_offset"
        )
        val underlineWidthState = animateDpAsState(
            targetValue = targetUnderlineWidth,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "mode_underline_width"
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIdx
                val fg by animateColorAsState(
                    targetValue = if (selected) p.primaryText else p.tertiaryText,
                    animationSpec = tween(220, easing = PulseEaseOut),
                    label = "mode_fg_$idx"
                )
                val scaleState = animateFloatAsState(
                    targetValue = if (selected) 1.04f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                    label = "mode_scale_$idx"
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(resolvedWeights[idx])
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled
                        ) {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            letterSpacing = (-0.1).sp
                        ),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            val sc = scaleState.value
                            scaleX = sc
                            scaleY = sc
                        }
                    )
                }
            }
        }

        // Crisp electric-blue sliding active underline
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(offsetState.value.roundToPx(), 0) }
                .width(underlineWidthState.value)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(listOf(p.downloadAccent, p.accent))
                )
        )
    }
}

@Immutable
data class NavItem(
    val label: String,
    val icon: ImageVector
)

/**
 * Apple Music Android–style floating capsule bottom navigation pill.
 * Uses real Haze 2.2.0 Liquid Glass on capable devices and bypasses Haze completely
 * (zero offscreen layers/shaders) on SOLID_LOW_RAM devices.
 */
@Composable
fun PulseBottomNavBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState?,
    performanceMode: HazePerformanceMode?,
    isLiteGlass: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val haptics = LocalHapticFeedback.current
    val pillShape = remember { ContinuousRoundedCornerShape(28.dp) }
    val activeCapsuleShape = remember { ContinuousRoundedCornerShape(24.dp) }
    val useGlass = hazeState != null && performanceMode != null

    val containerMod = if (useGlass) {
        val glassStyle = rememberPulseGlassStyle(
            shape = pillShape,
            isLiteGlass = isLiteGlass
        )
        Modifier
            .fillMaxWidth()
            .height(FloatingNavPillHeight)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle,
                performanceMode = performanceMode
            )
            .clip(pillShape)
    } else {
        Modifier
            .fillMaxWidth()
            .height(FloatingNavPillHeight)
            .clip(pillShape)
            .background(p.surface.copy(alpha = 0.97f))
            .border(BorderStroke(0.5.dp, p.border), pillShape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(bottom = FloatingNavBottomMargin)
    ) {
        BoxWithConstraints(
            modifier = containerMod.padding(4.dp)
        ) {
            val count = items.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val safeIdx = selectedIndex.coerceIn(0, count - 1)
            val indicatorOffsetState = animateDpAsState(
                targetValue = tabWidth * safeIdx,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 360f
                ),
                label = "nav_indicator_slide"
            )

            val indicatorBg = if (p.isDark) {
                p.accent.copy(alpha = 0.20f)
            } else {
                p.accent.copy(alpha = 0.13f)
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(activeCapsuleShape)
                    .background(indicatorBg)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val selected = idx == safeIdx
                    val inactiveColor = if (useGlass) p.primaryText.copy(alpha = 0.68f) else p.secondaryText
                    val fgColor by animateColorAsState(
                        targetValue = if (selected) p.accent else inactiveColor,
                        animationSpec = tween(220, easing = PulseEaseOut),
                        label = "nav_fg_$idx"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val tabScaleState = animateFloatAsState(
                        targetValue = if (pressed) 0.88f else if (selected) 1.06f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                        label = "nav_scale_$idx"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val sc = tabScaleState.value
                                scaleX = sc
                                scaleY = sc
                            }
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun mbpsToSweep(mbps: Double): Float {
    if (mbps <= 0.0) return 0f
    return (log10(mbps + 1.0) / log10(1001.0)).toFloat().coerceIn(0f, 1f)
}

/**
 * Signature Ookla × Apple Precision Speed Hero:
 * - When idle: Iconic circular `GO` precision ring with crisp cyan-blue gradient rim
 * - On tap: Fluid spring morph into a 236.dp calibrated speedometer arc with live gradient sweep,
 *   glowing tip dot, tabular live readout, and integrated bottom waveform sparkline.
 * Zero per-frame allocations (all strokes, brushes, and tick geometry cached in drawWithCache).
 */
@Composable
fun OoklaAppleSpeedHero(
    isTesting: Boolean,
    mbps: Double,
    progress: Float = 0f,
    unit: SpeedUnit,
    phase: TestPhase,
    goLabel: String,
    modeCaption: String,
    phaseText: String,
    stopLabel: String,
    downloadSamples: List<SpeedSample>,
    uploadSamples: List<SpeedSample>,
    onStartOrStop: () -> Unit,
    onTapUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 266.dp)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isTesting,
            transitionSpec = {
                (fadeIn(tween(300, easing = PulseEaseOut)) +
                    scaleIn(spring(dampingRatio = 0.74f, stiffness = 300f), initialScale = 0.84f))
                    .togetherWith(
                        fadeOut(tween(190)) +
                            scaleOut(tween(210, easing = PulseEaseOut), targetScale = 0.88f)
                    )
            },
            label = "go_gauge_morph"
        ) { active ->
            if (!active) {
                CircularGoOrb(
                    goLabel = goLabel,
                    modeCaption = modeCaption,
                    onClick = onStartOrStop
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PrecisionSpeedGauge(
                        mbps = mbps,
                        unit = unit,
                        phaseLabel = phaseText,
                        phase = phase,
                        downloadSamples = downloadSamples,
                        uploadSamples = uploadSamples,
                        onTapUnit = onTapUnit
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .height(3.dp)
                            .clip(CircleShape),
                        color = if (phase == TestPhase.UPLOAD) p.accentSecondary else p.downloadAccent,
                        trackColor = p.surfaceNested,
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(p.statusBad.copy(alpha = 0.14f))
                            .tactileClick(pressedScale = 0.93f, onClick = onStartOrStop)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = PulseIcons.Stop,
                                contentDescription = null,
                                tint = p.statusBad,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stopLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.statusBad
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularGoOrb(
    goLabel: String,
    modeCaption: String,
    onClick: () -> Unit
) {
    val p = LocalPulsePalette.current
    val dlColor = p.downloadAccent
    val accentColor = p.accent
    val ringTrack = if (p.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val orbFill = p.surface

    Box(
        modifier = Modifier
            .size(196.dp)
            .tactileClick(pressedScale = 0.93f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val outerStrokePx = 3.dp.toPx()
                    val outerInset = outerStrokePx / 2f + 4.dp.toPx()
                    val minDim = size.minDimension
                    if (minDim <= outerInset * 2f + 16f) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val outerStroke = Stroke(width = outerStrokePx, cap = StrokeCap.Round)
                    val hairlineStroke = Stroke(width = 0.75.dp.toPx())
                    val innerRadius = ((minDim / 2f) - 14.dp.toPx()).coerceAtLeast(1f)
                    val outerRadius = ((minDim / 2f) - outerInset).coerceAtLeast(1f)
                    val center = Offset(size.width / 2f, size.height / 2f)

                    val gradientRingBrush = Brush.linearGradient(
                        colors = listOf(dlColor, accentColor, dlColor.copy(alpha = 0.55f)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )

                    onDrawBehind {
                        drawCircle(
                            color = orbFill,
                            radius = innerRadius,
                            center = center
                        )
                        drawCircle(
                            color = ringTrack,
                            radius = outerRadius,
                            center = center,
                            style = hairlineStroke
                        )
                        drawCircle(
                            brush = gradientRingBrush,
                            radius = outerRadius,
                            center = center,
                            style = outerStroke
                        )
                    }
                }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = goLabel,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 36.sp,
                    letterSpacing = 1.8.sp
                ),
                fontWeight = FontWeight.Bold,
                color = p.primaryText
            )
            if (modeCaption.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = modeCaption.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = p.downloadAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 156.dp)
                )
            }
        }
    }
}

/**
 * Calibrated 236.dp precision speedometer arc with multi-stop sweep gradient,
 * glowing active tip marker, and integrated mini waveform.
 */
@Composable
fun PrecisionSpeedGauge(
    mbps: Double,
    unit: SpeedUnit,
    phaseLabel: String,
    phase: TestPhase,
    downloadSamples: List<SpeedSample> = emptyList(),
    uploadSamples: List<SpeedSample> = emptyList(),
    onTapUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val animatedSweepState = animateFloatAsState(
        targetValue = mbpsToSweep(mbps),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "gauge_sweep"
    )
    val animatedNum by animateFloatAsState(
        targetValue = mbps.toFloat(),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "gauge_num"
    )

    val primaryVal = animatedNum.toDouble() * unit.multiplierFromMbps
    val secondaryUnit = if (unit == SpeedUnit.MBPS) SpeedUnit.MB_S else SpeedUnit.MBPS
    val secondaryVal = animatedNum.toDouble() * secondaryUnit.multiplierFromMbps

    val isUpload = phase == TestPhase.UPLOAD
    val trackColor = if (p.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val startCol = if (isUpload) p.accent else p.downloadAccent
    val endCol = if (isUpload) p.accentSecondary else p.accent
    val tickColorInactive = if (p.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)

    Box(
        modifier = modifier.size(236.dp),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val strokePx = 10.dp.toPx()
                    val inset = strokePx / 2f + 10.dp.toPx()
                    if (size.minDimension <= inset * 2f + 8f) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 140f
                    val totalSweep = 260f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = (size.width / 2f) - inset
                    val innerR = radius - strokePx * 1.15f
                    val tipRadius = strokePx * 0.48f

                    val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val activeBrush = Brush.linearGradient(
                        colors = listOf(startCol, endCol),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f)
                    )

                    val tickCount = 25
                    val tickFracs = FloatArray(tickCount)
                    val tickStarts = Array(tickCount) { Offset.Zero }
                    val tickEnds = Array(tickCount) { Offset.Zero }
                    val tickWidths = FloatArray(tickCount)

                    for (i in 0 until tickCount) {
                        val frac = i / (tickCount - 1).toFloat()
                        val rad = (startAngle + totalSweep * frac) * PI / 180.0
                        val major = i % 4 == 0
                        val len = if (major) 7.dp.toPx() else 3.dp.toPx()
                        val c = cos(rad).toFloat()
                        val s = sin(rad).toFloat()
                        tickFracs[i] = frac
                        tickStarts[i] = Offset(cx + innerR * c, cy + innerR * s)
                        tickEnds[i] = Offset(cx + (innerR - len) * c, cy + (innerR - len) * s)
                        tickWidths[i] = if (major) 1.8.dp.toPx() else 1.dp.toPx()
                    }

                    onDrawBehind {
                        val sweep = animatedSweepState.value
                        drawArc(
                            color = trackColor,
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = arcStroke
                        )

                        if (sweep > 0.004f) {
                            drawArc(
                                brush = activeBrush,
                                startAngle = startAngle,
                                sweepAngle = totalSweep * sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = arcStroke
                            )
                            val tipRad = (startAngle + totalSweep * sweep) * PI / 180.0
                            val tipPos = Offset(
                                cx + radius * cos(tipRad).toFloat(),
                                cy + radius * sin(tipRad).toFloat()
                            )
                            drawCircle(
                                color = Color.White,
                                radius = tipRadius,
                                center = tipPos
                            )
                        }

                        for (i in 0 until tickCount) {
                            val isActiveTick = tickFracs[i] <= sweep && sweep > 0.01f
                            drawLine(
                                color = if (isActiveTick) startCol else tickColorInactive,
                                start = tickStarts[i],
                                end = tickEnds[i],
                                strokeWidth = tickWidths[i],
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
        )

        Column(
            modifier = Modifier.padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = phaseLabel.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = if (isUpload) p.accentSecondary else p.downloadAccent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 136.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatNum(primaryVal),
                style = MaterialTheme.typography.displayLarge,
                color = p.primaryText
            )
            Text(
                text = unit.label,
                style = MaterialTheme.typography.titleMedium,
                color = p.secondaryText,
                modifier = Modifier
                    .clip(CircleShape)
                    .tactileClick(pressedScale = 0.92f, onClick = onTapUnit)
                    .padding(horizontal = 10.dp, vertical = 1.dp)
            )
            if (mbps > 0.05) {
                Text(
                    text = "${formatNum(secondaryVal)} ${secondaryUnit.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.tertiaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Integrated live waveform neatly nestled in the open bottom arc window
        if (downloadSamples.size >= 2 || uploadSamples.size >= 2) {
            SpeedSparkline(
                downloadSamples = downloadSamples,
                uploadSamples = uploadSamples,
                showGrid = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .width(116.dp)
                    .height(24.dp)
            )
        }
    }
}

/**
 * Flat precision throughput sparkline using `drawWithCache` and reused Paths.
 * Download = Cyan-Teal, Upload = Violet.
 */
@Composable
fun SpeedSparkline(
    downloadSamples: List<SpeedSample>,
    uploadSamples: List<SpeedSample>,
    showGrid: Boolean = true,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val dlColor = p.downloadAccent
    val dlFill = p.downloadAccent.copy(alpha = 0.14f)
    val ulColor = p.accentSecondary
    val ulFill = p.accentSecondary.copy(alpha = 0.12f)
    val gridColor = p.divider

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val lineStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val gridStrokeWidth = 0.75.dp.toPx()
            val yPad = 2.dp.toPx()
            val yTop = h * 0.3f
            val yBottom = h * 0.7f
            val path = Path()
            val fill = Path()

            fun populatePaths(samples: List<SpeedSample>, allMax: Double) {
                path.reset()
                fill.reset()
                val denom = (samples.size - 1).coerceAtLeast(1)
                var prevX = 0f
                var prevY = 0f
                for (idx in samples.indices) {
                    val x = (idx.toFloat() / denom) * w
                    val y = h - ((samples[idx].mbps / allMax).toFloat().coerceIn(0f, 1f) * (h * 0.85f)) - yPad
                    if (idx == 0) {
                        path.moveTo(x, y)
                        fill.moveTo(x, h)
                        fill.lineTo(x, y)
                    } else {
                        val cx = (prevX + x) * 0.5f
                        path.cubicTo(cx, prevY, cx, y, x, y)
                        fill.cubicTo(cx, prevY, cx, y, x, y)
                    }
                    prevX = x
                    prevY = y
                }
                fill.lineTo(w, h)
                fill.close()
            }

            onDrawBehind {
                if (showGrid) {
                    drawLine(gridColor, Offset(0f, yTop), Offset(w, yTop), gridStrokeWidth)
                    drawLine(gridColor, Offset(0f, yBottom), Offset(w, yBottom), gridStrokeWidth)
                }

                val allMax = max(
                    downloadSamples.maxOfOrNull { it.mbps } ?: 0.0,
                    uploadSamples.maxOfOrNull { it.mbps } ?: 0.0
                ).coerceAtLeast(10.0)

                if (downloadSamples.size >= 2) {
                    populatePaths(downloadSamples, allMax)
                    drawPath(fill, color = dlFill)
                    drawPath(path, color = dlColor, style = lineStroke)
                }
                if (uploadSamples.size >= 2) {
                    populatePaths(uploadSamples, allMax)
                    drawPath(fill, color = ulFill)
                    drawPath(path, color = ulColor, style = lineStroke)
                }
            }
        }
    )
}

@Composable
fun LatencyBarsChart(
    latenciesMs: List<Double?>,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    Spacer(
        modifier = modifier.drawWithCache {
            val gap = 2.dp.toPx()
            val maxStroke = 7.dp.toPx()
            onDrawBehind {
                if (latenciesMs.isEmpty()) return@onDrawBehind
                val count = latenciesMs.size
                val barW = ((size.width - gap * (count - 1)) / count.toFloat()).coerceAtLeast(2f)
                val strokeW = barW.coerceAtMost(maxStroke)
                var maxVal = 80.0
                for (i in 0 until count) {
                    val v = latenciesMs[i]
                    if (v != null && v > maxVal) maxVal = v
                }

                for (idx in latenciesMs.indices) {
                    val rtt = latenciesMs[idx]
                    val x = idx * (barW + gap) + barW / 2f
                    if (rtt == null) {
                        drawLine(
                            color = p.statusBad,
                            start = Offset(x, size.height * 0.15f),
                            end = Offset(x, size.height),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val frac = (rtt / maxVal).toFloat().coerceIn(0.1f, 1f)
                        val barH = frac * size.height * 0.9f
                        val col = when {
                            rtt <= 60.0 -> p.statusGood
                            rtt <= 140.0 -> p.statusWarn
                            else -> p.statusBad
                        }
                        drawLine(
                            color = col,
                            start = Offset(x, size.height - barH),
                            end = Offset(x, size.height),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun ChannelCongestionChart(
    channels: List<ChannelUsage>,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    if (channels.isEmpty()) return
    val maxCount = (channels.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            channels.forEach { ch ->
                val heightFrac = if (ch.count == 0) 0.10f else (ch.count.toFloat() / maxCount.toFloat()).coerceIn(0.2f, 1f)
                val barColor = when {
                    ch.isRecommended -> p.downloadAccent
                    ch.isCurrent -> p.accent
                    ch.count >= 4 -> p.statusWarn
                    else -> p.surfaceNested
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (ch.count > 0) {
                        Text(
                            text = "${ch.count}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ch.isCurrent || ch.isRecommended) p.primaryText else p.tertiaryText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(11.dp)
                            .fillMaxHeight(heightFrac * 0.75f)
                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                            .background(barColor)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            channels.forEach { ch ->
                Text(
                    text = "${ch.channel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (ch.isCurrent || ch.isRecommended) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        ch.isRecommended -> p.downloadAccent
                        ch.isCurrent -> p.accent
                        else -> p.tertiaryText
                    }
                )
            }
        }
    }
}

@Composable
fun StatusDot(color: Color, size: Dp = 7.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

fun formatNum(value: Double): String {
    if (value <= 0.0) return "0.0"
    return when {
        value >= 100.0 -> String.format(Locale.US, "%.0f", value)
        value >= 10.0 -> String.format(Locale.US, "%.1f", value)
        else -> String.format(Locale.US, "%.2f", value)
    }
}

fun formatSpeedPair(mbps: Double, unit: SpeedUnit): String {
    if (mbps <= 0.0) return "—"
    val v = mbps * unit.multiplierFromMbps
    return "${formatNum(v)} ${unit.label}"
}

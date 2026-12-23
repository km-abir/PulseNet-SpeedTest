package com.pulsenet.speedtest.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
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

/**
 * Conditionally attaches [Modifier.hazeSource] ONLY when [state] is non-null.
 * On SOLID_LOW_RAM devices [state] is null so zero offscreen GraphicsLayer buffers are allocated.
 */
fun Modifier.optionalHazeSource(state: HazeState?, key: Any? = null): Modifier =
    if (state != null) this.hazeSource(state = state, key = key) else this

/**
 * Shared Apple-tuned Liquid Glass style based on [GlassStyle.regular]:
 * - Deep smoked obsidian glass in dark mode and soft frosted glass in light mode so scrolled text
 *   melts into a clean ambient tint without distracting letters peeking through
 * - Creamy 28.dp blur (20.dp on Lite Glass) with chromatic aberration disabled (0f)
 * - Explicit 96% opaque theme fallback color for unblurred paths
 */
@Composable
fun rememberPulseGlassStyle(
    shape: ContinuousRoundedCornerShape,
    interactiveGrowScale: Float = 1f,
    isLiteGlass: Boolean = false,
    tintOverride: Color? = null,
    fallbackOverride: Color? = null
): GlassStyle {
    val p = LocalPulsePalette.current
    val baseTint = tintOverride ?: if (p.isDark) {
        Color(0xFF0B0E14).copy(alpha = 0.78f)
    } else {
        Color(0xFFF8FAFC).copy(alpha = 0.76f)
    }
    val fallback = fallbackOverride ?: if (p.isDark) {
        Color(0xFF11151D).copy(alpha = 0.96f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val blurDp = if (isLiteGlass) 20.dp else 28.dp
    val specular = if (p.isDark) 0.14f else 0.28f
    val ambient = if (p.isDark) 0.04f else 0.10f
    val whitePt = if (p.isDark) -0.28f else 0.22f
    val contrastVal = if (p.isDark) 0.06f else 0.04f
    val rimIntensity = if (p.isDark) 0.16f else 0.42f
    val rimWidth = if (p.isDark) 0.8.dp else 0.9.dp
    val outlineColor = if (p.isDark) {
        Color.White.copy(alpha = 0.13f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }
    val topBottomOutline = if (p.isDark) 0.28f else 0.36f
    val bgColor = p.background

    return remember(
        shape,
        interactiveGrowScale,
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
            if (interactiveGrowScale > 1f && !isLiteGlass) {
                pressed {
                    scale(interactiveGrowScale)
                    lightingIntensity(0.75f)
                    refractionMultiplier(1.05f)
                    whitePointDelta(if (p.isDark) 0.02f else 0.04f)
                }
            }
        }
    }
}

/**
 * Clean, responsive tactile click with fast press-down and spring release + optional haptic tick.
 */
fun Modifier.tactileClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = if (pressed && enabled) {
            tween(durationMillis = 70, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.58f, stiffness = 480f)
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
 * Flat, matte, high-contrast card surface with crisp 1.dp solid hairline border.
 * Zero gradients, zero specular sheen, zero blur, zero drop shadows.
 */
@Composable
fun MatteCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPulsePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .clip(shape)
        .background(p.surface)
        .border(BorderStroke(1.dp, p.border), shape)
        .let { m ->
            if (onClick != null) m.tactileClick(pressedScale = 0.98f, onClick = onClick) else m
        }

    Column(
        modifier = base.padding(contentPadding),
        content = content
    )
}

/**
 * Collapsible accordion MatteCard with crisp header, summary line when collapsed,
 * optional trailing action chip, and spring-animated chevron & expansion.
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
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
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
                    fontWeight = FontWeight.Bold,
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
                tint = p.secondaryText,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotationState.value }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) + fadeIn(tween(200)),
            exit = shrinkVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) + fadeOut(tween(150))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = p.divider)
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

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
    val shape = RoundedCornerShape(10.dp)
    val activeBg = selectedBg ?: p.accent
    val activeFg = selectedFg ?: p.onAccent
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else p.surfaceNested,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeFg else p.secondaryText,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chip_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeBg else p.border,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chip_border"
    )
    val chipScaleState = animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "chip_select_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val sc = chipScaleState.value
                scaleX = sc
                scaleY = sc
            }
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .tactileClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Flat matte segmented control for inline Settings cards (always solid matte).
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
    val outerShape = RoundedCornerShape(12.dp)
    val thumbShape = RoundedCornerShape(9.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(outerShape)
            .background(p.surfaceNested)
            .border(1.dp, p.border, outerShape)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segWidth = maxWidth / count
        val safeIdx = selectedIndex.coerceIn(0, count - 1)
        val indicatorOffsetState = animateDpAsState(
            targetValue = segWidth * safeIdx,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 360f
            ),
            label = "seg_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                .width(segWidth)
                .fillMaxHeight()
                .clip(thumbShape)
                .background(p.accent)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIdx
                val textColor by animateColorAsState(
                    targetValue = if (selected) p.onAccent else p.secondaryText,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "seg_text_$idx"
                )
                val labelScaleState = animateFloatAsState(
                    targetValue = if (selected) 1.03f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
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
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
 * Floating Hybrid Liquid Glass segmented pill (used for Speed tab Auto / Raw / Cache control).
 * Uses real Haze 2.2.0 refraction when [hazeState] & [performanceMode] are active, and falls back
 * to a zero-shader solid matte pill on SOLID_LOW_RAM devices.
 */
@Composable
fun FloatingGlassSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    hazeState: HazeState?,
    performanceMode: HazePerformanceMode?,
    isLiteGlass: Boolean = false,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val haptics = LocalHapticFeedback.current
    val outerShape = remember { ContinuousRoundedCornerShape(23.dp) }
    val thumbShape = remember { ContinuousRoundedCornerShape(19.dp) }
    val useGlass = hazeState != null && performanceMode != null

    val surfaceMod = if (useGlass) {
        val glassStyle = rememberPulseGlassStyle(
            shape = outerShape,
            interactiveGrowScale = 1.03f,
            isLiteGlass = isLiteGlass
        )
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle,
                performanceMode = performanceMode,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Center,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System
            )
            .clip(outerShape)
    } else {
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(outerShape)
            .background(p.surface.copy(alpha = 0.96f))
            .border(BorderStroke(1.dp, p.border), outerShape)
    }

    BoxWithConstraints(
        modifier = modifier
            .then(surfaceMod)
            .padding(4.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segWidth = maxWidth / count
        val safeIdx = selectedIndex.coerceIn(0, count - 1)
        val indicatorOffsetState = animateDpAsState(
            targetValue = segWidth * safeIdx,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 360f
            ),
            label = "glass_seg_thumb"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                .width(segWidth)
                .fillMaxHeight()
                .clip(thumbShape)
                .background(p.accent)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIdx
                val unselectedColor = if (useGlass) p.primaryText.copy(alpha = 0.74f) else p.secondaryText
                val textColor by animateColorAsState(
                    targetValue = if (selected) p.onAccent else unselectedColor,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "glass_seg_text_$idx"
                )
                val labelScaleState = animateFloatAsState(
                    targetValue = if (selected) 1.03f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                    label = "glass_seg_scale_$idx"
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
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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
 * Compact floating Hybrid Liquid Glass action pill (e.g., Scan All / Stop on Apps tab)
 * featuring Apple-style gentle grow-on-press (`scale(1.06f)`) in glass mode and zero Haze overhead
 * on SOLID_LOW_RAM devices.
 */
@Composable
fun FloatingGlassActionPill(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    hazeState: HazeState?,
    performanceMode: HazePerformanceMode?,
    isLiteGlass: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val haptics = LocalHapticFeedback.current
    val pillShape = remember { ContinuousRoundedCornerShape(24.dp) }
    val useGlass = hazeState != null && performanceMode != null
    val interactionSource = remember { MutableInteractionSource() }

    val tintColor = if (isActive) p.statusBad.copy(alpha = 0.80f) else p.accent.copy(alpha = 0.82f)
    val fallbackColor = if (isActive) p.statusBad.copy(alpha = 0.94f) else p.accent.copy(alpha = 0.94f)
    val contentColor = if (isActive) Color.White else p.onAccent

    val pillModifier = if (useGlass) {
        val glassStyle = rememberPulseGlassStyle(
            shape = pillShape,
            interactiveGrowScale = 1.06f,
            isLiteGlass = isLiteGlass,
            tintOverride = tintColor,
            fallbackOverride = fallbackColor
        )
        Modifier
            .height(48.dp)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle,
                performanceMode = performanceMode,
                interactionSource = interactionSource,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Center,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System
            )
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else {
        val bg by animateColorAsState(
            targetValue = if (isActive) p.statusBad else p.accent,
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            label = "fab_solid_bg"
        )
        Modifier
            .height(48.dp)
            .clip(pillShape)
            .background(bg)
            .border(BorderStroke(1.dp, p.border), pillShape)
            .tactileClick(pressedScale = 0.95f, onClick = onClick)
    }

    Row(
        modifier = modifier
            .then(pillModifier)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1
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
 * Uses real Haze 2.2.0 Liquid Glass (`GlassStyle.regular`) on capable devices and bypasses Haze
 * completely (zero offscreen layers/shaders) on SOLID_LOW_RAM devices.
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
            .border(BorderStroke(1.dp, p.border), pillShape)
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
                    stiffness = 380f
                ),
                label = "nav_indicator_slide"
            )

            val indicatorBg = if (p.isDark) {
                p.accent.copy(alpha = 0.22f)
            } else {
                p.accent.copy(alpha = 0.15f)
            }
            val indicatorBorder = p.accent.copy(alpha = if (p.isDark) 0.36f else 0.26f)

            // Subtle, high-contrast translucent sliding capsule — draw-phase offset skips recomposition
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(activeCapsuleShape)
                    .background(indicatorBg)
                    .border(BorderStroke(1.dp, indicatorBorder), activeCapsuleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val selected = idx == safeIdx
                    val inactiveColor = if (useGlass) p.primaryText.copy(alpha = 0.74f) else p.secondaryText
                    val fgColor by animateColorAsState(
                        targetValue = if (selected) p.accent else inactiveColor,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "nav_fg_$idx"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val tabScaleState = animateFloatAsState(
                        targetValue = if (pressed) 0.90f else if (selected) 1.07f else 0.95f,
                        animationSpec = spring(dampingRatio = 0.60f, stiffness = 420f),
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
 * High-precision matte speed gauge optimized with `drawWithCache` so Stroke and tick
 * coordinates are allocated once per size change, not every frame.
 * Reads animated sweep state inside the draw phase to avoid recompositions at 60/120fps.
 */
@Composable
fun PrecisionSpeedGauge(
    mbps: Double,
    unit: SpeedUnit,
    phaseLabel: String,
    phase: TestPhase,
    onTapUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val animatedSweepState = animateFloatAsState(
        targetValue = mbpsToSweep(mbps),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "gauge_sweep"
    )
    val animatedNum by animateFloatAsState(
        targetValue = mbps.toFloat(),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "gauge_num"
    )

    val primaryVal = animatedNum.toDouble() * unit.multiplierFromMbps
    val secondaryUnit = if (unit == SpeedUnit.MBPS) SpeedUnit.MB_S else SpeedUnit.MBPS
    val secondaryVal = animatedNum.toDouble() * secondaryUnit.multiplierFromMbps

    val trackColor = p.surfaceNested
    val activeColor = if (phase == TestPhase.UPLOAD) p.accentSecondary else p.accent
    val tickColorInactive = p.border

    Box(
        modifier = modifier.size(228.dp),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val strokePx = 12.dp.toPx()
                    val inset = strokePx / 2f + 12.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 140f
                    val totalSweep = 260f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = (size.width / 2f) - inset
                    val innerR = radius - strokePx * 0.95f

                    val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val tickCount = 21
                    val tickFracs = FloatArray(tickCount)
                    val tickStarts = Array(tickCount) { Offset.Zero }
                    val tickEnds = Array(tickCount) { Offset.Zero }
                    val tickWidths = FloatArray(tickCount)

                    for (i in 0 until tickCount) {
                        val frac = i / (tickCount - 1).toFloat()
                        val rad = (startAngle + totalSweep * frac) * PI / 180.0
                        val major = i % 5 == 0
                        val len = if (major) 7.5.dp.toPx() else 3.5.dp.toPx()
                        val c = cos(rad).toFloat()
                        val s = sin(rad).toFloat()
                        tickFracs[i] = frac
                        tickStarts[i] = Offset(cx + innerR * c, cy + innerR * s)
                        tickEnds[i] = Offset(cx + (innerR - len) * c, cy + (innerR - len) * s)
                        tickWidths[i] = if (major) 2.dp.toPx() else 1.1.dp.toPx()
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
                                color = activeColor,
                                startAngle = startAngle,
                                sweepAngle = totalSweep * sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = arcStroke
                            )
                        }

                        for (i in 0 until tickCount) {
                            val isActiveTick = tickFracs[i] <= sweep && sweep > 0.01f
                            drawLine(
                                color = if (isActiveTick) activeColor else tickColorInactive,
                                start = tickStarts[i],
                                end = tickEnds[i],
                                strokeWidth = tickWidths[i],
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phaseLabel.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = if (phase == TestPhase.UPLOAD) p.accentSecondary else p.secondaryText,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(1.dp))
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
                    .clip(RoundedCornerShape(8.dp))
                    .tactileClick(pressedScale = 0.92f, onClick = onTapUnit)
                    .padding(horizontal = 8.dp, vertical = 1.dp)
            )
            if (mbps > 0.05) {
                Text(
                    text = "≈ ${formatNum(secondaryVal)} ${secondaryUnit.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.tertiaryText
                )
            }
        }
    }
}

/**
 * Clean flat solid action button (GO / STOP). No glow, no breathing halo, no shadow.
 */
@Composable
fun PulseActionButton(
    label: String,
    isTesting: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val bg by animateColorAsState(
        targetValue = if (isTesting) p.statusBad else p.accent,
        animationSpec = tween(160),
        label = "action_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (isTesting) Color.White else p.onAccent,
        animationSpec = tween(160),
        label = "action_fg"
    )

    Box(
        modifier = modifier
            .size(width = 160.dp, height = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .tactileClick(pressedScale = 0.95f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

/**
 * Flat precision throughput sparkline using `drawWithCache` and reused Paths.
 * Download = Emerald accent, Upload = Electric Blue secondary accent.
 */
@Composable
fun SpeedSparkline(
    downloadSamples: List<SpeedSample>,
    uploadSamples: List<SpeedSample>,
    modifier: Modifier = Modifier
) {
    val p = LocalPulsePalette.current
    val dlColor = p.accent
    val dlFill = p.accent.copy(alpha = 0.14f)
    val ulColor = p.accentSecondary
    val ulFill = p.accentSecondary.copy(alpha = 0.10f)
    val gridColor = p.divider

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val lineStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val gridStrokeWidth = 1.dp.toPx()
            val yPad = 3.dp.toPx()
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
                drawLine(gridColor, Offset(0f, yTop), Offset(w, yTop), gridStrokeWidth)
                drawLine(gridColor, Offset(0f, yBottom), Offset(w, yBottom), gridStrokeWidth)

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
                    ch.isRecommended -> p.statusGood
                    ch.isCurrent -> p.accentSecondary
                    ch.count >= 4 -> p.statusWarn
                    else -> p.border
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
                            .width(12.dp)
                            .fillMaxHeight(heightFrac * 0.75f)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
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
                        ch.isRecommended -> p.statusGood
                        ch.isCurrent -> p.accentSecondary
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

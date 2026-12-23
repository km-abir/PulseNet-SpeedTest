package com.pulsenet.speedtest.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pulsenet.speedtest.R
import com.pulsenet.speedtest.data.ThemeMode

val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_bold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

@Immutable
data class PulsePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceNested: Color,
    val border: Color,
    val divider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val accentSecondary: Color,
    val statusGood: Color,
    val statusWarn: Color,
    val statusBad: Color
)

private val DarkPulsePalette = PulsePalette(
    isDark = true,
    background = Color(0xFF090B0E),
    surface = Color(0xFF13161B),
    surfaceNested = Color(0xFF1B1F27),
    border = Color(0xFF222730),
    divider = Color(0xFF222730),
    primaryText = Color(0xFFF2F4F8),
    secondaryText = Color(0xFF8E97A6),
    tertiaryText = Color(0xFF647082),
    accent = Color(0xFF10B981),
    onAccent = Color(0xFF04130D),
    accentSubtle = Color(0x2410B981),
    accentSecondary = Color(0xFF3B82F6),
    statusGood = Color(0xFF22C55E),
    statusWarn = Color(0xFFF59E0B),
    statusBad = Color(0xFFEF4444)
)

private val AmoledDarkPulsePalette = DarkPulsePalette.copy(
    background = Color(0xFF000000)
)

private val LightPulsePalette = PulsePalette(
    isDark = false,
    background = Color(0xFFF4F6F8),
    surface = Color(0xFFFFFFFF),
    surfaceNested = Color(0xFFF1F5F9),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFE2E8F0),
    primaryText = Color(0xFF0F172A),
    secondaryText = Color(0xFF64748B),
    tertiaryText = Color(0xFF94A3B8),
    accent = Color(0xFF059669),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0x1F059669),
    accentSecondary = Color(0xFF2563EB),
    statusGood = Color(0xFF16A34A),
    statusWarn = Color(0xFFD97706),
    statusBad = Color(0xFFDC2626)
)

val LocalPulsePalette = staticCompositionLocalOf { DarkPulsePalette }

private fun colorSchemeFor(p: PulsePalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.accent,
        onPrimary = p.onAccent,
        primaryContainer = p.accentSubtle,
        onPrimaryContainer = p.primaryText,
        secondary = p.accentSecondary,
        onSecondary = Color(0xFFFFFFFF),
        background = p.background,
        onBackground = p.primaryText,
        surface = p.surface,
        onSurface = p.primaryText,
        surfaceVariant = p.surfaceNested,
        onSurfaceVariant = p.secondaryText,
        outline = p.border,
        outlineVariant = p.divider,
        error = p.statusBad,
        onError = Color(0xFFFFFFFF)
    )
} else {
    lightColorScheme(
        primary = p.accent,
        onPrimary = p.onAccent,
        primaryContainer = p.accentSubtle,
        onPrimaryContainer = p.primaryText,
        secondary = p.accentSecondary,
        onSecondary = Color(0xFFFFFFFF),
        background = p.background,
        onBackground = p.primaryText,
        surface = p.surface,
        onSurface = p.primaryText,
        surfaceVariant = p.surfaceNested,
        onSurfaceVariant = p.secondaryText,
        outline = p.border,
        outlineVariant = p.divider,
        error = p.statusBad,
        onError = Color(0xFFFFFFFF)
    )
}

// Keep letterSpacing = 0.sp on headings/labels/body so Bengali conjuncts & matras never clip or wrap awkwardly.
val PulseTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp
    )
)

@Composable
fun PulseNetTheme(
    themeMode: ThemeMode,
    pureAmoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val rawPalette = when {
        isDark && pureAmoled -> AmoledDarkPulsePalette
        isDark -> DarkPulsePalette
        else -> LightPulsePalette
    }
    val animSpec = androidx.compose.animation.core.tween<Color>(
        durationMillis = 260,
        easing = androidx.compose.animation.core.FastOutSlowInEasing
    )
    val palette = rawPalette.copy(
        background = androidx.compose.animation.animateColorAsState(rawPalette.background, animSpec, label = "theme_bg").value,
        surface = androidx.compose.animation.animateColorAsState(rawPalette.surface, animSpec, label = "theme_surface").value,
        surfaceNested = androidx.compose.animation.animateColorAsState(rawPalette.surfaceNested, animSpec, label = "theme_nested").value,
        border = androidx.compose.animation.animateColorAsState(rawPalette.border, animSpec, label = "theme_border").value,
        divider = androidx.compose.animation.animateColorAsState(rawPalette.divider, animSpec, label = "theme_divider").value,
        primaryText = androidx.compose.animation.animateColorAsState(rawPalette.primaryText, animSpec, label = "theme_text1").value,
        secondaryText = androidx.compose.animation.animateColorAsState(rawPalette.secondaryText, animSpec, label = "theme_text2").value,
        tertiaryText = androidx.compose.animation.animateColorAsState(rawPalette.tertiaryText, animSpec, label = "theme_text3").value,
        accent = androidx.compose.animation.animateColorAsState(rawPalette.accent, animSpec, label = "theme_accent").value,
        onAccent = androidx.compose.animation.animateColorAsState(rawPalette.onAccent, animSpec, label = "theme_on_accent").value,
        accentSubtle = androidx.compose.animation.animateColorAsState(rawPalette.accentSubtle, animSpec, label = "theme_accent_sub").value,
        accentSecondary = androidx.compose.animation.animateColorAsState(rawPalette.accentSecondary, animSpec, label = "theme_accent2").value
    )

    // Align LocalConfiguration night mode bit with effective app theme so Haze GlassStyle.regular
    // automatically picks its dark/light tone even when in-app theme overrides OS dark mode.
    val baseConfig = androidx.compose.ui.platform.LocalConfiguration.current
    val themedConfig = androidx.compose.runtime.remember(baseConfig, isDark) {
        android.content.res.Configuration(baseConfig).apply {
            val nightBit = if (isDark) {
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            } else {
                android.content.res.Configuration.UI_MODE_NIGHT_NO
            }
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or nightBit
        }
    }

    CompositionLocalProvider(
        LocalPulsePalette provides palette,
        androidx.compose.ui.platform.LocalConfiguration provides themedConfig
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = PulseTypography,
            content = content
        )
    }
}

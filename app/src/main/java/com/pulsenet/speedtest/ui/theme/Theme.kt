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
import com.pulsenet.speedtest.i18n.AppLanguage

val PulseLatinFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val PulseBanglaFont = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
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
    val downloadAccent: Color,
    val accentSecondary: Color,
    val statusGood: Color,
    val statusWarn: Color,
    val statusBad: Color
)

// Pure AMOLED Black (#000000) with Apple-grade borderless tonal surfaces & Ookla Cyan-Blue/Violet telemetry
private val DarkPulsePalette = PulsePalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0D1016),
    surfaceNested = Color(0xFF151A24),
    border = Color(0x14FFFFFF),
    divider = Color(0x14FFFFFF),
    primaryText = Color(0xFFF5F7FB),
    secondaryText = Color(0xFF8E99AD),
    tertiaryText = Color(0xFF5D687D),
    accent = Color(0xFF0A84FF),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0x240A84FF),
    downloadAccent = Color(0xFF00DFC4),
    accentSecondary = Color(0xFFA26BFF),
    statusGood = Color(0xFF22C55E),
    statusWarn = Color(0xFFF59E0B),
    statusBad = Color(0xFFFF453A)
)

// Crisp Apple/Google Light surface with high-contrast Electric Blue & Teal/Violet telemetry
private val LightPulsePalette = PulsePalette(
    isDark = false,
    background = Color(0xFFF3F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceNested = Color(0xFFEBEFF6),
    border = Color(0x140F172A),
    divider = Color(0x120F172A),
    primaryText = Color(0xFF0B1220),
    secondaryText = Color(0xFF5A677D),
    tertiaryText = Color(0xFF8C99AE),
    accent = Color(0xFF0071E3),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0x1A0071E3),
    downloadAccent = Color(0xFF00A693),
    accentSecondary = Color(0xFF7C3AED),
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

// Apple SF Pro–inspired optical sizing and tabular numerals for Latin/numbers (Inter OFL)
val EnglishTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Bold,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = PulseLatinFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

// Hind Siliguri (Indian Type Foundry OFL) with letterSpacing = 0.sp and generous lineHeight
// so Bengali matras, kar-signs, and conjuncts never clip vertically or horizontally.
// Display numbers remain on Inter with tabular figures (tnum).
val BanglaTypography = Typography(
    displayLarge = EnglishTypography.displayLarge,
    displayMedium = EnglishTypography.displayMedium,
    headlineLarge = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = PulseBanglaFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun PulseNetTheme(
    themeMode: ThemeMode,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val rawPalette = if (isDark) DarkPulsePalette else LightPulsePalette
    val animSpec = androidx.compose.animation.core.tween<Color>(
        durationMillis = 280,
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
        downloadAccent = androidx.compose.animation.animateColorAsState(rawPalette.downloadAccent, animSpec, label = "theme_dl").value,
        accentSecondary = androidx.compose.animation.animateColorAsState(rawPalette.accentSecondary, animSpec, label = "theme_accent2").value
    )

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

    val typography = if (language == AppLanguage.BN) BanglaTypography else EnglishTypography

    CompositionLocalProvider(
        LocalPulsePalette provides palette,
        androidx.compose.ui.platform.LocalConfiguration provides themedConfig
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(palette),
            typography = typography,
            content = content
        )
    }
}

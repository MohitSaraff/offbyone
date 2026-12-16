package com.example.offbyone.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

@Immutable
data class SemanticColors(
    val isDark: Boolean,
    val accentGlow: Color,
    val easyText: Color,
    val easyContainer: Color,
    val mediumText: Color,
    val mediumContainer: Color,
    val hardText: Color,
    val hardContainer: Color,
    val ac: Color,
    val wa: Color,
    val tle: Color,
    val re: Color,
    val ce: Color,
    val mutedText: Color,
    val subtleBorder: Color
)

private val DarkSemanticColors = SemanticColors(
    isDark = true,
    accentGlow = AccentGlowDark,
    easyText = EasyColorDark,
    easyContainer = EasyContainerDark,
    mediumText = MediumColorDark,
    mediumContainer = MediumContainerDark,
    hardText = HardColorDark,
    hardContainer = HardContainerDark,
    ac = VerdictAcColor,
    wa = VerdictWaColor,
    tle = VerdictTleColor,
    re = VerdictReColor,
    ce = VerdictCeColor,
    mutedText = DarkOnSurfaceMuted,
    subtleBorder = DarkOutlineSubtle
)

private val LightSemanticColors = SemanticColors(
    isDark = false,
    accentGlow = AccentGlowLight,
    easyText = EasyColorLight,
    easyContainer = EasyContainerLight,
    mediumText = MediumColorLight,
    mediumContainer = MediumContainerLight,
    hardText = HardColorLight,
    hardContainer = HardContainerLight,
    ac = Color(0xFF047857),
    wa = Color(0xFFB91C1C),
    tle = Color(0xFFB45309),
    re = Color(0xFFC2410C),
    ce = Color(0xFF7E22CE),
    mutedText = LightOnSurfaceMuted,
    subtleBorder = LightOutlineSubtle
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalCodeFontSize = staticCompositionLocalOf { 14 }

private val DarkColorScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = OnAccentDark,
    primaryContainer = AccentContainerDark,
    onPrimaryContainer = OnAccentContainerDark,
    secondary = AccentGlowDark,
    onSecondary = Color(0xFF04263B),
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkOnSurface,
    tertiary = AccentDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = VerdictWaColor,
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = AccentLight,
    onPrimary = OnAccentLight,
    primaryContainer = AccentContainerLight,
    onPrimaryContainer = OnAccentContainerLight,
    secondary = AccentGlowLight,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightOnSurface,
    tertiary = AccentLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = Color(0xFFB91C1C),
    onError = Color.White
)

@Composable
fun OffByOneTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    codeFontSizeSp: Int = 14,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalCodeFontSize provides codeFontSizeSp
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OffByOneTypography,
            content = content
        )
    }
}

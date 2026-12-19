package com.example.offbyone.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

@Immutable
data class SemanticColors(
    val isDark: Boolean,
    val codeSurface: Color,
    val mutedText: Color,
    val subtleBorder: Color,
    val hairlineStrong: Color,
    val surfaceElevated: Color,
    val primaryLip: Color,
    val streakAccent: Color,
    val streakText: Color,
    val streakContainer: Color,
    val mintSuccess: Color,
    val mintSuccessLip: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val heroGlow: Color,
    val heroOnSurface: Color,
    val heroOnSurfaceMuted: Color,
    val easyDot: Color,
    val easyText: Color,
    val easyContainer: Color,
    val mediumDot: Color,
    val mediumText: Color,
    val mediumContainer: Color,
    val hardDot: Color,
    val hardText: Color,
    val hardContainer: Color,
    val reCeDot: Color,
    val ac: Color,
    val acContainer: Color,
    val wa: Color,
    val waContainer: Color,
    val tle: Color,
    val tleContainer: Color,
    val re: Color,
    val reContainer: Color,
    val ce: Color,
    val ceContainer: Color,
    val heatmapRamp: List<Color>
)

private val DarkSemanticColors = SemanticColors(
    isDark = true,
    codeSurface = AtelierDarkCodeSurface,
    mutedText = AtelierDarkMuted,
    subtleBorder = AtelierDarkOutlineVariant,
    hairlineStrong = AtelierDarkOutlineStrong,
    surfaceElevated = AtelierDarkSurfaceMid,
    primaryLip = AtelierDarkPrimaryLip,
    streakAccent = StreakAmberDark,
    streakText = StreakAmberTextDark,
    streakContainer = StreakAmberContainerDark,
    mintSuccess = MintSuccessDark,
    mintSuccessLip = MintSuccessLipDark,
    heroGradientStart = HeroGradientStartDark,
    heroGradientEnd = HeroGradientEndDark,
    heroGlow = HeroGlowDark,
    heroOnSurface = HeroInkPrimary,
    heroOnSurfaceMuted = HeroInkMuted,
    easyDot = EasyTextDark,
    easyText = EasyTextDark,
    easyContainer = EasyContainerDark,
    mediumDot = MediumTextDark,
    mediumText = MediumTextDark,
    mediumContainer = MediumContainerDark,
    hardDot = HardTextDark,
    hardText = HardTextDark,
    hardContainer = HardContainerDark,
    reCeDot = ReCeTextDark,
    ac = EasyTextDark,
    acContainer = EasyContainerDark,
    wa = HardTextDark,
    waContainer = HardContainerDark,
    tle = MediumTextDark,
    tleContainer = MediumContainerDark,
    re = ReCeTextDark,
    reContainer = ReCeContainerDark,
    ce = ReCeTextDark,
    ceContainer = ReCeContainerDark,
    heatmapRamp = HeatmapDarkRamp
)

private val LightSemanticColors = SemanticColors(
    isDark = false,
    codeSurface = AtelierLightCodeSurface,
    mutedText = AtelierLightMuted,
    subtleBorder = AtelierLightOutlineVariant,
    hairlineStrong = AtelierLightOutlineStrong,
    surfaceElevated = AtelierLightSurfaceMid,
    primaryLip = AtelierLightPrimaryLip,
    streakAccent = StreakAmberLight,
    streakText = StreakAmberTextLight,
    streakContainer = StreakAmberContainerLight,
    mintSuccess = MintSuccessLight,
    mintSuccessLip = MintSuccessLipLight,
    heroGradientStart = HeroGradientStartLight,
    heroGradientEnd = HeroGradientEndLight,
    heroGlow = HeroGlowLight,
    heroOnSurface = HeroInkPrimary,
    heroOnSurfaceMuted = HeroInkMuted,
    easyDot = EasyDotLight,
    easyText = EasyTextLight,
    easyContainer = EasyContainerLight,
    mediumDot = MediumDotLight,
    mediumText = MediumTextLight,
    mediumContainer = MediumContainerLight,
    hardDot = HardDotLight,
    hardText = HardTextLight,
    hardContainer = HardContainerLight,
    reCeDot = ReCeDotLight,
    ac = EasyTextLight,
    acContainer = EasyContainerLight,
    wa = HardTextLight,
    waContainer = HardContainerLight,
    tle = MediumTextLight,
    tleContainer = MediumContainerLight,
    re = ReCeTextLight,
    reContainer = ReCeContainerLight,
    ce = ReCeTextLight,
    ceContainer = ReCeContainerLight,
    heatmapRamp = HeatmapLightRamp
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalCodeFontSize = staticCompositionLocalOf { 14 }

private val DarkColorScheme = darkColorScheme(
    primary = AtelierDarkPrimary,
    onPrimary = AtelierDarkOnPrimary,
    primaryContainer = AtelierDarkPrimaryContainer,
    onPrimaryContainer = AtelierDarkOnPrimaryContainer,
    secondary = StreakAmberDark,
    onSecondary = Color(0xFF1F1606),
    secondaryContainer = AtelierDarkSurfaceHigh,
    onSecondaryContainer = AtelierDarkOnSurface,
    tertiary = MintSuccessDark,
    onTertiary = Color(0xFF081C19),
    background = AtelierDarkBackground,
    onBackground = AtelierDarkOnSurface,
    surface = AtelierDarkSurfaceLow,
    onSurface = AtelierDarkOnSurface,
    surfaceVariant = AtelierDarkSurfaceMid,
    onSurfaceVariant = AtelierDarkOnSurfaceVariant,
    surfaceContainerLowest = AtelierDarkBackground,
    surfaceContainerLow = AtelierDarkSurfaceLow,
    surfaceContainer = AtelierDarkSurfaceMid,
    surfaceContainerHigh = AtelierDarkSurfaceHigh,
    surfaceContainerHighest = AtelierDarkPrimaryContainer,
    surfaceTint = Color.Transparent,
    outline = AtelierDarkOutlineStrong,
    outlineVariant = AtelierDarkOutlineVariant,
    error = HardTextDark,
    onError = Color(0xFF280B10)
)

private val LightColorScheme = lightColorScheme(
    primary = AtelierLightPrimary,
    onPrimary = AtelierLightOnPrimary,
    primaryContainer = AtelierLightPrimaryContainer,
    onPrimaryContainer = AtelierLightOnPrimaryContainer,
    secondary = StreakAmberLight,
    onSecondary = AtelierLightSurfaceLow,
    secondaryContainer = AtelierLightSurfaceHigh,
    onSecondaryContainer = AtelierLightOnSurface,
    tertiary = MintSuccessLight,
    onTertiary = AtelierLightSurfaceLow,
    background = AtelierLightBackground,
    onBackground = AtelierLightOnSurface,
    surface = AtelierLightSurfaceLow,
    onSurface = AtelierLightOnSurface,
    surfaceVariant = AtelierLightSurfaceMid,
    onSurfaceVariant = AtelierLightOnSurfaceVariant,
    surfaceContainerLowest = AtelierLightBackground,
    surfaceContainerLow = AtelierLightSurfaceLow,
    surfaceContainer = AtelierLightSurfaceMid,
    surfaceContainerHigh = AtelierLightSurfaceHigh,
    surfaceContainerHighest = AtelierLightPrimaryContainer,
    surfaceTint = Color.Transparent,
    outline = AtelierLightOutlineStrong,
    outlineVariant = AtelierLightOutlineVariant,
    error = HardTextLight,
    onError = Color.White
)

private val OffByOneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
            shapes = OffByOneShapes,
            content = content
        )
    }
}

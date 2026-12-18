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
    val primaryLip: Color,
    val streakAccent: Color,
    val streakText: Color,
    val streakContainer: Color,
    val mintSuccess: Color,
    val mintSuccessLip: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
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
    codeSurface = JoyDarkCodeSurface,
    mutedText = JoyDarkMuted,
    subtleBorder = JoyDarkOutlineVariant,
    primaryLip = JoyDarkPrimaryLip,
    streakAccent = StreakOrangeDark,
    streakText = StreakOrangeDark,
    streakContainer = StreakOrangeContainerDark,
    mintSuccess = MintSuccessDark,
    mintSuccessLip = MintSuccessLipDark,
    heroGradientStart = HeroGradientStartDark,
    heroGradientEnd = HeroGradientEndDark,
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
    codeSurface = JoyLightCodeSurface,
    mutedText = JoyLightMuted,
    subtleBorder = JoyLightOutlineVariant,
    primaryLip = JoyLightPrimaryLip,
    streakAccent = StreakOrangeLight,
    streakText = StreakOrangeTextLight,
    streakContainer = StreakOrangeContainerLight,
    mintSuccess = MintSuccessLight,
    mintSuccessLip = MintSuccessLipLight,
    heroGradientStart = HeroGradientStartLight,
    heroGradientEnd = HeroGradientEndLight,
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
    primary = JoyDarkPrimary,
    onPrimary = JoyDarkOnPrimary,
    primaryContainer = JoyDarkPrimaryContainer,
    onPrimaryContainer = JoyDarkOnPrimaryContainer,
    secondary = StreakOrangeDark,
    onSecondary = Color(0xFF1A1D2E),
    secondaryContainer = JoyDarkSurfaceHigh,
    onSecondaryContainer = JoyDarkOnSurface,
    tertiary = MintSuccessDark,
    onTertiary = Color(0xFF0A241E),
    background = JoyDarkBackground,
    onBackground = JoyDarkOnSurface,
    surface = JoyDarkSurfaceLow,
    onSurface = JoyDarkOnSurface,
    surfaceVariant = JoyDarkSurfaceLow,
    onSurfaceVariant = JoyDarkOnSurfaceVariant,
    surfaceContainerLowest = JoyDarkBackground,
    surfaceContainerLow = JoyDarkSurfaceLow,
    surfaceContainer = JoyDarkSurfaceLow,
    surfaceContainerHigh = JoyDarkSurfaceHigh,
    surfaceContainerHighest = JoyDarkPrimaryContainer,
    surfaceTint = Color.Transparent,
    outline = JoyDarkOutlineVariant,
    outlineVariant = JoyDarkOutlineVariant,
    error = HardTextDark,
    onError = Color(0xFF1A1D2E)
)

private val LightColorScheme = lightColorScheme(
    primary = JoyLightPrimary,
    onPrimary = JoyLightOnPrimary,
    primaryContainer = JoyLightPrimaryContainer,
    onPrimaryContainer = JoyLightOnPrimaryContainer,
    secondary = StreakOrangeLight,
    onSecondary = JoyLightOnSurface,
    secondaryContainer = JoyLightSurfaceHigh,
    onSecondaryContainer = JoyLightOnSurface,
    tertiary = MintSuccessLight,
    onTertiary = Color.White,
    background = JoyLightBackground,
    onBackground = JoyLightOnSurface,
    surface = JoyLightSurfaceLow,
    onSurface = JoyLightOnSurface,
    surfaceVariant = JoyLightSurfaceLow,
    onSurfaceVariant = JoyLightOnSurfaceVariant,
    surfaceContainerLowest = JoyLightBackground,
    surfaceContainerLow = JoyLightSurfaceLow,
    surfaceContainer = JoyLightSurfaceLow,
    surfaceContainerHigh = JoyLightSurfaceHigh,
    surfaceContainerHighest = JoyLightPrimaryContainer,
    surfaceTint = Color.Transparent,
    outline = JoyLightOutlineVariant,
    outlineVariant = JoyLightOutlineVariant,
    error = HardTextLight,
    onError = Color.White
)

private val OffByOneShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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

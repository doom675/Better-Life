package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val BetterLifeLightColorScheme = lightColorScheme(
    primary = FreshGreenPrimary,
    onPrimary = FreshGreenOnPrimary,
    primaryContainer = FreshGreenContainer,
    onPrimaryContainer = FreshGreenOnContainer,
    secondary = LimeAccent,
    onSecondary = LimeOnAccent,
    secondaryContainer = LimeContainer,
    onSecondaryContainer = LimeOnContainer,
    tertiary = OrangeAccent,
    onTertiary = OrangeOnAccent,
    tertiaryContainer = OrangeContainer,
    onTertiaryContainer = OrangeOnContainer,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val BetterLifeDarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = DarkGreenOnPrimary,
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = DarkGreenOnContainer,
    secondary = LimeAccent,
    onSecondary = LimeOnAccent,
    secondaryContainer = DarkLimeContainer,
    onSecondaryContainer = DarkLimeOnContainer,
    tertiary = DarkOrangeAccent,
    onTertiary = Color(0xFF431407),
    tertiaryContainer = DarkOrangeContainer,
    onTertiaryContainer = DarkOrangeOnContainer,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA),
)

@Immutable
data class BetterLifeExtraColors(
    val waterAccent: Color,
    val limeAccent: Color,
    val orangeAccent: Color,
    val cardBorder: Color,
    val isDark: Boolean,
)

val LocalBetterLifeColors = staticCompositionLocalOf {
    BetterLifeExtraColors(
        waterAccent = SkyBlueAccent,
        limeAccent = LimeAccent,
        orangeAccent = OrangeAccent,
        cardBorder = LightOutlineVariant,
        isDark = false,
    )
}

@Composable
fun BetterLifeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BetterLifeDarkColorScheme else BetterLifeLightColorScheme
    val extraColors = if (darkTheme) {
        BetterLifeExtraColors(
            waterAccent = SkyBlueDark,
            limeAccent = LimeAccent,
            orangeAccent = DarkOrangeAccent,
            cardBorder = DarkOutlineVariant,
            isDark = true,
        )
    } else {
        BetterLifeExtraColors(
            waterAccent = SkyBlueAccent,
            limeAccent = LimeAccent,
            orangeAccent = OrangeAccent,
            cardBorder = LightOutlineVariant,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalBetterLifeColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BetterLifeShapes,
            content = content,
        )
    }
}

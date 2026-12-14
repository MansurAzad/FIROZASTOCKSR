package com.example.ui.theme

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

@Immutable
data class SemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val chartSeries: List<Color> = ChartSeriesLight
)

private val LightSemanticColors = SemanticColors(
    success = SuccessGreen,
    onSuccess = OnSuccessGreen,
    successContainer = SuccessContainer,
    warning = WarningAmber,
    warningContainer = WarningContainer,
    chartSeries = ChartSeriesLight
)

private val DarkSemanticColors = SemanticColors(
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF062E18),
    successContainer = Color(0xFF0F3D24),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF3E2B07),
    chartSeries = ChartSeriesDark
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = WarmSandSecondary,
    onSecondary = WarmSandOnSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = GoldAccent,
    onTertiary = GoldOnAccent,
    background = CreamBackground,
    onBackground = DeepSlateInk,
    surface = CardSurface,
    onSurface = DeepSlateInk,
    surfaceVariant = MutedSurface,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = WarmBorder,
    outlineVariant = WarmBorderSubtle,
    error = DestructiveRed,
    onError = OnDestructive,
    errorContainer = DestructiveContainer,
    onErrorContainer = OnDestructiveContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = TealPrimary,
    onPrimaryContainer = TealOnPrimary,
    secondary = DarkSurfaceVariant,
    onSecondary = DarkInk,
    secondaryContainer = Color(0xFF3A2E14),
    onSecondaryContainer = DarkGoldAccent,
    tertiary = DarkGoldAccent,
    onTertiary = GoldOnAccent,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4C1D1B),
    onErrorContainer = Color(0xFFFEE2E2)
)

val FirozaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun FirozaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FirozaTypography,
            shapes = FirozaShapes,
            content = content
        )
    }
}

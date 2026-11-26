package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private fun lightColors(cardAlpha: Float) = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = OnGoldSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = OnGoldSecondaryContainer,
    tertiary = TealTertiary,
    onTertiary = OnTealTertiary,
    tertiaryContainer = TealTertiaryContainer,
    onTertiaryContainer = OnTealTertiaryContainer,
    background = ParchmentBackground,
    onBackground = InkOnLight,
    surface = ParchmentSurface.copy(alpha = cardAlpha),
    onSurface = InkOnLight,
    surfaceContainerHigh = ParchmentSurface,
    surfaceContainerHighest = ParchmentSurface,
    surfaceVariant = ParchmentSurfaceVariant.copy(alpha = (cardAlpha + 0.04f).coerceAtMost(1f)),
    onSurfaceVariant = InkMutedLight,
    outline = ParchmentOutline,
    error = AbsentCrimson,
    errorContainer = AbsentCrimsonContainer
)

private fun darkColors(cardAlpha: Float) = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmeraldPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = DarkOnEmeraldPrimaryContainer,
    secondary = DarkGoldSecondary,
    onSecondary = DarkOnGoldSecondary,
    secondaryContainer = DarkGoldSecondaryContainer,
    onSecondaryContainer = DarkOnGoldSecondaryContainer,
    tertiary = DarkEmeraldPrimary,
    onTertiary = DarkOnEmeraldPrimary,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = InkOnDark,
    background = DarkBackground,
    onBackground = InkOnDark,
    surface = DarkSurface.copy(alpha = cardAlpha),
    onSurface = InkOnDark,
    surfaceContainerHigh = DarkSurface,
    surfaceContainerHighest = DarkSurface,
    surfaceVariant = DarkSurfaceVariant.copy(alpha = (cardAlpha + 0.04f).coerceAtMost(1f)),
    onSurfaceVariant = InkMutedDark,
    outline = DarkOutline,
    error = AbsentCrimson,
    errorContainer = AbsentCrimsonContainer
)

val ManbaulShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ManbaulKhairathTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    cardAlpha: Float = 0.90f,
    content: @Composable () -> Unit
) {
    val clampedAlpha = cardAlpha.coerceIn(0.75f, 1.0f)
    val colorScheme = if (darkTheme) darkColors(clampedAlpha) else lightColors(clampedAlpha)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ManbaulTypography,
        shapes = ManbaulShapes,
        content = content
    )
}

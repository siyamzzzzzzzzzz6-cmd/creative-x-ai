package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1F2230)

private val CreativeXDarkColorScheme = darkColorScheme(
    primary = NeonCrimson,
    onPrimary = TextPrimary,
    primaryContainer = NeonCrimsonGlow,
    onPrimaryContainer = TextPrimary,
    secondary = EmberOrange,
    onSecondary = TextPrimary,
    secondaryContainer = EmberOrangeGlow,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanAccent,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianCard,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianCard,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ColorOutlineSubtle,
    error = ErrorRed,
    onError = TextPrimary
)

val CreativeXShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CreativeXAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CreativeXDarkColorScheme,
        typography = CreativeXTypography,
        shapes = CreativeXShapes,
        content = content
    )
}

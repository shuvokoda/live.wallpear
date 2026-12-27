package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DepthClockDarkColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = OnAccentEmerald,
    primaryContainer = AccentEmeraldContainer,
    onPrimaryContainer = AccentEmerald,
    secondary = GallerySurfaceElevated,
    onSecondary = TextPrimary,
    secondaryContainer = GallerySurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = ClockCyan,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = GallerySurface,
    onSurface = TextPrimary,
    surfaceVariant = GallerySurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GalleryBorder,
    outlineVariant = GalleryBorderStrong,
    error = DangerCoral,
)

private val DepthClockShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DepthClockTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DepthClockDarkColorScheme,
        typography = DepthClockTypography,
        shapes = DepthClockShapes,
        content = content,
    )
}

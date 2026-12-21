package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DropzoneDarkColorScheme = darkColorScheme(
    primary = FlareOrange,
    onPrimary = ObsidianVoid,
    primaryContainer = FlareOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = ZoneCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = SlateContainer,
    onSecondaryContainer = ZoneCyan,
    tertiary = SignalEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = SteelElevated,
    outline = BorderHairline,
    outlineVariant = BorderHairline.copy(alpha = 0.6f),
    error = AlertCrimson,
    onError = TextPrimary
)

val DropzoneShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun DropzoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropzoneDarkColorScheme,
        typography = DropzoneTypography,
        shapes = DropzoneShapes,
        content = content
    )
}

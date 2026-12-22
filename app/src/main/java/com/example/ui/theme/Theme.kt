package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VesperColorScheme = darkColorScheme(
    primary = VesperTeal,
    onPrimary = TextOnTeal,
    primaryContainer = VesperTealContainer,
    onPrimaryContainer = VesperTealBright,
    secondary = VesperIndigo,
    onSecondary = TextPrimary,
    secondaryContainer = GlassFillStrong,
    onSecondaryContainer = TextPrimary,
    tertiary = VesperTealBright,
    onTertiary = TextOnTeal,
    background = VesperDeepNight,
    onBackground = TextPrimary,
    surface = VesperBaseDark,
    onSurface = TextPrimary,
    surfaceVariant = VesperPurple,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderSubtle,
    error = ErrorSoft,
    onError = VesperDeepNight
)

val VesperShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VesperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VesperColorScheme,
        typography = VesperTypography,
        shapes = VesperShapes,
        content = content
    )
}

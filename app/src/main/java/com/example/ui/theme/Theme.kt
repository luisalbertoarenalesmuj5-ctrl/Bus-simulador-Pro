package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SimColorScheme = darkColorScheme(
    primary = QuetzalCyan,
    onPrimary = Color(0xFF041417),
    primaryContainer = QuetzalCyanDark,
    onPrimaryContainer = TextPrimary,
    secondary = HighwayAmber,
    onSecondary = Color(0xFF1F1200),
    secondaryContainer = HighwayAmberDark,
    onSecondaryContainer = TextPrimary,
    tertiary = RouteEmerald,
    onTertiary = Color(0xFF03190B),
    error = SignalCrimson,
    onError = TextPrimary,
    errorContainer = SignalCrimsonDark,
    onErrorContainer = TextPrimary,
    background = VolcanicBg,
    onBackground = TextPrimary,
    surface = AsphaltSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitCard,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderSubtle
)

val SimShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun BusSimulatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimColorScheme,
        typography = SimTypography,
        shapes = SimShapes,
        content = content
    )
}

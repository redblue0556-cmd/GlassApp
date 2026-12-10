package com.glassapp.overlay.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CrystalDaylightColorScheme = lightColorScheme(
    primary = GlacierCyan,
    onPrimary = Color.White,
    primaryContainer = CrystalIceTint,
    onPrimaryContainer = OceanCobalt,
    secondary = DeepRefractionTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = InkSlate,
    tertiary = EmeraldReady,
    onTertiary = Color.White,
    background = BotanicalDeep,
    onBackground = CrystalWhite,
    surface = Color(0x38FFFFFF),
    onSurface = InkSlate,
    surfaceVariant = Color(0x28E8FAFF),
    onSurfaceVariant = InkMuted,
    outline = Color(0xAAFFFFFF),
    outlineVariant = Color(0x8000F0FF),
    error = CoralDismiss,
    onError = Color.White
)

val GlassShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun GlassAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CrystalDaylightColorScheme,
        typography = GlassTypography,
        shapes = GlassShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoidDarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidBlack,
    primaryContainer = VoidSurfaceHighlight,
    onPrimaryContainer = ElectricCyan,
    secondary = HyperMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = ColorTokens.MagentaContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = SolarGold,
    onTertiary = VoidBlack,
    tertiaryContainer = ColorTokens.GoldContainer,
    onTertiaryContainer = SolarGold,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = VoidSurface,
    onSurface = TextPrimary,
    surfaceVariant = VoidSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = VoidOutline,
    outlineVariant = ColorTokens.SubtleOutline,
    error = CrimsonAlert,
    onError = TextPrimary,
  )

private object ColorTokens {
  val MagentaContainer = androidx.compose.ui.graphics.Color(0xFF441230)
  val GoldContainer = androidx.compose.ui.graphics.Color(0xFF3A2B06)
  val SubtleOutline = androidx.compose.ui.graphics.Color(0xFF1A2548)
}

private val VoidShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun VoidbreakerTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = VoidDarkColorScheme,
    typography = Typography,
    shapes = VoidShapes,
    content = content,
  )
}

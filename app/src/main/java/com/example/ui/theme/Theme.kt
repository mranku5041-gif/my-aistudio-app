package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChromaDarkColorScheme = darkColorScheme(
  primary = CyberCyan,
  onPrimary = ObsidianBg,
  primaryContainer = CyberCyanDark,
  onPrimaryContainer = TextPrimary,
  secondary = SignalViolet,
  onSecondary = TextPrimary,
  secondaryContainer = SignalVioletContainer,
  onSecondaryContainer = SignalVioletGlow,
  tertiary = SignalGreen,
  onTertiary = ObsidianBg,
  tertiaryContainer = SignalGreenContainer,
  onTertiaryContainer = SignalGreenGlow,
  error = SignalRed,
  onError = TextPrimary,
  errorContainer = SignalRedContainer,
  onErrorContainer = SignalRedGlow,
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = SurfaceObsidian,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceCard,
  onSurfaceVariant = TextSecondary,
  surfaceContainerLow = SurfaceObsidian,
  surfaceContainer = SurfaceCard,
  surfaceContainerHigh = SurfaceCardElevated,
  outline = OutlineSubtle,
  outlineVariant = OutlineSubtle,
)

val ChromaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ChromaPulseTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = ChromaDarkColorScheme,
    typography = Typography,
    shapes = ChromaShapes,
    content = content,
  )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SerenaDarkColorScheme = darkColorScheme(
  primary = SerenaDarkAccent,
  onPrimary = SerenaDarkOnAccent,
  primaryContainer = SerenaDarkAccentSoft,
  onPrimaryContainer = SerenaDarkAccent,
  secondary = SerenaAmberWarm,
  onSecondary = SerenaAmberDarkInk,
  secondaryContainer = SerenaAmberContainer,
  onSecondaryContainer = SerenaAmberWarm,
  tertiary = SerenaDarkAccentHover,
  onTertiary = SerenaDarkOnAccent,
  tertiaryContainer = SerenaDarkSurfaceSubtle,
  onTertiaryContainer = SerenaDarkInk,
  background = SerenaDarkCanvas,
  onBackground = SerenaDarkInk,
  surface = SerenaDarkSurface,
  onSurface = SerenaDarkInk,
  surfaceVariant = SerenaDarkSurfaceSubtle,
  onSurfaceVariant = SerenaDarkInkMuted,
  surfaceContainerLowest = SerenaDarkCanvas,
  surfaceContainerLow = SerenaDarkSurface,
  surfaceContainer = SerenaDarkSurfaceSubtle,
  surfaceContainerHigh = SerenaDarkSurfaceHigh,
  surfaceContainerHighest = SerenaDarkSurfaceHighest,
  outline = SerenaDarkHairline,
  outlineVariant = SerenaDarkHairlineSoft,
  error = SerenaSoftDanger,
  onError = SerenaDarkCanvas,
)

private val SerenaLightColorScheme = lightColorScheme(
  primary = SerenaLightAccent,
  onPrimary = SerenaLightOnAccent,
  primaryContainer = SerenaLightAccentSoft,
  onPrimaryContainer = SerenaLightAccent,
  secondary = SerenaLightWarm,
  onSecondary = SerenaLightSurface,
  secondaryContainer = SerenaLightWarmContainer,
  onSecondaryContainer = SerenaLightWarm,
  tertiary = SerenaLightAccentHover,
  onTertiary = SerenaLightOnAccent,
  tertiaryContainer = SerenaLightSurfaceSubtle,
  onTertiaryContainer = SerenaLightInk,
  background = SerenaLightCanvas,
  onBackground = SerenaLightInk,
  surface = SerenaLightSurface,
  onSurface = SerenaLightInk,
  surfaceVariant = SerenaLightSurfaceSubtle,
  onSurfaceVariant = SerenaLightInkMuted,
  surfaceContainerLowest = SerenaLightSurface,
  surfaceContainerLow = SerenaLightSurface,
  surfaceContainer = SerenaLightSurfaceSubtle,
  surfaceContainerHigh = SerenaLightSurfaceHigh,
  surfaceContainerHighest = SerenaLightHairline,
  outline = SerenaLightHairline,
  outlineVariant = SerenaLightSurfaceSubtle,
  error = SerenaLightDanger,
  onError = SerenaLightSurface,
)

val SerenaShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SerenaTheme(
  darkTheme: Boolean,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) SerenaDarkColorScheme else SerenaLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = SerenaTypography,
    shapes = SerenaShapes,
    content = content,
  )
}

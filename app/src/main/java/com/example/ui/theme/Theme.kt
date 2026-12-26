package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SunsetColorScheme = darkColorScheme(
  primary = SwordCyan,
  onPrimary = OutlineEspresso,
  primaryContainer = GroundTop,
  onPrimaryContainer = CreamText,
  secondary = ComboAmber,
  onSecondary = OutlineEspresso,
  secondaryContainer = ProgressBarTrack,
  onSecondaryContainer = CreamText,
  tertiary = HeroRed,
  onTertiary = CreamText,
  background = SunsetSkyTop,
  onBackground = CreamText,
  surface = GroundDeep,
  onSurface = CreamText,
  surfaceVariant = ProgressBarTrack,
  onSurfaceVariant = SunsetSunCream,
  outline = OutlineEspresso,
)

@Composable
fun TebasSenjaTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = SunsetColorScheme,
    typography = Typography,
    content = content,
  )
}

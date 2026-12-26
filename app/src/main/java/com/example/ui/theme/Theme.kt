package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RetroPopColorScheme = darkColorScheme(
  primary = GoldCoin,
  onPrimary = OutlineNavy,
  primaryContainer = HudCardBg,
  onPrimaryContainer = CreamText,
  secondary = HotPink,
  onSecondary = CreamText,
  secondaryContainer = TealAction,
  onSecondaryContainer = CreamText,
  tertiary = TealOil,
  onTertiary = OutlineNavy,
  background = GrassMint,
  onBackground = CreamText,
  surface = HudCardBg,
  onSurface = CreamText,
  surfaceVariant = AsphaltBase,
  onSurfaceVariant = CreamText,
  outline = OutlineNavy,
)

@Composable
fun TebasSenjaTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = RetroPopColorScheme,
    typography = Typography,
    content = content,
  )
}

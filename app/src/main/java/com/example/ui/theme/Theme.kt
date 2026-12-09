package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NeonTacDarkScheme = darkColorScheme(
  primary = PrimaryPurple,
  onPrimary = TextMain,
  secondary = SymCyan,
  onSecondary = BgMain,
  tertiary = AccentGold,
  onTertiary = BgMain,
  background = BgMain,
  onBackground = TextMain,
  surface = BgCard,
  onSurface = TextMain,
  surfaceVariant = BgSurface,
  onSurfaceVariant = TextMuted,
  error = DangerRose,
  onError = TextMain
)

@Composable
fun NeonTacTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NeonTacDarkScheme,
    typography = NeonTacTypography,
    content = content
  )
}

package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val BgMain = Color(0xFF13111C)
val BgCard = Color(0xFF1E1B2E)
val BgSurface = Color(0xFF28243D)
val PrimaryPurple = Color(0xFF8B5CF6)
val PrimaryDeep = Color(0xFF6D28D9)
val AccentGold = Color(0xFFF59E0B)
val SuccessGreen = Color(0xFF10B981)
val DangerRose = Color(0xFFF43F5E)
val TextMain = Color(0xFFF8FAFC)
val TextMuted = Color(0xFF94A3B8)
val BorderSubtle = Color(0x14FFFFFF)

val SymCyan = Color(0xFF06B6D4)
val SymPink = Color(0xFFF43F5E)
val SymGold = Color(0xFFF59E0B)
val SymEmerald = Color(0xFF10B981)

fun symbolColor(symbol: String): Color = when (symbol) {
  "X" -> SymCyan
  "O" -> SymPink
  "△" -> SymGold
  "□" -> SymEmerald
  else -> PrimaryPurple
}

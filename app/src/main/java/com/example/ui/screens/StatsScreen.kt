package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MatchRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DangerRose
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SymCyan
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StatsScreen(
  profile: UserProfile,
  historyState: UiState<List<MatchRecord>>,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showClearConfirm by remember { mutableStateOf(false) }
  val winRate = if (profile.totalMatches > 0L) {
    ((profile.wins * 100.0) / profile.totalMatches).toInt()
  } else 0
  val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(BgMain),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text("CAREER STATS", style = MaterialTheme.typography.headlineMedium, color = TextMain)
            Text("Cloud-synced career performance", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
          }
          OutlinedButton(
            onClick = { showClearConfirm = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DangerRose.copy(alpha = 0.5f)),
            modifier = Modifier
              .height(44.dp)
              .testTag("clear_stats_button")
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear history", tint = DangerRose, modifier = Modifier.size(18.dp))
            Text(" Clear", color = DangerRose, style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            StatTile("TOTAL", profile.totalMatches.toString(), PrimaryPurple, Modifier.weight(1f))
            StatTile("WINS", profile.wins.toString(), SuccessGreen, Modifier.weight(1f))
            StatTile("LOSSES", profile.losses.toString(), DangerRose, Modifier.weight(1f))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            StatTile("DRAWS", profile.draws.toString(), TextMuted, Modifier.weight(1f))
            StatTile("WIN RATE", "$winRate%", SymCyan, Modifier.weight(1f))
            StatTile("BEST STREAK", profile.bestStreak.toString(), AccentGold, Modifier.weight(1f))
          }
        }
      }

      item {
        Spacer(Modifier.height(4.dp))
        Text("RECENT MATCHES", style = MaterialTheme.typography.labelLarge, color = TextMuted)
      }

      when (historyState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center
            ) {
              CircularProgressIndicator(color = PrimaryPurple)
            }
          }
        }
        is UiState.Error -> {
          item {
            Surface(
              color = DangerRose.copy(alpha = 0.15f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, DangerRose.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = historyState.message,
                color = DangerRose,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
              )
            }
          }
        }
        is UiState.Success -> {
          val matches = historyState.data
          if (matches.isEmpty()) {
            item {
              Surface(
                color = BgCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                  Spacer(Modifier.height(8.dp))
                  Text("No matches played yet", style = MaterialTheme.typography.titleMedium, color = TextMain)
                  Text("Finish a match to record your career history.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                }
              }
            }
          } else {
            items(matches, key = { it.id }) { match ->
              val resColor = when (match.result) {
                "WIN" -> SuccessGreen
                "LOSS" -> DangerRose
                else -> AccentGold
              }
              val modeLabel = if (match.mode == "4P_5X5") "4P 5x5" else "2P 3x3"
              val typeLabel = match.matchType.replace("_", " ")
              val dateText = match.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"

              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = BgCard,
                border = BorderStroke(1.dp, BorderSubtle)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Surface(
                    color = resColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, resColor.copy(alpha = 0.55f))
                  ) {
                    Text(
                      text = match.result,
                      fontFamily = OrbitronFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                      color = resColor,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "vs ${match.opponentName}",
                      style = MaterialTheme.typography.titleMedium,
                      color = TextMain,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "$modeLabel • $typeLabel",
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextMuted
                    )
                  }
                  Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      containerColor = BgCard,
      title = { Text("Reset Stats & History?", color = TextMain) },
      text = { Text("This will permanently erase all saved wins, streaks, and match records.", color = TextMuted) },
      confirmButton = {
        TextButton(
          onClick = {
            onClearHistory()
            showClearConfirm = false
          },
          modifier = Modifier.testTag("confirm_clear_stats_button")
        ) {
          Text("Reset All", color = DangerRose)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel", color = TextMuted)
        }
      }
    )
  }
}

@Composable
private fun StatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = BgCard,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = value,
        fontFamily = OrbitronFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        color = accent
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

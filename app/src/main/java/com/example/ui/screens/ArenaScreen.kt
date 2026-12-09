package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.RoomPlayer
import com.example.game.BoardMode
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfettiCanvasOverlay
import com.example.ui.components.FloatingReactionsLayer
import com.example.ui.components.LiveChatSheet
import com.example.ui.components.NeonSymbolText
import com.example.ui.components.ResultModalDialog
import com.example.ui.components.WinningStrikeOverlay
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
import com.example.ui.theme.symbolColor
import com.example.viewmodel.ArenaState
import com.example.viewmodel.MatchType

private val QUICK_EMOJIS = listOf("😂", "🔥", "👏", "😭", "😎")

@Composable
fun ArenaScreen(
  state: ArenaState,
  currentUserId: String,
  soundEnabled: Boolean,
  chatMessages: List<ChatMessage>,
  onCellClick: (Int) -> Unit,
  onSendReaction: (String) -> Unit,
  onOpenChat: () -> Unit,
  onCloseChat: () -> Unit,
  onSendChat: (String) -> Unit,
  onToggleSound: () -> Unit,
  onRematch: () -> Unit,
  onDismissResult: () -> Unit,
  onLeave: () -> Unit
) {
  val activePlayer = state.players.getOrNull(state.turnIndex)
  val gridSize = state.mode.gridSize
  val timerFraction by animateFloatAsState(
    targetValue = (state.secondsRemaining / 20f).coerceIn(0f, 1f),
    label = "timerBar"
  )
  val timerColor = when {
    state.secondsRemaining <= 5 -> DangerRose
    state.secondsRemaining <= 9 -> AccentGold
    else -> SymCyan
  }

  val modeBadgeText = when (state.matchType) {
    MatchType.ONLINE -> "ONLINE • ${formatRoomCode(state.roomCode.orEmpty())}"
    MatchType.AI -> "VS AI • ${state.mode.label}"
    MatchType.PASS -> "PASS & PLAY • ${state.mode.label}"
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(BgMain)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .widthIn(max = 520.dp)
        .align(Alignment.TopCenter)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          color = BgCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.5f))
        ) {
          Text(
            text = modeBadgeText,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = SymCyan,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier
              .clip(CircleShape)
              .background(BgCard)
              .testTag("arena_sound_toggle")
          ) {
            Icon(
              imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
              contentDescription = if (soundEnabled) "Mute sound" else "Unmute sound",
              tint = if (soundEnabled) SymCyan else TextMuted
            )
          }
          IconButton(
            onClick = onLeave,
            modifier = Modifier
              .clip(CircleShape)
              .background(BgCard)
              .testTag("arena_leave_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ExitToApp,
              contentDescription = "Leave match",
              tint = DangerRose
            )
          }
        }
      }

      // Player HUD
      PlayerHudGrid(
        players = state.players,
        activeTurnUid = if (state.status == "playing") activePlayer?.uid else null
      )

      // 20s Turn Countdown Bar
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = when {
                state.status == "finished" && state.winner == "DRAW" -> "Match Draw!"
                state.status == "finished" -> "${state.winner} Wins!"
                activePlayer != null -> "${activePlayer.name}'s Turn (${activePlayer.symbol})"
                else -> "Get Ready"
              },
              style = MaterialTheme.typography.labelLarge,
              color = if (state.status == "playing" && activePlayer != null) symbolColor(activePlayer.symbol) else TextMain,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "${state.secondsRemaining}s",
              fontFamily = OrbitronFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
              color = timerColor,
              modifier = Modifier.testTag("turn_timer_text")
            )
          }
          Spacer(Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(BgSurface)
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(if (state.status == "playing") timerFraction else 0f)
                .clip(RoundedCornerShape(999.dp))
                .background(timerColor)
            )
          }
        }
      }

      // Game Board + Strike-Through + Floating Reactions
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          modifier = Modifier
            .widthIn(max = 410.dp)
            .fillMaxWidth()
            .aspectRatio(1f),
          shape = RoundedCornerShape(22.dp),
          color = BgCard,
          border = BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.45f))
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(if (gridSize == 3) 12.dp else 8.dp)
          ) {
            val spacing = if (gridSize == 3) 10.dp else 6.dp
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
              for (r in 0 until gridSize) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                  for (c in 0 until gridSize) {
                    val idx = r * gridSize + c
                    val mark = state.board.getOrNull(idx).orEmpty()
                    val isWinCell = idx in state.winLine
                    BoardCell(
                      symbol = mark,
                      isWinningCell = isWinCell,
                      is4P = state.mode == BoardMode.FOUR_PLAYER,
                      enabled = state.status == "playing" && mark.isEmpty(),
                      onClick = { onCellClick(idx) },
                      modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("board_cell_$idx")
                    )
                  }
                }
              }
            }

            if (state.status == "finished" && state.winLine.size >= 2 && state.winner != "DRAW") {
              WinningStrikeOverlay(
                winLine = state.winLine,
                gridSize = gridSize,
                color = symbolColor(state.winner)
              )
            }
          }
        }

        FloatingReactionsLayer(reactions = state.floatingReactions)
      }

      // Emoji Strip
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          QUICK_EMOJIS.forEach { emoji ->
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(BgSurface.copy(alpha = 0.7f))
                .clickable { onSendReaction(emoji) }
                .testTag("emoji_$emoji"),
              contentAlignment = Alignment.Center
            ) {
              Text(text = emoji, fontSize = 22.sp)
            }
          }
        }
      }

      // Bottom Controls: Live Chat & Reset / Lobby
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onOpenChat,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, PrimaryPurple),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("open_chat_button")
        ) {
          BadgedBox(
            badge = {
              if (state.unreadChatCount > 0) {
                Badge(containerColor = DangerRose, contentColor = TextMain) {
                  Text(state.unreadChatCount.toString())
                }
              }
            }
          ) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Live Chat", tint = PrimaryPurple)
          }
          Spacer(Modifier.width(8.dp))
          Text("Live Chat", color = TextMain, style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = if (state.matchType == MatchType.ONLINE) onLeave else onRematch,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, if (state.matchType == MatchType.ONLINE) BorderSubtle else AccentGold),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("arena_reset_or_leave_button")
        ) {
          Icon(
            imageVector = if (state.matchType == MatchType.ONLINE) Icons.AutoMirrored.Filled.ExitToApp else Icons.Filled.Refresh,
            contentDescription = null,
            tint = if (state.matchType == MatchType.ONLINE) TextMuted else AccentGold
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (state.matchType == MatchType.ONLINE) "Exit Room" else "New Round",
            color = if (state.matchType == MatchType.ONLINE) TextMain else AccentGold,
            style = MaterialTheme.typography.labelLarge
          )
        }
      }
    }

    ConfettiCanvasOverlay(visible = state.showConfetti)

    LiveChatSheet(
      visible = state.chatOpen,
      messages = chatMessages,
      currentUserId = currentUserId,
      onSend = onSendChat,
      onDismiss = onCloseChat
    )

    ResultModalDialog(
      state = state,
      currentUserId = currentUserId,
      onRematch = onRematch,
      onDismiss = onDismissResult,
      onLeave = onLeave
    )
  }
}

@Composable
private fun PlayerHudGrid(
  players: List<RoomPlayer>,
  activeTurnUid: String?
) {
  if (players.size <= 2) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      players.forEach { p ->
        PlayerHudCard(
          player = p,
          isActiveTurn = p.uid == activeTurnUid,
          modifier = Modifier.weight(1f)
        )
      }
    }
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        players.take(2).forEach { p ->
          PlayerHudCard(
            player = p,
            isActiveTurn = p.uid == activeTurnUid,
            modifier = Modifier.weight(1f)
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        players.drop(2).forEach { p ->
          PlayerHudCard(
            player = p,
            isActiveTurn = p.uid == activeTurnUid,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }
}

@Composable
private fun PlayerHudCard(
  player: RoomPlayer,
  isActiveTurn: Boolean,
  modifier: Modifier = Modifier
) {
  val symColor = symbolColor(player.symbol)
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = if (isActiveTurn) symColor.copy(alpha = 0.14f) else BgCard,
    border = BorderStroke(
      width = if (isActiveTurn) 1.6.dp else 1.dp,
      color = if (isActiveTurn) symColor else BorderSubtle
    )
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      AvatarBadge(
        avatarId = player.avatarId,
        tint = symColor,
        modifier = Modifier.size(34.dp),
        iconSize = 18
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = player.name,
          style = MaterialTheme.typography.labelLarge,
          color = TextMain,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(if (player.online) SuccessGreen else DangerRose)
          )
          Text(
            text = "Score: ${player.score}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
          )
        }
      }
      NeonSymbolText(symbol = player.symbol, fontSize = 18.sp)
    }
  }
}

@Composable
private fun BoardCell(
  symbol: String,
  isWinningCell: Boolean,
  is4P: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val popScale by animateFloatAsState(
    targetValue = if (symbol.isNotEmpty()) 1f else 0.4f,
    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
    label = "cellPop"
  )
  val symColor = if (symbol.isNotEmpty()) symbolColor(symbol) else Color.Transparent

  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(if (is4P) 12.dp else 16.dp))
      .clickable(enabled = enabled, onClick = onClick),
    shape = RoundedCornerShape(if (is4P) 12.dp else 16.dp),
    color = when {
      isWinningCell -> symColor.copy(alpha = 0.24f)
      symbol.isNotEmpty() -> BgSurface
      else -> BgSurface.copy(alpha = 0.72f)
    },
    border = BorderStroke(
      width = if (isWinningCell) 2.dp else 1.dp,
      color = when {
        isWinningCell -> symColor
        symbol.isNotEmpty() -> symColor.copy(alpha = 0.45f)
        else -> BorderSubtle
      }
    )
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (symbol.isNotEmpty()) {
        NeonSymbolText(
          symbol = symbol,
          fontSize = if (is4P) 24.sp else 38.sp,
          modifier = Modifier.graphicsLayer {
            scaleX = popScale
            scaleY = popScale
          }
        )
      }
    }
  }
}

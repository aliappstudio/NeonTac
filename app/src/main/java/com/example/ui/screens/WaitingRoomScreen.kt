package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RoomPlayer
import com.example.game.GameEngine
import com.example.ui.components.AvatarBadge
import com.example.ui.components.NeonSymbolText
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

fun formatRoomCode(code: String): String =
  if (code.length == 6) "${code.substring(0, 3)}-${code.substring(3, 6)}" else code

@Composable
fun WaitingRoomScreen(
  state: ArenaState,
  currentUserId: String,
  onStartMatch: () -> Unit,
  onLeaveRoom: () -> Unit,
  onCopiedCode: () -> Unit
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current

  val rawCode = state.roomCode.orEmpty()
  val formattedCode = formatRoomCode(rawCode)
  val isHost = state.hostUid == currentUserId
  val onlineCount = state.players.count { it.online }
  val maxSlots = state.mode.maxPlayers

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(BgMain)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        IconButton(
          onClick = onLeaveRoom,
          modifier = Modifier
            .clip(CircleShape)
            .background(BgSurface)
            .testTag("waiting_leave_button")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave room", tint = TextMain)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("ONLINE LOBBY", style = MaterialTheme.typography.titleLarge, color = TextMain)
          Text(state.mode.label, style = MaterialTheme.typography.labelSmall, color = SymCyan)
        }
        Spacer(Modifier.size(48.dp))
      }

      // Room Code Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = BgCard,
        border = BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.6f))
      ) {
        Column(
          modifier = Modifier.padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "ROOM INVITE CODE",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            letterSpacing = 1.5.sp
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = formattedCode,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            letterSpacing = 3.sp,
            color = SymCyan,
            modifier = Modifier.testTag("room_code_text")
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(formattedCode))
                onCopiedCode()
              },
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, SymCyan),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("copy_code_button")
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = SymCyan, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Copy Code", color = SymCyan)
            }
            OutlinedButton(
              onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(
                    Intent.EXTRA_TEXT,
                    "Join my NeonTac (${state.mode.label}) match! Room Code: $formattedCode"
                  )
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share NeonTac Room"))
              },
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, PrimaryPurple),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("share_code_button")
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Share", color = PrimaryPurple)
            }
          }
        }
      }

      // Player Slots
      Text(
        text = "PLAYERS ($onlineCount / $maxSlots)",
        style = MaterialTheme.typography.labelLarge,
        color = TextMuted
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (slotIdx in 0 until maxSlots) {
          val player = state.players.getOrNull(slotIdx)
          val slotSym = player?.symbol ?: GameEngine.SYMBOLS.getOrElse(slotIdx) { "O" }
          PlayerSlotRow(
            player = player,
            symbol = slotSym,
            isMe = player?.uid == currentUserId,
            isHost = player?.uid == state.hostUid
          )
        }
      }

      Spacer(Modifier.weight(1f, fill = false))

      if (isHost) {
        Button(
          onClick = onStartMatch,
          enabled = onlineCount >= 2,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = SuccessGreen,
            disabledContainerColor = BgSurface
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("start_match_button")
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = if (onlineCount >= 2) BgMain else TextMuted)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (onlineCount >= 2) "Start Match" else "Need 2+ Players to Start",
            style = MaterialTheme.typography.titleMedium,
            color = if (onlineCount >= 2) BgMain else TextMuted
          )
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = BgCard,
          border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.45f))
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = PrimaryPurple)
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Waiting for host to start match...",
              style = MaterialTheme.typography.titleMedium,
              color = TextMain
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerSlotRow(
  player: RoomPlayer?,
  symbol: String,
  isMe: Boolean,
  isHost: Boolean
) {
  val symClr = symbolColor(symbol)
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = if (player != null) BgCard else BgSurface.copy(alpha = 0.4f),
    border = BorderStroke(
      1.dp,
      if (player != null) symClr.copy(alpha = 0.5f) else BorderSubtle
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (player != null) {
        AvatarBadge(
          avatarId = player.avatarId,
          tint = symClr,
          modifier = Modifier.size(44.dp),
          iconSize = 22
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = player.name,
              style = MaterialTheme.typography.titleMedium,
              color = TextMain,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isMe) {
              Text("(You)", style = MaterialTheme.typography.labelSmall, color = SymCyan)
            }
            if (isHost) {
              Text("HOST", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (player.online) SuccessGreen else DangerRose)
            )
            Text(
              text = if (player.online) "Online Ready" else "Disconnected",
              style = MaterialTheme.typography.labelSmall,
              color = if (player.online) SuccessGreen else DangerRose
            )
          }
        }
      } else {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(BgSurface),
          contentAlignment = Alignment.Center
        ) {
          Text("?", color = TextMuted, fontFamily = OrbitronFontFamily, fontWeight = FontWeight.Bold)
        }
        Text(
          text = "Waiting for player...",
          style = MaterialTheme.typography.bodyLarge,
          color = TextMuted,
          modifier = Modifier.weight(1f)
        )
      }

      Surface(
        color = symClr.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, symClr.copy(alpha = 0.55f))
      ) {
        NeonSymbolText(
          symbol = symbol,
          fontSize = 18.sp,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
      }
    }
  }
}

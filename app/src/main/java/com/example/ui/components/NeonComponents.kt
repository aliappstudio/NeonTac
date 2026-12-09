package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatMessage
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SymCyan
import com.example.ui.theme.SymPink
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import com.example.ui.theme.symbolColor
import com.example.viewmodel.ArenaState
import com.example.viewmodel.FloatingReaction
import com.example.viewmodel.MatchType
import com.example.viewmodel.NeonScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

fun avatarVector(avatarId: String): ImageVector = when (avatarId) {
  "robot" -> Icons.Filled.SmartToy
  "bolt" -> Icons.Filled.Bolt
  "star" -> Icons.Filled.Star
  "rocket" -> Icons.Filled.RocketLaunch
  "crown" -> Icons.Filled.WorkspacePremium
  "shield" -> Icons.Filled.Shield
  "fire" -> Icons.Filled.LocalFireDepartment
  else -> Icons.Filled.SportsEsports
}

@Composable
fun AvatarBadge(
  avatarId: String,
  modifier: Modifier = Modifier,
  tint: Color = PrimaryPurple,
  bgColor: Color = BgSurface,
  iconSize: Int = 22
) {
  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(bgColor)
      .border(1.dp, tint.copy(alpha = 0.55f), CircleShape),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = avatarVector(avatarId),
      contentDescription = "$avatarId avatar",
      tint = tint,
      modifier = Modifier.size(iconSize.dp)
    )
  }
}

@Composable
fun NeonSymbolText(
  symbol: String,
  fontSize: TextUnit,
  modifier: Modifier = Modifier
) {
  Text(
    text = symbol,
    color = symbolColor(symbol),
    fontFamily = OrbitronFontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = fontSize,
    textAlign = TextAlign.Center,
    modifier = modifier
  )
}

@Composable
fun NeonBottomBar(
  currentScreen: NeonScreen,
  onNavigate: (NeonScreen) -> Unit,
  modifier: Modifier = Modifier
) {
  val items = listOf(
    Triple(NeonScreen.LOBBY, "Play", Icons.Filled.SportsEsports),
    Triple(NeonScreen.STATS, "Stats", Icons.Filled.BarChart),
    Triple(NeonScreen.PROFILE, "Profile", Icons.Filled.Person)
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = BgCard.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, BorderSubtle),
    tonalElevation = 0.dp
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically
    ) {
      items.forEach { (screen, label, icon) ->
        val selected = currentScreen == screen
        val tint = if (selected) PrimaryPurple else TextMuted
        Column(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PrimaryPurple.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onNavigate(screen) }
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .testTag("nav_${label.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextMain else TextMuted
          )
        }
      }
    }
  }
}

@Composable
fun WinningStrikeOverlay(
  winLine: List<Int>,
  gridSize: Int,
  color: Color,
  modifier: Modifier = Modifier
) {
  if (winLine.size < 2 || gridSize <= 0) return
  val progress = remember(winLine) { Animatable(0f) }

  LaunchedEffect(winLine) {
    progress.snapTo(0f)
    progress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val cellW = size.width / gridSize.toFloat()
    val cellH = size.height / gridSize.toFloat()
    val first = winLine.first()
    val last = winLine.last()
    val start = Offset(
      x = (first % gridSize + 0.5f) * cellW,
      y = (first / gridSize + 0.5f) * cellH
    )
    val endTarget = Offset(
      x = (last % gridSize + 0.5f) * cellW,
      y = (last / gridSize + 0.5f) * cellH
    )
    val currentEnd = Offset(
      x = start.x + (endTarget.x - start.x) * progress.value,
      y = start.y + (endTarget.y - start.y) * progress.value
    )
    // Outer neon glow stroke
    drawLine(
      color = color.copy(alpha = 0.35f),
      start = start,
      end = currentEnd,
      strokeWidth = 22f,
      cap = StrokeCap.Round
    )
    // Inner crisp laser stroke
    drawLine(
      color = color,
      start = start,
      end = currentEnd,
      strokeWidth = 10f,
      cap = StrokeCap.Round
    )
  }
}

private data class ConfettiParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val size: Float,
  var angle: Float,
  val spin: Float,
  val color: Color
)

@Composable
fun ConfettiCanvasOverlay(
  visible: Boolean,
  modifier: Modifier = Modifier
) {
  if (!visible) return

  val palette = remember {
    listOf(PrimaryPurple, SymCyan, SymPink, AccentGold, SuccessGreen, TextMain)
  }
  val particles = remember(visible) {
    List(110) {
      ConfettiParticle(
        x = Random.nextFloat(),
        y = -0.05f - Random.nextFloat() * 0.45f,
        vx = (Random.nextFloat() - 0.5f) * 0.25f,
        vy = 0.32f + Random.nextFloat() * 0.48f,
        size = 10f + Random.nextFloat() * 14f,
        angle = Random.nextFloat() * 360f,
        spin = (Random.nextFloat() - 0.5f) * 320f,
        color = palette[Random.nextInt(palette.size)]
      )
    }
  }
  var frameTick by remember { mutableStateOf(0L) }

  LaunchedEffect(visible) {
    var lastTime = 0L
    while (visible) {
      withFrameNanos { now ->
        if (lastTime != 0L) {
          val dt = ((now - lastTime) / 1_000_000_000f).coerceAtMost(0.05f)
          particles.forEach { p ->
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 0.28f * dt
            p.angle += p.spin * dt
          }
        }
        lastTime = now
        frameTick = now
      }
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    @Suppress("UNUSED_EXPRESSION")
    frameTick
    particles.forEach { p ->
      val px = p.x * size.width
      val py = p.y * size.height
      if (py <= size.height + 40f) {
        rotate(degrees = p.angle, pivot = Offset(px, py)) {
          drawRect(
            color = p.color,
            topLeft = Offset(px - p.size * 0.5f, py - p.size * 0.3f),
            size = Size(p.size, p.size * 0.6f)
          )
        }
      }
    }
  }
}

@Composable
fun FloatingReactionsLayer(
  reactions: List<FloatingReaction>,
  modifier: Modifier = Modifier
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val maxW = constraints.maxWidth.toFloat()
    val maxH = constraints.maxHeight.toFloat()
    reactions.forEach { reaction ->
      val progress = remember(reaction.id) { Animatable(0f) }
      LaunchedEffect(reaction.id) {
        progress.animateTo(1f, tween(durationMillis = 2000, easing = LinearEasing))
      }
      val yOffset = (maxH * (0.78f - progress.value * 0.68f)).roundToInt()
      val xOffset = (maxW * reaction.xFraction).roundToInt().coerceIn(8, (maxW - 140f).toInt().coerceAtLeast(8))
      val alphaVal = when {
        progress.value < 0.15f -> progress.value / 0.15f
        progress.value > 0.75f -> (1f - progress.value) / 0.25f
        else -> 1f
      }.coerceIn(0f, 1f)

      Column(
        modifier = Modifier
          .offset { IntOffset(xOffset, yOffset) }
          .alpha(alphaVal),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(text = reaction.emoji, fontSize = 30.sp)
        Surface(
          color = BgMain.copy(alpha = 0.85f),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Text(
            text = reaction.sender,
            style = MaterialTheme.typography.labelSmall,
            color = TextMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
          )
        }
      }
    }
  }
}

@Composable
fun LiveChatSheet(
  visible: Boolean,
  messages: List<ChatMessage>,
  currentUserId: String,
  onSend: (String) -> Unit,
  onDismiss: () -> Unit
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(180)),
    exit = fadeOut(tween(180))
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.6f))
        .clickable(onClick = onDismiss),
      contentAlignment = Alignment.BottomCenter
    ) {
      AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
      ) {
        var draft by remember { mutableStateOf("") }
        val listState = rememberLazyListState()
        val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

        LaunchedEffect(messages.size) {
          if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
          }
        }

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .heightIn(min = 340.dp, max = 480.dp)
            .clickable(enabled = false) {}
            .imePadding(),
          shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
          color = BgCard,
          border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.4f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "LIVE MATCH CHAT",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain
              )
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_chat_button")
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Close chat", tint = TextMuted)
              }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
              state = listState,
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BgMain.copy(alpha = 0.65f))
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              if (messages.isEmpty()) {
                item {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "No messages yet. Say hello!",
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextMuted
                    )
                  }
                }
              }
              items(messages, key = { it.id.ifEmpty { "${it.senderUid}_${it.text}_${it.createdAt}" } }) { msg ->
                val isMine = msg.senderUid == currentUserId
                val symColor = symbolColor(msg.symbol)
                val ts = msg.createdAt?.toDate()?.let { timeFmt.format(it) } ?: timeFmt.format(Date())
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                  Surface(
                    color = if (isMine) PrimaryPurple.copy(alpha = 0.25f) else BgSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                      1.dp,
                      if (isMine) PrimaryPurple.copy(alpha = 0.55f) else BorderSubtle
                    ),
                    modifier = Modifier.widthIn(max = 280.dp)
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Text(
                          text = msg.symbol,
                          color = symColor,
                          fontFamily = OrbitronFontFamily,
                          fontWeight = FontWeight.Bold,
                          fontSize = 11.sp
                        )
                        Text(
                          text = msg.senderName,
                          style = MaterialTheme.typography.labelSmall,
                          color = symColor,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        Text(
                          text = ts,
                          style = MaterialTheme.typography.labelSmall,
                          color = TextMuted,
                          fontSize = 10.sp
                        )
                      }
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMain
                      )
                    }
                  }
                }
              }
            }

            Spacer(Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 140) draft = it },
                placeholder = { Text("Send message...", color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                  if (draft.isNotBlank()) {
                    onSend(draft)
                    draft = ""
                  }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = PrimaryPurple,
                  unfocusedBorderColor = BorderSubtle,
                  focusedTextColor = TextMain,
                  unfocusedTextColor = TextMain,
                  focusedContainerColor = BgSurface,
                  unfocusedContainerColor = BgSurface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("chat_input")
              )
              Button(
                onClick = {
                  if (draft.isNotBlank()) {
                    onSend(draft)
                    draft = ""
                  }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier
                  .height(52.dp)
                  .testTag("send_chat_button")
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = TextMain)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ResultModalDialog(
  state: ArenaState,
  currentUserId: String,
  onRematch: () -> Unit,
  onDismiss: () -> Unit,
  onLeave: () -> Unit
) {
  if (!state.showResultModal) return
  val isDraw = state.winner == "DRAW"
  val winPlayer = if (!isDraw) state.players.firstOrNull { it.symbol == state.winner } else null
  val me = state.players.firstOrNull { it.uid == currentUserId }
  val readyCount = state.players.count { it.online && it.rematch }
  val totalOnline = state.players.count { it.online }.coerceAtLeast(1)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .widthIn(max = 400.dp),
      shape = RoundedCornerShape(24.dp),
      color = BgCard,
      border = BorderStroke(1.5.dp, if (isDraw) AccentGold.copy(alpha = 0.55f) else PrimaryPurple.copy(alpha = 0.7f))
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                listOf(
                  (if (isDraw) AccentGold else symbolColor(state.winner)).copy(alpha = 0.35f),
                  BgSurface
                )
              )
            )
            .border(
              1.5.dp,
              if (isDraw) AccentGold else symbolColor(state.winner),
              CircleShape
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isDraw) Icons.Filled.Handshake else Icons.Filled.EmojiEvents,
            contentDescription = if (isDraw) "Match Draw" else "Victory",
            tint = if (isDraw) AccentGold else symbolColor(state.winner),
            modifier = Modifier.size(34.dp)
          )
        }

        Spacer(Modifier.height(14.dp))

        Text(
          text = if (isDraw) "DRAW MATCH!" else "${winPlayer?.name ?: state.winner} WINS!",
          style = MaterialTheme.typography.headlineMedium,
          color = TextMain,
          textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        Text(
          text = when {
            isDraw -> "Board locked! Nobody gave an inch."
            winPlayer?.uid == currentUserId -> "Victory secured with ${state.winner}!"
            else -> "${state.winner} claimed the 3-in-a-row."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = TextMuted,
          textAlign = TextAlign.Center
        )

        if (state.matchType == MatchType.ONLINE) {
          Spacer(Modifier.height(12.dp))
          Surface(
            color = BgSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Text(
              text = if (me?.rematch == true) {
                "Waiting for rematch ($readyCount/$totalOnline ready)..."
              } else {
                "Online Rematch Votes: $readyCount/$totalOnline"
              },
              style = MaterialTheme.typography.labelLarge,
              color = if (me?.rematch == true) SuccessGreen else TextMuted,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }

        Spacer(Modifier.height(20.dp))

        Button(
          onClick = onRematch,
          enabled = !(state.matchType == MatchType.ONLINE && me?.rematch == true),
          colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryPurple,
            disabledContainerColor = SuccessGreen.copy(alpha = 0.25f)
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("rematch_button")
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextMain)
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (state.matchType == MatchType.ONLINE && me?.rematch == true) {
              "Rematch Requested"
            } else {
              "Rematch (Swap Sides)"
            },
            style = MaterialTheme.typography.labelLarge,
            color = TextMain
          )
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("view_board_button")
          ) {
            Text("View Board", color = TextMuted)
          }
          OutlinedButton(
            onClick = onLeave,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("result_lobby_button")
          ) {
            Text("Lobby", color = TextMain)
          }
        }
      }
    }
  }
}

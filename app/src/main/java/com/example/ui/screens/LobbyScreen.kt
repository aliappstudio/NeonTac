package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.BoardMode
import com.example.ui.components.AvatarBadge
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

@Composable
fun LobbyScreen(
  profile: UserProfile,
  selectedMode: BoardMode,
  aiDifficulty: AiDifficulty,
  isBusyOnline: Boolean,
  isGuest: Boolean,
  onSelectMode: (BoardMode) -> Unit,
  onSelectDifficulty: (AiDifficulty) -> Unit,
  onUpdateNickname: (String) -> Unit,
  onQuickMatch: () -> Unit,
  onCreatePrivateRoom: () -> Unit,
  onJoinPrivateRoom: (String) -> Unit,
  onStartAiMatch: () -> Unit,
  onStartPassAndPlay: () -> Unit,
  onOpenProfile: () -> Unit,
  onUpgradeWithGoogle: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showNameDialog by remember { mutableStateOf(false) }
  var roomCodeInput by remember { mutableStateOf("") }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(BgMain),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 520.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Brand Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "NEONTAC",
            style = MaterialTheme.typography.headlineMedium,
            color = TextMain
          )
          Text(
            text = "ROYAL ARCADE ARENA",
            style = MaterialTheme.typography.labelSmall,
            color = SymCyan,
            letterSpacing = 1.4.sp
          )
        }
        Surface(
          color = BgSurface,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = "Win Streak",
              tint = AccentGold,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "${profile.currentStreak} Streak",
              style = MaterialTheme.typography.labelLarge,
              color = AccentGold
            )
          }
        }
      }

      // Top Player Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
          AvatarBadge(
            avatarId = profile.avatarId,
            modifier = Modifier
              .size(50.dp)
              .clickable(onClick = onOpenProfile)
              .testTag("lobby_avatar_button"),
            tint = PrimaryPurple,
            iconSize = 26
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ACTIVE PLAYER",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted
            )
            Text(
              text = profile.nickname,
              style = MaterialTheme.typography.titleLarge,
              color = TextMain,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${profile.wins}W • ${profile.losses}L • ${profile.draws}D",
              style = MaterialTheme.typography.bodyMedium,
              color = TextMuted
            )
          }
          IconButton(
            onClick = { showNameDialog = true },
            modifier = Modifier
              .clip(CircleShape)
              .background(BgSurface)
              .testTag("edit_nickname_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Edit nickname",
              tint = SymCyan,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      if (isGuest) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = PrimaryPurple.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("GUEST MODE ACTIVE", style = MaterialTheme.typography.labelLarge, color = SymCyan)
              Text(
                "Sign in with Google for Online Multiplayer & Cloud Stats",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
              )
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onUpgradeWithGoogle,
              colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("lobby_guest_google_signin")
            ) {
              Text("Google Sign-In", style = MaterialTheme.typography.labelSmall, color = TextMain)
            }
          }
        }
      }

      // Mode Toggle [2 Players (3x3)] vs [4 Players (5x5)]
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ModeSegmentButton(
            title = "2 Players",
            subtitle = "3x3 Classic",
            selected = selectedMode == BoardMode.TWO_PLAYER,
            accent = SymCyan,
            onClick = { onSelectMode(BoardMode.TWO_PLAYER) },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_2p_button")
          )
          ModeSegmentButton(
            title = "4 Players",
            subtitle = "5x5 Mega",
            selected = selectedMode == BoardMode.FOUR_PLAYER,
            accent = SymPink,
            onClick = { onSelectMode(BoardMode.FOUR_PLAYER) },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_4p_button")
          )
        }
      }

      // Card 1: Quick Match
      ActionCardContainer(
        title = "Quick Match",
        subtitle = "Auto-pair online in ${selectedMode.label} arena",
        icon = Icons.Filled.Public,
        accent = SymCyan,
        onClick = { if (!isBusyOnline) onQuickMatch() },
        modifier = Modifier.testTag("quick_match_card")
      ) {
        if (isBusyOnline) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            CircularProgressIndicator(
              color = SymCyan,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(18.dp)
            )
            Text("Connecting to Firestore Lobby...", style = MaterialTheme.typography.bodyMedium, color = SymCyan)
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            Text(
              text = "FIND MATCH →",
              fontFamily = OrbitronFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = SymCyan
            )
          }
        }
      }

      // Card 2: Private Room
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PrimaryPurple.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.Lock, contentDescription = "Private Room", tint = PrimaryPurple)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Private Room", style = MaterialTheme.typography.titleLarge, color = TextMain)
              Text(
                "Create an invite code or join friends",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
              )
            }
          }

          Spacer(Modifier.height(12.dp))

          Button(
            onClick = onCreatePrivateRoom,
            enabled = !isBusyOnline,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("create_room_button")
          ) {
            Text("Create ${selectedMode.label} Room", style = MaterialTheme.typography.labelLarge, color = TextMain)
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedTextField(
              value = roomCodeInput,
              onValueChange = { raw ->
                roomCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(7)
              },
              placeholder = { Text("ARC-482", color = TextMuted) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Go
              ),
              keyboardActions = KeyboardActions(onGo = {
                if (!isBusyOnline && roomCodeInput.isNotBlank()) onJoinPrivateRoom(roomCodeInput)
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
                .testTag("join_room_code_input")
            )
            OutlinedButton(
              onClick = { onJoinPrivateRoom(roomCodeInput) },
              enabled = !isBusyOnline && roomCodeInput.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.2.dp, PrimaryPurple),
              modifier = Modifier
                .height(52.dp)
                .testTag("join_room_button")
            ) {
              Text("Join", color = PrimaryPurple, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      // Card 3: vs AI Bot
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.4f))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AccentGold.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.SmartToy, contentDescription = "vs AI Bot", tint = AccentGold)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("vs AI Bot", style = MaterialTheme.typography.titleLarge, color = TextMain)
              Text(
                "Challenge unbeatable Minimax (3x3) or Tactical AI (5x5)",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
              )
            }
          }

          Spacer(Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            AiDifficulty.entries.forEach { diff ->
              val selected = aiDifficulty == diff
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectDifficulty(diff) }
                  .testTag("ai_diff_${diff.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) AccentGold.copy(alpha = 0.2f) else BgSurface,
                border = BorderStroke(1.dp, if (selected) AccentGold else BorderSubtle)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = diff.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) AccentGold else TextMuted
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(10.dp))

          Button(
            onClick = onStartAiMatch,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("play_ai_button")
          ) {
            Text(
              text = "Battle ${aiDifficulty.label} Bot",
              style = MaterialTheme.typography.labelLarge,
              color = BgMain
            )
          }
        }
      }

      // Card 4: Pass & Play
      ActionCardContainer(
        title = "Pass & Play",
        subtitle = "Local multiplayer on the same device (${selectedMode.label})",
        icon = Icons.Filled.Group,
        accent = SuccessGreen,
        onClick = onStartPassAndPlay,
        modifier = Modifier.testTag("pass_and_play_card")
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          Text(
            text = "START LOCAL →",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = SuccessGreen
          )
        }
      }

      Spacer(Modifier.height(8.dp))
    }
  }

  if (showNameDialog) {
    var draftName by remember { mutableStateOf(profile.nickname) }
    AlertDialog(
      onDismissRequest = { showNameDialog = false },
      containerColor = BgCard,
      title = { Text("Edit Nickname", color = TextMain) },
      text = {
        OutlinedTextField(
          value = draftName,
          onValueChange = { if (it.length <= 20) draftName = it },
          singleLine = true,
          label = { Text("Nickname", color = TextMuted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryPurple,
            unfocusedBorderColor = BorderSubtle,
            focusedTextColor = TextMain,
            unfocusedTextColor = TextMain
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("nickname_dialog_input")
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateNickname(draftName)
            showNameDialog = false
          },
          modifier = Modifier.testTag("save_nickname_dialog_button")
        ) {
          Text("Save", color = PrimaryPurple)
        }
      },
      dismissButton = {
        TextButton(onClick = { showNameDialog = false }) {
          Text("Cancel", color = TextMuted)
        }
      }
    )
  }
}

@Composable
private fun ModeSegmentButton(
  title: String,
  subtitle: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier
      .height(58.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    color = if (selected) accent.copy(alpha = 0.18f) else BgSurface.copy(alpha = 0.6f),
    border = BorderStroke(1.2.dp, if (selected) accent else BorderSubtle)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (selected) TextMain else TextMuted
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) accent else TextMuted
      )
    }
  }
}

@Composable
private fun ActionCardContainer(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  footer: @Composable () -> Unit
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "cardScale")

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(20.dp))
      .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    color = BgCard,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.horizontalGradient(
            listOf(BgCard, accent.copy(alpha = 0.08f))
          )
        )
        .padding(16.dp)
    ) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(13.dp))
              .background(accent.copy(alpha = 0.18f))
              .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
          ) {
            Icon(icon, contentDescription = title, tint = accent)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextMain)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
          }
        }
        Spacer(Modifier.height(10.dp))
        footer()
      }
    }
  }
}

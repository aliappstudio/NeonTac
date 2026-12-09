package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NEONTAC_AVATARS
import com.example.data.UserProfile
import com.example.ui.components.avatarVector
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DangerRose
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SymCyan
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun ProfileScreen(
  profile: UserProfile,
  accountEmail: String?,
  isGuest: Boolean,
  onSelectAvatar: (String) -> Unit,
  onSaveNickname: (String) -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onSignInWithGoogle: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier
) {
  var nicknameDraft by remember(profile.nickname) { mutableStateOf(profile.nickname) }

  LaunchedEffect(profile.nickname) {
    nicknameDraft = profile.nickname
  }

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
      Column {
        Text("PROFILE & SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextMain)
        Text("Customize your arcade identity", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
      }

      // Avatar Picker (4x2)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("SELECT AVATAR", style = MaterialTheme.typography.labelLarge, color = TextMuted)
          Spacer(Modifier.height(12.dp))
          val rows = NEONTAC_AVATARS.chunked(4)
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowAvatars ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                rowAvatars.forEach { avatar ->
                  val selected = profile.avatarId == avatar.id
                  Surface(
                    modifier = Modifier
                      .weight(1f)
                      .height(68.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onSelectAvatar(avatar.id) }
                      .testTag("avatar_${avatar.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) PrimaryPurple.copy(alpha = 0.22f) else BgSurface,
                    border = BorderStroke(
                      if (selected) 1.5.dp else 1.dp,
                      if (selected) PrimaryPurple else BorderSubtle
                    )
                  ) {
                    Column(
                      modifier = Modifier.fillMaxSize(),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center
                    ) {
                      Icon(
                        imageVector = avatarVector(avatar.id),
                        contentDescription = avatar.label,
                        tint = if (selected) SymCyan else TextMuted,
                        modifier = Modifier.size(24.dp)
                      )
                      Spacer(Modifier.height(4.dp))
                      Text(
                        text = avatar.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) TextMain else TextMuted
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Nickname Editor
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("DISPLAY NICKNAME", style = MaterialTheme.typography.labelLarge, color = TextMuted)
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedTextField(
              value = nicknameDraft,
              onValueChange = { if (it.length <= 20) nicknameDraft = it },
              singleLine = true,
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
                .testTag("profile_nickname_input")
            )
            Button(
              onClick = { onSaveNickname(nicknameDraft) },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
              modifier = Modifier
                .height(52.dp)
                .testTag("profile_save_nickname_button")
            ) {
              Text("Save", color = TextMain)
            }
          }
        }
      }

      // Audio & Haptics Switches
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text("FEEDBACK", style = MaterialTheme.typography.labelLarge, color = TextMuted)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SymCyan)
              Column {
                Text("Arcade Sound Effects", style = MaterialTheme.typography.titleMedium, color = TextMain)
                Text("Synth pops, ticks & fanfare", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
              }
            }
            Switch(
              checked = profile.soundEnabled,
              onCheckedChange = { onToggleSound() },
              colors = SwitchDefaults.colors(checkedTrackColor = PrimaryPurple),
              modifier = Modifier.testTag("sound_switch")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Filled.Vibration, contentDescription = null, tint = PrimaryPurple)
              Column {
                Text("Haptic Vibration", style = MaterialTheme.typography.titleMedium, color = TextMain)
                Text("Tactile feedback on moves & wins", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
              }
            }
            Switch(
              checked = profile.hapticsEnabled,
              onCheckedChange = { onToggleHaptics() },
              colors = SwitchDefaults.colors(checkedTrackColor = PrimaryPurple),
              modifier = Modifier.testTag("haptics_switch")
            )
          }
        }
      }

      // Account & Sign Out
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BgCard,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = if (isGuest) "GUEST SESSION (LOCAL ONLY)" else "GOOGLE ACCOUNT",
            style = MaterialTheme.typography.labelLarge,
            color = TextMuted
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isGuest) {
              "Playing offline as Guest. Sign in with Google to unlock online matchmaking & cloud sync."
            } else {
              accountEmail ?: "Signed in with Google"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = TextMain
          )
          Spacer(Modifier.height(12.dp))
          if (isGuest) {
            Button(
              onClick = onSignInWithGoogle,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_google_sign_in_button")
            ) {
              Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = TextMain)
              Spacer(Modifier.width(8.dp))
              Text("Sign in with Google", color = TextMain, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(8.dp))
          }
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, DangerRose),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("sign_out_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRose)
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isGuest) "Exit Guest Mode" else "Sign Out",
              color = DangerRose,
              style = MaterialTheme.typography.labelLarge
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}

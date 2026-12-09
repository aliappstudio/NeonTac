package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DangerRose
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PrimaryDeep
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.SymCyan
import com.example.ui.theme.SymPink
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun AuthScreen(
  onAuthenticated: () -> Unit,
  onContinueAsGuest: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isCheckingAuto by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAuto = false
        onAuthenticated()
      },
      onUnauthenticated = {
        isCheckingAuto = false
      },
      scope = scope
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(
            BgMain,
            PrimaryDeep.copy(alpha = 0.25f),
            BgMain
          )
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(28.dp),
      color = BgCard,
      border = BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.45f))
    ) {
      Column(
        modifier = Modifier.padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                listOf(PrimaryPurple.copy(alpha = 0.4f), BgSurface)
              )
            )
            .border(2.dp, PrimaryPurple, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = "NeonTac Emblem",
            tint = SymCyan,
            modifier = Modifier.size(44.dp)
          )
        }

        Spacer(Modifier.height(18.dp))

        Text(
          text = "NEONTAC",
          style = MaterialTheme.typography.displayLarge,
          color = TextMain
        )

        Spacer(Modifier.height(6.dp))

        Text(
          text = "ROYAL ARCADE MULTIPLAYER",
          style = MaterialTheme.typography.labelLarge,
          color = SymCyan,
          letterSpacing = 1.6.sp
        )

        Spacer(Modifier.height(18.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FeaturePill("2P 3x3", SymCyan)
          FeaturePill("4P 5x5", SymPink)
          FeaturePill("LIVE SYNC", AccentGold)
        }

        Spacer(Modifier.height(20.dp))

        Text(
          text = "Sign in with Google to play real-time online matches, unlock private rooms, and save your career stats.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextMuted,
          textAlign = TextAlign.Center
        )

        if (errorMessage != null) {
          Spacer(Modifier.height(14.dp))
          Surface(
            color = DangerRose.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, DangerRose.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = DangerRose,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        Spacer(Modifier.height(24.dp))

        Button(
          onClick = {
            if (!isSigningIn && !isCheckingAuto) {
              errorMessage = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isSigningIn = false
                  onAuthenticated()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = {
                  isSigningIn = false
                }
              )
            }
          },
          enabled = !isSigningIn && !isCheckingAuto,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button")
        ) {
          if (isSigningIn || isCheckingAuto) {
            CircularProgressIndicator(
              color = TextMain,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = if (isCheckingAuto) "Checking session..." else "Signing in...",
              style = MaterialTheme.typography.labelLarge,
              color = TextMain
            )
          } else {
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = TextMain)
            Spacer(Modifier.width(10.dp))
            Text(
              text = "Sign in with Google",
              style = MaterialTheme.typography.labelLarge,
              color = TextMain
            )
          }
        }

        Spacer(Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = BorderSubtle)
          Text("OR", style = MaterialTheme.typography.labelSmall, color = TextMuted)
          HorizontalDivider(modifier = Modifier.weight(1f), color = BorderSubtle)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
          onClick = onContinueAsGuest,
          enabled = !isSigningIn,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.2.dp, SymCyan.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("guest_sign_in_button")
        ) {
          Icon(Icons.Filled.PersonOutline, contentDescription = null, tint = SymCyan)
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Sign in as Guest (Offline Modes)",
            style = MaterialTheme.typography.labelLarge,
            color = SymCyan
          )
        }

        Spacer(Modifier.height(14.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = null,
            tint = AccentGold,
            modifier = Modifier.size(16.dp)
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = "Instant Cross-Device Matchmaking",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
          )
        }
      }
    }
  }
}

@Composable
private fun FeaturePill(label: String, color: androidx.compose.ui.graphics.Color) {
  Surface(
    color = BgSurface,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
  ) {
    Text(
      text = label,
      color = color,
      fontFamily = OrbitronFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
    )
  }
}

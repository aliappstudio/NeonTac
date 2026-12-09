package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.ArcadeSoundPlayer
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.GuestLocalStore
import com.example.data.NeonTacRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.NeonBottomBar
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.WaitingRoomScreen
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.DangerRose
import com.example.ui.theme.NeonTacTheme
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import com.example.viewmodel.ArcadeEffect
import com.example.viewmodel.MatchType
import com.example.viewmodel.NeonScreen
import com.example.viewmodel.NeonTacViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val arcadeBg = AndroidColor.parseColor("#13111C")
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(arcadeBg),
      navigationBarStyle = SystemBarStyle.dark(arcadeBg)
    )
    setContent {
      NeonTacTheme {
        NeonTacAppRoot(onExitApp = { finish() })
      }
    }
  }
}

@Composable
fun NeonTacAppRoot(onExitApp: () -> Unit) {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var isGuestSession by rememberSaveable { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
      if (firebaseAuth.currentUser != null) {
        isGuestSession = false
      }
    }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  val signedInUser = currentUser
  when {
    signedInUser != null -> {
      key(signedInUser.uid) {
        NeonTacSessionShell(
          user = signedInUser,
          isGuest = false,
          onSignedOut = {
            currentUser = Firebase.auth.currentUser
            isGuestSession = false
          },
          onAuthenticatedFromGuest = { currentUser = Firebase.auth.currentUser },
          onExitApp = onExitApp
        )
      }
    }
    isGuestSession -> {
      key("guest_session") {
        NeonTacSessionShell(
          user = null,
          isGuest = true,
          onSignedOut = { isGuestSession = false },
          onAuthenticatedFromGuest = {
            currentUser = Firebase.auth.currentUser
            if (currentUser != null) isGuestSession = false
          },
          onExitApp = onExitApp
        )
      }
    }
    else -> {
      AuthScreen(
        onAuthenticated = {
          currentUser = Firebase.auth.currentUser
          isGuestSession = false
        },
        onContinueAsGuest = { isGuestSession = true }
      )
    }
  }
}

@Composable
private fun NeonTacSessionShell(
  user: FirebaseUser?,
  isGuest: Boolean,
  onSignedOut: () -> Unit,
  onAuthenticatedFromGuest: () -> Unit,
  onExitApp: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val sessionKey = if (isGuest) GuestLocalStore.GUEST_UID else requireNotNull(user).uid
  val defaultName = remember(user, isGuest) {
    if (isGuest) "Guest Player" else user?.displayName?.takeIf { it.isNotBlank() } ?: "Player"
  }

  val viewModel: NeonTacViewModel = viewModel(
    key = sessionKey,
    factory = viewModelFactory {
      initializer {
        if (isGuest) {
          NeonTacViewModel(
            repository = null,
            currentUserId = GuestLocalStore.GUEST_UID,
            defaultDisplayName = "Guest Player",
            isGuest = true,
            guestStore = GuestLocalStore(context.applicationContext)
          )
        } else {
          NeonTacViewModel(
            repository = NeonTacRepository(context.applicationContext),
            currentUserId = requireNotNull(user).uid,
            defaultDisplayName = defaultName,
            isGuest = false
          )
        }
      }
    }
  )

  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val historyState by viewModel.historyState.collectAsStateWithLifecycle()
  val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
  val aiDifficulty by viewModel.aiDifficulty.collectAsStateWithLifecycle()
  val isBusyOnline by viewModel.isBusyOnline.collectAsStateWithLifecycle()
  val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
  val onlineMessages by viewModel.onlineMessages.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
    ?: UserProfile(userId = sessionKey, nickname = defaultName)

  val snackbarHostState = remember { SnackbarHostState() }
  var lastToastIsError by remember { mutableStateOf(false) }
  var googleUpgradeReason by remember { mutableStateOf<String?>(null) }

  fun launchGoogleSignIn() {
    onGoogleSignInClicked(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        googleUpgradeReason = null
        onAuthenticatedFromGuest()
      },
      onAuthError = { msg ->
        lastToastIsError = true
        scope.launch {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(msg)
        }
      },
      scope = scope
    )
  }

  LaunchedEffect(viewModel, context) {
    viewModel.effects.collect { effect ->
      val currentSound = (viewModel.profileState.value as? UiState.Success)?.data?.soundEnabled ?: true
      val currentHaptics = (viewModel.profileState.value as? UiState.Success)?.data?.hapticsEnabled ?: true
      when (effect) {
        ArcadeEffect.PlayTap -> ArcadeSoundPlayer.playTap(currentSound)
        ArcadeEffect.PlayWin -> ArcadeSoundPlayer.playWin(currentSound)
        ArcadeEffect.PlayDraw -> ArcadeSoundPlayer.playDraw(currentSound)
        ArcadeEffect.PlayChat -> ArcadeSoundPlayer.playChat(currentSound)
        ArcadeEffect.PlayTick -> ArcadeSoundPlayer.playTick(currentSound)
        ArcadeEffect.VibrateTap -> ArcadeSoundPlayer.vibrateTap(context, currentHaptics)
        ArcadeEffect.VibrateWin -> ArcadeSoundPlayer.vibrateWin(context, currentHaptics)
        is ArcadeEffect.ShowToast -> {
          lastToastIsError = effect.isError
          snackbarHostState.currentSnackbarData?.dismiss()
          launch {
            snackbarHostState.showSnackbar(effect.message)
          }
        }
        is ArcadeEffect.RequireGoogleSignIn -> {
          googleUpgradeReason = effect.reason
        }
      }
    }
  }

  BackHandler {
    when {
      googleUpgradeReason != null -> googleUpgradeReason = null
      currentScreen == NeonScreen.ARENA -> {
        when {
          arenaState.chatOpen -> viewModel.closeChat()
          arenaState.showResultModal -> viewModel.dismissResultModal()
          else -> viewModel.leaveMatchToLobby()
        }
      }
      currentScreen == NeonScreen.WAITING -> viewModel.leaveMatchToLobby()
      currentScreen == NeonScreen.STATS || currentScreen == NeonScreen.PROFILE -> {
        viewModel.navigateTo(NeonScreen.LOBBY)
      }
      else -> onExitApp()
    }
  }

  val showBottomBar = currentScreen == NeonScreen.LOBBY ||
    currentScreen == NeonScreen.STATS ||
    currentScreen == NeonScreen.PROFILE

  Scaffold(
    modifier = Modifier
      .fillMaxSize()
      .background(BgMain),
    containerColor = BgMain,
    contentWindowInsets = if (showBottomBar) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(hostState = snackbarHostState) { data ->
        Surface(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          shape = RoundedCornerShape(14.dp),
          color = BgCard,
          border = BorderStroke(1.dp, if (lastToastIsError) DangerRose else PrimaryPurple)
        ) {
          Text(
            text = data.visuals.message,
            color = TextMain,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
          )
        }
      }
    },
    bottomBar = {
      if (showBottomBar) {
        NeonBottomBar(
          currentScreen = currentScreen,
          onNavigate = { viewModel.navigateTo(it) }
        )
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      when (currentScreen) {
        NeonScreen.LOBBY -> LobbyScreen(
          profile = profile,
          selectedMode = selectedMode,
          aiDifficulty = aiDifficulty,
          isBusyOnline = isBusyOnline,
          isGuest = isGuest,
          onSelectMode = { viewModel.selectMode(it) },
          onSelectDifficulty = { viewModel.selectDifficulty(it) },
          onUpdateNickname = { viewModel.updateNickname(it) },
          onQuickMatch = { viewModel.startQuickMatch() },
          onCreatePrivateRoom = { viewModel.createPrivateRoom() },
          onJoinPrivateRoom = { viewModel.joinPrivateRoom(it) },
          onStartAiMatch = { viewModel.startOfflineMatch(MatchType.AI) },
          onStartPassAndPlay = { viewModel.startOfflineMatch(MatchType.PASS) },
          onOpenProfile = { viewModel.navigateTo(NeonScreen.PROFILE) },
          onUpgradeWithGoogle = { launchGoogleSignIn() }
        )
        NeonScreen.WAITING -> WaitingRoomScreen(
          state = arenaState,
          currentUserId = sessionKey,
          onStartMatch = { viewModel.startOnlineMatch() },
          onLeaveRoom = { viewModel.leaveMatchToLobby() },
          onCopiedCode = {
            scope.launch {
              lastToastIsError = false
              snackbarHostState.currentSnackbarData?.dismiss()
              snackbarHostState.showSnackbar("Room code copied!")
            }
          }
        )
        NeonScreen.ARENA -> ArenaScreen(
          state = arenaState,
          currentUserId = sessionKey,
          soundEnabled = profile.soundEnabled,
          chatMessages = if (arenaState.matchType == MatchType.ONLINE) onlineMessages else arenaState.localChat,
          onCellClick = { viewModel.onCellClicked(it) },
          onSendReaction = { viewModel.sendEmojiReaction(it) },
          onOpenChat = { viewModel.openChat() },
          onCloseChat = { viewModel.closeChat() },
          onSendChat = { viewModel.sendChatMessage(it) },
          onToggleSound = { viewModel.toggleSound() },
          onRematch = { viewModel.requestRematch() },
          onDismissResult = { viewModel.dismissResultModal() },
          onLeave = { viewModel.leaveMatchToLobby() }
        )
        NeonScreen.STATS -> StatsScreen(
          profile = profile,
          historyState = historyState,
          onClearHistory = { viewModel.clearHistory() }
        )
        NeonScreen.PROFILE -> ProfileScreen(
          profile = profile,
          accountEmail = user?.email,
          isGuest = isGuest,
          onSelectAvatar = { viewModel.selectAvatar(it) },
          onSaveNickname = { viewModel.updateNickname(it) },
          onToggleSound = { viewModel.toggleSound() },
          onToggleHaptics = { viewModel.toggleHaptics() },
          onSignInWithGoogle = { launchGoogleSignIn() },
          onSignOut = {
            if (isGuest) {
              onSignedOut()
            } else {
              signOutUser(
                credentialManager = credentialManager,
                scope = scope,
                onBeforeSignOut = { viewModel.prepareForSignOut() },
                onSignOutComplete = onSignedOut
              )
            }
          }
        )
      }
    }
  }

  val upgradeMsg = googleUpgradeReason
  if (upgradeMsg != null) {
    AlertDialog(
      onDismissRequest = { googleUpgradeReason = null },
      containerColor = BgCard,
      title = { Text("Google Sign-In Required", color = TextMain) },
      text = { Text(upgradeMsg, color = TextMuted) },
      confirmButton = {
        Button(
          onClick = {
            googleUpgradeReason = null
            launchGoogleSignIn()
          },
          colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
          modifier = Modifier.testTag("dialog_google_sign_in_button")
        ) {
          Text("Sign in with Google", color = TextMain)
        }
      },
      dismissButton = {
        TextButton(onClick = { googleUpgradeReason = null }) {
          Text("Stay as Guest", color = TextMuted)
        }
      }
    )
  }
}

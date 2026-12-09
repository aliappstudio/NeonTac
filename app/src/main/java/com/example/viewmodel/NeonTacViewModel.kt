package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.GameRoom
import com.example.data.GuestLocalStore
import com.example.data.MatchRecord
import com.example.data.NeonTacRepository
import com.example.data.RoomPlayer
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.BoardMode
import com.example.game.GameEngine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

enum class NeonScreen {
  LOBBY, WAITING, ARENA, STATS, PROFILE
}

enum class MatchType {
  ONLINE, AI, PASS
}

data class FloatingReaction(
  val id: String,
  val emoji: String,
  val sender: String,
  val xFraction: Float
)

sealed interface ArcadeEffect {
  data object PlayTap : ArcadeEffect
  data object PlayWin : ArcadeEffect
  data object PlayDraw : ArcadeEffect
  data object PlayChat : ArcadeEffect
  data object PlayTick : ArcadeEffect
  data object VibrateTap : ArcadeEffect
  data object VibrateWin : ArcadeEffect
  data class ShowToast(val message: String, val isError: Boolean = false) : ArcadeEffect
  data class RequireGoogleSignIn(val reason: String) : ArcadeEffect
}

data class ArenaState(
  val matchType: MatchType = MatchType.AI,
  val mode: BoardMode = BoardMode.TWO_PLAYER,
  val roomCode: String? = null,
  val hostUid: String = "",
  val status: String = "idle", // waiting, playing, finished
  val board: List<String> = emptyList(),
  val players: List<RoomPlayer> = emptyList(),
  val turnIndex: Int = 0,
  val turnDeadlineMs: Long = 0L,
  val secondsRemaining: Int = 20,
  val winner: String = "",
  val winLine: List<Int> = emptyList(),
  val showResultModal: Boolean = false,
  val showConfetti: Boolean = false,
  val chatOpen: Boolean = false,
  val unreadChatCount: Int = 0,
  val localChat: List<ChatMessage> = emptyList(),
  val floatingReactions: List<FloatingReaction> = emptyList()
)

class NeonTacViewModel(
  private val repository: NeonTacRepository?,
  val currentUserId: String,
  defaultDisplayName: String,
  val isGuest: Boolean = false,
  private val guestStore: GuestLocalStore? = null
) : ViewModel() {

  val profileState: StateFlow<UiState<UserProfile>> = if (isGuest && guestStore != null) {
    guestStore.profile
      .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Success(guestStore.profile.value)
      )
  } else {
    requireNotNull(repository).observeUserProfile(currentUserId)
      .map<UserProfile?, UiState<UserProfile>> { profile ->
        UiState.Success(
          profile ?: UserProfile(userId = currentUserId, nickname = defaultDisplayName)
        )
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing profile", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load profile"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
      )
  }

  val historyState: StateFlow<UiState<List<MatchRecord>>> = if (isGuest && guestStore != null) {
    guestStore.history
      .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Success(guestStore.history.value)
      )
  } else {
    requireNotNull(repository).observeMatchHistory(currentUserId)
      .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing match history", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load history"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
      )
  }

  private val _currentScreen = MutableStateFlow(NeonScreen.LOBBY)
  val currentScreen: StateFlow<NeonScreen> = _currentScreen.asStateFlow()

  private val _selectedMode = MutableStateFlow(BoardMode.TWO_PLAYER)
  val selectedMode: StateFlow<BoardMode> = _selectedMode.asStateFlow()

  private val _aiDifficulty = MutableStateFlow(AiDifficulty.MEDIUM)
  val aiDifficulty: StateFlow<AiDifficulty> = _aiDifficulty.asStateFlow()

  private val _isBusyOnline = MutableStateFlow(false)
  val isBusyOnline: StateFlow<Boolean> = _isBusyOnline.asStateFlow()

  private val _arenaState = MutableStateFlow(ArenaState())
  val arenaState: StateFlow<ArenaState> = _arenaState.asStateFlow()

  private val _onlineMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
  val onlineMessages: StateFlow<List<ChatMessage>> = _onlineMessages.asStateFlow()

  private val _effects = MutableSharedFlow<ArcadeEffect>(extraBufferCapacity = 24)
  val effects: SharedFlow<ArcadeEffect> = _effects.asSharedFlow()

  private var roomObserveJob: Job? = null
  private var chatObserveJob: Job? = null
  private var timerJob: Job? = null
  private var botJob: Job? = null
  private var resultModalJob: Job? = null

  private var lastTickSec: Int? = null
  private var resultRecordedForRound = false
  private var lastSeenReactionId: String = ""
  private var lastSeenOnlineMap: Map<String, Boolean> = emptyMap()
  private var lastSeenChatCount: Int = 0

  init {
    if (!isGuest && repository != null) {
      viewModelScope.launch {
        repository.ensureUserProfile(currentUserId, defaultDisplayName)
      }
    }
  }

  private fun currentProfile(): UserProfile =
    (profileState.value as? UiState.Success)?.data
      ?: UserProfile(userId = currentUserId, nickname = if (isGuest) "Guest Player" else "Player")

  fun navigateTo(screen: NeonScreen) {
    _currentScreen.value = screen
  }

  fun selectMode(mode: BoardMode) {
    _effects.tryEmit(ArcadeEffect.PlayTap)
    _effects.tryEmit(ArcadeEffect.VibrateTap)
    _selectedMode.value = mode
  }

  fun selectDifficulty(diff: AiDifficulty) {
    _effects.tryEmit(ArcadeEffect.PlayTap)
    _aiDifficulty.value = diff
  }

  fun updateNickname(name: String) {
    if (isGuest) {
      guestStore?.updateSettings(nickname = name)
      _effects.tryEmit(ArcadeEffect.ShowToast("Guest nickname saved"))
      return
    }
    viewModelScope.launch {
      val res = repository?.updateUserSettings(currentUserId, nickname = name) ?: return@launch
      if (res.isFailure) {
        _effects.tryEmit(ArcadeEffect.ShowToast("Could not update nickname", isError = true))
      } else {
        _effects.tryEmit(ArcadeEffect.ShowToast("Nickname saved"))
      }
    }
  }

  fun selectAvatar(avatarId: String) {
    _effects.tryEmit(ArcadeEffect.PlayTap)
    _effects.tryEmit(ArcadeEffect.VibrateTap)
    if (isGuest) {
      guestStore?.updateSettings(avatarId = avatarId)
      return
    }
    viewModelScope.launch {
      repository?.updateUserSettings(currentUserId, avatarId = avatarId)
    }
  }

  fun toggleSound() {
    val next = !currentProfile().soundEnabled
    if (isGuest) {
      guestStore?.updateSettings(soundEnabled = next)
      if (next) _effects.tryEmit(ArcadeEffect.PlayTap)
      return
    }
    viewModelScope.launch {
      repository?.updateUserSettings(currentUserId, soundEnabled = next)
      if (next) _effects.tryEmit(ArcadeEffect.PlayTap)
    }
  }

  fun toggleHaptics() {
    val next = !currentProfile().hapticsEnabled
    if (isGuest) {
      guestStore?.updateSettings(hapticsEnabled = next)
      if (next) _effects.tryEmit(ArcadeEffect.VibrateTap)
      return
    }
    viewModelScope.launch {
      repository?.updateUserSettings(currentUserId, hapticsEnabled = next)
      if (next) _effects.tryEmit(ArcadeEffect.VibrateTap)
    }
  }

  fun clearHistory() {
    if (isGuest) {
      guestStore?.clearAll()
      _effects.tryEmit(ArcadeEffect.ShowToast("Guest stats & history cleared"))
      return
    }
    viewModelScope.launch {
      val res = repository?.clearStatsAndHistory(currentUserId) ?: return@launch
      _effects.tryEmit(
        if (res.isSuccess) ArcadeEffect.ShowToast("Stats & history cleared")
        else ArcadeEffect.ShowToast("Failed to clear stats", isError = true)
      )
    }
  }

  // ==================== OFFLINE AI & PASS & PLAY ====================

  fun startOfflineMatch(type: MatchType) {
    stopOnlineObservation()
    cancelActiveTimers()

    val profile = currentProfile()
    val mode = _selectedMode.value
    val diff = _aiDifficulty.value

    val players = if (type == MatchType.AI) {
      if (mode == BoardMode.TWO_PLAYER) {
        listOf(
          RoomPlayer(uid = currentUserId, name = profile.nickname, avatarId = profile.avatarId, symbol = "X"),
          RoomPlayer(uid = "bot_1", name = "NeonBot (${diff.label})", avatarId = "robot", symbol = "O", isBot = true)
        )
      } else {
        listOf(
          RoomPlayer(uid = currentUserId, name = profile.nickname, avatarId = profile.avatarId, symbol = "X"),
          RoomPlayer(uid = "bot_1", name = "VoltBot", avatarId = "robot", symbol = "O", isBot = true),
          RoomPlayer(uid = "bot_2", name = "CipherBot", avatarId = "bolt", symbol = "△", isBot = true),
          RoomPlayer(uid = "bot_3", name = "ApexBot", avatarId = "crown", symbol = "□", isBot = true)
        )
      }
    } else {
      if (mode == BoardMode.TWO_PLAYER) {
        listOf(
          RoomPlayer(uid = "p1", name = profile.nickname, avatarId = profile.avatarId, symbol = "X"),
          RoomPlayer(uid = "p2", name = "Player 2", avatarId = "crown", symbol = "O")
        )
      } else {
        listOf(
          RoomPlayer(uid = "p1", name = profile.nickname, avatarId = profile.avatarId, symbol = "X"),
          RoomPlayer(uid = "p2", name = "Player 2", avatarId = "crown", symbol = "O"),
          RoomPlayer(uid = "p3", name = "Player 3", avatarId = "bolt", symbol = "△"),
          RoomPlayer(uid = "p4", name = "Player 4", avatarId = "rocket", symbol = "□")
        )
      }
    }

    val welcomeText = if (type == MatchType.AI) {
      "Match started vs ${diff.label} AI Bot!"
    } else {
      "Pass & Play started! Take turns on this device."
    }

    resultRecordedForRound = false
    lastTickSec = null
    _arenaState.value = ArenaState(
      matchType = type,
      mode = mode,
      roomCode = null,
      hostUid = currentUserId,
      status = "playing",
      board = List(mode.cellCount) { "" },
      players = players,
      turnIndex = 0,
      turnDeadlineMs = System.currentTimeMillis() + TURN_DURATION_MS,
      secondsRemaining = 20,
      localChat = listOf(
        ChatMessage(
          id = "sys",
          senderUid = "host",
          senderName = "Arcade Host",
          symbol = "★",
          text = welcomeText,
          createdAt = Timestamp.now()
        )
      )
    )
    _onlineMessages.value = emptyList()
    _currentScreen.value = NeonScreen.ARENA
    startTurnTimer()
    scheduleBotIfNeeded()
  }

  fun resetOfflineRound(swapSides: Boolean) {
    botJob?.cancel()
    resultModalJob?.cancel()
    val state = _arenaState.value
    val updatedPlayers = if (swapSides && state.players.size >= 2) {
      val syms = state.players.map { it.symbol }.toMutableList()
      val first = syms.removeAt(0)
      syms.add(first)
      state.players.mapIndexed { idx, p -> p.copy(symbol = syms[idx]) }
    } else {
      state.players
    }
    val xIdx = updatedPlayers.indexOfFirst { it.symbol == "X" }.let { if (it >= 0) it else 0 }

    resultRecordedForRound = false
    lastTickSec = null
    _arenaState.update {
      it.copy(
        status = "playing",
        board = List(it.mode.cellCount) { "" },
        players = updatedPlayers,
        turnIndex = xIdx,
        turnDeadlineMs = System.currentTimeMillis() + TURN_DURATION_MS,
        secondsRemaining = 20,
        winner = "",
        winLine = emptyList(),
        showResultModal = false,
        showConfetti = false
      )
    }
    startTurnTimer()
    scheduleBotIfNeeded()
  }

  private fun scheduleBotIfNeeded() {
    botJob?.cancel()
    val state = _arenaState.value
    if (state.matchType != MatchType.AI || state.status != "playing") return
    val turnPlayer = state.players.getOrNull(state.turnIndex) ?: return
    if (!turnPlayer.isBot) return

    botJob = viewModelScope.launch {
      delay(480L + Random.nextLong(350L))
      val current = _arenaState.value
      if (current.status != "playing") return@launch
      val idx = GameEngine.chooseAiMove(
        boardInput = current.board,
        mode = current.mode,
        difficulty = _aiDifficulty.value,
        aiSym = turnPlayer.symbol,
        allSymbols = current.players.map { it.symbol }
      )
      if (idx != -1) applyLocalMove(idx)
    }
  }

  private fun applyLocalMove(idx: Int) {
    val state = _arenaState.value
    if (state.status != "playing") return
    if (idx !in state.board.indices || state.board[idx].isNotEmpty()) return

    val turnPlayer = state.players.getOrNull(state.turnIndex) ?: return
    val newBoard = state.board.toMutableList()
    newBoard[idx] = turnPlayer.symbol

    _effects.tryEmit(ArcadeEffect.PlayTap)
    _effects.tryEmit(ArcadeEffect.VibrateTap)

    val outcome = GameEngine.checkWinner(newBoard, state.mode)
    if (outcome != null) {
      val updatedPlayers = if (outcome.winner != "DRAW") {
        state.players.map { p ->
          if (p.symbol == outcome.winner) p.copy(score = p.score + 1) else p
        }
      } else state.players

      _arenaState.update {
        it.copy(
          board = newBoard,
          status = "finished",
          winner = outcome.winner,
          winLine = outcome.line,
          players = updatedPlayers
        )
      }
      onMatchFinished()
    } else {
      val nextIdx = (state.turnIndex + 1) % state.players.size
      lastTickSec = null
      _arenaState.update {
        it.copy(
          board = newBoard,
          turnIndex = nextIdx,
          turnDeadlineMs = System.currentTimeMillis() + TURN_DURATION_MS,
          secondsRemaining = 20
        )
      }
      scheduleBotIfNeeded()
    }
  }

  // ==================== ONLINE FIRESTORE MULTIPLAYER ====================

  fun startQuickMatch() {
    if (isGuest || repository == null) {
      _effects.tryEmit(ArcadeEffect.RequireGoogleSignIn("Sign in with Google to play Online Quick Match."))
      return
    }
    if (_isBusyOnline.value) return
    viewModelScope.launch {
      _isBusyOnline.value = true
      val p = currentProfile()
      val res = repository.findOrCreateQuickMatch(_selectedMode.value, p.nickname, p.avatarId)
      _isBusyOnline.value = false
      res.onSuccess { code ->
        enterOnlineRoom(code)
      }.onFailure { err ->
        _effects.tryEmit(ArcadeEffect.ShowToast(err.message ?: "Matchmaking failed", isError = true))
      }
    }
  }

  fun createPrivateRoom() {
    if (isGuest || repository == null) {
      _effects.tryEmit(ArcadeEffect.RequireGoogleSignIn("Sign in with Google to create Online Private Rooms."))
      return
    }
    if (_isBusyOnline.value) return
    viewModelScope.launch {
      _isBusyOnline.value = true
      val p = currentProfile()
      val res = repository.createRoom(_selectedMode.value, publicMatch = false, p.nickname, p.avatarId)
      _isBusyOnline.value = false
      res.onSuccess { code ->
        enterOnlineRoom(code)
      }.onFailure { err ->
        _effects.tryEmit(ArcadeEffect.ShowToast(err.message ?: "Failed to create room", isError = true))
      }
    }
  }

  fun joinPrivateRoom(rawCode: String) {
    if (isGuest || repository == null) {
      _effects.tryEmit(ArcadeEffect.RequireGoogleSignIn("Sign in with Google to join Online Private Rooms."))
      return
    }
    if (_isBusyOnline.value) return
    viewModelScope.launch {
      _isBusyOnline.value = true
      val p = currentProfile()
      val res = repository.joinRoomByCode(rawCode, p.nickname, p.avatarId)
      _isBusyOnline.value = false
      res.onSuccess { code ->
        enterOnlineRoom(code)
      }.onFailure { err ->
        _effects.tryEmit(ArcadeEffect.ShowToast(err.message ?: "Could not join room", isError = true))
      }
    }
  }

  private fun enterOnlineRoom(roomCode: String) {
    stopOnlineObservation()
    cancelActiveTimers()

    resultRecordedForRound = false
    lastSeenReactionId = ""
    lastSeenOnlineMap = emptyMap()
    lastSeenChatCount = 0
    _onlineMessages.value = emptyList()

    _arenaState.value = ArenaState(
      matchType = MatchType.ONLINE,
      mode = _selectedMode.value,
      roomCode = roomCode,
      status = "waiting"
    )

    val repo = repository ?: return
    roomObserveJob = viewModelScope.launch {
      repo.observeRoom(roomCode)
        .catch { err ->
          val firestoreErr = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreErr == null && err is CancellationException) throw err
          _effects.tryEmit(ArcadeEffect.ShowToast(firestoreErr?.message ?: "Room connection lost", isError = true))
          leaveMatchToLobby()
        }
        .collect { room ->
          if (room == null) {
            _effects.tryEmit(ArcadeEffect.ShowToast("Room closed", isError = true))
            leaveMatchToLobby()
            return@collect
          }
          applyRemoteRoomSnapshot(room)
        }
    }

    chatObserveJob = viewModelScope.launch {
      repo.observeMessages(roomCode)
        .catch { err ->
          val firestoreErr = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreErr == null && err is CancellationException) throw err
          Log.w(TAG, "Chat listener error", firestoreErr ?: err)
        }
        .collect { msgs ->
          val prevCount = lastSeenChatCount
          lastSeenChatCount = msgs.size
          _onlineMessages.value = msgs
          if (msgs.size > prevCount && prevCount > 0) {
            val newest = msgs.lastOrNull()
            if (newest != null && newest.senderUid != currentUserId && !_arenaState.value.chatOpen) {
              _arenaState.update { it.copy(unreadChatCount = it.unreadChatCount + (msgs.size - prevCount)) }
              _effects.tryEmit(ArcadeEffect.PlayChat)
            }
          }
        }
    }
  }

  private fun applyRemoteRoomSnapshot(room: GameRoom) {
    val players = room.orderedPlayers()
    players.forEach { p ->
      if (p.uid != currentUserId) {
        val prev = lastSeenOnlineMap[p.uid]
        if (prev == true && !p.online) {
          _effects.tryEmit(ArcadeEffect.ShowToast("${p.name} disconnected!", isError = true))
        } else if (prev == false && p.online) {
          _effects.tryEmit(ArcadeEffect.ShowToast("${p.name} reconnected!"))
        }
      }
    }
    lastSeenOnlineMap = players.associate { it.uid to it.online }

    if (room.latestReactionId.isNotEmpty() && room.latestReactionId != lastSeenReactionId) {
      val wasInitialized = lastSeenReactionId.isNotEmpty() || room.status == "playing"
      lastSeenReactionId = room.latestReactionId
      if (wasInitialized && room.latestReactionEmoji.isNotEmpty()) {
        spawnFloatingEmoji(room.latestReactionEmoji, room.latestReactionSender.ifEmpty { "Player" })
      }
    }

    val mode = BoardMode.fromCode(room.mode)
    val prevStatus = _arenaState.value.status

    _arenaState.update {
      it.copy(
        matchType = MatchType.ONLINE,
        mode = mode,
        roomCode = room.roomCode,
        hostUid = room.hostUid,
        status = room.status,
        board = room.board.ifEmpty { List(mode.cellCount) { "" } },
        players = players,
        turnIndex = room.turnIndex.toInt(),
        turnDeadlineMs = room.turnDeadlineMs,
        winner = room.winner,
        winLine = room.winLine.map { idx -> idx.toInt() },
        showResultModal = if (room.status == "finished") it.showResultModal else false,
        showConfetti = if (room.status == "finished") it.showConfetti else false
      )
    }

    when (room.status) {
      "waiting" -> {
        resultRecordedForRound = false
        if (_currentScreen.value != NeonScreen.WAITING) {
          _currentScreen.value = NeonScreen.WAITING
        }
      }
      "playing" -> {
        if (prevStatus != "playing") {
          resultRecordedForRound = false
          lastTickSec = null
          resultModalJob?.cancel()
          startTurnTimer()
        }
        if (_currentScreen.value != NeonScreen.ARENA) {
          _currentScreen.value = NeonScreen.ARENA
        }
      }
      "finished" -> {
        if (_currentScreen.value != NeonScreen.ARENA) {
          _currentScreen.value = NeonScreen.ARENA
        }
        onMatchFinished()

        // Host auto-coordinates rematch when all online players vote
        if (room.hostUid == currentUserId) {
          val activePlayers = players.filter { it.online }
          if (activePlayers.size >= 2 && activePlayers.all { it.rematch }) {
            viewModelScope.launch {
              repository?.executeOnlineRematch(room.roomCode)
            }
          }
        }
      }
    }
  }

  fun startOnlineMatch() {
    val code = _arenaState.value.roomCode ?: return
    viewModelScope.launch {
      val res = repository?.startOnlineMatch(code) ?: return@launch
      if (res.isFailure) {
        _effects.tryEmit(ArcadeEffect.ShowToast("Need at least 2 players to start", isError = true))
      }
    }
  }

  fun onCellClicked(cellIndex: Int) {
    val state = _arenaState.value
    if (state.status != "playing") return
    if (cellIndex !in state.board.indices || state.board[cellIndex].isNotEmpty()) return

    when (state.matchType) {
      MatchType.ONLINE -> {
        val turnPlayer = state.players.getOrNull(state.turnIndex)
        if (turnPlayer?.uid != currentUserId) {
          _effects.tryEmit(ArcadeEffect.ShowToast("Wait for your turn!"))
          return
        }
        val code = state.roomCode ?: return
        _effects.tryEmit(ArcadeEffect.PlayTap)
        _effects.tryEmit(ArcadeEffect.VibrateTap)
        viewModelScope.launch {
          repository?.makeOnlineMove(code, cellIndex, isAutoTimeout = false)
        }
      }
      MatchType.AI -> {
        val turnPlayer = state.players.getOrNull(state.turnIndex)
        if (turnPlayer?.isBot == true) return
        applyLocalMove(cellIndex)
      }
      MatchType.PASS -> applyLocalMove(cellIndex)
    }
  }

  fun requestRematch() {
    _effects.tryEmit(ArcadeEffect.PlayTap)
    val state = _arenaState.value
    if (state.matchType == MatchType.ONLINE) {
      val code = state.roomCode ?: return
      viewModelScope.launch { repository?.voteRematch(code) }
    } else {
      resetOfflineRound(swapSides = true)
    }
  }

  // ==================== TURN TIMER ====================

  private fun startTurnTimer() {
    timerJob?.cancel()
    timerJob = viewModelScope.launch {
      while (true) {
        val state = _arenaState.value
        if (state.status != "playing") break

        val remainingMs = (state.turnDeadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val secs = ((remainingMs + 999L) / 1000L).toInt().coerceIn(0, 20)
        _arenaState.update { it.copy(secondsRemaining = secs) }

        if (secs in 1..5 && lastTickSec != secs) {
          lastTickSec = secs
          _effects.tryEmit(ArcadeEffect.PlayTick)
        }

        if (remainingMs <= 0L) {
          val empties = GameEngine.getEmptyIndices(state.board)
          if (empties.isNotEmpty()) {
            val randIdx = empties.random()
            if (state.matchType == MatchType.ONLINE) {
              val turnPlayer = state.players.getOrNull(state.turnIndex)
              val overdueMs = System.currentTimeMillis() - state.turnDeadlineMs
              val code = state.roomCode
              if (code != null && (turnPlayer?.uid == currentUserId || (state.hostUid == currentUserId && overdueMs > 1200L))) {
                _arenaState.update { it.copy(turnDeadlineMs = System.currentTimeMillis() + 3000L) }
                repository?.makeOnlineMove(code, randIdx, isAutoTimeout = true)
              }
            } else {
              applyLocalMove(randIdx)
            }
          }
        }
        delay(200L)
      }
    }
  }

  // ==================== MATCH END, CONFETTI, STATS ====================

  private fun onMatchFinished() {
    timerJob?.cancel()
    botJob?.cancel()

    val state = _arenaState.value
    if (!resultRecordedForRound) {
      resultRecordedForRound = true
      val isDraw = state.winner == "DRAW"
      if (isDraw) {
        _effects.tryEmit(ArcadeEffect.PlayDraw)
      } else {
        _effects.tryEmit(ArcadeEffect.PlayWin)
        _effects.tryEmit(ArcadeEffect.VibrateWin)
        _arenaState.update { it.copy(showConfetti = true) }
        viewModelScope.launch {
          delay(3500L)
          _arenaState.update { it.copy(showConfetti = false) }
        }
      }
      saveMatchStats(state)

      resultModalJob?.cancel()
      resultModalJob = viewModelScope.launch {
        delay(if (isDraw) 350L else 650L)
        if (_arenaState.value.status == "finished") {
          _arenaState.update { it.copy(showResultModal = true) }
        }
      }
    }
  }

  private fun saveMatchStats(state: ArenaState) {
    val myPlayer = state.players.firstOrNull { it.uid == currentUserId } ?: state.players.firstOrNull() ?: return
    val opponents = state.players.filter { it.uid != myPlayer.uid }
    val oppLabel = when {
      opponents.isEmpty() -> "Opponent"
      opponents.size == 1 -> opponents[0].name
      else -> "${opponents[0].name} +${opponents.size - 1}"
    }
    val result = when {
      state.winner == "DRAW" -> "DRAW"
      state.winner == myPlayer.symbol -> "WIN"
      else -> "LOSS"
    }
    val typeCode = when (state.matchType) {
      MatchType.ONLINE -> "ONLINE"
      MatchType.PASS -> "PASS_AND_PLAY"
      MatchType.AI -> when (_aiDifficulty.value) {
        AiDifficulty.EASY -> "AI_EASY"
        AiDifficulty.MEDIUM -> "AI_MEDIUM"
        AiDifficulty.HARD -> "AI_HARD"
      }
    }
    if (isGuest) {
      guestStore?.recordMatch(
        mode = state.mode,
        matchType = typeCode,
        result = result,
        opponentName = oppLabel
      )
      return
    }
    viewModelScope.launch {
      repository?.recordMatchResult(
        userId = currentUserId,
        mode = state.mode,
        matchType = typeCode,
        result = result,
        opponentName = oppLabel,
        currentProfile = currentProfile()
      )
    }
  }

  // ==================== REACTIONS & CHAT ====================

  fun sendEmojiReaction(emoji: String) {
    _effects.tryEmit(ArcadeEffect.PlayTap)
    _effects.tryEmit(ArcadeEffect.VibrateTap)
    val state = _arenaState.value
    val name = currentProfile().nickname
    if (state.matchType == MatchType.ONLINE && state.roomCode != null) {
      viewModelScope.launch { repository?.sendReaction(state.roomCode, emoji, name) }
    } else {
      spawnFloatingEmoji(emoji, name)
    }
  }

  private fun spawnFloatingEmoji(emoji: String, sender: String) {
    val reaction = FloatingReaction(
      id = UUID.randomUUID().toString(),
      emoji = emoji,
      sender = sender,
      xFraction = 0.14f + Random.nextFloat() * 0.72f
    )
    _arenaState.update { it.copy(floatingReactions = (it.floatingReactions + reaction).takeLast(12)) }
    viewModelScope.launch {
      delay(2200L)
      _arenaState.update { st ->
        st.copy(floatingReactions = st.floatingReactions.filterNot { it.id == reaction.id })
      }
    }
  }

  fun openChat() {
    _arenaState.update { it.copy(chatOpen = true, unreadChatCount = 0) }
  }

  fun closeChat() {
    _arenaState.update { it.copy(chatOpen = false) }
  }

  fun sendChatMessage(rawText: String) {
    val text = rawText.trim().take(140)
    if (text.isEmpty()) return
    _effects.tryEmit(ArcadeEffect.PlayTap)

    val state = _arenaState.value
    val profile = currentProfile()
    val me = state.players.firstOrNull { it.uid == currentUserId } ?: state.players.firstOrNull()
    val sym = me?.symbol ?: "X"

    if (state.matchType == MatchType.ONLINE && state.roomCode != null) {
      val memberUids = state.players.map { it.uid }.distinct().ifEmpty { listOf(currentUserId) }
      viewModelScope.launch {
        repository?.sendChatMessage(state.roomCode, profile.nickname, sym, text, memberUids)
      }
    } else {
      val msg = ChatMessage(
        id = UUID.randomUUID().toString(),
        senderUid = currentUserId,
        senderName = profile.nickname,
        symbol = sym,
        text = text,
        createdAt = Timestamp.now()
      )
      _arenaState.update { it.copy(localChat = it.localChat + msg) }

      if (state.matchType == MatchType.AI) {
        viewModelScope.launch {
          delay(550L)
          val replies = listOf("Good luck!", "Nice move!", "Calculating...", "Bring it on!")
          val botReply = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderUid = "bot_1",
            senderName = "NeonBot",
            symbol = "O",
            text = replies.random(),
            createdAt = Timestamp.now()
          )
          _arenaState.update { it.copy(localChat = it.localChat + botReply) }
        }
      }
    }
  }

  // ==================== NAVIGATION & LIFECYCLE CLEANUP ====================

  fun dismissResultModal() {
    resultModalJob?.cancel()
    _arenaState.update { it.copy(showResultModal = false) }
  }

  fun leaveMatchToLobby() {
    val code = _arenaState.value.roomCode
    val isOnline = _arenaState.value.matchType == MatchType.ONLINE
    stopOnlineObservation()
    cancelActiveTimers()
    if (isOnline && code != null) {
      viewModelScope.launch { repository?.setOnlineStatus(code, false) }
    }
    _arenaState.value = ArenaState()
    _onlineMessages.value = emptyList()
    _currentScreen.value = NeonScreen.LOBBY
  }

  suspend fun prepareForSignOut() {
    val code = _arenaState.value.roomCode
    val isOnline = _arenaState.value.matchType == MatchType.ONLINE
    stopOnlineObservation()
    cancelActiveTimers()
    if (isOnline && code != null) {
      repository?.setOnlineStatus(code, false)
    }
  }

  private fun stopOnlineObservation() {
    roomObserveJob?.cancel()
    roomObserveJob = null
    chatObserveJob?.cancel()
    chatObserveJob = null
  }

  private fun cancelActiveTimers() {
    timerJob?.cancel()
    timerJob = null
    botJob?.cancel()
    botJob = null
    resultModalJob?.cancel()
    resultModalJob = null
  }

  override fun onCleared() {
    super.onCleared()
    stopOnlineObservation()
    cancelActiveTimers()
  }

  private companion object {
    const val TAG = "NeonTacVM"
    const val TURN_DURATION_MS = 20_000L
  }
}

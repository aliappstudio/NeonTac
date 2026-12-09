package com.example.data

import android.content.Context
import com.example.game.BoardMode
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

class GuestLocalStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _profile = MutableStateFlow(loadProfile())
  val profile: StateFlow<UserProfile> = _profile.asStateFlow()

  private val _history = MutableStateFlow(loadHistory())
  val history: StateFlow<List<MatchRecord>> = _history.asStateFlow()

  private fun loadProfile(): UserProfile = UserProfile(
    userId = GUEST_UID,
    nickname = prefs.getString(KEY_NICKNAME, "Guest Player") ?: "Guest Player",
    avatarId = prefs.getString(KEY_AVATAR, "gamepad") ?: "gamepad",
    totalMatches = prefs.getLong(KEY_TOTAL, 0L),
    wins = prefs.getLong(KEY_WINS, 0L),
    losses = prefs.getLong(KEY_LOSSES, 0L),
    draws = prefs.getLong(KEY_DRAWS, 0L),
    currentStreak = prefs.getLong(KEY_STREAK, 0L),
    bestStreak = prefs.getLong(KEY_BEST_STREAK, 0L),
    soundEnabled = prefs.getBoolean(KEY_SOUND, true),
    hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true)
  )

  private fun loadHistory(): List<MatchRecord> {
    val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val ms = obj.optLong("createdAtMs", System.currentTimeMillis())
          add(
            MatchRecord(
              id = obj.optString("id", UUID.randomUUID().toString()),
              userId = GUEST_UID,
              mode = obj.optString("mode", "2P_3X3"),
              matchType = obj.optString("matchType", "AI_MEDIUM"),
              result = obj.optString("result", "DRAW"),
              opponentName = obj.optString("opponentName", "Opponent"),
              createdAt = Timestamp(Date(ms))
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun saveHistory(items: List<MatchRecord>) {
    val arr = JSONArray()
    items.take(30).forEach { rec ->
      arr.put(
        JSONObject().apply {
          put("id", rec.id)
          put("mode", rec.mode)
          put("matchType", rec.matchType)
          put("result", rec.result)
          put("opponentName", rec.opponentName)
          put("createdAtMs", rec.createdAt?.toDate()?.time ?: System.currentTimeMillis())
        }
      )
    }
    prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
  }

  fun updateSettings(
    nickname: String? = null,
    avatarId: String? = null,
    soundEnabled: Boolean? = null,
    hapticsEnabled: Boolean? = null
  ) {
    val curr = _profile.value
    val nextNick = nickname?.trim()?.ifEmpty { "Guest Player" }?.take(20) ?: curr.nickname
    val nextAvatar = avatarId?.take(32) ?: curr.avatarId
    val nextSound = soundEnabled ?: curr.soundEnabled
    val nextHaptics = hapticsEnabled ?: curr.hapticsEnabled

    prefs.edit()
      .putString(KEY_NICKNAME, nextNick)
      .putString(KEY_AVATAR, nextAvatar)
      .putBoolean(KEY_SOUND, nextSound)
      .putBoolean(KEY_HAPTICS, nextHaptics)
      .apply()

    _profile.value = curr.copy(
      nickname = nextNick,
      avatarId = nextAvatar,
      soundEnabled = nextSound,
      hapticsEnabled = nextHaptics
    )
  }

  fun recordMatch(
    mode: BoardMode,
    matchType: String,
    result: String,
    opponentName: String
  ) {
    val curr = _profile.value
    val cleanOpp = opponentName.trim().ifEmpty { "Opponent" }.take(40)
    val modeStr = if (mode == BoardMode.TWO_PLAYER) "2P_3X3" else "4P_5X5"
    val newTotal = curr.totalMatches + 1L
    val newWins = curr.wins + if (result == "WIN") 1L else 0L
    val newLosses = curr.losses + if (result == "LOSS") 1L else 0L
    val newDraws = curr.draws + if (result == "DRAW") 1L else 0L
    val newStreak = when (result) {
      "WIN" -> curr.currentStreak + 1L
      "LOSS" -> 0L
      else -> curr.currentStreak
    }
    val newBest = maxOf(curr.bestStreak, newStreak)

    prefs.edit()
      .putLong(KEY_TOTAL, newTotal)
      .putLong(KEY_WINS, newWins)
      .putLong(KEY_LOSSES, newLosses)
      .putLong(KEY_DRAWS, newDraws)
      .putLong(KEY_STREAK, newStreak)
      .putLong(KEY_BEST_STREAK, newBest)
      .apply()

    _profile.value = curr.copy(
      totalMatches = newTotal,
      wins = newWins,
      losses = newLosses,
      draws = newDraws,
      currentStreak = newStreak,
      bestStreak = newBest
    )

    val record = MatchRecord(
      id = UUID.randomUUID().toString(),
      userId = GUEST_UID,
      mode = modeStr,
      matchType = matchType,
      result = result,
      opponentName = cleanOpp,
      createdAt = Timestamp.now()
    )
    val updatedHistory = (listOf(record) + _history.value).take(30)
    _history.value = updatedHistory
    saveHistory(updatedHistory)
  }

  fun clearAll() {
    val curr = _profile.value
    prefs.edit()
      .putLong(KEY_TOTAL, 0L)
      .putLong(KEY_WINS, 0L)
      .putLong(KEY_LOSSES, 0L)
      .putLong(KEY_DRAWS, 0L)
      .putLong(KEY_STREAK, 0L)
      .putLong(KEY_BEST_STREAK, 0L)
      .remove(KEY_HISTORY)
      .apply()

    _profile.value = curr.copy(
      totalMatches = 0L,
      wins = 0L,
      losses = 0L,
      draws = 0L,
      currentStreak = 0L,
      bestStreak = 0L
    )
    _history.value = emptyList()
  }

  companion object {
    const val GUEST_UID = "guest_local_player"
    private const val PREFS_NAME = "neontac_guest_prefs"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR = "avatarId"
    private const val KEY_TOTAL = "totalMatches"
    private const val KEY_WINS = "wins"
    private const val KEY_LOSSES = "losses"
    private const val KEY_DRAWS = "draws"
    private const val KEY_STREAK = "currentStreak"
    private const val KEY_BEST_STREAK = "bestStreak"
    private const val KEY_SOUND = "soundEnabled"
    private const val KEY_HAPTICS = "hapticsEnabled"
    private const val KEY_HISTORY = "matchHistoryJson"
  }
}

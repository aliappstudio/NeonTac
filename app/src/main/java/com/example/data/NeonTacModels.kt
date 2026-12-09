package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  val userId: String = "",
  val nickname: String = "Player",
  val avatarId: String = "gamepad",
  val totalMatches: Long = 0L,
  val wins: Long = 0L,
  val losses: Long = 0L,
  val draws: Long = 0L,
  val currentStreak: Long = 0L,
  val bestStreak: Long = 0L,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val mode: String = "2P_3X3",
  val matchType: String = "AI_MEDIUM",
  val result: String = "DRAW",
  val opponentName: String = "Opponent",
  @ServerTimestamp val createdAt: Timestamp? = null
)

data class RoomPlayer(
  val uid: String = "",
  val name: String = "Player",
  val avatarId: String = "gamepad",
  val symbol: String = "X",
  val score: Long = 0L,
  val online: Boolean = true,
  val rematch: Boolean = false,
  val joinedAtMs: Long = 0L,
  val isBot: Boolean = false
) {
  fun toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "avatarId" to avatarId,
    "symbol" to symbol,
    "score" to score,
    "online" to online,
    "rematch" to rematch,
    "joinedAtMs" to joinedAtMs
  )

  companion object {
    fun fromMap(uid: String, raw: Map<*, *>): RoomPlayer = RoomPlayer(
      uid = uid,
      name = (raw["name"] as? String)?.take(24) ?: "Player",
      avatarId = (raw["avatarId"] as? String) ?: "gamepad",
      symbol = (raw["symbol"] as? String) ?: "X",
      score = (raw["score"] as? Number)?.toLong() ?: 0L,
      online = (raw["online"] as? Boolean) ?: true,
      rematch = (raw["rematch"] as? Boolean) ?: false,
      joinedAtMs = (raw["joinedAtMs"] as? Number)?.toLong() ?: 0L,
      isBot = false
    )
  }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
  @DocumentId val roomCode: String = "",
  val hostUid: String = "",
  val mode: String = "2p",
  val status: String = "waiting",
  val publicMatch: Boolean = false,
  val maxPlayers: Long = 2L,
  val memberUids: List<String> = emptyList(),
  val turnOrder: List<String> = emptyList(),
  val board: List<String> = emptyList(),
  val turnIndex: Long = 0L,
  val turnDeadlineMs: Long = 0L,
  val winner: String = "",
  val winLine: List<Long> = emptyList(),
  val players: Map<String, Map<String, Any>> = emptyMap(),
  val latestReactionEmoji: String = "",
  val latestReactionSender: String = "",
  val latestReactionId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun orderedPlayers(): List<RoomPlayer> {
    val order = if (turnOrder.isNotEmpty()) turnOrder else players.keys.toList()
    return order.mapNotNull { uid ->
      players[uid]?.let { RoomPlayer.fromMap(uid, it) }
    }
  }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val senderUid: String = "",
  val senderName: String = "",
  val symbol: String = "X",
  val text: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null
)

data class AvatarOption(
  val id: String,
  val label: String
)

val NEONTAC_AVATARS = listOf(
  AvatarOption("gamepad", "Arcade"),
  AvatarOption("robot", "Cyber"),
  AvatarOption("bolt", "Volt"),
  AvatarOption("star", "Star"),
  AvatarOption("rocket", "Ace"),
  AvatarOption("crown", "Royal"),
  AvatarOption("shield", "Titan"),
  AvatarOption("fire", "Blaze")
)

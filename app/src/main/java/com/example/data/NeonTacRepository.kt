package com.example.data

import android.content.Context
import com.example.R
import com.example.game.BoardMode
import com.example.game.GameEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NeonTacRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch." }
    val docRef = db.collection("users").document(userId)
    emitAll(
      docRef.snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(userId: String, defaultName: String): Result<Unit> {
    val docRef = db.collection("users").document(userId)
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val cleanName = defaultName.trim().ifEmpty { "Player" }.take(20)
        val payload = mapOf(
          "userId" to uid,
          "nickname" to cleanName,
          "avatarId" to "gamepad",
          "totalMatches" to 0L,
          "wins" to 0L,
          "losses" to 0L,
          "draws" to 0L,
          "currentStreak" to 0L,
          "bestStreak" to 0L,
          "soundEnabled" to true,
          "hapticsEnabled" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateUserSettings(
    userId: String,
    nickname: String? = null,
    avatarId: String? = null,
    soundEnabled: Boolean? = null,
    hapticsEnabled: Boolean? = null
  ): Result<Unit> {
    val docRef = db.collection("users").document(userId)
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (nickname != null) {
        val clean = nickname.trim().ifEmpty { "Player" }.take(20)
        updates["nickname"] = clean
      }
      if (avatarId != null) updates["avatarId"] = avatarId.take(32)
      if (soundEnabled != null) updates["soundEnabled"] = soundEnabled
      if (hapticsEnabled != null) updates["hapticsEnabled"] = hapticsEnabled
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user mismatch." }
    val colRef = db.collection("users").document(userId).collection("matches")
    emitAll(
      colRef.orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(30)
        .snapshots()
        .map { snap -> snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
          }
          throw error
        }
    )
  }

  suspend fun recordMatchResult(
    userId: String,
    mode: BoardMode,
    matchType: String,
    result: String,
    opponentName: String,
    currentProfile: UserProfile
  ): Result<Unit> {
    val userRef = db.collection("users").document(userId)
    val matchRef = userRef.collection("matches").document()
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val cleanOpp = opponentName.trim().ifEmpty { "Opponent" }.take(40)
      val modeStr = if (mode == BoardMode.TWO_PLAYER) "2P_3X3" else "4P_5X5"

      val newTotal = currentProfile.totalMatches + 1L
      val newWins = currentProfile.wins + if (result == "WIN") 1L else 0L
      val newLosses = currentProfile.losses + if (result == "LOSS") 1L else 0L
      val newDraws = currentProfile.draws + if (result == "DRAW") 1L else 0L
      val newStreak = when (result) {
        "WIN" -> currentProfile.currentStreak + 1L
        "LOSS" -> 0L
        else -> currentProfile.currentStreak
      }
      val newBest = maxOf(currentProfile.bestStreak, newStreak)

      val batch = db.batch()
      batch.set(
        matchRef,
        mapOf(
          "userId" to uid,
          "mode" to modeStr,
          "matchType" to matchType,
          "result" to result,
          "opponentName" to cleanOpp,
          "createdAt" to FieldValue.serverTimestamp()
        )
      )
      batch.update(
        userRef,
        mapOf(
          "totalMatches" to newTotal,
          "wins" to newWins,
          "losses" to newLosses,
          "draws" to newDraws,
          "currentStreak" to newStreak,
          "bestStreak" to newBest,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, matchRef.path)
      Result.failure(e)
    }
  }

  suspend fun clearStatsAndHistory(userId: String): Result<Unit> {
    val userRef = db.collection("users").document(userId)
    val colRef = userRef.collection("matches")
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val docs = colRef.get().await()
      val batch = db.batch()
      docs.documents.forEach { batch.delete(it.reference) }
      batch.update(
        userRef,
        mapOf(
          "totalMatches" to 0L,
          "wins" to 0L,
          "losses" to 0L,
          "draws" to 0L,
          "currentStreak" to 0L,
          "bestStreak" to 0L,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, colRef.path)
      Result.failure(e)
    }
  }

  // ==================== ONLINE MULTIPLAYER ROOMS ====================

  private fun generateRoomCode(): String {
    val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val digits = "23456789"
    return buildString {
      repeat(3) { append(letters.random()) }
      repeat(3) { append(digits.random()) }
    }
  }

  suspend fun createRoom(
    mode: BoardMode,
    publicMatch: Boolean,
    nickname: String,
    avatarId: String
  ): Result<String> {
    val code = generateRoomCode()
    val roomRef = db.collection("rooms").document(code)
    return try {
      val uid = requireUserId()
      val cleanName = nickname.trim().ifEmpty { "Player" }.take(24)
      val player = RoomPlayer(
        uid = uid,
        name = cleanName,
        avatarId = avatarId,
        symbol = "X",
        score = 0L,
        online = true,
        rematch = false,
        joinedAtMs = System.currentTimeMillis()
      )
      val payload = mapOf(
        "hostUid" to uid,
        "mode" to mode.code,
        "status" to "waiting",
        "publicMatch" to publicMatch,
        "maxPlayers" to mode.maxPlayers.toLong(),
        "memberUids" to listOf(uid),
        "turnOrder" to listOf(uid),
        "board" to List(mode.cellCount) { "" },
        "turnIndex" to 0L,
        "turnDeadlineMs" to 0L,
        "winner" to "",
        "winLine" to emptyList<Long>(),
        "players" to mapOf(uid to player.toMap()),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      roomRef.set(payload).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun joinRoomByCode(
    rawCode: String,
    nickname: String,
    avatarId: String,
    autoStartIfFullQuickMatch: Boolean = false
  ): Result<String> {
    val code = rawCode.uppercase().replace(Regex("[^A-Z0-9]"), "").take(6)
    if (code.length != 6) {
      return Result.failure(IllegalArgumentException("Enter a valid 6-character code (e.g. ARC-482)."))
    }
    val roomRef = db.collection("rooms").document(code)
    return try {
      val uid = requireUserId()
      val cleanName = nickname.trim().ifEmpty { "Player" }.take(24)
      db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        if (!snap.exists()) throw IllegalStateException("Room not found.")
        val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: throw IllegalStateException("Invalid room data.")
        val existingMembers = room.memberUids
        if (uid in existingMembers) return@runTransaction

        if (room.status != "waiting") throw IllegalStateException("Match already in progress.")
        if (existingMembers.size >= room.maxPlayers) throw IllegalStateException("Room is already full.")

        val usedSymbols = room.players.values.mapNotNull { it["symbol"] as? String }
        val freeSym = GameEngine.SYMBOLS.firstOrNull { it !in usedSymbols } ?: "O"

        val newMembers = existingMembers + uid
        val newOrder = room.turnOrder + uid
        val updatedPlayers = room.players.toMutableMap()
        updatedPlayers[uid] = RoomPlayer(
          uid = uid,
          name = cleanName,
          avatarId = avatarId,
          symbol = freeSym,
          score = 0L,
          online = true,
          rematch = false,
          joinedAtMs = System.currentTimeMillis()
        ).toMap()

        val shouldAutoStart = autoStartIfFullQuickMatch && newMembers.size >= room.maxPlayers
        val updates = mutableMapOf<String, Any>(
          "memberUids" to newMembers,
          "turnOrder" to newOrder,
          "players" to updatedPlayers,
          "updatedAt" to FieldValue.serverTimestamp()
        )
        if (shouldAutoStart) {
          updates["status"] = "playing"
          updates["turnDeadlineMs"] = System.currentTimeMillis() + 20_000L
        }
        tx.update(roomRef, updates)
      }.await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun findOrCreateQuickMatch(
    mode: BoardMode,
    nickname: String,
    avatarId: String
  ): Result<String> {
    val roomsRef = db.collection("rooms")
    return try {
      val uid = requireUserId()
      val waitingSnap = roomsRef
        .whereEqualTo("publicMatch", true)
        .whereEqualTo("status", "waiting")
        .limit(10)
        .get()
        .await()

      val candidate = waitingSnap.documents
        .mapNotNull { it.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .firstOrNull { room ->
          room.mode == mode.code &&
            uid !in room.memberUids &&
            room.memberUids.size < room.maxPlayers
        }

      if (candidate != null) {
        val joined = joinRoomByCode(
          rawCode = candidate.roomCode,
          nickname = nickname,
          avatarId = avatarId,
          autoStartIfFullQuickMatch = true
        )
        if (joined.isSuccess) return joined
      }
      createRoom(mode = mode, publicMatch = true, nickname = nickname, avatarId = avatarId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, roomsRef.path)
      Result.failure(e)
    }
  }

  fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
    val uid = requireUserId()
    val docRef = db.collection("rooms").document(roomCode)
    emitAll(
      docRef.snapshots()
        .map { snap -> snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  suspend fun startOnlineMatch(roomCode: String): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: throw IllegalStateException("Room not found")
        check(room.hostUid == uid) { "Only host can start match" }
        val mode = BoardMode.fromCode(room.mode)
        tx.update(
          roomRef,
          mapOf(
            "status" to "playing",
            "board" to List(mode.cellCount) { "" },
            "turnOrder" to room.memberUids,
            "turnIndex" to 0L,
            "turnDeadlineMs" to System.currentTimeMillis() + 20_000L,
            "winner" to "",
            "winLine" to emptyList<Long>(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun makeOnlineMove(roomCode: String, cellIndex: Int, isAutoTimeout: Boolean = false): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@runTransaction
        if (room.status != "playing") return@runTransaction

        val mode = BoardMode.fromCode(room.mode)
        val board = room.board.toMutableList()
        if (cellIndex !in board.indices || board[cellIndex].isNotEmpty()) return@runTransaction

        val order = room.turnOrder.ifEmpty { room.memberUids }
        val currentTurnIdx = room.turnIndex.toInt().coerceIn(0, order.lastIndex.coerceAtLeast(0))
        val turnUid = order.getOrNull(currentTurnIdx) ?: return@runTransaction
        if (!isAutoTimeout && turnUid != uid) return@runTransaction

        val playersMap = room.players.mapValues { it.value.toMutableMap() }.toMutableMap()
        val turnSymbol = (playersMap[turnUid]?.get("symbol") as? String) ?: "X"
        board[cellIndex] = turnSymbol

        val outcome = GameEngine.checkWinner(board, mode)
        if (outcome != null) {
          if (outcome.winner != "DRAW") {
            val winUid = order.firstOrNull { (playersMap[it]?.get("symbol") as? String) == outcome.winner }
            if (winUid != null && playersMap[winUid] != null) {
              val prevScore = (playersMap[winUid]!!["score"] as? Number)?.toLong() ?: 0L
              playersMap[winUid]!!["score"] = prevScore + 1L
            }
          }
          order.forEach { u ->
            playersMap[u]?.set("rematch", false)
          }
          tx.update(
            roomRef,
            mapOf(
              "board" to board,
              "status" to "finished",
              "winner" to outcome.winner,
              "winLine" to outcome.line.map { it.toLong() },
              "players" to playersMap,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        } else {
          // Skip disconnected players during turn rotation
          var nextIdx = (currentTurnIdx + 1) % order.size
          for (step in 1..order.size) {
            val candIdx = (currentTurnIdx + step) % order.size
            val candUid = order[candIdx]
            val online = (playersMap[candUid]?.get("online") as? Boolean) ?: true
            if (online) {
              nextIdx = candIdx
              break
            }
          }
          tx.update(
            roomRef,
            mapOf(
              "board" to board,
              "turnIndex" to nextIdx.toLong(),
              "turnDeadlineMs" to System.currentTimeMillis() + 20_000L,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun sendReaction(roomCode: String, emoji: String, senderName: String): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      requireUserId()
      roomRef.update(
        mapOf(
          "latestReactionEmoji" to emoji.take(16),
          "latestReactionSender" to senderName.trim().ifEmpty { "Player" }.take(24),
          "latestReactionId" to UUID.randomUUID().toString(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun voteRematch(roomCode: String): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      roomRef.update(
        mapOf(
          "players.$uid.rematch" to true,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun executeOnlineRematch(roomCode: String): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return@runTransaction
        if (room.status != "finished" || room.hostUid != uid) return@runTransaction

        val mode = BoardMode.fromCode(room.mode)
        val order = room.turnOrder.ifEmpty { room.memberUids }
        val playersMap = room.players.mapValues { it.value.toMutableMap() }.toMutableMap()

        if (order.size >= 2) {
          val rotatedSymbols = order.map { (playersMap[it]?.get("symbol") as? String) ?: "X" }.toMutableList()
          val first = rotatedSymbols.removeAt(0)
          rotatedSymbols.add(first)
          order.forEachIndexed { idx, u ->
            playersMap[u]?.set("symbol", rotatedSymbols[idx])
            playersMap[u]?.set("rematch", false)
          }
        }
        val xIdx = order.indexOfFirst { (playersMap[it]?.get("symbol") as? String) == "X" }.let { if (it >= 0) it else 0 }

        tx.update(
          roomRef,
          mapOf(
            "status" to "playing",
            "board" to List(mode.cellCount) { "" },
            "players" to playersMap,
            "turnOrder" to order,
            "turnIndex" to xIdx.toLong(),
            "turnDeadlineMs" to System.currentTimeMillis() + 20_000L,
            "winner" to "",
            "winLine" to emptyList<Long>(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  suspend fun setOnlineStatus(roomCode: String, isOnline: Boolean): Result<Unit> {
    val roomRef = db.collection("rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      roomRef.update(
        mapOf(
          "players.$uid.online" to isOnline,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
      Result.failure(e)
    }
  }

  fun observeMessages(roomCode: String): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    val colRef = db.collection("rooms").document(roomCode).collection("messages")
    emitAll(
      colRef.whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
          }
          throw error
        }
    )
  }

  suspend fun sendChatMessage(
    roomCode: String,
    senderName: String,
    symbol: String,
    text: String,
    memberUids: List<String>
  ): Result<Unit> {
    val colRef = db.collection("rooms").document(roomCode).collection("messages")
    return try {
      val uid = requireUserId()
      val cleanText = text.trim().take(140)
      require(cleanText.isNotEmpty()) { "Message cannot be empty" }
      val docRef = colRef.document()
      docRef.set(
        mapOf(
          "senderUid" to uid,
          "senderName" to senderName.trim().ifEmpty { "Player" }.take(24),
          "symbol" to symbol.take(4),
          "text" to cleanText,
          "memberUids" to memberUids.distinct().take(4),
          "createdAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, colRef.path)
      Result.failure(e)
    }
  }
}

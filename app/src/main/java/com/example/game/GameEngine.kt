package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class BoardMode(val code: String, val gridSize: Int, val maxPlayers: Int, val label: String) {
  TWO_PLAYER("2p", 3, 2, "2P (3x3)"),
  FOUR_PLAYER("4p", 5, 4, "4P (5x5)");

  val cellCount: Int get() = gridSize * gridSize

  companion object {
    fun fromCode(code: String): BoardMode =
      entries.firstOrNull { it.code == code } ?: TWO_PLAYER
  }
}

enum class AiDifficulty(val label: String) {
  EASY("Easy"),
  MEDIUM("Medium"),
  HARD("Hard")
}

data class WinOutcome(
  val winner: String, // "X", "O", "△", "□", or "DRAW"
  val line: List<Int>
)

object GameEngine {
  val SYMBOLS = listOf("X", "O", "△", "□")

  val LINES_3X3: List<List<Int>> = listOf(
    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
    listOf(0, 4, 8), listOf(2, 4, 6)
  )

  val LINES_5X5: List<List<Int>> = buildList {
    for (r in 0 until 5) {
      for (c in 0..2) {
        val i = r * 5 + c
        add(listOf(i, i + 1, i + 2))
      }
    }
    for (c in 0 until 5) {
      for (r in 0..2) {
        val i = r * 5 + c
        add(listOf(i, i + 5, i + 10))
      }
    }
    for (r in 0..2) {
      for (c in 0..2) {
        val i = r * 5 + c
        add(listOf(i, i + 6, i + 12))
      }
    }
    for (r in 0..2) {
      for (c in 2 until 5) {
        val i = r * 5 + c
        add(listOf(i, i + 4, i + 8))
      }
    }
  }

  fun checkWinner(board: List<String>, mode: BoardMode): WinOutcome? {
    val lines = if (mode == BoardMode.TWO_PLAYER) LINES_3X3 else LINES_5X5
    for (line in lines) {
      val a = line[0]
      val b = line[1]
      val c = line[2]
      val mark = board.getOrNull(a).orEmpty()
      if (mark.isNotEmpty() && mark == board.getOrNull(b) && mark == board.getOrNull(c)) {
        return WinOutcome(winner = mark, line = line)
      }
    }
    if (board.isNotEmpty() && board.all { it.isNotEmpty() }) {
      return WinOutcome(winner = "DRAW", line = emptyList())
    }
    return null
  }

  fun getEmptyIndices(board: List<String>): List<Int> =
    board.indices.filter { board[it].isEmpty() }

  private fun findImmediateWin(board: MutableList<String>, mode: BoardMode, sym: String): Int {
    for (idx in getEmptyIndices(board)) {
      board[idx] = sym
      val win = checkWinner(board, mode)
      board[idx] = ""
      if (win?.winner == sym) return idx
    }
    return -1
  }

  private fun minimax3x3(
    board: MutableList<String>,
    depth: Int,
    isMax: Boolean,
    aiSym: String,
    humanSym: String,
    alphaInit: Int,
    betaInit: Int
  ): Int {
    val outcome = checkWinner(board, BoardMode.TWO_PLAYER)
    if (outcome != null) {
      return when (outcome.winner) {
        aiSym -> 10 - depth
        humanSym -> depth - 10
        else -> 0
      }
    }
    var alpha = alphaInit
    var beta = betaInit
    val empties = getEmptyIndices(board)
    return if (isMax) {
      var best = Int.MIN_VALUE
      for (idx in empties) {
        board[idx] = aiSym
        val score = minimax3x3(board, depth + 1, false, aiSym, humanSym, alpha, beta)
        board[idx] = ""
        best = max(best, score)
        alpha = max(alpha, best)
        if (beta <= alpha) break
      }
      best
    } else {
      var best = Int.MAX_VALUE
      for (idx in empties) {
        board[idx] = humanSym
        val score = minimax3x3(board, depth + 1, true, aiSym, humanSym, alpha, beta)
        board[idx] = ""
        best = min(best, score)
        beta = min(beta, best)
        if (beta <= alpha) break
      }
      best
    }
  }

  fun chooseAiMove(
    boardInput: List<String>,
    mode: BoardMode,
    difficulty: AiDifficulty,
    aiSym: String,
    allSymbols: List<String>
  ): Int {
    val board = boardInput.toMutableList()
    val empties = getEmptyIndices(board)
    if (empties.isEmpty()) return -1

    if (difficulty == AiDifficulty.EASY) {
      return empties.random()
    }

    if (difficulty == AiDifficulty.MEDIUM) {
      if (Random.nextFloat() < 0.5f) {
        return empties.random()
      }
      val winIdx = findImmediateWin(board, mode, aiSym)
      if (winIdx != -1) return winIdx
      for (opp in allSymbols) {
        if (opp == aiSym) continue
        val blockIdx = findImmediateWin(board, mode, opp)
        if (blockIdx != -1) return blockIdx
      }
      return empties.random()
    }

    // HARD
    if (mode == BoardMode.TWO_PLAYER) {
      if (empties.size == 9) return 4
      val humanSym = allSymbols.firstOrNull { it != aiSym } ?: "X"
      var bestScore = Int.MIN_VALUE
      val bestMoves = mutableListOf<Int>()
      for (idx in empties) {
        board[idx] = aiSym
        val score = minimax3x3(board, 0, false, aiSym, humanSym, Int.MIN_VALUE, Int.MAX_VALUE)
        board[idx] = ""
        if (score > bestScore) {
          bestScore = score
          bestMoves.clear()
          bestMoves.add(idx)
        } else if (score == bestScore) {
          bestMoves.add(idx)
        }
      }
      return bestMoves.random()
    }

    // 5x5 Hard Heuristic
    val winIdx = findImmediateWin(board, BoardMode.FOUR_PLAYER, aiSym)
    if (winIdx != -1) return winIdx

    for (opp in allSymbols) {
      if (opp == aiSym) continue
      val blockIdx = findImmediateWin(board, BoardMode.FOUR_PLAYER, opp)
      if (blockIdx != -1) return blockIdx
    }

    var bestScore = Int.MIN_VALUE
    val bestMoves = mutableListOf<Int>()
    for (idx in empties) {
      var score = 0
      val r = idx / 5
      val c = idx % 5
      val distCenter = abs(r - 2) + abs(c - 2)
      score += (4 - distCenter) * 14
      if (idx == 12) score += 25

      board[idx] = aiSym
      for (line in LINES_5X5) {
        if (idx !in line) continue
        val vals = line.map { board[it] }
        val ownCount = vals.count { it == aiSym }
        val emptyCount = vals.count { it.isEmpty() }
        val oppCount = 3 - ownCount - emptyCount
        if (oppCount == 0) {
          if (ownCount == 2 && emptyCount == 1) score += 120
          else if (ownCount == 1 && emptyCount == 2) score += 22
        }
      }
      board[idx] = ""

      for (line in LINES_5X5) {
        if (idx !in line) continue
        val vals = line.map { board[it] }
        val others = vals.count { it.isNotEmpty() && it != aiSym }
        if (others == 1 && vals.count { it.isEmpty() } == 2) {
          score += 18
        }
      }

      if (score > bestScore) {
        bestScore = score
        bestMoves.clear()
        bestMoves.add(idx)
      } else if (score == bestScore) {
        bestMoves.add(idx)
      }
    }
    return bestMoves.random()
  }
}

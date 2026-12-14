package com.chessbastion.app

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class PieceColor {
    WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val symbol: String, val value: Int) {
    PAWN("", 100),
    KNIGHT("N", 320),
    BISHOP("B", 330),
    ROOK("R", 500),
    QUEEN("Q", 900),
    KING("K", 20000)
}

data class Piece(val type: PieceType, val color: PieceColor)

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7
    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = (8 - row)
        return "$file$rank"
    }
    companion object {
        fun fromAlgebraic(s: String): Square {
            val col = s[0] - 'a'
            val row = 8 - (s[1] - '0')
            return Square(row, col)
        }
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedPiece: Piece? = null,
    val san: String = ""
) {
    fun uci(): String = "${from.toAlgebraic()}${to.toAlgebraic()}${promotion?.symbol?.lowercase() ?: ""}"
}

enum class GameStatus {
    ACTIVE, CHECK, CHECKMATE_WHITE_WINS, CHECKMATE_BLACK_WINS, STALEMATE, DRAW_50_MOVES, DRAW_INSUFFICIENT
}

data class BoardState(
    val board: List<List<Piece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val whiteCastleK: Boolean = true,
    val whiteCastleQ: Boolean = true,
    val blackCastleK: Boolean = true,
    val blackCastleQ: Boolean = true,
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val moveHistory: List<Move> = emptyList()
) {
    fun pieceAt(sq: Square): Piece? = if (sq.isValid()) board[sq.row][sq.col] else null
    fun pieceAt(r: Int, c: Int): Piece? = if (r in 0..7 && c in 0..7) board[r][c] else null
}

object ChessEngine {

    fun initialBoard(): BoardState {
        val b = Array(8) { arrayOfNulls<Piece>(8) }
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (c in 0..7) {
            b[0][c] = Piece(backRank[c], PieceColor.BLACK)
            b[1][c] = Piece(PieceType.PAWN, PieceColor.BLACK)
            b[6][c] = Piece(PieceType.PAWN, PieceColor.WHITE)
            b[7][c] = Piece(backRank[c], PieceColor.WHITE)
        }
        return BoardState(board = b.map { it.toList() })
    }

    fun fromFen(fen: String): BoardState {
        val parts = fen.trim().split(" ")
        val rows = parts[0].split("/")
        val b = Array(8) { arrayOfNulls<Piece>(8) }
        for (r in 0..7) {
            var c = 0
            for (ch in rows[r]) {
                if (ch.isDigit()) {
                    c += ch.digitToInt()
                } else {
                    val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val type = when (ch.uppercaseChar()) {
                        'P' -> PieceType.PAWN
                        'N' -> PieceType.KNIGHT
                        'B' -> PieceType.BISHOP
                        'R' -> PieceType.ROOK
                        'Q' -> PieceType.QUEEN
                        else -> PieceType.KING
                    }
                    b[r][c] = Piece(type, color)
                    c++
                }
            }
        }
        val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
        val castling = parts.getOrNull(2) ?: "-"
        val ep = parts.getOrNull(3)?.let { if (it != "-") Square.fromAlgebraic(it) else null }
        val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
        return BoardState(
            board = b.map { it.toList() },
            turn = turn,
            whiteCastleK = 'K' in castling,
            whiteCastleQ = 'Q' in castling,
            blackCastleK = 'k' in castling,
            blackCastleQ = 'q' in castling,
            enPassantTarget = ep,
            halfMoveClock = half,
            fullMoveNumber = full
        )
    }

    fun findKing(state: BoardState, color: PieceColor): Square? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c]
                if (p?.type == PieceType.KING && p.color == color) return Square(r, c)
            }
        }
        return null
    }

    fun isSquareAttacked(state: BoardState, sq: Square, byColor: PieceColor): Boolean {
        val pawnDir = if (byColor == PieceColor.WHITE) 1 else -1
        for (dc in listOf(-1, 1)) {
            val pr = sq.row + pawnDir
            val pc = sq.col + dc
            val p = state.pieceAt(pr, pc)
            if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
        }

        val knightOffsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in knightOffsets) {
            val p = state.pieceAt(sq.row + dr, sq.col + dc)
            if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
        }

        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val p = state.pieceAt(sq.row + dr, sq.col + dc)
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        val rookDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in rookDirs) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr
                c += dc
            }
        }

        val bishopDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in bishopDirs) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr
                c += dc
            }
        }
        return false
    }

    fun isInCheck(state: BoardState, color: PieceColor): Boolean {
        val kingSq = findKing(state, color) ?: return false
        return isSquareAttacked(state, kingSq, color.opposite())
    }

    fun generateLegalMoves(state: BoardState, forColor: PieceColor = state.turn): List<Move> {
        val pseudo = generatePseudoMoves(state, forColor)
        val legal = ArrayList<Move>(pseudo.size)
        for (m in pseudo) {
            val next = applyMoveUnchecked(state, m)
            if (!isInCheck(next, forColor)) {
                legal.add(m.copy(san = computeSan(state, m, pseudo)))
            }
        }
        return legal
    }

    private fun generatePseudoMoves(state: BoardState, color: PieceColor): List<Move> {
        val moves = ArrayList<Move>(40)
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c] ?: continue
                if (p.color != color) continue
                val from = Square(r, c)
                when (p.type) {
                    PieceType.PAWN -> addPawnMoves(state, from, color, moves)
                    PieceType.KNIGHT -> addKnightMoves(state, from, color, moves)
                    PieceType.BISHOP -> addSlidingMoves(state, from, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
                    PieceType.ROOK -> addSlidingMoves(state, from, color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
                    PieceType.QUEEN -> addSlidingMoves(state, from, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
                    PieceType.KING -> addKingMoves(state, from, color, moves)
                }
            }
        }
        return moves
    }

    private fun addPawnMoves(state: BoardState, from: Square, color: PieceColor, out: MutableList<Move>) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7

        val oneR = from.row + dir
        if (oneR in 0..7 && state.board[oneR][from.col] == null) {
            val to = Square(oneR, from.col)
            if (oneR == promoRow) {
                for (pt in listOf(PieceType.QUEEN, PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP)) {
                    out.add(Move(from, to, promotion = pt))
                }
            } else {
                out.add(Move(from, to))
                val twoR = from.row + dir * 2
                if (from.row == startRow && state.board[twoR][from.col] == null) {
                    out.add(Move(from, Square(twoR, from.col)))
                }
            }
        }

        for (dc in listOf(-1, 1)) {
            val tc = from.col + dc
            if (oneR in 0..7 && tc in 0..7) {
                val to = Square(oneR, tc)
                val target = state.board[oneR][tc]
                if (target != null && target.color != color) {
                    if (oneR == promoRow) {
                        for (pt in listOf(PieceType.QUEEN, PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP)) {
                            out.add(Move(from, to, promotion = pt, capturedPiece = target))
                        }
                    } else {
                              for (dc in listOf(-1, 1)) {
            val tc = from.col + dc
            if (oneR in 0..7 && tc in 0..7) {
                val to = Square(oneR, tc)
                val target = state.board[oneR][tc]
                if (target != null && target.color != color) {
                    if (oneR == promoRow) {
                        for (pt in listOf(PieceType.QUEEN, PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP)) {
                            out.add(Move(from, to, promotion = pt, capturedPiece = target))
                        }
                    } else {
                        out.add(Move(from, to, capturedPiece = target))
                    }
                } else if (state.enPassantTarget == to) {
                    val epVictim = state.board[from.row][tc]
                    out.add(Move(from, to, isEnPassant = true, capturedPiece = epVictim))
                }
            }
        }
    }

    private fun addKnightMoves(state: BoardState, from: Square, color: PieceColor, out: MutableList<Move>) {
        val offsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in offsets) {
            val nr = from.row + dr
            val nc = from.col + dc
            if (nr in 0..7 && nc in 0..7) {
                val target = state.board[nr][nc]
                if (target == null || target.color != color) {
                    out.add(Move(from, Square(nr, nc), capturedPiece = target))
                }
            }
        }
    }

    private fun addSlidingMoves(state: BoardState, from: Square, color: PieceColor, dirs: List<Pair<Int, Int>>, out: MutableList<Move>) {
        for ((dr, dc) in dirs) {
            var nr = from.row + dr
            var nc = from.col + dc
            while (nr in 0..7 && nc in 0..7) {
                val target = state.board[nr][nc]
                if (target == null) {
                    out.add(Move(from, Square(nr, nc)))
                } else {
                    if (target.color != color) out.add(Move(from, Square(nr, nc), capturedPiece = target))
                    break
                }
                nr += dr
                nc += dc
            }
        }
    }

    private fun addKingMoves(state: BoardState, from: Square, color: PieceColor, out: MutableList<Move>) {
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = from.row + dr
                val nc = from.col + dc
                if (nr in 0..7 && nc in 0..7) {
                    val target = state.board[nr][nc]
                    if (target == null || target.color != color) {
                        out.add(Move(from, Square(nr, nc), capturedPiece = target))
                    }
                }
            }
        }
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (from.row == homeRow && from.col == 4 && !isSquareAttacked(state, from, color.opposite())) {
            val canK = if (color == PieceColor.WHITE) state.whiteCastleK else state.blackCastleK
            val canQ = if (color == PieceColor.WHITE) state.whiteCastleQ else state.blackCastleQ
            if (canK && state.board[homeRow][5] == null && state.board[homeRow][6] == null &&
                state.board[homeRow][7]?.type == PieceType.ROOK &&
                !isSquareAttacked(state, Square(homeRow, 5), color.opposite()) &&
                !isSquareAttacked(state, Square(homeRow, 6), color.opposite())
            ) {
                out.add(Move(from, Square(homeRow, 6), isCastleKingside = true))
            }
            if (canQ && state.board[homeRow][3] == null && state.board[homeRow][2] == null && state.board[homeRow][1] == null &&
                state.board[homeRow][0]?.type == PieceType.ROOK &&
                !isSquareAttacked(state, Square(homeRow, 3), color.opposite()) &&
                !isSquareAttacked(state, Square(homeRow, 2), color.opposite())
            ) {
                out.add(Move(from, Square(homeRow, 2), isCastleQueenside = true))
            }
        }
    }
        fun applyMove(state: BoardState, move: Move): BoardState {
        val next = applyMoveUnchecked(state, move)
        val opp = state.turn.opposite()
        val inCheck = isInCheck(next, opp)
        val oppMoves = generateLegalMoves(next, opp)
        val suffix = when {
            inCheck && oppMoves.isEmpty() -> "#"
            inCheck -> "+"
            else -> ""
        }
        val cleanSan = move.san.removeSuffix("+").removeSuffix("#") + suffix
        val updatedMove = move.copy(san = cleanSan)
        return next.copy(moveHistory = state.moveHistory + updatedMove)
    }

    private fun applyMoveUnchecked(state: BoardState, move: Move): BoardState {
        val b = Array(8) { r -> state.board[r].toTypedArray() }
        val moving = b[move.from.row][move.from.col] ?: return state

        b[move.from.row][move.from.col] = null
        if (move.isEnPassant) {
            b[move.from.row][move.to.col] = null
        }
        b[move.to.row][move.to.col] = if (move.promotion != null) Piece(move.promotion, moving.color) else moving

        if (move.isCastleKingside) {
            val r = move.from.row
            b[r][5] = b[r][7]
            b[r][7] = null
        } else if (move.isCastleQueenside) {
            val r = move.from.row
            b[r][3] = b[r][0]
            b[r][0] = null
        }

        var wK = state.whiteCastleK
        var wQ = state.whiteCastleQ
        var bK = state.blackCastleK
        var bQ = state.blackCastleQ

        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) { wK = false; wQ = false } else { bK = false; bQ = false }
        }
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) wK = false
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) wQ = false
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) bK = false
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) bQ = false

        val newEp = if (moving.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else null

        val newHalf = if (moving.type == PieceType.PAWN || move.capturedPiece != null) 0 else state.halfMoveClock + 1
        val newFull = if (state.turn == PieceColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber

        return BoardState(
            board = b.map { it.toList() },
            turn = state.turn.opposite(),
            whiteCastleK = wK,
            whiteCastleQ = wQ,
            blackCastleK = bK,
            blackCastleQ = bQ,
            enPassantTarget = newEp,
            halfMoveClock = newHalf,
            fullMoveNumber = newFull,
            moveHistory = state.moveHistory + move
        )
    }

    private fun computeSan(state: BoardState, move: Move, pseudo: List<Move>): String {
        if (move.isCastleKingside) return "O-O"
        if (move.isCastleQueenside) return "O-O-O"
        val piece = state.pieceAt(move.from) ?: return move.uci()
        val isCapture = move.capturedPiece != null || move.isEnPassant
        val dest = move.to.toAlgebraic()
        val promo = move.promotion?.let { "=${it.symbol}" } ?: ""
        if (piece.type == PieceType.PAWN) {
            val prefix = if (isCapture) "${'a' + move.from.col}x" else ""
            return "$prefix$dest$promo"
        }
        val samePiecePeers = pseudo.filter {
            it.from != move.from && it.to == move.to && state.pieceAt(it.from)?.type == piece.type
        }
        val disambig = when {
            samePiecePeers.isEmpty() -> ""
            samePiecePeers.none { it.from.col == move.from.col } -> "${'a' + move.from.col}"
            samePiecePeers.none { it.from.row == move.from.row } -> "${8 - move.from.row}"
            else -> move.from.toAlgebraic()
        }
        val cap = if (isCapture) "x" else ""
        return "${piece.type.symbol}$disambig$cap$dest$promo"
    }

    fun getGameStatus(state: BoardState): GameStatus {
        val legal = generateLegalMoves(state, state.turn)
        val inCheck = isInCheck(state, state.turn)
        if (legal.isEmpty()) {
            return if (inCheck) {
                if (state.turn == PieceColor.WHITE) GameStatus.CHECKMATE_BLACK_WINS else GameStatus.CHECKMATE_WHITE_WINS
            } else {
                GameStatus.STALEMATE
            }
        }
        if (state.halfMoveClock >= 100) return GameStatus.DRAW_50_MOVES
        if (hasInsufficientMaterial(state)) return GameStatus.DRAW_INSUFFICIENT
        return if (inCheck) GameStatus.CHECK else GameStatus.ACTIVE
    }

    private fun hasInsufficientMaterial(state: BoardState): Boolean {
        val pieces = mutableListOf<Piece>()
        for (r in 0..7) for (c in 0..7) state.board[r][c]?.let { pieces.add(it) }
        if (pieces.size == 2) return true
        if (pieces.size == 3 && pieces.any { it.type == PieceType.KNIGHT || it.type == PieceType.BISHOP }) return true
        return false
    }

    fun findMoveBySan(state: BoardState, sanInput: String): Move? {
        val targetClean = sanInput.replace("+", "").replace("#", "").replace("!", "").replace("?", "").trim()
        val legal = generateLegalMoves(state)
        return legal.firstOrNull {
            it.san.replace("+", "").replace("#", "") == targetClean || it.uci() == targetClean.lowercase()
        }
    }

    fun toPgn(state: BoardState, whiteName: String = "Игрок", blackName: String = "Бастион 2.0", event: String = "Тренировка Железный Бастион"): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"$event\"]")
        sb.appendLine("[Site \"ChessBastion Offline\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        val res = when (getGameStatus(state)) {
            GameStatus.CHECKMATE_WHITE_WINS -> "1-0"
            GameStatus.CHECKMATE_BLACK_WINS -> "0-1"
            GameStatus.STALEMATE, GameStatus.DRAW_50_MOVES, GameStatus.DRAW_INSUFFICIENT -> "1/2-1/2"
            else -> "*"
        }
        sb.appendLine("[Result \"$res\"]")
        sb.appendLine()
        state.moveHistory.forEachIndexed { index, move ->
            if (index % 2 == 0) sb.append("${index / 2 + 1}. ")
            sb.append("${move.san} ")
        }
        sb.append(res)
        return sb.toString().trim()
    }
}

object ChessAI {
    private val pawnPst = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 25, 25, 10,  5,  5,
        0,  0,  0, 20, 20,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-20,-20, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val knightPst = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 10, 15, 15, 10,  0,-30,
        -30,  5, 15, 20, 20, 15,  5,-30,
        -30,  0, 15, 20, 20, 15,  0,-30,
        -30,  5, 10, 15, 15, 10,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    fun evaluate(state: BoardState): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c] ?: continue
                val idx = if (p.color == PieceColor.WHITE) r * 8 + c else (7 - r) * 8 + c
                val posBonus = when (p.type) {
                    PieceType.PAWN -> pawnPst[idx]
                    PieceType.KNIGHT -> knightPst[idx]
                    PieceType.BISHOP -> if (r in 2..5 && c in 2..5) 15 else 0
                    PieceType.ROOK -> if (r == 1 || r == 6) 10 else 0
                    PieceType.QUEEN -> if (r in 2..5 && c in 2..5) 8 else 0
                    PieceType.KING -> if (c == 6 || c == 2) 25 else 0
                }
                val total = p.type.value + posBonus
                score += if (p.color == PieceColor.WHITE) total else -total
            }
        }
        return score
    }

    fun chooseBestMove(state: BoardState, botLevel: Int): Move? {
        val legal = ChessEngine.generateLegalMoves(state)
        if (legal.isEmpty()) return null

        return when (botLevel) {
            750 -> {
                val scholar = legal.firstOrNull { it.san.contains("Qh5") || it.san.contains("Bc4") || it.san.contains("Qh4") }
                if (scholar != null && Math.random() < 0.5) scholar else legal.random()
            }
            1150 -> {
                if (Math.random() < 0.25) legal.random() else searchRoot(state, 2)
            }
            1450 -> {
                val forcing = legal.filter { it.capturedPiece != null || it.san.contains("+") }
                if (forcing.isNotEmpty() && Math.random() < 0.35) forcing.random() else searchRoot(state, 2)
            }
            else -> searchRoot(state, 3)
        }
    }

    private fun searchRoot(state: BoardState, depth: Int): Move? {
        val legal = ChessEngine.generateLegalMoves(state).sortedByDescending { it.capturedPiece?.type?.value ?: 0 }
        if (legal.isEmpty()) return null
        val maximizing = state.turn == PieceColor.WHITE
        var bestMove = legal.first()
        var bestScore = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE

        for (move in legal) {
            val next = ChessEngine.applyMove(state, move)
            val score = minimax(next, depth - 1, Int.MIN_VALUE + 1, Int.MAX_VALUE - 1, !maximizing)
            if (maximizing && score > bestScore) {
                bestScore = score
                bestMove = move
            } else if (!maximizing && score < bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return bestMove
    }

    private fun minimax(state: BoardState, depth: Int, alphaIn: Int, betaIn: Int, maximizing: Boolean): Int {
        val legal = ChessEngine.generateLegalMoves(state)
        if (legal.isEmpty()) {
return if (ChessEngine.isInCheck(state, state.turn)) {
if (maximizing) -99000 - depth else 99000 + depth
} else 0
}
if (depth == 0) return evaluate(state)
var alpha = alphaIn
var beta = betaIn
val ordered = legal.sortedByDescending { it.capturedPiece?.type?.value ?: 0 }
if (maximizing) {
var maxEval = Int.MIN_VALUE
for (m in ordered) {
val eval = minimax(ChessEngine.applyMove(state, m), depth - 1, alpha, beta, false)
maxEval = max(maxEval, eval)
alpha = max(alpha, eval)
if (beta <= alpha) break
}
return maxEval
} else {
var minEval = Int.MAX_VALUE
for (m in ordered) {
val eval = minimax(ChessEngine.applyMove(state, m), depth - 1, alpha, beta, true)
minEval = min(minEval, eval)
beta = min(beta, eval)
if (beta <= alpha) break
}
return minEval
}
}
}

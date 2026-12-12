package com.example.games.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbolWhite: String, val symbolBlack: String) {
    PAWN(100, "♙", "♟"),
    KNIGHT(320, "♘", "♞"),
    BISHOP(330, "♗", "♝"),
    ROOK(500, "♖", "♜"),
    QUEEN(900, "♕", "♛"),
    KING(20000, "♔", "♚")
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

data class ChessPos(val row: Int, val col: Int) {
    fun inBounds(): Boolean = row in 0..7 && col in 0..7
}

data class ChessMove(
    val from: ChessPos,
    val to: ChessPos,
    val promotion: PieceType? = null,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val isEnPassant: Boolean = false
)

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

enum class ChessOutcome {
    ONGOING,
    WHITE_WINS,
    BLACK_WINS,
    STALEMATE,
    INSUFFICIENT_MATERIAL
}

data class ChessGameState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantTarget: ChessPos? = null,
    val lastMove: ChessMove? = null,
    val capturedByWhite: List<ChessPiece> = emptyList(),
    val capturedByBlack: List<ChessPiece> = emptyList(),
    val inCheck: Boolean = false,
    val outcome: ChessOutcome = ChessOutcome.ONGOING
)

object ChessEngine {

    fun initialState(): ChessGameState {
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        val board = List(8) { row ->
            List(8) { col ->
                when (row) {
                    0 -> ChessPiece(backRank[col], PieceColor.BLACK)
                    1 -> ChessPiece(PieceType.PAWN, PieceColor.BLACK)
                    6 -> ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                    7 -> ChessPiece(backRank[col], PieceColor.WHITE)
                    else -> null
                }
            }
        }
        return ChessGameState(board = board)
    }

    fun legalMovesForSquare(state: ChessGameState, pos: ChessPos): List<ChessMove> {
        val piece = state.board[pos.row][pos.col] ?: return emptyList()
        if (piece.color != state.turn || state.outcome != ChessOutcome.ONGOING) return emptyList()
        return generatePseudoLegalMovesForPiece(state, pos, piece).filter { move ->
            val nextBoard = applyMoveOnBoard(state.board, move, piece)
            !isKingInCheck(nextBoard, piece.color)
        }
    }

    fun allLegalMoves(state: ChessGameState): List<ChessMove> {
        if (state.outcome != ChessOutcome.ONGOING) return emptyList()
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val piece = state.board[r][c] ?: continue
                if (piece.color == state.turn) {
                    val from = ChessPos(r, c)
                    for (m in generatePseudoLegalMovesForPiece(state, from, piece)) {
                        val nextBoard = applyMoveOnBoard(state.board, m, piece)
                        if (!isKingInCheck(nextBoard, piece.color)) {
                            moves.add(m)
                        }
                    }
                }
            }
        }
        return moves
    }

    fun applyMove(state: ChessGameState, move: ChessMove): ChessGameState {
        val movingPiece = state.board[move.from.row][move.from.col] ?: return state
        val captured = when {
            move.isEnPassant -> state.board[move.from.row][move.to.col]
            else -> state.board[move.to.row][move.to.col]
        }

        val nextBoard = applyMoveOnBoard(state.board, move, movingPiece)

        var cr = state.castling
        if (movingPiece.type == PieceType.KING) {
            cr = if (movingPiece.color == PieceColor.WHITE) {
                cr.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                cr.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (movingPiece.type == PieceType.ROOK) {
            if (move.from == ChessPos(7, 0)) cr = cr.copy(whiteQueenSide = false)
            if (move.from == ChessPos(7, 7)) cr = cr.copy(whiteKingSide = false)
            if (move.from == ChessPos(0, 0)) cr = cr.copy(blackQueenSide = false)
            if (move.from == ChessPos(0, 7)) cr = cr.copy(blackKingSide = false)
        }
        if (move.to == ChessPos(7, 0)) cr = cr.copy(whiteQueenSide = false)
        if (move.to == ChessPos(7, 7)) cr = cr.copy(whiteKingSide = false)
        if (move.to == ChessPos(0, 0)) cr = cr.copy(blackQueenSide = false)
        if (move.to == ChessPos(0, 7)) cr = cr.copy(blackKingSide = false)

        val nextEp = if (movingPiece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            ChessPos((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val nextTurn = state.turn.opposite()
        val nextInCheck = isKingInCheck(nextBoard, nextTurn)

        val newCapturedWhite = if (captured != null && state.turn == PieceColor.WHITE) {
            state.capturedByWhite + captured
        } else state.capturedByWhite

        val newCapturedBlack = if (captured != null && state.turn == PieceColor.BLACK) {
            state.capturedByBlack + captured
        } else state.capturedByBlack

        val tempState = state.copy(
            board = nextBoard,
            turn = nextTurn,
            castling = cr,
            enPassantTarget = nextEp,
            lastMove = move,
            capturedByWhite = newCapturedWhite,
            capturedByBlack = newCapturedBlack,
            inCheck = nextInCheck,
            outcome = ChessOutcome.ONGOING
        )

        val legalReplies = allLegalMoves(tempState)
        val outcome = when {
            legalReplies.isEmpty() && nextInCheck -> {
                if (nextTurn == PieceColor.BLACK) ChessOutcome.WHITE_WINS else ChessOutcome.BLACK_WINS
            }
            legalReplies.isEmpty() -> ChessOutcome.STALEMATE
            isInsufficientMaterial(nextBoard) -> ChessOutcome.INSUFFICIENT_MATERIAL
            else -> ChessOutcome.ONGOING
        }

        return tempState.copy(outcome = outcome)
    }

    fun chooseBestAiMove(state: ChessGameState, depth: Int = 2): ChessMove? {
        val moves = orderedMoves(state, allLegalMoves(state))
        if (moves.isEmpty()) return null

        val maximizing = state.turn == PieceColor.WHITE
        var bestMove = moves.first()
        var bestEval = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE

        for (move in moves) {
            val child = applyMove(state, move)
            val eval = minimax(
                state = child,
                depth = depth - 1,
                alpha = Int.MIN_VALUE + 1,
                beta = Int.MAX_VALUE - 1,
                maximizingWhite = !maximizing
            )
            if (maximizing && eval > bestEval) {
                bestEval = eval
                bestMove = move
            } else if (!maximizing && eval < bestEval) {
                bestEval = eval
                bestMove = move
            }
        }
        return bestMove
    }

    private fun minimax(
        state: ChessGameState,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean
    ): Int {
        when (state.outcome) {
            ChessOutcome.WHITE_WINS -> return 100_000 + depth
            ChessOutcome.BLACK_WINS -> return -100_000 - depth
            ChessOutcome.STALEMATE, ChessOutcome.INSUFFICIENT_MATERIAL -> return 0
            ChessOutcome.ONGOING -> Unit
        }
        if (depth <= 0) return evaluateBoard(state)

        val moves = orderedMoves(state, allLegalMoves(state))
        var a = alpha
        var b = beta

        return if (maximizingWhite) {
            var maxEval = Int.MIN_VALUE
            for (move in moves) {
                val eval = minimax(applyMove(state, move), depth - 1, a, b, false)
                if (eval > maxEval) maxEval = eval
                if (eval > a) a = eval
                if (b <= a) break
            }
            maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in moves) {
                val eval = minimax(applyMove(state, move), depth - 1, a, b, true)
                if (eval < minEval) minEval = eval
                if (eval < b) b = eval
                if (b <= a) break
            }
            minEval
        }
    }

    private fun orderedMoves(state: ChessGameState, moves: List<ChessMove>): List<ChessMove> =
        moves.sortedByDescending { move ->
            val victim = state.board[move.to.row][move.to.col]
            var score = if (victim != null) victim.type.value * 10 else 0
            if (move.promotion != null) score += move.promotion.value
            if (move.to.row in 3..4 && move.to.col in 3..4) score += 25
            score
        }

    private fun evaluateBoard(state: ChessGameState): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val piece = state.board[r][c] ?: continue
                val centerBonus = (3.5 - abs(r - 3.5) + 3.5 - abs(c - 3.5)).toInt() * 6
                val pawnAdvance = if (piece.type == PieceType.PAWN) {
                    if (piece.color == PieceColor.WHITE) (6 - r) * 10 else (r - 1) * 10
                } else 0
                val total = piece.type.value + centerBonus + pawnAdvance
                score += if (piece.color == PieceColor.WHITE) total else -total
            }
        }
        return score
    }

    private fun generatePseudoLegalMovesForPiece(
        state: ChessGameState,
        from: ChessPos,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val board = state.board

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
                val promoRow = if (piece.color == PieceColor.WHITE) 0 else 7

                val one = ChessPos(from.row + dir, from.col)
                if (one.inBounds() && board[one.row][one.col] == null) {
                    if (one.row == promoRow) {
                        listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                            moves.add(ChessMove(from, one, promotion = it))
                        }
                    } else {
                        moves.add(ChessMove(from, one))
                        if (from.row == startRow) {
                            val two = ChessPos(from.row + dir * 2, from.col)
                            if (board[two.row][two.col] == null) {
                                moves.add(ChessMove(from, two))
                            }
                        }
                    }
                }

                for (dc in listOf(-1, 1)) {
                    val cap = ChessPos(from.row + dir, from.col + dc)
                    if (!cap.inBounds()) continue
                    val target = board[cap.row][cap.col]
                    if (target != null && target.color != piece.color) {
                        if (cap.row == promoRow) {
                            listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach {
                                moves.add(ChessMove(from, cap, promotion = it))
                            }
                        } else {
                            moves.add(ChessMove(from, cap))
                        }
                    } else if (state.enPassantTarget == cap) {
                        moves.add(ChessMove(from, cap, isEnPassant = true))
                    }
                }
            }

            PieceType.KNIGHT -> {
                val deltas = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in deltas) {
                    val to = ChessPos(from.row + dr, from.col + dc)
                    if (!to.inBounds()) continue
                    val target = board[to.row][to.col]
                    if (target == null || target.color != piece.color) {
                        moves.add(ChessMove(from, to))
                    }
                }
            }

            PieceType.BISHOP -> addSlidingMoves(board, from, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            PieceType.ROOK -> addSlidingMoves(board, from, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            PieceType.QUEEN -> addSlidingMoves(
                board, from, piece.color,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )

            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val to = ChessPos(from.row + dr, from.col + dc)
                        if (!to.inBounds()) continue
                        val target = board[to.row][to.col]
                        if (target == null || target.color != piece.color) {
                            moves.add(ChessMove(from, to))
                        }
                    }
                }
                // Castling
                val homeRow = if (piece.color == PieceColor.WHITE) 7 else 0
                if (from == ChessPos(homeRow, 4) && !isKingInCheck(board, piece.color)) {
                    val canKingSide = if (piece.color == PieceColor.WHITE) state.castling.whiteKingSide else state.castling.blackKingSide
                    if (canKingSide &&
                        board[homeRow][5] == null &&
                        board[homeRow][6] == null &&
                        board[homeRow][7]?.let { it.type == PieceType.ROOK && it.color == piece.color } == true &&
                        !isSquareAttackedBy(board, ChessPos(homeRow, 5), piece.color.opposite()) &&
                        !isSquareAttackedBy(board, ChessPos(homeRow, 6), piece.color.opposite())
                    ) {
                        moves.add(ChessMove(from, ChessPos(homeRow, 6), isCastleKingside = true))
                    }

                    val canQueenSide = if (piece.color == PieceColor.WHITE) state.castling.whiteQueenSide else state.castling.blackQueenSide
                    if (canQueenSide &&
                        board[homeRow][1] == null &&
                        board[homeRow][2] == null &&
                        board[homeRow][3] == null &&
                        board[homeRow][0]?.let { it.type == PieceType.ROOK && it.color == piece.color } == true &&
                        !isSquareAttackedBy(board, ChessPos(homeRow, 3), piece.color.opposite()) &&
                        !isSquareAttackedBy(board, ChessPos(homeRow, 2), piece.color.opposite())
                    ) {
                        moves.add(ChessMove(from, ChessPos(homeRow, 2), isCastleQueenside = true))
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        board: List<List<ChessPiece?>>,
        from: ChessPos,
        color: PieceColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val target = board[r][c]
                if (target == null) {
                    out.add(ChessMove(from, ChessPos(r, c)))
                } else {
                    if (target.color != color) {
                        out.add(ChessMove(from, ChessPos(r, c)))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun applyMoveOnBoard(
        board: List<List<ChessPiece?>>,
        move: ChessMove,
        movingPiece: ChessPiece
    ): List<List<ChessPiece?>> {
        val next = board.map { it.toMutableList() }.toMutableList()
        next[move.from.row][move.from.col] = null
        if (move.isEnPassant) {
            next[move.from.row][move.to.col] = null
        }
        if (move.isCastleKingside) {
            val row = move.from.row
            next[row][5] = next[row][7]
            next[row][7] = null
        } else if (move.isCastleQueenside) {
            val row = move.from.row
            next[row][3] = next[row][0]
            next[row][0] = null
        }
        val placed = if (move.promotion != null) {
            movingPiece.copy(type = move.promotion)
        } else movingPiece
        next[move.to.row][move.to.col] = placed
        return next.map { it.toList() }
    }

    private fun isKingInCheck(board: List<List<ChessPiece?>>, color: PieceColor): Boolean {
        var kingPos: ChessPos? = null
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p != null && p.color == color && p.type == PieceType.KING) {
                    kingPos = ChessPos(r, c)
                    break
                }
            }
            if (kingPos != null) break
        }
        val target = kingPos ?: return false
        return isSquareAttackedBy(board, target, color.opposite())
    }

    fun isSquareAttackedBy(
        board: List<List<ChessPiece?>>,
        square: ChessPos,
        attackerColor: PieceColor
    ): Boolean {
        // Pawn attacks
        val pawnSourceRow = if (attackerColor == PieceColor.WHITE) square.row + 1 else square.row - 1
        for (dc in listOf(-1, 1)) {
            val c = square.col + dc
            if (pawnSourceRow in 0..7 && c in 0..7) {
                val p = board[pawnSourceRow][c]
                if (p != null && p.color == attackerColor && p.type == PieceType.PAWN) return true
            }
        }

        // Knight attacks
        val knightDeltas = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in knightDeltas) {
            val r = square.row + dr
            val c = square.col + dc
            if (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null && p.color == attackerColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val r = square.row + dr
                val c = square.col + dc
                if (r in 0..7 && c in 0..7) {
                    val p = board[r][c]
                    if (p != null && p.color == attackerColor && p.type == PieceType.KING) return true
                }
            }
        }

        // Orthogonal rays (Rook / Queen)
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
            var r = square.row + dr
            var c = square.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attackerColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Diagonal rays (Bishop / Queen)
        for ((dr, dc) in listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)) {
            var r = square.row + dr
            var c = square.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attackerColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
        return false
    }

    private fun isInsufficientMaterial(board: List<List<ChessPiece?>>): Boolean {
        val nonKings = mutableListOf<ChessPiece>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.type != PieceType.KING) nonKings.add(p)
            }
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && (nonKings[0].type == PieceType.BISHOP || nonKings[0].type == PieceType.KNIGHT)) {
            return true
        }
        return false
    }
}

package com.example.games.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPositionHasTwentyLegalMoves() {
        val state = ChessEngine.initialState()
        val moves = ChessEngine.allLegalMoves(state)
        assertEquals(20, moves.size)
        assertEquals(PieceColor.WHITE, state.turn)
        assertEquals(ChessOutcome.ONGOING, state.outcome)
    }

    @Test
    fun scholarsMateDetectsCheckmateForWhite() {
        var state = ChessEngine.initialState()
        // 1. e4 e5
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(6, 4), ChessPos(4, 4)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(1, 4), ChessPos(3, 4)))
        // 2. Bc4 Nc6
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(7, 5), ChessPos(4, 2)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(0, 1), ChessPos(2, 2)))
        // 3. Qh5 Nf6??
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(7, 3), ChessPos(3, 7)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(0, 6), ChessPos(2, 5)))
        // 4. Qxf7#
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(3, 7), ChessPos(1, 5)))

        assertTrue(state.inCheck)
        assertEquals(ChessOutcome.WHITE_WINS, state.outcome)
        assertTrue(ChessEngine.allLegalMoves(state).isEmpty())
    }

    @Test
    fun whiteKingsideCastlingAvailableWhenPathClear() {
        var state = ChessEngine.initialState()
        // Move e2-e4, e7-e5, Bf1-c4, Nb8-c6, Ng1-f3, Ng8-f6
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(6, 4), ChessPos(4, 4)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(1, 4), ChessPos(3, 4)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(7, 5), ChessPos(4, 2)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(0, 1), ChessPos(2, 2)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(7, 6), ChessPos(5, 5)))
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(0, 6), ChessPos(2, 5)))

        val kingMoves = ChessEngine.legalMovesForSquare(state, ChessPos(7, 4))
        val castleMove = kingMoves.firstOrNull { it.isCastleKingside }
        assertNotNull(castleMove)

        val castled = ChessEngine.applyMove(state, castleMove!!)
        assertEquals(PieceType.KING, castled.board[7][6]?.type)
        assertEquals(PieceType.ROOK, castled.board[7][5]?.type)
    }

    @Test
    fun aiSelectsValidLegalMoveFromOpening() {
        var state = ChessEngine.initialState()
        state = ChessEngine.applyMove(state, ChessMove(ChessPos(6, 4), ChessPos(4, 4)))
        val aiMove = ChessEngine.chooseBestAiMove(state, depth = 2)
        assertNotNull(aiMove)
        assertTrue(ChessEngine.allLegalMoves(state).contains(aiMove))
    }
}

package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PacManMazeTest {

    @Test
    fun allDotsAndPowerPelletsAreReachableFromStart() {
        val grid = ClassicMaze.initialGrid()
        assertEquals(ClassicMaze.ROWS, grid.size)
        grid.forEach { row -> assertEquals(ClassicMaze.COLS, row.size) }

        val totalPellets = ClassicMaze.countPellets(grid)
        assertTrue("Expected at least 240 pellets", totalPellets >= 240)

        val visited = Array(ClassicMaze.ROWS) { BooleanArray(ClassicMaze.COLS) }
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(13 to 23)
        visited[23][13] = true

        var reachablePellets = 0
        val dirs = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)

        while (queue.isNotEmpty()) {
            val (c, r) = queue.removeFirst()
            val tile = grid[r][c]
            if (tile == TileType.DOT || tile == TileType.POWER_PELLET) {
                reachablePellets++
            }
            for ((dc, dr) in dirs) {
                val nr = r + dr
                if (nr !in 0 until ClassicMaze.ROWS) continue
                val nc = ((c + dc) % ClassicMaze.COLS + ClassicMaze.COLS) % ClassicMaze.COLS
                if (!visited[nr][nc] && ClassicMaze.isWalkableForPacMan(grid, nc, nr)) {
                    visited[nr][nc] = true
                    queue.add(nc to nr)
                }
            }
        }

        assertEquals(
            "All pellets and power pellets must be reachable from Pac-Man spawn",
            totalPellets,
            reachablePellets
        )
    }

    @Test
    fun tunnelWrappingIsWalkableBothWays() {
        val grid = ClassicMaze.initialGrid()
        assertTrue(ClassicMaze.isWalkableForPacMan(grid, -1, 14))
        assertTrue(ClassicMaze.isWalkableForPacMan(grid, ClassicMaze.COLS, 14))
        assertTrue(ClassicMaze.isTunnelTile(grid, 0, 14))
        assertTrue(ClassicMaze.isTunnelTile(grid, 27, 14))
    }

    @Test
    fun ghostHouseExitAndGateWorkAsExpected() {
        val grid = ClassicMaze.initialGrid()
        assertTrue(ClassicMaze.isWalkableForGhost(grid, 13, 12, canUseGate = true))
        assertTrue(!ClassicMaze.isWalkableForGhost(grid, 13, 12, canUseGate = false))
        assertTrue(!ClassicMaze.isWalkableForPacMan(grid, 13, 12))
    }

    @Test
    fun bonusFruitScalesByLevel() {
        assertEquals(FruitType.CHERRY, FruitType.forLevel(1))
        assertEquals(FruitType.STRAWBERRY, FruitType.forLevel(2))
        assertEquals(FruitType.KEY, FruitType.forLevel(15))
    }

    @Test
    fun engineMovesPacManEatsDotsAndRoundTripsSnapshot() {
        val engine = PacManEngine()
        var (state, events) = engine.startNewGame(engine.createInitialState())
        assertTrue(events.contains(EngineEvent.INTRO))
        assertEquals(GamePhase.READY, state.phase)

        // Advance past READY phase
        repeat(100) {
            state = engine.step(state, 0.02f).first
        }
        assertEquals(GamePhase.PLAYING, state.phase)
        assertTrue("Pac-Man should earn points after moving left over dots", state.score > 0)
        assertTrue(state.pelletsRemaining < state.totalPellets)

        val snapshot = engine.exportSnapshot(state)
        val restored = engine.loadSnapshot(snapshot, engine.createInitialState())
        assertNotNull(restored)
        assertEquals(state.score, restored!!.score)
        assertEquals(state.pelletsRemaining, restored.pelletsRemaining)
    }
}

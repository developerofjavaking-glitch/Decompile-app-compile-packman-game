package com.example.game

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

class PacManEngine {

    private var grid: MutableList<MutableList<TileType>> =
        ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()

    private var phaseTimer = 0f
    private var waveElapsed = 0f
    private var globalGhostMode = GhostMode.SCATTER
    private var frightenedCombo = 0
    private var wakaToggle = false
    private var extraLifeAwarded = false
    private var firstFruitSpawned = false
    private var secondFruitSpawned = false
    private var floatingIdSeq = 1L

    fun createInitialState(): GameUiState {
        val initialGrid = ClassicMaze.initialGrid()
        val total = ClassicMaze.countPellets(initialGrid)
        return GameUiState(
            phase = GamePhase.TITLE,
            maze = initialGrid,
            ghosts = ClassicMaze.initialGhosts(1),
            pelletsRemaining = total,
            totalPellets = total
        )
    }

    fun startNewGame(current: GameUiState): Pair<GameUiState, List<EngineEvent>> {
        grid = ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()
        val total = ClassicMaze.countPellets(grid)
        extraLifeAwarded = false
        firstFruitSpawned = false
        secondFruitSpawned = false
        waveElapsed = 0f
        globalGhostMode = GhostMode.SCATTER
        frightenedCombo = 0
        phaseTimer = 1.5f

        val next = current.copy(
            phase = GamePhase.READY,
            score = 0,
            isNewHighScore = false,
            lives = 3,
            level = 1,
            maze = snapshotGrid(),
            pacman = PacManState(),
            ghosts = ClassicMaze.initialGhosts(1),
            bonusFruit = null,
            floatingScores = emptyList(),
            deathProgress = 0f,
            levelFlashWhite = false,
            pelletsRemaining = total,
            totalPellets = total,
            frightenedRemainingSeconds = 0f,
            frightenedMaxSeconds = frightenedDurationForLevel(1),
            statusBannerMessage = null
        )
        return next to listOf(EngineEvent.INTRO)
    }

    fun exportSnapshot(state: GameUiState): String {
        val flatMaze = grid.joinToString("") { row ->
            row.joinToString("") { tile ->
                when (tile) {
                    TileType.WALL -> "#"
                    TileType.DOT -> "."
                    TileType.POWER_PELLET -> "o"
                    TileType.TUNNEL -> "T"
                    TileType.GHOST_GATE -> "-"
                    TileType.GHOST_HOUSE -> "H"
                    TileType.EMPTY -> " "
                }
            }
        }
        return listOf(
            state.score.toString(),
            state.lives.toString(),
            state.level.toString(),
            if (extraLifeAwarded) "1" else "0",
            if (firstFruitSpawned) "1" else "0",
            if (secondFruitSpawned) "1" else "0",
            flatMaze
        ).joinToString("|")
    }

    fun loadSnapshot(encoded: String, current: GameUiState): GameUiState? {
        val parts = encoded.split("|")
        if (parts.size != 7 || parts[6].length != ClassicMaze.ROWS * ClassicMaze.COLS) {
            return null
        }
        val score = parts[0].toIntOrNull() ?: return null
        val lives = parts[1].toIntOrNull()?.coerceIn(1, 5) ?: return null
        val level = parts[2].toIntOrNull()?.coerceAtLeast(1) ?: return null
        extraLifeAwarded = parts[3] == "1"
        firstFruitSpawned = parts[4] == "1"
        secondFruitSpawned = parts[5] == "1"

        val raw = parts[6]
        grid = MutableList(ClassicMaze.ROWS) { r ->
            MutableList(ClassicMaze.COLS) { c ->
                when (raw[r * ClassicMaze.COLS + c]) {
                    '#' -> TileType.WALL
                    '.' -> TileType.DOT
                    'o' -> TileType.POWER_PELLET
                    'T' -> TileType.TUNNEL
                    '-' -> TileType.GHOST_GATE
                    'H' -> TileType.GHOST_HOUSE
                    else -> TileType.EMPTY
                }
            }
        }

        val total = ClassicMaze.countPellets(ClassicMaze.initialGrid())
        val remaining = ClassicMaze.countPellets(grid)
        waveElapsed = 0f
        globalGhostMode = GhostMode.SCATTER
        frightenedCombo = 0
        phaseTimer = 1.1f

        val updatedHigh = maxOf(current.highScore, score)
        return current.copy(
            phase = GamePhase.READY,
            score = score,
            highScore = updatedHigh,
            isNewHighScore = score > current.highScore && current.highScore > 0,
            lives = lives,
            level = level,
            maze = snapshotGrid(),
            pacman = PacManState(),
            ghosts = ClassicMaze.initialGhosts(level),
            bonusFruit = null,
            floatingScores = emptyList(),
            deathProgress = 0f,
            levelFlashWhite = false,
            pelletsRemaining = remaining,
            totalPellets = total,
            frightenedRemainingSeconds = 0f,
            frightenedMaxSeconds = frightenedDurationForLevel(level)
        )
    }

    fun step(state: GameUiState, dt: Float): Pair<GameUiState, List<EngineEvent>> {
        val events = mutableListOf<EngineEvent>()
        when (state.phase) {
            GamePhase.TITLE, GamePhase.PAUSED, GamePhase.GAME_OVER -> return state to events
            GamePhase.READY -> {
                phaseTimer -= dt
                return if (phaseTimer <= 0f) {
                    state.copy(phase = GamePhase.PLAYING) to events
                } else {
                    state to events
                }
            }
            GamePhase.DYING -> {
                phaseTimer -= dt
                val progress = (1f - (phaseTimer / 1.25f)).coerceIn(0f, 1f)
                return if (phaseTimer <= 0f) {
                    val remainingLives = state.lives - 1
                    if (remainingLives <= 0) {
                        state.copy(
                            phase = GamePhase.GAME_OVER,
                            lives = 0,
                            deathProgress = 1f,
                            frightenedRemainingSeconds = 0f
                        ) to events
                    } else {
                        phaseTimer = 1.2f
                        waveElapsed = 0f
                        globalGhostMode = GhostMode.SCATTER
                        state.copy(
                            phase = GamePhase.READY,
                            lives = remainingLives,
                            pacman = PacManState(),
                            ghosts = ClassicMaze.initialGhosts(state.level),
                            bonusFruit = null,
                            deathProgress = 0f,
                            frightenedRemainingSeconds = 0f
                        ) to events
                    }
                } else {
                    state.copy(deathProgress = progress) to events
                }
            }
            GamePhase.LEVEL_CLEAR -> {
                phaseTimer -= dt
                val flash = ((phaseTimer * 6f).toInt() % 2) == 0
                return if (phaseTimer <= 0f) {
                    advanceToNextLevel(state, state.level + 1) to events
                } else {
                    state.copy(levelFlashWhite = flash) to events
                }
            }
            GamePhase.PLAYING -> Unit
        }

        val updatedFloating = state.floatingScores.mapNotNull { fs ->
            val rem = fs.remainingSeconds - dt
            if (rem > 0f) fs.copy(remainingSeconds = rem) else null
        }

        var activeFruit = state.bonusFruit?.let { fruit ->
            val rem = fruit.remainingSeconds - dt
            if (rem > 0f) fruit.copy(remainingSeconds = rem) else null
        }

        val anyFrightened = state.ghosts.any { it.mode == GhostMode.FRIGHTENED }
        if (!anyFrightened) {
            waveElapsed += dt
            val targetMode = computeGlobalWaveMode(waveElapsed)
            if (targetMode != globalGhostMode) {
                globalGhostMode = targetMode
            }
        }

        val movedPac = movePacMan(state.pacman, state.level, dt)

        var scoreDelta = 0
        var pelletsRemaining = state.pelletsRemaining
        var triggerFrightened = false
        var mazeChanged = false
        val newFloating = updatedFloating.toMutableList()

        val pacCol = ((movedPac.x.roundToInt() % ClassicMaze.COLS) + ClassicMaze.COLS) % ClassicMaze.COLS
        val pacRow = movedPac.y.roundToInt().coerceIn(0, ClassicMaze.ROWS - 1)
        val centerDist = abs(movedPac.x - movedPac.x.roundToInt()) + abs(movedPac.y - movedPac.y.roundToInt())

        if (centerDist < 0.38f) {
            when (grid[pacRow][pacCol]) {
                TileType.DOT -> {
                    grid[pacRow][pacCol] = TileType.EMPTY
                    scoreDelta += 10
                    pelletsRemaining--
                    mazeChanged = true
                    wakaToggle = !wakaToggle
                    events.add(if (wakaToggle) EngineEvent.WAKA_HIGH else EngineEvent.WAKA_LOW)
                }
                TileType.POWER_PELLET -> {
                    grid[pacRow][pacCol] = TileType.EMPTY
                    scoreDelta += 50
                    pelletsRemaining--
                    mazeChanged = true
                    triggerFrightened = true
                    frightenedCombo = 0
                    events.add(EngineEvent.POWER_PELLET)
                }
                else -> Unit
            }
        }

        val eatenCount = state.totalPellets - pelletsRemaining
        if (!firstFruitSpawned && eatenCount >= 70) {
            firstFruitSpawned = true
            activeFruit = BonusFruitState(type = FruitType.forLevel(state.level))
        } else if (!secondFruitSpawned && eatenCount >= 170) {
            secondFruitSpawned = true
            activeFruit = BonusFruitState(type = FruitType.forLevel(state.level))
        }

        if (activeFruit != null && hypot(movedPac.x - activeFruit.x, movedPac.y - activeFruit.y) < 0.65f) {
            scoreDelta += activeFruit.type.points
            newFloating.add(
                FloatingScore(
                    id = floatingIdSeq++,
                    x = activeFruit.x,
                    y = activeFruit.y,
                    text = activeFruit.type.points.toString(),
                    remainingSeconds = 1.2f
                )
            )
            activeFruit = null
            events.add(EngineEvent.EAT_FRUIT)
        }

        val frightenedDuration = frightenedDurationForLevel(state.level)
        val ghosts = state.ghosts.map { ghost ->
            var g = ghost
            if (triggerFrightened && (g.mode == GhostMode.SCATTER || g.mode == GhostMode.CHASE || g.mode == GhostMode.FRIGHTENED)) {
                g = g.copy(
                    mode = GhostMode.FRIGHTENED,
                    frightenedTimer = frightenedDuration,
                    direction = g.direction.opposite()
                )
            }
            moveGhost(g, movedPac, state.ghosts, state.level, dt)
        }

        var died = false
        val resolvedGhosts = ghosts.map { ghost ->
            val dist = hypot(movedPac.x - ghost.x, movedPac.y - ghost.y)
            if (dist < 0.62f) {
                when (ghost.mode) {
                    GhostMode.FRIGHTENED -> {
                        val pts = 200 shl frightenedCombo.coerceAtMost(3)
                        frightenedCombo++
                        scoreDelta += pts
                        newFloating.add(
                            FloatingScore(
                                id = floatingIdSeq++,
                                x = ghost.x,
                                y = ghost.y,
                                text = pts.toString(),
                                remainingSeconds = 1.0f
                            )
                        )
                        events.add(EngineEvent.EAT_GHOST)
                        ghost.copy(mode = GhostMode.EATEN, frightenedTimer = 0f)
                    }
                    GhostMode.SCATTER, GhostMode.CHASE -> {
                        died = true
                        ghost
                    }
                    else -> ghost
                }
            } else {
                ghost
            }
        }

        val updatedScore = state.score + scoreDelta
        var updatedLives = state.lives
        if (!extraLifeAwarded && updatedScore >= 10_000) {
            extraLifeAwarded = true
            updatedLives += 1
            events.add(EngineEvent.EXTRA_LIFE)
        }

        val updatedHigh = maxOf(state.highScore, updatedScore)
        val isNewHigh = state.isNewHighScore ||
            (updatedScore > state.highScore && state.highScore > 0) ||
            (updatedScore > 0 && state.highScore == 0)

        val maxFrightRemaining = resolvedGhosts
            .filter { it.mode == GhostMode.FRIGHTENED }
            .maxOfOrNull { it.frightenedTimer } ?: 0f

        if (died) {
            phaseTimer = 1.25f
            events.add(EngineEvent.PLAYER_DEATH)
            return state.copy(
                phase = GamePhase.DYING,
                score = updatedScore,
                highScore = updatedHigh,
                isNewHighScore = isNewHigh,
                lives = updatedLives,
                maze = if (mazeChanged) snapshotGrid() else state.maze,
                pacman = movedPac,
                ghosts = resolvedGhosts,
                bonusFruit = activeFruit,
                floatingScores = newFloating,
                deathProgress = 0f,
                pelletsRemaining = pelletsRemaining,
                frightenedRemainingSeconds = 0f
            ) to events
        }

        if (pelletsRemaining <= 0) {
            phaseTimer = 1.8f
            events.add(EngineEvent.LEVEL_CLEAR)
            return state.copy(
                phase = GamePhase.LEVEL_CLEAR,
                score = updatedScore,
                highScore = updatedHigh,
                isNewHighScore = isNewHigh,
                lives = updatedLives,
                maze = snapshotGrid(),
                pacman = movedPac,
                ghosts = resolvedGhosts,
                bonusFruit = null,
                floatingScores = newFloating,
                pelletsRemaining = 0,
                frightenedRemainingSeconds = 0f
            ) to events
        }

        return state.copy(
            score = updatedScore,
            highScore = updatedHigh,
            isNewHighScore = isNewHigh,
            lives = updatedLives,
            maze = if (mazeChanged) snapshotGrid() else state.maze,
            pacman = movedPac,
            ghosts = resolvedGhosts,
            bonusFruit = activeFruit,
            floatingScores = newFloating,
            pelletsRemaining = pelletsRemaining,
            frightenedRemainingSeconds = maxFrightRemaining,
            frightenedMaxSeconds = frightenedDuration
        ) to events
    }

    private fun advanceToNextLevel(state: GameUiState, nextLevel: Int): GameUiState {
        grid = ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()
        val total = ClassicMaze.countPellets(grid)
        firstFruitSpawned = false
        secondFruitSpawned = false
        waveElapsed = 0f
        globalGhostMode = GhostMode.SCATTER
        frightenedCombo = 0
        phaseTimer = 1.4f

        return state.copy(
            phase = GamePhase.READY,
            level = nextLevel,
            maze = snapshotGrid(),
            pacman = PacManState(),
            ghosts = ClassicMaze.initialGhosts(nextLevel),
            bonusFruit = null,
            floatingScores = emptyList(),
            deathProgress = 0f,
            levelFlashWhite = false,
            pelletsRemaining = total,
            totalPellets = total,
            frightenedRemainingSeconds = 0f,
            frightenedMaxSeconds = frightenedDurationForLevel(nextLevel)
        )
    }

    private fun frightenedDurationForLevel(level: Int): Float =
        (6.5f - (level - 1) * 0.6f).coerceAtLeast(2.0f)

    private fun computeGlobalWaveMode(elapsed: Float): GhostMode = when {
        elapsed < 7f -> GhostMode.SCATTER
        elapsed < 27f -> GhostMode.CHASE
        elapsed < 34f -> GhostMode.SCATTER
        elapsed < 54f -> GhostMode.CHASE
        elapsed < 59f -> GhostMode.SCATTER
        elapsed < 79f -> GhostMode.CHASE
        elapsed < 84f -> GhostMode.SCATTER
        else -> GhostMode.CHASE
    }

    private fun movePacMan(pac: PacManState, level: Int, dt: Float): PacManState {
        val baseSpeed = (7.4f + (level - 1) * 0.28f).coerceAtMost(9.6f)
        val step = baseSpeed * dt
        var x = pac.x
        var y = pac.y
        var dir = pac.direction
        val nextDir = pac.nextDirection
        var remainingStep = step

        if (nextDir != Direction.NONE && nextDir == dir.opposite()) {
            dir = nextDir
        } else if (nextDir != Direction.NONE && nextDir != dir) {
            val centerCol = x.roundToInt()
            val centerRow = y.roundToInt()
            val distToCenter = hypot(x - centerCol, y - centerRow)
            val crossedCenter = when (dir) {
                Direction.RIGHT -> x <= centerCol && x + step >= centerCol
                Direction.LEFT -> x >= centerCol && x - step <= centerCol
                Direction.DOWN -> y <= centerRow && y + step >= centerRow
                Direction.UP -> y >= centerRow && y - step <= centerRow
                Direction.NONE -> true
            }
            if ((distToCenter <= 0.30f || crossedCenter) &&
                ClassicMaze.isWalkableForPacMan(grid, centerCol + nextDir.dx, centerRow + nextDir.dy)
            ) {
                if (crossedCenter && distToCenter > 0.01f) {
                    remainingStep = (step - distToCenter).coerceAtLeast(0f)
                }
                x = centerCol.toFloat()
                y = centerRow.toFloat()
                dir = nextDir
            }
        }

        val moved: Boolean
        if (dir != Direction.NONE && remainingStep > 0f) {
            val nextX = x + dir.dx * remainingStep
            val nextY = y + dir.dy * remainingStep

            val checkCol = when {
                dir.dx > 0 -> ceil(nextX.toDouble()).toInt()
                dir.dx < 0 -> floor(nextX.toDouble()).toInt()
                else -> nextX.roundToInt()
            }
            val checkRow = when {
                dir.dy > 0 -> ceil(nextY.toDouble()).toInt()
                dir.dy < 0 -> floor(nextY.toDouble()).toInt()
                else -> nextY.roundToInt()
            }

            if (ClassicMaze.isWalkableForPacMan(grid, checkCol, checkRow)) {
                x = nextX
                y = nextY
                if (dir.dx != 0) y += (y.roundToInt() - y) * 0.45f
                if (dir.dy != 0) x += (x.roundToInt() - x) * 0.45f
                moved = true
            } else {
                val stopX = if (dir.dx != 0) (checkCol - dir.dx).toFloat() else x.roundToInt().toFloat()
                val stopY = if (dir.dy != 0) (checkRow - dir.dy).toFloat() else y.roundToInt().toFloat()
                moved = abs(stopX - x) > 0.005f || abs(stopY - y) > 0.005f
                x = stopX
                y = stopY
            }
        } else {
            moved = false
        }

        if (x < -0.5f) x += ClassicMaze.COLS
        if (x >= ClassicMaze.COLS - 0.5f) x -= ClassicMaze.COLS

        var mouth = pac.mouthAngle
        var closing = pac.mouthClosing
        if (moved) {
            val mouthSpeed = 240f * dt
            if (closing) {
                mouth -= mouthSpeed
                if (mouth <= 4f) {
                    mouth = 4f
                    closing = false
                }
            } else {
                mouth += mouthSpeed
                if (mouth >= 42f) {
                    mouth = 42f
                    closing = true
                }
            }
        } else {
            mouth = 24f
        }

        return pac.copy(
            x = x,
            y = y,
            direction = dir,
            mouthAngle = mouth,
            mouthClosing = closing
        )
    }

    private fun moveGhost(
        ghost: GhostState,
        pac: PacManState,
        allGhosts: List<GhostState>,
        level: Int,
        dt: Float
    ): GhostState {
        var x = ghost.x
        var y = ghost.y
        var dir = ghost.direction
        var mode = ghost.mode
        var houseTimer = ghost.houseTimer
        var frightenedTimer = ghost.frightenedTimer

        if (mode == GhostMode.IN_HOUSE) {
            houseTimer -= dt
            val bobOffset = if ((houseTimer * 4f).toInt() % 2 == 0) -0.8f else 0.8f
            y = (y + bobOffset * dt).coerceIn(13.5f, 14.5f)
            if (houseTimer <= 0f) {
                mode = GhostMode.LEAVING_HOUSE
            }
            return ghost.copy(y = y, mode = mode, houseTimer = houseTimer)
        }

        if (mode == GhostMode.LEAVING_HOUSE) {
            val exitSpeed = 4.2f * dt
            if (abs(x - 13.5f) > 0.08f) {
                x += if (x < 13.5f) exitSpeed else -exitSpeed
                if (abs(x - 13.5f) <= 0.08f) x = 13.5f
            } else {
                y -= exitSpeed
                if (y <= 11f) {
                    y = 11f
                    mode = globalGhostMode
                    dir = Direction.LEFT
                }
            }
            return ghost.copy(x = x, y = y, direction = dir, mode = mode)
        }

        val col = ((x.roundToInt() % ClassicMaze.COLS) + ClassicMaze.COLS) % ClassicMaze.COLS
        val row = y.roundToInt().coerceIn(0, ClassicMaze.ROWS - 1)

        if (mode == GhostMode.FRIGHTENED) {
            frightenedTimer -= dt
            if (frightenedTimer <= 0f) {
                frightenedTimer = 0f
                mode = globalGhostMode
            }
        } else if (mode == GhostMode.SCATTER || mode == GhostMode.CHASE) {
            if (mode != globalGhostMode) {
                mode = globalGhostMode
                val opp = dir.opposite()
                if (ClassicMaze.isWalkableForGhost(grid, col + opp.dx, row + opp.dy, canUseGate = false)) {
                    dir = opp
                }
            }
        }

        if (mode == GhostMode.EATEN && y >= 13.7f && x in 12.0f..15.0f) {
            return ghost.copy(
                x = 13.5f,
                y = 14f,
                direction = Direction.UP,
                mode = GhostMode.LEAVING_HOUSE,
                houseTimer = 0f,
                frightenedTimer = 0f
            )
        }

        val inTunnel = ClassicMaze.isTunnelTile(grid, col, row)
        val baseGhostSpeed = (6.8f + (level - 1) * 0.28f).coerceAtMost(9.2f)
        val speed = when {
            mode == GhostMode.EATEN -> 13.5f
            mode == GhostMode.FRIGHTENED -> baseGhostSpeed * 0.56f
            inTunnel -> baseGhostSpeed * 0.52f
            else -> baseGhostSpeed
        }

        val step = speed * dt
        val prevTileX = floor(x + 0.5f).toInt()
        val prevTileY = floor(y + 0.5f).toInt()

        val nextX = x + dir.dx * step
        val nextY = y + dir.dy * step

        val crossedCenter = when (dir) {
            Direction.RIGHT -> x <= prevTileX && nextX >= prevTileX
            Direction.LEFT -> x >= prevTileX && nextX <= prevTileX
            Direction.DOWN -> y <= prevTileY && nextY >= prevTileY
            Direction.UP -> y >= prevTileY && nextY <= prevTileY
            Direction.NONE -> true
        }

        if (crossedCenter) {
            val snappedCol = ((prevTileX % ClassicMaze.COLS) + ClassicMaze.COLS) % ClassicMaze.COLS
            val snappedRow = prevTileY.coerceIn(0, ClassicMaze.ROWS - 1)

            val target = chooseGhostTarget(ghost.type, mode, pac, allGhosts)
            val chosenDir = chooseNextGhostDirection(
                col = snappedCol,
                row = snappedRow,
                currentDir = dir,
                mode = mode,
                target = target
            )
            dir = chosenDir
            val overshoot = hypot(nextX - prevTileX, nextY - prevTileY).coerceAtMost(0.45f)
            x = snappedCol + dir.dx * overshoot
            y = snappedRow + dir.dy * overshoot
        } else {
            val checkCol = when {
                dir.dx > 0 -> ceil(nextX.toDouble()).toInt()
                dir.dx < 0 -> floor(nextX.toDouble()).toInt()
                else -> nextX.roundToInt()
            }
            val checkRow = when {
                dir.dy > 0 -> ceil(nextY.toDouble()).toInt()
                dir.dy < 0 -> floor(nextY.toDouble()).toInt()
                else -> nextY.roundToInt()
            }

            if (ClassicMaze.isWalkableForGhost(grid, checkCol, checkRow, canUseGate = mode == GhostMode.EATEN)) {
                x = nextX
                y = nextY
            } else {
                x = if (dir.dx != 0) (checkCol - dir.dx).toFloat() else x.roundToInt().toFloat()
                y = if (dir.dy != 0) (checkRow - dir.dy).toFloat() else y.roundToInt().toFloat()
                dir = chooseNextGhostDirection(
                    col = ((x.roundToInt() % ClassicMaze.COLS) + ClassicMaze.COLS) % ClassicMaze.COLS,
                    row = y.roundToInt().coerceIn(0, ClassicMaze.ROWS - 1),
                    currentDir = dir,
                    mode = mode,
                    target = chooseGhostTarget(ghost.type, mode, pac, allGhosts)
                )
            }
        }

        if (x < -0.5f) x += ClassicMaze.COLS
        if (x >= ClassicMaze.COLS - 0.5f) x -= ClassicMaze.COLS

        return ghost.copy(
            x = x,
            y = y,
            direction = dir,
            mode = mode,
            houseTimer = houseTimer,
            frightenedTimer = frightenedTimer
        )
    }

    private fun chooseGhostTarget(
        type: GhostType,
        mode: GhostMode,
        pac: PacManState,
        allGhosts: List<GhostState>
    ): Pair<Int, Int> {
        if (mode == GhostMode.EATEN) return 13 to 14
        if (mode == GhostMode.SCATTER) return ClassicMaze.scatterTarget(type)

        val pacCol = pac.x.roundToInt()
        val pacRow = pac.y.roundToInt()

        return when (type) {
            GhostType.BLINKY -> pacCol to pacRow
            GhostType.PINKY -> (pacCol + pac.direction.dx * 4) to (pacRow + pac.direction.dy * 4)
            GhostType.INKY -> {
                val pivotCol = pacCol + pac.direction.dx * 2
                val pivotRow = pacRow + pac.direction.dy * 2
                val blinky = allGhosts.firstOrNull { it.type == GhostType.BLINKY }
                val bx = blinky?.x?.roundToInt() ?: pacCol
                val by = blinky?.y?.roundToInt() ?: pacRow
                (2 * pivotCol - bx) to (2 * pivotRow - by)
            }
            GhostType.CLYDE -> {
                val clyde = allGhosts.firstOrNull { it.type == GhostType.CLYDE }
                val dist = if (clyde != null) hypot(clyde.x - pac.x, clyde.y - pac.y) else 10f
                if (dist > 8f) pacCol to pacRow else ClassicMaze.scatterTarget(GhostType.CLYDE)
            }
        }
    }

    private fun chooseNextGhostDirection(
        col: Int,
        row: Int,
        currentDir: Direction,
        mode: GhostMode,
        target: Pair<Int, Int>
    ): Direction {
        val order = listOf(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT)
        val candidates = order.filter { candidate ->
            candidate != currentDir.opposite() &&
                ClassicMaze.isWalkableForGhost(
                    grid = grid,
                    col = col + candidate.dx,
                    row = row + candidate.dy,
                    canUseGate = mode == GhostMode.EATEN
                )
        }
        if (candidates.isEmpty()) {
            return order.firstOrNull { candidate ->
                ClassicMaze.isWalkableForGhost(
                    grid = grid,
                    col = col + candidate.dx,
                    row = row + candidate.dy,
                    canUseGate = mode == GhostMode.EATEN
                )
            } ?: currentDir
        }

        if (mode == GhostMode.FRIGHTENED) {
            return candidates.random()
        }

        return candidates.minByOrNull { candidate ->
            val nx = col + candidate.dx
            val ny = row + candidate.dy
            val dx = (nx - target.first).toFloat()
            val dy = (ny - target.second).toFloat()
            dx * dx + dy * dy
        } ?: candidates.first()
    }

    private fun snapshotGrid(): List<List<TileType>> = grid.map { it.toList() }
}

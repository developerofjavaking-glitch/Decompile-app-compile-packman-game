package com.example.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ArcadePreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

class PacManViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _uiState = MutableStateFlow(
        GameUiState(
            ghosts = ClassicMaze.initialGhosts(1),
            pelletsRemaining = ClassicMaze.countPellets(ClassicMaze.initialGrid()),
            totalPellets = ClassicMaze.countPellets(ClassicMaze.initialGrid())
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var grid: MutableList<MutableList<TileType>> =
        ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()

    private var gameLoopJob: Job? = null
    private var phaseTimer = 0f
    private var waveElapsed = 0f
    private var globalGhostMode = GhostMode.SCATTER
    private var frightenedCombo = 0
    private var wakaToggle = false
    private var extraLifeAwarded = false
    private var firstFruitSpawned = false
    private var secondFruitSpawned = false
    private var floatingIdSeq = 1L

    init {
        viewModelScope.launch {
            repository.highScoreFlow.collect { high ->
                _uiState.update { state ->
                    state.copy(highScore = maxOf(state.highScore, high))
                }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.enabled = settings.soundEnabled
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.hasSavedStateFlow.collect { hasSaved ->
                _uiState.update { it.copy(hasSavedState = hasSaved) }
            }
        }
    }

    fun startNewGame() {
        grid = ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()
        val total = ClassicMaze.countPellets(grid)
        extraLifeAwarded = false
        firstFruitSpawned = false
        secondFruitSpawned = false
        waveElapsed = 0f
        globalGhostMode = GhostMode.SCATTER
        frightenedCombo = 0
        phaseTimer = 1.6f

        _uiState.update { state ->
            state.copy(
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
                statusBannerMessage = null
            )
        }
        soundEngine.playIntro()
        startLoopIfNeeded()
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        } else if (current == GamePhase.PAUSED) {
            _uiState.update { it.copy(phase = GamePhase.PLAYING) }
            startLoopIfNeeded()
        }
    }

    fun pauseIfActive() {
        if (_uiState.value.phase == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun queueDirection(direction: Direction) {
        if (direction == Direction.NONE) return
        val phase = _uiState.value.phase
        if (phase != GamePhase.PLAYING && phase != GamePhase.READY) return
        _uiState.update { state ->
            state.copy(pacman = state.pacman.copy(nextDirection = direction))
        }
    }

    fun toggleSound() {
        val next = _uiState.value.settings.copy(soundEnabled = !_uiState.value.settings.soundEnabled)
        updateSettings(next)
    }

    fun toggleVibration() {
        val next = _uiState.value.settings.copy(vibrationEnabled = !_uiState.value.settings.vibrationEnabled)
        updateSettings(next)
    }

    fun toggleFastForward() {
        val next = _uiState.value.settings.copy(fastForward = !_uiState.value.settings.fastForward)
        updateSettings(next)
    }

    fun setControlScheme(scheme: ControlScheme) {
        val next = _uiState.value.settings.copy(controlScheme = scheme)
        updateSettings(next)
    }

    fun setDPadSize(size: DPadSize) {
        val next = _uiState.value.settings.copy(dpadSize = size)
        updateSettings(next)
    }

    private fun updateSettings(settings: ArcadeSettings) {
        soundEngine.enabled = settings.soundEnabled
        _uiState.update { it.copy(settings = settings) }
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    fun saveGameState() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.PAUSED && state.phase != GamePhase.READY) {
            return
        }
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
        val encoded = listOf(
            state.score.toString(),
            state.lives.toString(),
            state.level.toString(),
            if (extraLifeAwarded) "1" else "0",
            if (firstFruitSpawned) "1" else "0",
            if (secondFruitSpawned) "1" else "0",
            flatMaze
        ).joinToString("|")

        viewModelScope.launch {
            repository.saveGameSnapshot(encoded)
            showStatusBanner(getApplication<Application>().getString(R.string.msg_state_saved))
        }
    }

    fun loadGameState() {
        viewModelScope.launch {
            val encoded = repository.loadGameSnapshot()
            if (encoded.isNullOrEmpty()) {
                showStatusBanner(getApplication<Application>().getString(R.string.msg_no_saved_state))
                return@launch
            }
            val parts = encoded.split("|")
            if (parts.size != 7 || parts[6].length != ClassicMaze.ROWS * ClassicMaze.COLS) {
                showStatusBanner(getApplication<Application>().getString(R.string.msg_no_saved_state))
                return@launch
            }
            val score = parts[0].toIntOrNull() ?: 0
            val lives = parts[1].toIntOrNull()?.coerceIn(1, 5) ?: 3
            val level = parts[2].toIntOrNull()?.coerceAtLeast(1) ?: 1
            extraLifeAwarded = parts[3] == "1"
            firstFruitSpawned = parts[4] == "1"
            secondFruitSpawned = parts[5] == "1"

            val raw = parts[6]
            val restored = MutableList(ClassicMaze.ROWS) { r ->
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
            grid = restored
            val total = ClassicMaze.countPellets(ClassicMaze.initialGrid())
            val remaining = ClassicMaze.countPellets(grid)
            waveElapsed = 0f
            globalGhostMode = GhostMode.SCATTER
            frightenedCombo = 0
            phaseTimer = 1.1f

            val updatedHigh = maxOf(_uiState.value.highScore, score)
            if (updatedHigh > _uiState.value.highScore) {
                repository.updateHighScoreIfHigher(updatedHigh)
            }

            _uiState.update { state ->
                state.copy(
                    phase = GamePhase.READY,
                    score = score,
                    highScore = updatedHigh,
                    isNewHighScore = score > state.highScore && state.highScore > 0,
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
                    totalPellets = total
                )
            }
            showStatusBanner(getApplication<Application>().getString(R.string.msg_state_loaded))
            startLoopIfNeeded()
        }
    }

    private fun showStatusBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
        viewModelScope.launch {
            delay(2200)
            _uiState.update { state ->
                if (state.statusBannerMessage == message) {
                    state.copy(statusBannerMessage = null)
                } else {
                    state
                }
            }
        }
    }

    private fun startLoopIfNeeded() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val rawDt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNs = now

                val state = _uiState.value
                val speedMultiplier = if (state.settings.fastForward) 1.5f else 1.0f
                stepSimulation(rawDt * speedMultiplier)

                delay(16L)
            }
        }
    }

    private fun stepSimulation(dt: Float) {
        val state = _uiState.value
        when (state.phase) {
            GamePhase.TITLE, GamePhase.PAUSED, GamePhase.GAME_OVER -> return
            GamePhase.READY -> {
                phaseTimer -= dt
                if (phaseTimer <= 0f) {
                    _uiState.update { it.copy(phase = GamePhase.PLAYING) }
                }
                return
            }
            GamePhase.DYING -> {
                phaseTimer -= dt
                val progress = (1f - (phaseTimer / 1.25f)).coerceIn(0f, 1f)
                if (phaseTimer <= 0f) {
                    val remainingLives = state.lives - 1
                    if (remainingLives <= 0) {
                        _uiState.update {
                            it.copy(
                                phase = GamePhase.GAME_OVER,
                                lives = 0,
                                deathProgress = 1f
                            )
                        }
                    } else {
                        phaseTimer = 1.2f
                        waveElapsed = 0f
                        globalGhostMode = GhostMode.SCATTER
                        _uiState.update {
                            it.copy(
                                phase = GamePhase.READY,
                                lives = remainingLives,
                                pacman = PacManState(),
                                ghosts = ClassicMaze.initialGhosts(it.level),
                                bonusFruit = null,
                                deathProgress = 0f
                            )
                        }
                    }
                } else {
                    _uiState.update { it.copy(deathProgress = progress) }
                }
                return
            }
            GamePhase.LEVEL_CLEAR -> {
                phaseTimer -= dt
                val flash = ((phaseTimer * 6f).toInt() % 2) == 0
                if (phaseTimer <= 0f) {
                    advanceToNextLevel(state.level + 1)
                } else {
                    _uiState.update { it.copy(levelFlashWhite = flash) }
                }
                return
            }
            GamePhase.PLAYING -> Unit
        }

        // Update floating scores
        val updatedFloating = state.floatingScores
            .mapNotNull { fs ->
                val rem = fs.remainingSeconds - dt
                if (rem > 0f) fs.copy(remainingSeconds = rem) else null
            }

        // Update bonus fruit timer
        var activeFruit = state.bonusFruit?.let { fruit ->
            val rem = fruit.remainingSeconds - dt
            if (rem > 0f) fruit.copy(remainingSeconds = rem) else null
        }

        // Global scatter/chase wave timer (paused while any ghost is frightened)
        val anyFrightened = state.ghosts.any { it.mode == GhostMode.FRIGHTENED }
        if (!anyFrightened) {
            waveElapsed += dt
            val targetMode = computeGlobalWaveMode(waveElapsed)
            if (targetMode != globalGhostMode) {
                globalGhostMode = targetMode
            }
        }

        // 1. Move Pac-Man
        val movedPac = movePacMan(state.pacman, state.level, dt)

        // 2. Check Pellet / Power Pellet pickup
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
                    soundEngine.playWaka(wakaToggle)
                }
                TileType.POWER_PELLET -> {
                    grid[pacRow][pacCol] = TileType.EMPTY
                    scoreDelta += 50
                    pelletsRemaining--
                    mazeChanged = true
                    triggerFrightened = true
                    frightenedCombo = 0
                    soundEngine.playPowerPellet()
                    vibratePulse(35L)
                }
                else -> Unit
            }
        }

        // Bonus fruit spawn thresholds
        val eatenCount = state.totalPellets - pelletsRemaining
        if (!firstFruitSpawned && eatenCount >= 70) {
            firstFruitSpawned = true
            activeFruit = BonusFruitState(type = FruitType.forLevel(state.level))
        } else if (!secondFruitSpawned && eatenCount >= 170) {
            secondFruitSpawned = true
            activeFruit = BonusFruitState(type = FruitType.forLevel(state.level))
        }

        // Bonus fruit collection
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
            soundEngine.playEatFruit()
            vibratePulse(40L)
        }

        // 3. Move Ghosts
        val frightenedDuration = (6.5f - (state.level - 1) * 0.6f).coerceAtLeast(2.0f)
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

        // 4. Ghost-PacMan Collisions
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
                        soundEngine.playEatGhost()
                        vibratePulse(50L)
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
            soundEngine.playExtraLife()
            vibratePulse(65L)
        }

        val updatedHigh = maxOf(state.highScore, updatedScore)
        val isNewHigh = state.isNewHighScore || (updatedScore > state.highScore && state.highScore > 0) || (updatedScore > 0 && state.highScore == 0)
        if (updatedHigh > state.highScore) {
            viewModelScope.launch {
                repository.updateHighScoreIfHigher(updatedHigh)
            }
        }

        if (died) {
            phaseTimer = 1.25f
            soundEngine.playDeath()
            vibratePulse(90L)
            _uiState.update {
                it.copy(
                    phase = GamePhase.DYING,
                    score = updatedScore,
                    highScore = updatedHigh,
                    isNewHighScore = isNewHigh,
                    lives = updatedLives,
                    maze = if (mazeChanged) snapshotGrid() else it.maze,
                    pacman = movedPac,
                    ghosts = resolvedGhosts,
                    bonusFruit = activeFruit,
                    floatingScores = newFloating,
                    deathProgress = 0f,
                    pelletsRemaining = pelletsRemaining
                )
            }
            return
        }

        if (pelletsRemaining <= 0) {
            phaseTimer = 1.8f
            soundEngine.playLevelClear()
            vibratePulse(60L)
            _uiState.update {
                it.copy(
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
                    pelletsRemaining = 0
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                score = updatedScore,
                highScore = updatedHigh,
                isNewHighScore = isNewHigh,
                lives = updatedLives,
                maze = if (mazeChanged) snapshotGrid() else it.maze,
                pacman = movedPac,
                ghosts = resolvedGhosts,
                bonusFruit = activeFruit,
                floatingScores = newFloating,
                pelletsRemaining = pelletsRemaining
            )
        }
    }

    private fun advanceToNextLevel(nextLevel: Int) {
        grid = ClassicMaze.initialGrid().map { it.toMutableList() }.toMutableList()
        val total = ClassicMaze.countPellets(grid)
        firstFruitSpawned = false
        secondFruitSpawned = false
        waveElapsed = 0f
        globalGhostMode = GhostMode.SCATTER
        frightenedCombo = 0
        phaseTimer = 1.4f

        _uiState.update { state ->
            state.copy(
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
                totalPellets = total
            )
        }
    }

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

        // Immediate 180-degree reversal is always allowed
        if (nextDir != Direction.NONE && nextDir == dir.opposite()) {
            dir = nextDir
        } else if (nextDir != Direction.NONE && nextDir != dir) {
            // Turn onto perpendicular corridor when close to tile center OR crossing a center during this frame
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

            // Check ahead tile center boundary so Pac-Man can always reach the exact center of the last walkable tile
            val checkCol = when {
                dir.dx > 0 -> kotlin.math.ceil(nextX.toDouble()).toInt()
                dir.dx < 0 -> floor(nextX.toDouble()).toInt()
                else -> nextX.roundToInt()
            }
            val checkRow = when {
                dir.dy > 0 -> kotlin.math.ceil(nextY.toDouble()).toInt()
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

        // Tunnel wrap-around
        if (x < -0.5f) x += ClassicMaze.COLS
        if (x >= ClassicMaze.COLS - 0.5f) x -= ClassicMaze.COLS

        // Animate mouth only while moving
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

        // Handle waiting inside ghost house
        if (mode == GhostMode.IN_HOUSE) {
            houseTimer -= dt
            val bobOffset = if ((houseTimer * 4f).toInt() % 2 == 0) -0.8f else 0.8f
            y = (y + bobOffset * dt).coerceIn(13.5f, 14.5f)
            if (houseTimer <= 0f) {
                mode = GhostMode.LEAVING_HOUSE
            }
            return ghost.copy(y = y, mode = mode, houseTimer = houseTimer)
        }

        // Leaving ghost house smoothly through gate (13.5, 11.0)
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

        // Update frightened countdown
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

        // Eaten eyes reaching inside the ghost house -> respawn via LEAVING_HOUSE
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
                dir.dx > 0 -> kotlin.math.ceil(nextX.toDouble()).toInt()
                dir.dx < 0 -> floor(nextX.toDouble()).toInt()
                else -> nextX.roundToInt()
            }
            val checkRow = when {
                dir.dy > 0 -> kotlin.math.ceil(nextY.toDouble()).toInt()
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
        // Priority order matching classic Pac-Man tie-breaker: UP, LEFT, DOWN, RIGHT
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
            val fallback = order.firstOrNull { candidate ->
                ClassicMaze.isWalkableForGhost(
                    grid = grid,
                    col = col + candidate.dx,
                    row = row + candidate.dy,
                    canUseGate = mode == GhostMode.EATEN
                )
            }
            return fallback ?: currentDir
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

    private fun vibratePulse(durationMs: Long) {
        if (!_uiState.value.settings.vibrationEnabled) return
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Throwable) {
            // Ignore on devices without vibrator
        }
    }

    override fun onCleared() {
        gameLoopJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }
}

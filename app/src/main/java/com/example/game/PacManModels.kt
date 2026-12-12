package com.example.game

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0),
    NONE(0, 0);

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
        NONE -> NONE
    }
}

enum class GhostType(val displayName: String, val nickname: String) {
    BLINKY("Blinky", "Shadow"),
    PINKY("Pinky", "Speedy"),
    INKY("Inky", "Bashful"),
    CLYDE("Clyde", "Pokey")
}

enum class GhostMode {
    IN_HOUSE,
    LEAVING_HOUSE,
    SCATTER,
    CHASE,
    FRIGHTENED,
    EATEN
}

enum class GamePhase {
    TITLE,
    READY,
    PLAYING,
    DYING,
    LEVEL_CLEAR,
    PAUSED,
    GAME_OVER
}

enum class TileType {
    WALL,
    EMPTY,
    DOT,
    POWER_PELLET,
    GHOST_HOUSE,
    GHOST_GATE,
    TUNNEL
}

enum class FruitType(val points: Int, val label: String) {
    CHERRY(100, "Cherry"),
    STRAWBERRY(300, "Strawberry"),
    ORANGE(500, "Orange"),
    APPLE(700, "Apple"),
    MELON(1000, "Melon"),
    GALAXIAN(2000, "Galaxian"),
    BELL(3000, "Bell"),
    KEY(5000, "Key");

    companion object {
        fun forLevel(level: Int): FruitType = when {
            level <= 1 -> CHERRY
            level == 2 -> STRAWBERRY
            level in 3..4 -> ORANGE
            level in 5..6 -> APPLE
            level in 7..8 -> MELON
            level in 9..10 -> GALAXIAN
            level in 11..12 -> BELL
            else -> KEY
        }
    }
}

enum class ControlScheme {
    DPAD_AND_SWIPE,
    SWIPE_ONLY
}

enum class DPadSize {
    COMPACT,
    MEDIUM,
    LARGE
}

data class PacManState(
    val x: Float = 13.5f,
    val y: Float = 23f,
    val direction: Direction = Direction.LEFT,
    val nextDirection: Direction = Direction.LEFT,
    val mouthAngle: Float = 35f,
    val mouthClosing: Boolean = true
)

data class GhostState(
    val type: GhostType,
    val x: Float,
    val y: Float,
    val direction: Direction,
    val mode: GhostMode,
    val houseTimer: Float = 0f,
    val frightenedTimer: Float = 0f
)

data class FloatingScore(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val remainingSeconds: Float
)

data class BonusFruitState(
    val type: FruitType,
    val x: Float = 13.5f,
    val y: Float = 17f,
    val remainingSeconds: Float = 9.5f
)

data class ArcadeSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val controlScheme: ControlScheme = ControlScheme.DPAD_AND_SWIPE,
    val dpadSize: DPadSize = DPadSize.MEDIUM,
    val fastForward: Boolean = false
)

enum class EngineEvent {
    INTRO,
    WAKA_HIGH,
    WAKA_LOW,
    POWER_PELLET,
    EAT_GHOST,
    EAT_FRUIT,
    EXTRA_LIFE,
    PLAYER_DEATH,
    LEVEL_CLEAR
}

data class GameUiState(
    val phase: GamePhase = GamePhase.TITLE,
    val score: Int = 0,
    val highScore: Int = 0,
    val isNewHighScore: Boolean = false,
    val lives: Int = 3,
    val level: Int = 1,
    val maze: List<List<TileType>> = ClassicMaze.initialGrid(),
    val pacman: PacManState = PacManState(),
    val ghosts: List<GhostState> = emptyList(),
    val bonusFruit: BonusFruitState? = null,
    val floatingScores: List<FloatingScore> = emptyList(),
    val deathProgress: Float = 0f,
    val levelFlashWhite: Boolean = false,
    val pelletsRemaining: Int = 0,
    val totalPellets: Int = 0,
    val frightenedRemainingSeconds: Float = 0f,
    val frightenedMaxSeconds: Float = 6.5f,
    val settings: ArcadeSettings = ArcadeSettings(),
    val hasSavedState: Boolean = false,
    val statusBannerMessage: String? = null
) {
    val pelletsEaten: Int
        get() = (totalPellets - pelletsRemaining).coerceAtLeast(0)

    val stageProgress: Float
        get() = if (totalPellets > 0) (pelletsEaten.toFloat() / totalPellets).coerceIn(0f, 1f) else 0f
}

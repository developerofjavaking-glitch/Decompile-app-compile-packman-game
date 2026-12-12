package com.example.game

object ClassicMaze {
    const val COLS = 28
    const val ROWS = 31

    // Legend:
    // '#' = Wall
    // '.' = Dot (10 pts)
    // 'o' = Power Pellet (50 pts)
    // ' ' = Empty path
    // 'T' = Tunnel path
    // '-' = Ghost house gate
    // 'H' = Ghost house interior
    private val RAW_LAYOUT = listOf(
        "############################",
        "#............##............#",
        "#.####.#####.##.#####.####.#",
        "#o####.#####.##.#####.####o#",
        "#.####.#####.##.#####.####.#",
        "#..........................#",
        "#.####.##.########.##.####.#",
        "#.####.##.########.##.####.#",
        "#......##....##....##......#",
        "######.##### ## #####.######",
        "     #.##### ## #####.#     ",
        "     #.##          ##.#     ",
        "     #.## ###--### ##.#     ",
        "######.## #HHHHHH# ##.######",
        "TTTTTT.   #HHHHHH#   .TTTTTT",
        "######.## #HHHHHH# ##.######",
        "     #.## ######## ##.#     ",
        "     #.##          ##.#     ",
        "     #.## ######## ##.#     ",
        "######.## ######## ##.######",
        "#............##............#",
        "#.####.#####.##.#####.####.#",
        "#.####.#####.##.#####.####.#",
        "#o..##.......  .......##..o#",
        "###.##.##.########.##.##.###",
        "###.##.##.########.##.##.###",
        "#......##....##....##......#",
        "#.##########.##.##########.#",
        "#.##########.##.##########.#",
        "#..........................#",
        "############################"
    )

    init {
        require(RAW_LAYOUT.size == ROWS) { "Expected $ROWS rows, got ${RAW_LAYOUT.size}" }
        RAW_LAYOUT.forEachIndexed { index, row ->
            require(row.length == COLS) { "Row $index expected $COLS chars, got ${row.length}" }
        }
    }

    fun initialGrid(): List<List<TileType>> = RAW_LAYOUT.map { row ->
        row.map { ch ->
            when (ch) {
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

    fun countPellets(grid: List<List<TileType>>): Int =
        grid.sumOf { row -> row.count { it == TileType.DOT || it == TileType.POWER_PELLET } }

    fun scatterTarget(type: GhostType): Pair<Int, Int> = when (type) {
        GhostType.BLINKY -> 25 to 0
        GhostType.PINKY -> 2 to 0
        GhostType.INKY -> 27 to 30
        GhostType.CLYDE -> 0 to 30
    }

    fun initialGhosts(level: Int): List<GhostState> {
        val releaseScale = (1f - (level - 1) * 0.12f).coerceAtLeast(0.35f)
        return listOf(
            GhostState(
                type = GhostType.BLINKY,
                x = 13.5f,
                y = 11f,
                direction = Direction.LEFT,
                mode = GhostMode.SCATTER,
                houseTimer = 0f
            ),
            GhostState(
                type = GhostType.PINKY,
                x = 13.5f,
                y = 14f,
                direction = Direction.UP,
                mode = GhostMode.LEAVING_HOUSE,
                houseTimer = 0.5f * releaseScale
            ),
            GhostState(
                type = GhostType.INKY,
                x = 11.5f,
                y = 14f,
                direction = Direction.UP,
                mode = GhostMode.IN_HOUSE,
                houseTimer = 3.2f * releaseScale
            ),
            GhostState(
                type = GhostType.CLYDE,
                x = 15.5f,
                y = 14f,
                direction = Direction.UP,
                mode = GhostMode.IN_HOUSE,
                houseTimer = 6.0f * releaseScale
            )
        )
    }

    fun isWalkableForPacMan(grid: List<List<TileType>>, col: Int, row: Int): Boolean {
        if (row !in 0 until ROWS) return false
        val wrappedCol = ((col % COLS) + COLS) % COLS
        val tile = grid[row][wrappedCol]
        return tile != TileType.WALL && tile != TileType.GHOST_GATE && tile != TileType.GHOST_HOUSE
    }

    fun isWalkableForGhost(
        grid: List<List<TileType>>,
        col: Int,
        row: Int,
        canUseGate: Boolean
    ): Boolean {
        if (row !in 0 until ROWS) return false
        val wrappedCol = ((col % COLS) + COLS) % COLS
        val tile = grid[row][wrappedCol]
        if (tile == TileType.WALL) return false
        if (tile == TileType.GHOST_GATE || tile == TileType.GHOST_HOUSE) {
            return canUseGate
        }
        return true
    }

    fun isTunnelTile(grid: List<List<TileType>>, col: Int, row: Int): Boolean {
        if (row !in 0 until ROWS) return false
        val wrappedCol = ((col % COLS) + COLS) % COLS
        return grid[row][wrappedCol] == TileType.TUNNEL
    }
}

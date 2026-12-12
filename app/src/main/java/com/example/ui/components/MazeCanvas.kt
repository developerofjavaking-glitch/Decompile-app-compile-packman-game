package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BonusFruitState
import com.example.game.ClassicMaze
import com.example.game.Direction
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.GhostMode
import com.example.game.GhostState
import com.example.game.TileType
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadePixelFont
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.FrightenedBlue
import com.example.ui.theme.FrightenedFlashWhite
import com.example.ui.theme.GhostEyeWhite
import com.example.ui.theme.GhostGatePink
import com.example.ui.theme.GhostPupilBlue
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlue
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import com.example.ui.theme.PelletPeach
import com.example.ui.theme.PowerPelletWhite
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MazeCanvas(
    uiState: GameUiState,
    onSwipeDirection: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arcade_pulse")
    val pelletPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pellet_pulse"
    )
    val skirtPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320),
            repeatMode = RepeatMode.Restart
        ),
        label = "ghost_skirt"
    )

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ArcadeBlack)
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(MazeBlueGlow.copy(alpha = 0.7f), ArcadeBorder, MazeBlueGlow.copy(alpha = 0.5f))
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(5.dp)
            .testTag("maze_canvas")
            .pointerInput(swipeThresholdPx) {
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                        if (abs(dragX) > swipeThresholdPx || abs(dragY) > swipeThresholdPx) {
                            val dir = if (abs(dragX) > abs(dragY)) {
                                if (dragX > 0) Direction.RIGHT else Direction.LEFT
                            } else {
                                if (dragY > 0) Direction.DOWN else Direction.UP
                            }
                            onSwipeDirection(dir)
                            dragX = 0f
                            dragY = 0f
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / ClassicMaze.COLS
            val cellH = size.height / ClassicMaze.ROWS
            val wallColor = if (uiState.levelFlashWhite) PowerPelletWhite else MazeBlue
            val wallHighlight = if (uiState.levelFlashWhite) PowerPelletWhite else MazeBlueGlow

            drawMazeTiles(
                grid = uiState.maze,
                cellW = cellW,
                cellH = cellH,
                wallColor = wallColor,
                wallHighlight = wallHighlight,
                pelletPulse = pelletPulse
            )

            uiState.bonusFruit?.let { fruit ->
                drawBonusFruit(fruit, cellW, cellH)
            }

            if (uiState.phase != GamePhase.DYING && uiState.phase != GamePhase.GAME_OVER) {
                drawPacMan(
                    x = uiState.pacman.x,
                    y = uiState.pacman.y,
                    direction = uiState.pacman.direction,
                    mouthAngle = uiState.pacman.mouthAngle,
                    cellW = cellW,
                    cellH = cellH
                )
            } else if (uiState.phase == GamePhase.DYING) {
                drawDyingPacMan(
                    x = uiState.pacman.x,
                    y = uiState.pacman.y,
                    progress = uiState.deathProgress,
                    cellW = cellW,
                    cellH = cellH
                )
            }

            if (uiState.phase != GamePhase.DYING && uiState.phase != GamePhase.LEVEL_CLEAR) {
                uiState.ghosts.forEach { ghost ->
                    drawGhost(
                        ghost = ghost,
                        cellW = cellW,
                        cellH = cellH,
                        skirtPhase = skirtPhase
                    )
                }
            }

            drawFloatingScores(
                uiState = uiState,
                cellW = cellW,
                cellH = cellH,
                textMeasurer = textMeasurer
            )
        }
    }
}

private fun DrawScope.drawMazeTiles(
    grid: List<List<TileType>>,
    cellW: Float,
    cellH: Float,
    wallColor: Color,
    wallHighlight: Color,
    pelletPulse: Float
) {
    val wallStroke = (minOf(cellW, cellH) * 0.22f).coerceAtLeast(1.8f)

    for (r in 0 until ClassicMaze.ROWS) {
        for (c in 0 until ClassicMaze.COLS) {
            val tile = grid[r][c]
            val left = c * cellW
            val top = r * cellH
            val cx = left + cellW / 2f
            val cy = top + cellH / 2f

            when (tile) {
                TileType.WALL -> {
                    val upWall = r > 0 && grid[r - 1][c] == TileType.WALL
                    val downWall = r < ClassicMaze.ROWS - 1 && grid[r + 1][c] == TileType.WALL
                    val leftWall = c > 0 && grid[r][c - 1] == TileType.WALL
                    val rightWall = c < ClassicMaze.COLS - 1 && grid[r][c + 1] == TileType.WALL

                    drawRect(
                        color = wallColor.copy(alpha = 0.22f),
                        topLeft = Offset(left + cellW * 0.06f, top + cellH * 0.06f),
                        size = Size(cellW * 0.88f, cellH * 0.88f)
                    )

                    if (!upWall) {
                        drawLine(
                            color = wallHighlight,
                            start = Offset(left + cellW * 0.08f, top + cellH * 0.16f),
                            end = Offset(left + cellW * 0.92f, top + cellH * 0.16f),
                            strokeWidth = wallStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    if (!downWall) {
                        drawLine(
                            color = wallHighlight,
                            start = Offset(left + cellW * 0.08f, top + cellH * 0.84f),
                            end = Offset(left + cellW * 0.92f, top + cellH * 0.84f),
                            strokeWidth = wallStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    if (!leftWall) {
                        drawLine(
                            color = wallHighlight,
                            start = Offset(left + cellW * 0.16f, top + cellH * 0.08f),
                            end = Offset(left + cellW * 0.16f, top + cellH * 0.92f),
                            strokeWidth = wallStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    if (!rightWall) {
                        drawLine(
                            color = wallHighlight,
                            start = Offset(left + cellW * 0.84f, top + cellH * 0.08f),
                            end = Offset(left + cellW * 0.84f, top + cellH * 0.92f),
                            strokeWidth = wallStroke,
                            cap = StrokeCap.Round
                        )
                    }
                }

                TileType.GHOST_GATE -> {
                    drawLine(
                        color = GhostGatePink,
                        start = Offset(left, cy),
                        end = Offset(left + cellW, cy),
                        strokeWidth = (cellH * 0.26f).coerceAtLeast(2f),
                        cap = StrokeCap.Butt
                    )
                }

                TileType.DOT -> {
                    val radius = minOf(cellW, cellH) * 0.14f
                    drawCircle(
                        color = PelletPeach,
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }

                TileType.POWER_PELLET -> {
                    val radius = minOf(cellW, cellH) * 0.36f * pelletPulse
                    drawCircle(
                        color = InkyCyan.copy(alpha = 0.26f),
                        radius = radius * 1.65f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = PowerPelletWhite,
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }

                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawPacMan(
    x: Float,
    y: Float,
    direction: Direction,
    mouthAngle: Float,
    cellW: Float,
    cellH: Float
) {
    val cx = (x + 0.5f) * cellW
    val cy = (y + 0.5f) * cellH
    val radius = minOf(cellW, cellH) * 0.58f

    val baseAngle = when (direction) {
        Direction.RIGHT, Direction.NONE -> 0f
        Direction.DOWN -> 90f
        Direction.LEFT -> 180f
        Direction.UP -> 270f
    }

    // Subtle neon halo behind Pac-Man
    drawCircle(
        color = PacYellow.copy(alpha = 0.16f),
        radius = radius * 1.38f,
        center = Offset(cx, cy)
    )

    drawArc(
        color = PacYellow,
        startAngle = baseAngle + mouthAngle,
        sweepAngle = 360f - mouthAngle * 2f,
        useCenter = true,
        topLeft = Offset(cx - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f)
    )
}

private fun DrawScope.drawDyingPacMan(
    x: Float,
    y: Float,
    progress: Float,
    cellW: Float,
    cellH: Float
) {
    val cx = (x + 0.5f) * cellW
    val cy = (y + 0.5f) * cellH
    val radius = minOf(cellW, cellH) * 0.58f * (1f - progress * 0.45f)
    val openAngle = (15f + progress * 165f).coerceAtMost(179f)
    val sweep = (360f - openAngle * 2f).coerceAtLeast(2f)

    if (progress < 0.96f) {
        drawArc(
            color = PacYellow.copy(alpha = (1f - progress).coerceIn(0f, 1f)),
            startAngle = 270f + openAngle,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f)
        )
    }
}

private fun DrawScope.drawGhost(
    ghost: GhostState,
    cellW: Float,
    cellH: Float,
    skirtPhase: Float
) {
    val cx = (ghost.x + 0.5f) * cellW
    val cy = (ghost.y + 0.5f) * cellH
    val r = minOf(cellW, cellH) * 0.56f

    val isFrightened = ghost.mode == GhostMode.FRIGHTENED
    val isEaten = ghost.mode == GhostMode.EATEN
    val flashingWhite = isFrightened && ghost.frightenedTimer <= 2.0f && ((ghost.frightenedTimer * 7f).toInt() % 2 == 0)

    val bodyColor = when {
        isFrightened && flashingWhite -> FrightenedFlashWhite
        isFrightened -> FrightenedBlue
        else -> ghostColorFor(ghost.type)
    }

    if (!isEaten) {
        drawCircle(
            color = bodyColor.copy(alpha = 0.16f),
            radius = r * 1.35f,
            center = Offset(cx, cy)
        )

        val left = cx - r
        val right = cx + r
        val top = cy - r
        val bottom = cy + r
        val waveAmp = r * 0.16f

        val path = Path().apply {
            moveTo(left, cy)
            arcTo(
                rect = Rect(left, top, right, top + r * 2f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(right, bottom - waveAmp)
            val segments = 3
            val segWidth = (right - left) / segments
            for (i in segments - 1 downTo 0) {
                val xEnd = left + i * segWidth
                val xMid = xEnd + segWidth * 0.5f
                val waveDir = if ((i % 2) == 0) 1f else -1f
                val yMid = bottom + sin(skirtPhase) * waveAmp * waveDir
                quadraticTo(xMid, yMid, xEnd, bottom - waveAmp * 0.5f)
            }
            close()
        }
        drawPath(path = path, color = bodyColor)
    }

    if (isFrightened) {
        val eyeColor = if (flashingWhite) BlinkyRed else FrightenedFlashWhite
        val eyeR = r * 0.16f
        drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx - r * 0.34f, cy - r * 0.16f))
        drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx + r * 0.34f, cy - r * 0.16f))

        val mouthPath = Path().apply {
            val yM = cy + r * 0.28f
            moveTo(cx - r * 0.52f, yM)
            lineTo(cx - r * 0.26f, yM - r * 0.12f)
            lineTo(cx, yM + r * 0.06f)
            lineTo(cx + r * 0.26f, yM - r * 0.12f)
            lineTo(cx + r * 0.52f, yM)
        }
        drawPath(path = mouthPath, color = eyeColor, style = Stroke(width = (r * 0.14f).coerceAtLeast(1.5f)))
    } else {
        val eyeRadiusX = r * 0.24f
        val eyeRadiusY = r * 0.30f
        val eyeOffsetY = cy - r * 0.16f
        val leftEyeCenter = Offset(cx - r * 0.34f, eyeOffsetY)
        val rightEyeCenter = Offset(cx + r * 0.34f, eyeOffsetY)

        drawOval(
            color = GhostEyeWhite,
            topLeft = Offset(leftEyeCenter.x - eyeRadiusX, leftEyeCenter.y - eyeRadiusY),
            size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
        )
        drawOval(
            color = GhostEyeWhite,
            topLeft = Offset(rightEyeCenter.x - eyeRadiusX, rightEyeCenter.y - eyeRadiusY),
            size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
        )

        val lookX = ghost.direction.dx * r * 0.10f
        val lookY = ghost.direction.dy * r * 0.12f
        val pupilR = r * 0.13f
        drawCircle(
            color = GhostPupilBlue,
            radius = pupilR,
            center = Offset(leftEyeCenter.x + lookX, leftEyeCenter.y + lookY)
        )
        drawCircle(
            color = GhostPupilBlue,
            radius = pupilR,
            center = Offset(rightEyeCenter.x + lookX, rightEyeCenter.y + lookY)
        )
    }
}

private fun DrawScope.drawBonusFruit(
    fruit: BonusFruitState,
    cellW: Float,
    cellH: Float
) {
    val cx = (fruit.x + 0.5f) * cellW
    val cy = (fruit.y + 0.5f) * cellH
    val r = minOf(cellW, cellH) * 0.52f
    drawFruitVector(fruitType = fruit.type, cx = cx, cy = cy, radius = r)
}

private fun DrawScope.drawFloatingScores(
    uiState: GameUiState,
    cellW: Float,
    cellH: Float,
    textMeasurer: TextMeasurer
) {
    uiState.floatingScores.forEach { fs ->
        val result = textMeasurer.measure(
            text = fs.text,
            style = TextStyle(
                fontFamily = ArcadePixelFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = InkyCyan
            )
        )
        val px = (fs.x + 0.5f) * cellW - result.size.width / 2f
        val py = (fs.y + 0.5f) * cellH - result.size.height / 2f - (1.2f - fs.remainingSeconds) * cellH * 0.8f
        drawText(
            textLayoutResult = result,
            topLeft = Offset(
                x = px.coerceIn(0f, (size.width - result.size.width).coerceAtLeast(0f)),
                y = py.coerceIn(0f, (size.height - result.size.height).coerceAtLeast(0f))
            )
        )
    }
}

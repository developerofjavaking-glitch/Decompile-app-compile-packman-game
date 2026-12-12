package com.example.games.flappy

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ArcadePreferencesRepository
import com.example.game.RetroSoundEngine
import com.example.ui.components.ArcadeGameTopBar
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.BonusGreenLeaf
import com.example.ui.theme.ClydeOrange
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlue
import com.example.ui.theme.PacYellow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

enum class FlappyPhase {
    READY,
    PLAYING,
    GAME_OVER
}

data class PipeObstacle(
    val x: Float,
    val gapCenterY: Float,
    val gapHalfHeight: Float,
    val passed: Boolean = false
)

data class FlappyUiState(
    val phase: FlappyPhase = FlappyPhase.READY,
    val birdY: Float = 0.45f,
    val birdVelocity: Float = 0f,
    val wingPhase: Float = 0f,
    val scrollOffset: Float = 0f,
    val pipes: List<PipeObstacle> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val soundEnabled: Boolean = true
)

class FlappyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val _uiState = MutableStateFlow(FlappyUiState())
    val uiState: StateFlow<FlappyUiState> = _uiState.asStateFlow()

    private var loopJob: Job? = null

    init {
        viewModelScope.launch {
            repository.hubScoresFlow.collect { scores ->
                _uiState.update { it.copy(bestScore = maxOf(it.bestScore, scores.flappyBest)) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.enabled = settings.soundEnabled
                _uiState.update { it.copy(soundEnabled = settings.soundEnabled) }
            }
        }
        startIdleBobbingLoop()
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun onTap() {
        val current = _uiState.value
        when (current.phase) {
            FlappyPhase.READY -> {
                _uiState.update {
                    it.copy(
                        phase = FlappyPhase.PLAYING,
                        birdVelocity = -0.58f,
                        pipes = listOf(spawnPipe(1.15f, 0), spawnPipe(1.75f, 0)),
                        score = 0
                    )
                }
                soundEngine.playJump()
            }
            FlappyPhase.PLAYING -> {
                _uiState.update { it.copy(birdVelocity = -0.58f) }
                soundEngine.playJump()
            }
            FlappyPhase.GAME_OVER -> Unit
        }
    }

    fun restart() {
        _uiState.update {
            FlappyUiState(
                phase = FlappyPhase.READY,
                bestScore = it.bestScore,
                soundEnabled = it.soundEnabled
            )
        }
    }

    private fun spawnPipe(x: Float, score: Int): PipeObstacle {
        val gapHalf = (0.145f - score * 0.0012f).coerceAtLeast(0.105f)
        val center = Random.nextFloat() * 0.44f + 0.24f
        return PipeObstacle(x = x, gapCenterY = center, gapHalfHeight = gapHalf)
    }

    private fun startIdleBobbingLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now

                val state = _uiState.value
                when (state.phase) {
                    FlappyPhase.READY -> {
                        val nextWing = state.wingPhase + dt * 10f
                        _uiState.update {
                            it.copy(
                                wingPhase = nextWing,
                                birdY = 0.44f + sin(nextWing * 0.6f) * 0.025f,
                                scrollOffset = (it.scrollOffset + dt * 0.35f) % 1f
                            )
                        }
                    }
                    FlappyPhase.PLAYING -> {
                        stepPlaying(state, dt)
                    }
                    FlappyPhase.GAME_OVER -> Unit
                }
                delay(16L)
            }
        }
    }

    private fun stepPlaying(state: FlappyUiState, dt: Float) {
        val gravity = 1.65f
        val nextVel = (state.birdVelocity + gravity * dt).coerceAtMost(1.1f)
        val nextY = state.birdY + nextVel * dt
        val scrollSpeed = (0.42f + state.score * 0.004f).coerceAtMost(0.68f)

        val birdX = 0.28f
        val birdRadius = 0.032f
        val pipeWidth = 0.11f
        val groundY = 0.88f

        var score = state.score
        val updatedPipes = mutableListOf<PipeObstacle>()
        var hit = nextY + birdRadius >= groundY || nextY - birdRadius <= 0.02f

        for (pipe in state.pipes) {
            val nx = pipe.x - scrollSpeed * dt
            var passed = pipe.passed
            if (!passed && nx + pipeWidth < birdX) {
                passed = true
                score++
                soundEngine.playPoint()
            }
            if (nx + pipeWidth > -0.15f) {
                updatedPipes.add(pipe.copy(x = nx, passed = passed))
            }
            // AABB vs circle check
            if (birdX + birdRadius > nx && birdX - birdRadius < nx + pipeWidth) {
                if (nextY - birdRadius < pipe.gapCenterY - pipe.gapHalfHeight ||
                    nextY + birdRadius > pipe.gapCenterY + pipe.gapHalfHeight
                ) {
                    hit = true
                }
            }
        }

        val rightmost = updatedPipes.maxOfOrNull { it.x } ?: 0.5f
        if (rightmost < 0.72f) {
            updatedPipes.add(spawnPipe(rightmost + 0.56f, score))
        }

        val best = maxOf(state.bestScore, score)
        if (best > state.bestScore) {
            viewModelScope.launch { repository.updateFlappyBestIfHigher(best) }
        }

        if (hit) {
            soundEngine.playCrash()
            _uiState.update {
                it.copy(
                    phase = FlappyPhase.GAME_OVER,
                    birdY = nextY.coerceIn(0.04f, groundY - birdRadius),
                    birdVelocity = nextVel,
                    pipes = updatedPipes,
                    score = score,
                    bestScore = best
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    birdY = nextY,
                    birdVelocity = nextVel,
                    wingPhase = it.wingPhase + dt * 16f,
                    scrollOffset = (it.scrollOffset + scrollSpeed * dt) % 1f,
                    pipes = updatedPipes,
                    score = score,
                    bestScore = best
                )
            }
        }
    }

    override fun onCleared() {
        loopJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }
}

@Composable
fun FlappyScreen(
    onBack: () -> Unit,
    viewModel: FlappyViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeBlack, ArcadeSurface, ArcadeBlack)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArcadeGameTopBar(
            title = stringResource(R.string.game_flappy_title),
            accentColor = BonusGreenLeaf,
            soundEnabled = uiState.soundEnabled,
            onBack = onBack,
            onToggleSound = viewModel::toggleSound
        )

        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 540.dp),
            shape = RoundedCornerShape(14.dp),
            color = ArcadeSurface,
            border = BorderStroke(1.dp, ArcadeBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.hud_score_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(uiState.score.toString().padStart(3, '0'), style = MaterialTheme.typography.titleLarge, color = PacYellow, modifier = Modifier.testTag("flappy_score"))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.hud_high_score_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(uiState.bestScore.toString().padStart(3, '0'), style = MaterialTheme.typography.titleLarge, color = InkyCyan)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, BonusGreenLeaf.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .testTag("flappy_canvas")
                .pointerInput(Unit) {
                    detectTapGestures { viewModel.onTap() }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Deep neon sky gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF050816), Color(0xFF0D1638), Color(0xFF080D20))
                    )
                )

                // Parallax skyline silhouettes
                val buildingW = size.width / 7f
                val skyShift = (uiState.scrollOffset * buildingW * 2f) % buildingW
                for (i in -1..8) {
                    val bx = i * buildingW - skyShift
                    val bh = size.height * (0.14f + ((i * 37) and 3) * 0.05f)
                    drawRect(
                        color = Color(0xFF141F48),
                        topLeft = Offset(bx, size.height * 0.88f - bh),
                        size = Size(buildingW * 0.85f, bh)
                    )
                }

                // Glowing pipes
                val pipeW = size.width * 0.11f
                for (pipe in uiState.pipes) {
                    val px = pipe.x * size.width
                    val topH = ((pipe.gapCenterY - pipe.gapHalfHeight) * size.height).coerceAtLeast(0f)
                    val botY = (pipe.gapCenterY + pipe.gapHalfHeight) * size.height
                    val botH = (size.height * 0.88f - botY).coerceAtLeast(0f)

                    // Top pipe
                    drawRoundRect(
                        color = MazeBlue,
                        topLeft = Offset(px, 0f),
                        size = Size(pipeW, topH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = InkyCyan,
                        topLeft = Offset(px - 4f, (topH - 18f).coerceAtLeast(0f)),
                        size = Size(pipeW + 8f, 18f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Bottom pipe
                    drawRoundRect(
                        color = MazeBlue,
                        topLeft = Offset(px, botY),
                        size = Size(pipeW, botH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = InkyCyan,
                        topLeft = Offset(px - 4f, botY),
                        size = Size(pipeW + 8f, 18f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                // Scrolling neon ground
                val groundTop = size.height * 0.88f
                drawRect(
                    color = Color(0xFF0A1228),
                    topLeft = Offset(0f, groundTop),
                    size = Size(size.width, size.height - groundTop)
                )
                drawLine(
                    color = BonusGreenLeaf,
                    start = Offset(0f, groundTop),
                    end = Offset(size.width, groundTop),
                    strokeWidth = 4f
                )
                val stripeW = size.width / 10f
                val groundShift = (uiState.scrollOffset * stripeW * 4f) % stripeW
                for (i in -1..11) {
                    val sx = i * stripeW - groundShift
                    drawLine(
                        color = BonusGreenLeaf.copy(alpha = 0.35f),
                        start = Offset(sx, groundTop + 8f),
                        end = Offset(sx - 18f, size.height),
                        strokeWidth = 3f
                    )
                }

                // Bird with pitch rotation + animated wing
                val bx = size.width * 0.28f
                val by = uiState.birdY * size.height
                val br = minOf(size.width, size.height) * 0.036f
                val pitch = (uiState.birdVelocity * 48f).coerceIn(-28f, 65f)

                rotate(degrees = pitch, pivot = Offset(bx, by)) {
                    drawCircle(color = PacYellow.copy(alpha = 0.22f), radius = br * 1.45f, center = Offset(bx, by))
                    drawCircle(color = PacYellow, radius = br, center = Offset(bx, by))
                    // Animated flapping wing
                    val wingOffset = sin(uiState.wingPhase) * br * 0.38f
                    drawOval(
                        color = Color(0xFFFFF59D),
                        topLeft = Offset(bx - br * 0.6f, by - br * 0.2f + wingOffset),
                        size = Size(br * 0.9f, br * 0.55f)
                    )
                    // Eye & beak
                    drawCircle(color = Color.White, radius = br * 0.3f, center = Offset(bx + br * 0.42f, by - br * 0.24f))
                    drawCircle(color = ArcadeBlack, radius = br * 0.14f, center = Offset(bx + br * 0.52f, by - br * 0.24f))
                    val beak = Path().apply {
                        moveTo(bx + br * 0.85f, by - br * 0.1f)
                        lineTo(bx + br * 1.48f, by + br * 0.15f)
                        lineTo(bx + br * 0.85f, by + br * 0.38f)
                        close()
                    }
                    drawPath(beak, color = ClydeOrange)
                }
            }

            if (uiState.phase == FlappyPhase.READY) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, PacYellow)
                ) {
                    Text(
                        text = stringResource(R.string.flappy_tap_to_start),
                        style = MaterialTheme.typography.labelLarge,
                        color = PacYellow,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }

            if (uiState.phase == FlappyPhase.GAME_OVER) {
                Surface(
                    modifier = Modifier.padding(24.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeSurface.copy(alpha = 0.95f),
                    border = BorderStroke(2.dp, BlinkyRed)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.state_game_over), style = MaterialTheme.typography.headlineMedium, color = BlinkyRed)
                        Text("${stringResource(R.string.hud_score_label)}: ${uiState.score}", style = MaterialTheme.typography.titleLarge, color = PacYellow)
                        Text("${stringResource(R.string.hud_high_score_label)}: ${uiState.bestScore}", style = MaterialTheme.typography.bodyMedium, color = InkyCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = viewModel::restart,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack),
                            modifier = Modifier.testTag("flappy_restart_button")
                        ) {
                            Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

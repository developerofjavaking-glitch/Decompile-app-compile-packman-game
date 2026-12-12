package com.example.games.runner

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.theme.ClydeOrange
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import com.example.ui.theme.PinkyPink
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

enum class RunnerPhase { READY, RUNNING, GAME_OVER }

enum class ObstacleKind { GROUND_SPIKE, GROUND_BLOCK, FLYING_DRONE }

data class RunnerObstacle(
    val x: Float,
    val kind: ObstacleKind,
    val width: Float,
    val height: Float,
    val bottomOffset: Float
)

data class RunnerCoin(
    val x: Float,
    val yOffsetFromGround: Float,
    val collected: Boolean = false
)

data class RunnerUiState(
    val phase: RunnerPhase = RunnerPhase.READY,
    val playerY: Float = 0f,
    val playerVelY: Float = 0f,
    val jumpsUsed: Int = 0,
    val slideTimer: Float = 0f,
    val runCycle: Float = 0f,
    val scrollOffset: Float = 0f,
    val obstacles: List<RunnerObstacle> = emptyList(),
    val coins: List<RunnerCoin> = emptyList(),
    val distanceScore: Int = 0,
    val bonusScore: Int = 0,
    val bestScore: Int = 0,
    val soundEnabled: Boolean = true
) {
    val totalScore: Int get() = distanceScore + bonusScore
}

class RunnerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val _uiState = MutableStateFlow(RunnerUiState())
    val uiState: StateFlow<RunnerUiState> = _uiState.asStateFlow()

    private var loopJob: Job? = null
    private var distanceAccum = 0f
    private var spawnCooldown = 0.8f

    init {
        viewModelScope.launch {
            repository.hubScoresFlow.collect { scores ->
                _uiState.update { it.copy(bestScore = maxOf(it.bestScore, scores.runnerBest)) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.enabled = settings.soundEnabled
                _uiState.update { it.copy(soundEnabled = settings.soundEnabled) }
            }
        }
        startLoop()
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun jump() {
        val state = _uiState.value
        if (state.phase == RunnerPhase.READY) {
            distanceAccum = 0f
            spawnCooldown = 0.7f
            _uiState.update {
                it.copy(
                    phase = RunnerPhase.RUNNING,
                    playerY = 0f,
                    playerVelY = 0.92f,
                    jumpsUsed = 1,
                    slideTimer = 0f,
                    obstacles = emptyList(),
                    coins = emptyList(),
                    distanceScore = 0,
                    bonusScore = 0
                )
            }
            soundEngine.playJump()
            return
        }
        if (state.phase == RunnerPhase.RUNNING && state.jumpsUsed < 2) {
            _uiState.update {
                it.copy(
                    playerVelY = if (it.jumpsUsed == 0) 0.94f else 0.84f,
                    jumpsUsed = it.jumpsUsed + 1,
                    slideTimer = 0f
                )
            }
            soundEngine.playJump()
        }
    }

    fun slide() {
        val state = _uiState.value
        if (state.phase != RunnerPhase.RUNNING) return
        _uiState.update {
            it.copy(
                slideTimer = 0.52f,
                playerVelY = if (it.playerY > 0f) -0.95f else it.playerVelY
            )
        }
    }

    fun restart() {
        distanceAccum = 0f
        spawnCooldown = 0.7f
        _uiState.update {
            RunnerUiState(
                phase = RunnerPhase.RUNNING,
                bestScore = it.bestScore,
                soundEnabled = it.soundEnabled
            )
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                val state = _uiState.value
                if (state.phase == RunnerPhase.RUNNING) {
                    stepRunning(state, dt)
                } else if (state.phase == RunnerPhase.READY) {
                    _uiState.update {
                        it.copy(
                            runCycle = it.runCycle + dt * 9f,
                            scrollOffset = (it.scrollOffset + dt * 0.28f) % 1f
                        )
                    }
                }
                delay(16L)
            }
        }
    }

    private fun stepRunning(state: RunnerUiState, dt: Float) {
        val speed = (0.58f + state.totalScore * 0.00025f).coerceAtMost(1.05f)
        val gravity = 2.65f
        var velY = state.playerVelY - gravity * dt
        var posY = state.playerY + velY * dt
        var jumpsUsed = state.jumpsUsed
        if (posY <= 0f) {
            posY = 0f
            velY = 0f
            jumpsUsed = 0
        }
        val slideTimer = (state.slideTimer - dt).coerceAtLeast(0f)

        distanceAccum += dt * 18f
        val distScore = distanceAccum.toInt()
        var bonus = state.bonusScore

        // Spawn obstacles & coins
        spawnCooldown -= dt
        val obstacles = state.obstacles.mapNotNull { obs ->
            val nx = obs.x - speed * dt
            if (nx + obs.width > -0.15f) obs.copy(x = nx) else null
        }.toMutableList()

        val coins = state.coins.mapNotNull { coin ->
            val nx = coin.x - speed * dt
            if (!coin.collected && nx > -0.1f) coin.copy(x = nx) else null
        }.toMutableList()

        if (spawnCooldown <= 0f) {
            val roll = Random.nextFloat()
            val obs = when {
                roll < 0.45f -> RunnerObstacle(1.1f, ObstacleKind.GROUND_SPIKE, 0.055f, 0.095f, 0f)
                roll < 0.75f -> RunnerObstacle(1.1f, ObstacleKind.GROUND_BLOCK, 0.065f, 0.13f, 0f)
                else -> RunnerObstacle(1.1f, ObstacleKind.FLYING_DRONE, 0.08f, 0.065f, 0.115f)
            }
            obstacles.add(obs)
            if (Random.nextFloat() < 0.7f) {
                val coinY = if (obs.kind == ObstacleKind.FLYING_DRONE) 0.045f else 0.19f
                coins.add(RunnerCoin(x = 1.13f, yOffsetFromGround = coinY))
            }
            spawnCooldown = (1.15f / speed).coerceIn(0.68f, 1.45f) + Random.nextFloat() * 0.4f
        }

        // Player hitbox (x centered around 0.22)
        val pLeft = 0.185f
        val pRight = 0.245f
        val pBottom = posY
        val pHeight = if (slideTimer > 0f && posY <= 0.02f) 0.075f else 0.145f
        val pTop = pBottom + pHeight

        // Coin pickup
        for (i in coins.indices) {
            val c = coins[i]
            if (!c.collected && c.x in (pLeft - 0.03f)..(pRight + 0.03f) &&
                c.yOffsetFromGround in (pBottom - 0.03f)..(pTop + 0.03f)
            ) {
                coins[i] = c.copy(collected = true)
                bonus += 25
                soundEngine.playPoint()
            }
        }

        // Obstacle collision
        val hit = obstacles.any { obs ->
            val oLeft = obs.x + 0.008f
            val oRight = obs.x + obs.width - 0.008f
            val oBottom = obs.bottomOffset
            val oTop = obs.bottomOffset + obs.height - 0.008f
            pRight > oLeft && pLeft < oRight && pTop > oBottom && pBottom < oTop
        }

        val total = distScore + bonus
        val best = maxOf(state.bestScore, total)
        if (best > state.bestScore) {
            viewModelScope.launch { repository.updateRunnerBestIfHigher(best) }
        }

        if (hit) {
            soundEngine.playCrash()
            _uiState.update {
                it.copy(
                    phase = RunnerPhase.GAME_OVER,
                    playerY = posY,
                    playerVelY = velY,
                    jumpsUsed = jumpsUsed,
                    slideTimer = slideTimer,
                    obstacles = obstacles,
                    coins = coins,
                    distanceScore = distScore,
                    bonusScore = bonus,
                    bestScore = best
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    playerY = posY,
                    playerVelY = velY,
                    jumpsUsed = jumpsUsed,
                    slideTimer = slideTimer,
                    runCycle = it.runCycle + dt * (14f * speed + 4f),
                    scrollOffset = (it.scrollOffset + speed * dt) % 1f,
                    obstacles = obstacles,
                    coins = coins,
                    distanceScore = distScore,
                    bonusScore = bonus,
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
fun RunnerScreen(
    onBack: () -> Unit,
    viewModel: RunnerViewModel = viewModel()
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
            title = stringResource(R.string.game_runner_title),
            accentColor = ClydeOrange,
            soundEnabled = uiState.soundEnabled,
            onBack = onBack,
            onToggleSound = viewModel::toggleSound
        )

        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            shape = RoundedCornerShape(14.dp),
            color = ArcadeSurface,
            border = BorderStroke(1.dp, ArcadeBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(stringResource(R.string.hud_score_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(uiState.totalScore.toString().padStart(4, '0'), style = MaterialTheme.typography.titleLarge, color = ClydeOrange, modifier = Modifier.testTag("runner_score"))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.hud_high_score_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(uiState.bestScore.toString().padStart(4, '0'), style = MaterialTheme.typography.titleLarge, color = InkyCyan)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, ClydeOrange.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .testTag("runner_canvas")
                .pointerInput(Unit) {
                    detectTapGestures { viewModel.jump() }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 16f) viewModel.slide() else if (dragAmount < -16f) viewModel.jump()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF050714), Color(0xFF10183A), Color(0xFF070A18))
                    )
                )

                val groundY = size.height * 0.78f
                val playHeight = size.height * 0.72f

                // Stars
                val starShift = uiState.scrollOffset * size.width
                for (i in 0..16) {
                    val sx = ((i * 97f - starShift * 0.35f) % size.width + size.width) % size.width
                    val sy = ((i * 53f) % (groundY * 0.7f)) + 16f
                    drawCircle(color = Color.White.copy(alpha = 0.45f), radius = 2.2f, center = Offset(sx, sy))
                }

                // Neon floor grid
                drawRect(color = Color(0xFF0B1126), topLeft = Offset(0f, groundY), size = Size(size.width, size.height - groundY))
                drawLine(color = ClydeOrange, start = Offset(0f, groundY), end = Offset(size.width, groundY), strokeWidth = 4f)
                val gridStep = size.width / 8f
                val gridShift = (uiState.scrollOffset * gridStep * 3f) % gridStep
                for (i in -1..9) {
                    val gx = i * gridStep - gridShift
                    drawLine(
                        color = MazeBlueGlow.copy(alpha = 0.35f),
                        start = Offset(gx, groundY),
                        end = Offset(gx - 30f, size.height),
                        strokeWidth = 2.5f
                    )
                }

                // Coins
                for (coin in uiState.coins) {
                    if (!coin.collected) {
                        val cx = coin.x * size.width
                        val cy = groundY - coin.yOffsetFromGround * playHeight
                        val cr = minOf(size.width, size.height) * 0.025f
                        drawCircle(color = PacYellow.copy(alpha = 0.25f), radius = cr * 1.5f, center = Offset(cx, cy))
                        drawCircle(color = PacYellow, radius = cr, center = Offset(cx, cy))
                    }
                }

                // Obstacles
                for (obs in uiState.obstacles) {
                    val ox = obs.x * size.width
                    val ow = obs.width * size.width
                    val oh = obs.height * playHeight
                    val ob = groundY - obs.bottomOffset * playHeight
                    val ot = ob - oh
                    when (obs.kind) {
                        ObstacleKind.GROUND_SPIKE -> {
                            val spikePath = Path().apply {
                                moveTo(ox, ob)
                                lineTo(ox + ow / 2f, ot)
                                lineTo(ox + ow, ob)
                                close()
                            }
                            drawPath(spikePath, color = BlinkyRed)
                        }
                        ObstacleKind.GROUND_BLOCK -> {
                            drawRoundRect(
                                color = BlinkyRed,
                                topLeft = Offset(ox, ot),
                                size = Size(ow, oh),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                        ObstacleKind.FLYING_DRONE -> {
                            drawRoundRect(
                                color = PinkyPink,
                                topLeft = Offset(ox, ot),
                                size = Size(ow, oh),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            drawCircle(
                                color = BlinkyRed,
                                radius = oh * 0.25f,
                                center = Offset(ox + ow * 0.25f, ot + oh / 2f)
                            )
                        }
                    }
                }

                // Cyber Runner Character
                val px = size.width * 0.215f
                val pw = size.width * 0.055f
                val isSliding = uiState.slideTimer > 0f && uiState.playerY <= 0.02f
                val ph = (if (isSliding) 0.075f else 0.145f) * playHeight
                val pb = groundY - uiState.playerY * playHeight
                val pt = pb - ph

                drawRoundRect(
                    color = InkyCyan,
                    topLeft = Offset(px - pw / 2f, pt + ph * 0.26f),
                    size = Size(pw, ph * 0.56f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawCircle(
                    color = PacYellow,
                    radius = pw * 0.42f,
                    center = Offset(px + if (isSliding) pw * 0.15f else 0f, pt + ph * 0.18f)
                )
                val legSwing = if (uiState.playerY > 0.01f) 8f else sin(uiState.runCycle) * 12f
                drawLine(
                    color = InkyCyan,
                    start = Offset(px - pw * 0.2f, pt + ph * 0.8f),
                    end = Offset(px - pw * 0.2f - legSwing, pb),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = InkyCyan,
                    start = Offset(px + pw * 0.2f, pt + ph * 0.8f),
                    end = Offset(px + pw * 0.2f + legSwing, pb),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
            }

            if (uiState.phase == RunnerPhase.READY) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, ClydeOrange)
                ) {
                    Text(
                        text = stringResource(R.string.runner_tap_to_start),
                        style = MaterialTheme.typography.labelLarge,
                        color = ClydeOrange,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            if (uiState.phase == RunnerPhase.GAME_OVER) {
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
                        Text("${stringResource(R.string.hud_score_label)}: ${uiState.totalScore}", style = MaterialTheme.typography.titleLarge, color = PacYellow)
                        Text("${stringResource(R.string.hud_high_score_label)}: ${uiState.bestScore}", style = MaterialTheme.typography.bodyMedium, color = InkyCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = viewModel::restart,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack),
                            modifier = Modifier.testTag("runner_restart_button")
                        ) {
                            Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Dedicated Jump & Slide Arcade Buttons
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = viewModel::slide,
                modifier = Modifier.weight(1f).height(54.dp).testTag("runner_slide_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, InkyCyan)
            ) {
                Text(stringResource(R.string.runner_slide), style = MaterialTheme.typography.labelLarge, color = InkyCyan)
            }
            Button(
                onClick = viewModel::jump,
                modifier = Modifier.weight(1f).height(54.dp).testTag("runner_jump_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClydeOrange, contentColor = ArcadeBlack)
            ) {
                Text(stringResource(R.string.runner_tap_jump), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

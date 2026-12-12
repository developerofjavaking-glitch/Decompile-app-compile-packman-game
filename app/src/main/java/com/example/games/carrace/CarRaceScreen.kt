package com.example.games.carrace

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class RacePhase { READY, RACING, CRASHED }

data class TrafficCar(
    val lane: Int,
    val y: Float,
    val colorIndex: Int,
    val passed: Boolean = false
)

data class RoadCoin(
    val lane: Int,
    val y: Float,
    val collected: Boolean = false
)

data class CarRaceUiState(
    val phase: RacePhase = RacePhase.READY,
    val targetLane: Int = 1,
    val visualLaneX: Float = 1f,
    val roadOffset: Float = 0f,
    val exhaustPhase: Float = 0f,
    val traffic: List<TrafficCar> = emptyList(),
    val coins: List<RoadCoin> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val speedKmh: Int = 140,
    val soundEnabled: Boolean = true
)

class CarRaceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val _uiState = MutableStateFlow(CarRaceUiState())
    val uiState: StateFlow<CarRaceUiState> = _uiState.asStateFlow()

    private var loopJob: Job? = null
    private var spawnTimer = 0.6f
    private var distanceScore = 0f
    private var bonusPoints = 0

    init {
        viewModelScope.launch {
            repository.hubScoresFlow.collect { scores ->
                _uiState.update { it.copy(bestScore = maxOf(it.bestScore, scores.carRaceBest)) }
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

    fun steerLeft() {
        val current = _uiState.value
        if (current.phase == RacePhase.READY) {
            startRace(targetLane = 0)
            return
        }
        if (current.phase == RacePhase.RACING && current.targetLane > 0) {
            _uiState.update { it.copy(targetLane = it.targetLane - 1) }
            soundEngine.playClick()
        }
    }

    fun steerRight() {
        val current = _uiState.value
        if (current.phase == RacePhase.READY) {
            startRace(targetLane = 2)
            return
        }
        if (current.phase == RacePhase.RACING && current.targetLane < 2) {
            _uiState.update { it.copy(targetLane = it.targetLane + 1) }
            soundEngine.playClick()
        }
    }

    fun restart() {
        startRace(targetLane = 1)
    }

    private fun startRace(targetLane: Int) {
        spawnTimer = 0.5f
        distanceScore = 0f
        bonusPoints = 0
        _uiState.update {
            CarRaceUiState(
                phase = RacePhase.RACING,
                targetLane = targetLane,
                visualLaneX = targetLane.toFloat(),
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
                when (state.phase) {
                    RacePhase.READY -> {
                        _uiState.update {
                            it.copy(
                                roadOffset = (it.roadOffset + dt * 0.7f) % 1f,
                                exhaustPhase = it.exhaustPhase + dt * 20f
                            )
                        }
                    }
                    RacePhase.RACING -> stepRace(state, dt)
                    RacePhase.CRASHED -> Unit
                }
                delay(16L)
            }
        }
    }

    private fun stepRace(state: CarRaceUiState, dt: Float) {
        val speedFactor = (0.55f + state.score * 0.00035f).coerceAtMost(1.18f)
        val speedKmh = (140 + (speedFactor * 160).toInt()).coerceAtMost(320)
        val visualX = state.visualLaneX + (state.targetLane - state.visualLaneX) * (dt * 14f).coerceAtMost(1f)

        distanceScore += dt * 15f * speedFactor
        var framePoints = 0

        spawnTimer -= dt
        val traffic = state.traffic.mapNotNull { car ->
            val ny = car.y + speedFactor * dt
            var passed = car.passed
            if (!passed && ny > 0.88f) {
                passed = true
                framePoints += 20
            }
            if (ny < 1.2f) car.copy(y = ny, passed = passed) else null
        }.toMutableList()

        val coins = state.coins.mapNotNull { coin ->
            val ny = coin.y + speedFactor * dt
            if (!coin.collected && ny < 1.1f) coin.copy(y = ny) else null
        }.toMutableList()

        if (spawnTimer <= 0f) {
            val lane = Random.nextInt(3)
            val colorIdx = Random.nextInt(3)
            traffic.add(TrafficCar(lane = lane, y = -0.15f, colorIndex = colorIdx))
            if (Random.nextFloat() < 0.65f) {
                val coinLane = (lane + Random.nextInt(1, 3)) % 3
                coins.add(RoadCoin(lane = coinLane, y = -0.15f))
            }
            spawnTimer = (0.85f / speedFactor).coerceIn(0.45f, 1.0f)
        }

        val playerY = 0.79f
        val hit = traffic.any { car ->
            abs(car.lane - visualX) < 0.56f && abs(car.y - playerY) < 0.115f
        }

        for (i in coins.indices) {
            val c = coins[i]
            if (!c.collected && abs(c.lane - visualX) < 0.55f && abs(c.y - playerY) < 0.09f) {
                coins[i] = c.copy(collected = true)
                framePoints += 50
                soundEngine.playPoint()
            }
        }

        bonusPoints += framePoints
        val totalScore = distanceScore.toInt() + bonusPoints
        val best = maxOf(state.bestScore, totalScore)
        if (best > state.bestScore) {
            viewModelScope.launch { repository.updateCarRaceBestIfHigher(best) }
        }

        if (hit) {
            soundEngine.playCrash()
            _uiState.update {
                it.copy(
                    phase = RacePhase.CRASHED,
                    visualLaneX = visualX,
                    traffic = traffic,
                    coins = coins,
                    score = totalScore,
                    bestScore = best,
                    speedKmh = speedKmh
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    visualLaneX = visualX,
                    roadOffset = (it.roadOffset + speedFactor * dt * 2.2f) % 1f,
                    exhaustPhase = it.exhaustPhase + dt * 24f,
                    traffic = traffic,
                    coins = coins,
                    score = totalScore,
                    bestScore = best,
                    speedKmh = speedKmh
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
fun CarRaceScreen(
    onBack: () -> Unit,
    viewModel: CarRaceViewModel = viewModel()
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
            title = stringResource(R.string.game_carrace_title),
            accentColor = BlinkyRed,
            soundEnabled = uiState.soundEnabled,
            onBack = onBack,
            onToggleSound = viewModel::toggleSound
        )

        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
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
                    Text(uiState.score.toString().padStart(4, '0'), style = MaterialTheme.typography.titleLarge, color = PacYellow, modifier = Modifier.testTag("carrace_score"))
                }
                Text("${uiState.speedKmh} KM/H", style = MaterialTheme.typography.labelLarge, color = BonusGreenLeaf)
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
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, BlinkyRed.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .testTag("carrace_canvas")
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (offset.x < size.width / 2f) viewModel.steerLeft() else viewModel.steerRight()
                    }
                }
                .pointerInput(Unit) {
                    var dragAccum = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                            if (dragAccum > 35f) {
                                viewModel.steerRight()
                                dragAccum = 0f
                            } else if (dragAccum < -35f) {
                                viewModel.steerLeft()
                                dragAccum = 0f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Dark roadside shoulders
                drawRect(color = Color(0xFF050814))

                val roadLeft = size.width * 0.14f
                val roadWidth = size.width * 0.72f
                val roadRight = roadLeft + roadWidth
                val laneWidth = roadWidth / 3f

                drawRect(
                    color = Color(0xFF0D142E),
                    topLeft = Offset(roadLeft, 0f),
                    size = Size(roadWidth, size.height)
                )
                drawLine(color = MazeBlueGlow, start = Offset(roadLeft, 0f), end = Offset(roadLeft, size.height), strokeWidth = 5f)
                drawLine(color = MazeBlueGlow, start = Offset(roadRight, 0f), end = Offset(roadRight, size.height), strokeWidth = 5f)

                // Dashed lane dividers
                val dashUnit = size.height / 7f
                val dashShift = (uiState.roadOffset * dashUnit) % dashUnit
                for (laneSep in 1..2) {
                    val lx = roadLeft + laneSep * laneWidth
                    for (i in -1..7) {
                        val dy = i * dashUnit + dashShift
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(lx, dy),
                            end = Offset(lx, dy + dashUnit * 0.52f),
                            strokeWidth = 4f
                        )
                    }
                }

                // Coins
                for (coin in uiState.coins) {
                    if (!coin.collected) {
                        val cx = roadLeft + (coin.lane + 0.5f) * laneWidth
                        val cy = coin.y * size.height
                        val cr = laneWidth * 0.18f
                        drawCircle(color = PacYellow.copy(alpha = 0.28f), radius = cr * 1.5f, center = Offset(cx, cy))
                        drawCircle(color = PacYellow, radius = cr, center = Offset(cx, cy))
                    }
                }

                val carW = laneWidth * 0.56f
                val carH = size.height * 0.12f

                // Traffic Cars
                val trafficColors = listOf(BlinkyRed, PinkyPink, ClydeOrange)
                for (car in uiState.traffic) {
                    val cx = roadLeft + (car.lane + 0.5f) * laneWidth
                    val cy = car.y * size.height
                    val bodyCol = trafficColors[car.colorIndex % trafficColors.size]
                    drawRoundRect(
                        color = bodyCol,
                        topLeft = Offset(cx - carW / 2f, cy - carH / 2f),
                        size = Size(carW, carH),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = ArcadeBlack.copy(alpha = 0.7f),
                        topLeft = Offset(cx - carW * 0.34f, cy - carH * 0.25f),
                        size = Size(carW * 0.68f, carH * 0.32f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                // Player Supercar with steering tilt + animated exhaust flame
                val px = roadLeft + (uiState.visualLaneX + 0.5f) * laneWidth
                val py = 0.79f * size.height
                val tilt = (uiState.targetLane - uiState.visualLaneX) * 14f

                rotate(degrees = tilt, pivot = Offset(px, py)) {
                    // Exhaust flame
                    val flameLen = carH * (0.26f + 0.12f * sin(uiState.exhaustPhase))
                    val flame = Path().apply {
                        moveTo(px - carW * 0.18f, py + carH / 2f)
                        lineTo(px, py + carH / 2f + flameLen)
                        lineTo(px + carW * 0.18f, py + carH / 2f)
                        close()
                    }
                    drawPath(flame, color = ClydeOrange)

                    // Headlights
                    drawCircle(color = PacYellow.copy(alpha = 0.18f), radius = carW * 0.6f, center = Offset(px, py - carH * 0.65f))

                    // Car chassis
                    drawRoundRect(
                        color = PacYellow,
                        topLeft = Offset(px - carW / 2f, py - carH / 2f),
                        size = Size(carW, carH),
                        cornerRadius = CornerRadius(16f, 16f)
                    )
                    // Windshield
                    drawRoundRect(
                        color = InkyCyan,
                        topLeft = Offset(px - carW * 0.34f, py - carH * 0.22f),
                        size = Size(carW * 0.68f, carH * 0.30f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            if (uiState.phase == RacePhase.READY) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcadeBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, PacYellow)
                ) {
                    Text(
                        text = stringResource(R.string.carrace_tap_to_start),
                        style = MaterialTheme.typography.labelLarge,
                        color = PacYellow,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            if (uiState.phase == RacePhase.CRASHED) {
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
                            modifier = Modifier.testTag("carrace_restart_button")
                        ) {
                            Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Ergonomic Steer Left / Right Buttons
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = viewModel::steerLeft,
                modifier = Modifier.weight(1f).height(54.dp).testTag("carrace_left_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeSurface, contentColor = InkyCyan),
                border = BorderStroke(1.5.dp, InkyCyan)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.carrace_left))
                Spacer(modifier = Modifier.width(6.dp))
                Text("LEFT", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = viewModel::steerRight,
                modifier = Modifier.weight(1f).height(54.dp).testTag("carrace_right_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeSurface, contentColor = PacYellow),
                border = BorderStroke(1.5.dp, PacYellow)
            ) {
                Text("RIGHT", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.carrace_right))
            }
        }
    }
}

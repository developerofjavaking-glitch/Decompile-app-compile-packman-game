package com.example.games.tictactoe

import android.app.Application
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Mark { X, O }

enum class TicTacToeOutcome { ONGOING, X_WINS, O_WINS, DRAW }

data class TicTacToeUiState(
    val board: List<Mark?> = List(9) { null },
    val turn: Mark = Mark.X,
    val outcome: TicTacToeOutcome = TicTacToeOutcome.ONGOING,
    val winningLine: List<Int>? = null,
    val vsAi: Boolean = true,
    val xWins: Int = 0,
    val oWins: Int = 0,
    val draws: Int = 0,
    val soundEnabled: Boolean = true
)

class TicTacToeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val _uiState = MutableStateFlow(TicTacToeUiState())
    val uiState: StateFlow<TicTacToeUiState> = _uiState.asStateFlow()

    private val winLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.enabled = settings.soundEnabled
                _uiState.update { it.copy(soundEnabled = settings.soundEnabled) }
            }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun setVsAi(enabled: Boolean) {
        if (_uiState.value.vsAi == enabled) return
        _uiState.update {
            TicTacToeUiState(vsAi = enabled, soundEnabled = it.soundEnabled)
        }
    }

    fun onCellTap(index: Int) {
        val state = _uiState.value
        if (state.outcome != TicTacToeOutcome.ONGOING) return
        if (state.board[index] != null) return
        if (state.vsAi && state.turn == Mark.O) return

        applyMove(index, state.turn)

        val afterPlayer = _uiState.value
        if (afterPlayer.vsAi && afterPlayer.outcome == TicTacToeOutcome.ONGOING && afterPlayer.turn == Mark.O) {
            viewModelScope.launch {
                delay(240L)
                val current = _uiState.value
                if (current.outcome == TicTacToeOutcome.ONGOING && current.turn == Mark.O) {
                    val bestIdx = bestAiMove(current.board)
                    if (bestIdx != -1) applyMove(bestIdx, Mark.O)
                }
            }
        }
    }

    fun newRound() {
        _uiState.update {
            it.copy(
                board = List(9) { null },
                turn = Mark.X,
                outcome = TicTacToeOutcome.ONGOING,
                winningLine = null
            )
        }
    }

    private fun applyMove(index: Int, mark: Mark) {
        val state = _uiState.value
        val nextBoard = state.board.toMutableList()
        nextBoard[index] = mark

        val winLine = findWinLine(nextBoard, mark)
        val outcome = when {
            winLine != null -> if (mark == Mark.X) TicTacToeOutcome.X_WINS else TicTacToeOutcome.O_WINS
            nextBoard.none { it == null } -> TicTacToeOutcome.DRAW
            else -> TicTacToeOutcome.ONGOING
        }

        when (outcome) {
            TicTacToeOutcome.X_WINS -> {
                soundEngine.playWin()
                viewModelScope.launch { repository.incrementTicTacToeWins() }
            }
            TicTacToeOutcome.O_WINS -> soundEngine.playCrash()
            TicTacToeOutcome.DRAW -> soundEngine.playClick()
            TicTacToeOutcome.ONGOING -> soundEngine.playClick()
        }

        _uiState.update {
            it.copy(
                board = nextBoard,
                turn = if (mark == Mark.X) Mark.O else Mark.X,
                outcome = outcome,
                winningLine = winLine,
                xWins = it.xWins + if (outcome == TicTacToeOutcome.X_WINS) 1 else 0,
                oWins = it.oWins + if (outcome == TicTacToeOutcome.O_WINS) 1 else 0,
                draws = it.draws + if (outcome == TicTacToeOutcome.DRAW) 1 else 0
            )
        }
    }

    private fun findWinLine(board: List<Mark?>, mark: Mark): List<Int>? =
        winLines.firstOrNull { line -> line.all { board[it] == mark } }

    private fun bestAiMove(board: List<Mark?>): Int {
        var bestScore = Int.MIN_VALUE
        var move = -1
        for (i in 0..8) {
            if (board[i] == null) {
                val copy = board.toMutableList()
                copy[i] = Mark.O
                val score = minimax(copy, depth = 0, isMaximizingO = false)
                if (score > bestScore) {
                    bestScore = score
                    move = i
                }
            }
        }
        return move
    }

    private fun minimax(board: MutableList<Mark?>, depth: Int, isMaximizingO: Boolean): Int {
        if (findWinLine(board, Mark.O) != null) return 10 - depth
        if (findWinLine(board, Mark.X) != null) return depth - 10
        if (board.none { it == null }) return 0

        return if (isMaximizingO) {
            var best = Int.MIN_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = Mark.O
                    best = maxOf(best, minimax(board, depth + 1, false))
                    board[i] = null
                }
            }
            best
        } else {
            var best = Int.MAX_VALUE
            for (i in 0..8) {
                if (board[i] == null) {
                    board[i] = Mark.X
                    best = minOf(best, minimax(board, depth + 1, true))
                    board[i] = null
                }
            }
            best
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}

@Composable
fun TicTacToeScreen(
    onBack: () -> Unit,
    viewModel: TicTacToeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val slashProgress = remember { Animatable(0f) }

    LaunchedEffect(uiState.winningLine) {
        if (uiState.winningLine != null) {
            slashProgress.snapTo(0f)
            slashProgress.animateTo(1f, animationSpec = tween(320))
        } else {
            slashProgress.snapTo(0f)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeBlack, ArcadeSurface, ArcadeBlack)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArcadeGameTopBar(
            title = stringResource(R.string.game_tictactoe_title),
            accentColor = InkyCyan,
            soundEnabled = uiState.soundEnabled,
            onBack = onBack,
            onToggleSound = viewModel::toggleSound
        )

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = uiState.vsAi,
                onClick = { viewModel.setVsAi(true) },
                label = { Text(stringResource(R.string.mode_vs_ai)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = InkyCyan, selectedLabelColor = ArcadeBlack),
                modifier = Modifier.testTag("ttt_mode_ai")
            )
            FilterChip(
                selected = !uiState.vsAi,
                onClick = { viewModel.setVsAi(false) },
                label = { Text(stringResource(R.string.mode_two_player)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PacYellow, selectedLabelColor = ArcadeBlack),
                modifier = Modifier.testTag("ttt_mode_2p")
            )
        }

        // Scoreboard
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScorePill("X", uiState.xWins, PacYellow, Modifier.weight(1f))
            ScorePill("DRAW", uiState.draws, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            ScorePill("O", uiState.oWins, InkyCyan, Modifier.weight(1f))
        }

        val statusText = when (uiState.outcome) {
            TicTacToeOutcome.X_WINS -> stringResource(R.string.tictactoe_x_wins)
            TicTacToeOutcome.O_WINS -> stringResource(R.string.tictactoe_o_wins)
            TicTacToeOutcome.DRAW -> stringResource(R.string.tictactoe_draw)
            TicTacToeOutcome.ONGOING -> if (uiState.turn == Mark.X) stringResource(R.string.tictactoe_x_turn) else stringResource(R.string.tictactoe_o_turn)
        }
        val statusColor = when (uiState.outcome) {
            TicTacToeOutcome.X_WINS -> PacYellow
            TicTacToeOutcome.O_WINS -> InkyCyan
            TicTacToeOutcome.DRAW -> MaterialTheme.colorScheme.onSurfaceVariant
            TicTacToeOutcome.ONGOING -> if (uiState.turn == Mark.X) PacYellow else InkyCyan
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleLarge,
            color = statusColor,
            modifier = Modifier.testTag("ttt_status_text")
        )

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val gridSize = minOf(maxWidth, maxHeight, 380.dp)
            Box(
                modifier = Modifier
                    .size(gridSize)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArcadeSurface)
                    .border(2.dp, MazeBlueGlow, RoundedCornerShape(20.dp))
                    .padding(12.dp)
                    .testTag("ttt_board")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (r in 0..2) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (c in 0..2) {
                                val idx = r * 3 + c
                                val mark = uiState.board[idx]
                                val isWinningCell = uiState.winningLine?.contains(idx) == true
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isWinningCell) ArcadeSurfaceElevated else ArcadeBlack)
                                        .border(
                                            width = if (isWinningCell) 2.dp else 1.dp,
                                            color = if (isWinningCell) BlinkyRed else ArcadeBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .testTag("ttt_cell_$idx")
                                        .clickable { viewModel.onCellTap(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (mark != null) {
                                        AnimatedMarkCanvas(mark = mark)
                                    }
                                }
                            }
                        }
                    }
                }

                uiState.winningLine?.let { line ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellSpan = size.width / 3f
                        val startIdx = line.first()
                        val endIdx = line.last()
                        val sx = (startIdx % 3) * cellSpan + cellSpan / 2f
                        val sy = (startIdx / 3) * cellSpan + cellSpan / 2f
                        val ex = (endIdx % 3) * cellSpan + cellSpan / 2f
                        val ey = (endIdx / 3) * cellSpan + cellSpan / 2f
                        val curX = sx + (ex - sx) * slashProgress.value
                        val curY = sy + (ey - sy) * slashProgress.value
                        drawLine(
                            color = BlinkyRed,
                            start = Offset(sx, sy),
                            end = Offset(curX, curY),
                            strokeWidth = 14f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        Button(
            onClick = viewModel::newRound,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .height(50.dp)
                .testTag("ttt_new_round_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack)
        ) {
            Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun AnimatedMarkCanvas(mark: Mark) {
    val progress = remember(mark) { Animatable(0f) }
    LaunchedEffect(mark) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(220))
    }
    Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
        val stroke = Stroke(width = 14f, cap = StrokeCap.Round)
        val p = progress.value
        if (mark == Mark.X) {
            val p1 = (p * 2f).coerceIn(0f, 1f)
            val p2 = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
            drawLine(
                color = PacYellow,
                start = Offset(0f, 0f),
                end = Offset(size.width * p1, size.height * p1),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            if (p2 > 0f) {
                drawLine(
                    color = PacYellow,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width * (1f - p2), size.height * p2),
                    strokeWidth = 14f,
                    cap = StrokeCap.Round
                )
            }
        } else {
            drawArc(
                color = InkyCyan,
                startAngle = -90f,
                sweepAngle = 360f * p,
                useCenter = false,
                style = stroke
            )
        }
    }
}

@Composable
private fun ScorePill(
    label: String,
    value: Int,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
            Text(value.toString(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

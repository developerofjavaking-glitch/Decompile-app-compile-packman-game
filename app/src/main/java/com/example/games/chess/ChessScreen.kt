package com.example.games.chess

import android.app.Application
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.BonusGreenLeaf
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChessUiState(
    val game: ChessGameState = ChessEngine.initialState(),
    val selectedSquare: ChessPos? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: Pair<ChessPos, ChessPos>? = null,
    val vsAi: Boolean = true,
    val aiThinking: Boolean = false,
    val soundEnabled: Boolean = true,
    val canUndo: Boolean = false
)

class ChessViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private val history = ArrayDeque<ChessGameState>()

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
        history.clear()
        _uiState.update {
            ChessUiState(
                vsAi = enabled,
                soundEnabled = it.soundEnabled
            )
        }
    }

    fun resetGame() {
        history.clear()
        _uiState.update {
            ChessUiState(
                vsAi = it.vsAi,
                soundEnabled = it.soundEnabled
            )
        }
    }

    fun undoMove() {
        val state = _uiState.value
        if (state.aiThinking || history.isEmpty()) return
        val steps = if (state.vsAi && state.game.turn == PieceColor.WHITE && history.size >= 2) 2 else 1
        var restored = state.game
        repeat(steps.coerceAtMost(history.size)) {
            restored = history.removeLast()
        }
        _uiState.update {
            it.copy(
                game = restored,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                canUndo = history.isNotEmpty()
            )
        }
    }

    fun onSquareTap(pos: ChessPos) {
        val state = _uiState.value
        if (state.aiThinking || state.game.outcome != ChessOutcome.ONGOING) return
        if (state.vsAi && state.game.turn == PieceColor.BLACK) return

        val matchingMoves = state.legalMovesForSelected.filter { it.to == pos }
        if (matchingMoves.isNotEmpty()) {
            if (matchingMoves.any { it.promotion != null }) {
                _uiState.update { it.copy(pendingPromotion = matchingMoves.first().from to pos) }
            } else {
                executeMove(matchingMoves.first())
            }
            return
        }

        val tappedPiece = state.game.board[pos.row][pos.col]
        if (tappedPiece != null && tappedPiece.color == state.game.turn) {
            val moves = ChessEngine.legalMovesForSquare(state.game, pos)
            _uiState.update {
                it.copy(selectedSquare = pos, legalMovesForSelected = moves)
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun choosePromotion(type: PieceType) {
        val state = _uiState.value
        val pending = state.pendingPromotion ?: return
        val move = state.legalMovesForSelected.firstOrNull {
            it.from == pending.first && it.to == pending.second && it.promotion == type
        } ?: return
        _uiState.update { it.copy(pendingPromotion = null) }
        executeMove(move)
    }

    fun dismissPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun executeMove(move: ChessMove) {
        val current = _uiState.value
        history.addLast(current.game)
        val nextGame = ChessEngine.applyMove(current.game, move)
        playMoveSound(nextGame)
        if (nextGame.outcome == ChessOutcome.WHITE_WINS) {
            viewModelScope.launch { repository.incrementChessWins() }
        }
        _uiState.update {
            it.copy(
                game = nextGame,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                canUndo = history.isNotEmpty()
            )
        }

        if (current.vsAi && nextGame.outcome == ChessOutcome.ONGOING && nextGame.turn == PieceColor.BLACK) {
            triggerAiMove(nextGame)
        }
    }

    private fun triggerAiMove(gameSnapshot: ChessGameState) {
        _uiState.update { it.copy(aiThinking = true) }
        viewModelScope.launch {
            val aiMove = withContext(Dispatchers.Default) {
                ChessEngine.chooseBestAiMove(gameSnapshot, depth = 2)
            }
            if (aiMove != null) {
                history.addLast(gameSnapshot)
                val afterAi = ChessEngine.applyMove(gameSnapshot, aiMove)
                playMoveSound(afterAi)
                _uiState.update {
                    it.copy(
                        game = afterAi,
                        aiThinking = false,
                        canUndo = history.isNotEmpty()
                    )
                }
            } else {
                _uiState.update { it.copy(aiThinking = false) }
            }
        }
    }

    private fun playMoveSound(game: ChessGameState) {
        when {
            game.outcome == ChessOutcome.WHITE_WINS || game.outcome == ChessOutcome.BLACK_WINS -> soundEngine.playWin()
            game.inCheck -> soundEngine.playCheck()
            else -> soundEngine.playClick()
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}

@Composable
fun ChessScreen(
    onBack: () -> Unit,
    viewModel: ChessViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val game = uiState.game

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
            title = stringResource(R.string.game_chess_title),
            accentColor = InkyCyan,
            soundEnabled = uiState.soundEnabled,
            onBack = onBack,
            onToggleSound = viewModel::toggleSound
        )

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.vsAi,
                    onClick = { viewModel.setVsAi(true) },
                    label = { Text(stringResource(R.string.mode_vs_ai)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = InkyCyan,
                        selectedLabelColor = ArcadeBlack
                    ),
                    modifier = Modifier.testTag("chess_mode_ai")
                )
                FilterChip(
                    selected = !uiState.vsAi,
                    onClick = { viewModel.setVsAi(false) },
                    label = { Text(stringResource(R.string.mode_two_player)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PacYellow,
                        selectedLabelColor = ArcadeBlack
                    ),
                    modifier = Modifier.testTag("chess_mode_2p")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = viewModel::undoMove,
                    enabled = uiState.canUndo && !uiState.aiThinking,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("chess_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.action_undo), modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = viewModel::resetGame,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("chess_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_restart), modifier = Modifier.size(18.dp))
                }
            }
        }

        // Status + Captured Pieces Banner
        val statusText = when {
            game.outcome == ChessOutcome.WHITE_WINS -> stringResource(R.string.chess_checkmate_white)
            game.outcome == ChessOutcome.BLACK_WINS -> stringResource(R.string.chess_checkmate_black)
            game.outcome == ChessOutcome.STALEMATE -> stringResource(R.string.chess_stalemate)
            game.outcome == ChessOutcome.INSUFFICIENT_MATERIAL -> stringResource(R.string.chess_draw_material)
            uiState.aiThinking -> stringResource(R.string.chess_ai_thinking)
            game.inCheck -> "${stringResource(R.string.chess_check)} • ${
                if (game.turn == PieceColor.WHITE) stringResource(R.string.chess_turn_white) else stringResource(R.string.chess_turn_black)
            }"
            game.turn == PieceColor.WHITE -> stringResource(R.string.chess_turn_white)
            else -> stringResource(R.string.chess_turn_black)
        }
        val statusColor = when {
            game.outcome != ChessOutcome.ONGOING -> PacYellow
            game.inCheck -> BlinkyRed
            else -> InkyCyan
        }

        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            shape = RoundedCornerShape(12.dp),
            color = ArcadeSurface,
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                    modifier = Modifier.testTag("chess_status_text")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = game.capturedByWhite.joinToString("") { it.type.symbolBlack }.ifEmpty { "—" },
                        color = InkyCyan,
                        fontSize = 15.sp
                    )
                    Text(
                        text = game.capturedByBlack.joinToString("") { it.type.symbolWhite }.ifEmpty { "—" },
                        color = PacYellow,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Responsive 8x8 Chess Board
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val boardSize = minOf(maxWidth, maxHeight, 520.dp)
            Surface(
                modifier = Modifier
                    .size(boardSize)
                    .aspectRatio(1f)
                    .testTag("chess_board"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, MazeBlueGlow),
                color = ArcadeBlack
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    for (r in 0..7) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0..7) {
                                val pos = ChessPos(r, c)
                                val piece = game.board[r][c]
                                val isLight = (r + c) % 2 == 0
                                val isSelected = uiState.selectedSquare == pos
                                val targetMove = uiState.legalMovesForSelected.firstOrNull { it.to == pos }
                                val isLastMoveSquare = game.lastMove?.from == pos || game.lastMove?.to == pos
                                val isCheckedKing = game.inCheck && piece?.type == PieceType.KING && piece.color == game.turn

                                val bg = when {
                                    isCheckedKing -> BlinkyRed.copy(alpha = 0.55f)
                                    isSelected -> InkyCyan.copy(alpha = 0.42f)
                                    isLastMoveSquare -> PacYellow.copy(alpha = 0.24f)
                                    isLight -> Color(0xFF1A254F)
                                    else -> Color(0xFF0C122B)
                                }

                                val scale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.12f else 1.0f,
                                    animationSpec = spring(),
                                    label = "piece_scale"
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(bg)
                                        .clickable { viewModel.onSquareTap(pos) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (targetMove != null) {
                                        if (piece != null || targetMove.isEnPassant) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize(0.84f)
                                                    .border(2.5.dp, BonusGreenLeaf, CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(BonusGreenLeaf.copy(alpha = 0.85f))
                                            )
                                        }
                                    }

                                    if (piece != null) {
                                        val glyph = if (piece.color == PieceColor.WHITE) {
                                            piece.type.symbolWhite
                                        } else {
                                            piece.type.symbolBlack
                                        }
                                        val pieceTint = if (piece.color == PieceColor.WHITE) {
                                            PacYellow
                                        } else {
                                            InkyCyan
                                        }
                                        Text(
                                            text = glyph,
                                            fontSize = (boardSize.value / 11.5f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = pieceTint,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.scale(scale)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (game.outcome != ChessOutcome.ONGOING) {
            Button(
                onClick = viewModel::resetGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .height(48.dp)
                    .testTag("chess_play_again_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack)
            ) {
                Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (uiState.pendingPromotion != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPromotion,
            containerColor = ArcadeSurface,
            title = {
                Text(
                    text = stringResource(R.string.chess_promote_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PacYellow
                )
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { pt ->
                        val isWhite = game.turn == PieceColor.WHITE
                        Surface(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.choosePromotion(pt) },
                            color = ArcadeSurfaceElevated,
                            border = BorderStroke(1.dp, InkyCyan)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isWhite) pt.symbolWhite else pt.symbolBlack,
                                    fontSize = 28.sp,
                                    color = if (isWhite) PacYellow else InkyCyan
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

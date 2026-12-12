package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.ClassicMaze
import com.example.game.ControlScheme
import com.example.game.FruitType
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.PacManViewModel
import com.example.ui.components.ArcadeDPad
import com.example.ui.components.ArcadeQuickDeck
import com.example.ui.components.ArcadeSettingsSheet
import com.example.ui.components.GameOverOverlayCard
import com.example.ui.components.MazeCanvas
import com.example.ui.components.PauseOverlayCard
import com.example.ui.components.TitleAttractOverlay
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.PacYellow

@Composable
fun PacManArcadeScreen(
    viewModel: PacManViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings || uiState.phase == GamePhase.PLAYING || uiState.phase == GamePhase.PAUSED) {
        when {
            showSettings -> showSettings = false
            uiState.phase == GamePhase.PLAYING -> viewModel.togglePause()
            uiState.phase == GamePhase.PAUSED -> viewModel.togglePause()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ArcadeBlack, ArcadeSurface, ArcadeBlack)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideLayout = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val mazeModifier = fitMazeModifier(maxWidth = maxWidth, maxHeight = maxHeight)
                    MazeWithOverlays(
                        uiState = uiState,
                        viewModel = viewModel,
                        mazeModifier = mazeModifier,
                        onOpenSettings = {
                            viewModel.pauseIfActive()
                            showSettings = true
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .widthIn(max = 360.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ArcadeScoreboardHeader(
                        uiState = uiState,
                        onToggleSound = viewModel::toggleSound,
                        onTogglePause = viewModel::togglePause,
                        onOpenSettings = {
                            viewModel.pauseIfActive()
                            showSettings = true
                        }
                    )

                    ArcadeQuickDeck(
                        phase = uiState.phase,
                        fastForward = uiState.settings.fastForward,
                        hasSavedState = uiState.hasSavedState,
                        onTogglePause = viewModel::togglePause,
                        onToggleFastForward = viewModel::toggleFastForward,
                        onSaveState = viewModel::saveGameState,
                        onLoadState = viewModel::loadGameState,
                        onOpenSettings = {
                            viewModel.pauseIfActive()
                            showSettings = true
                        }
                    )

                    if (uiState.settings.controlScheme == ControlScheme.DPAD_AND_SWIPE) {
                        ArcadeDPad(
                            dpadSize = uiState.settings.dpadSize,
                            activeDirection = uiState.pacman.direction,
                            onDirectionPress = viewModel::queueDirection
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeScoreboardHeader(
                    uiState = uiState,
                    onToggleSound = viewModel::toggleSound,
                    onTogglePause = viewModel::togglePause,
                    onOpenSettings = {
                        viewModel.pauseIfActive()
                        showSettings = true
                    }
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val mazeModifier = fitMazeModifier(maxWidth = maxWidth, maxHeight = maxHeight)
                    MazeWithOverlays(
                        uiState = uiState,
                        viewModel = viewModel,
                        mazeModifier = mazeModifier,
                        onOpenSettings = {
                            viewModel.pauseIfActive()
                            showSettings = true
                        }
                    )
                }

                ArcadeQuickDeck(
                    phase = uiState.phase,
                    fastForward = uiState.settings.fastForward,
                    hasSavedState = uiState.hasSavedState,
                    onTogglePause = viewModel::togglePause,
                    onToggleFastForward = viewModel::toggleFastForward,
                    onSaveState = viewModel::saveGameState,
                    onLoadState = viewModel::loadGameState,
                    onOpenSettings = {
                        viewModel.pauseIfActive()
                        showSettings = true
                    }
                )

                if (uiState.settings.controlScheme == ControlScheme.DPAD_AND_SWIPE) {
                    ArcadeDPad(
                        dpadSize = uiState.settings.dpadSize,
                        activeDirection = uiState.pacman.direction,
                        onDirectionPress = viewModel::queueDirection,
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                    )
                }
            }
        }

        uiState.statusBannerMessage?.let { banner ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
                shape = RoundedCornerShape(20.dp),
                color = ArcadeSurfaceElevated,
                border = BorderStroke(1.5.dp, InkyCyan)
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkyCyan,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (showSettings) {
        ArcadeSettingsSheet(
            settings = uiState.settings,
            onDismiss = { showSettings = false },
            onToggleSound = viewModel::toggleSound,
            onToggleVibration = viewModel::toggleVibration,
            onToggleFastForward = viewModel::toggleFastForward,
            onSelectControlScheme = viewModel::setControlScheme,
            onSelectDPadSize = viewModel::setDPadSize
        )
    }
}

private fun fitMazeModifier(
    maxWidth: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp
): Modifier {
    val mazeAspect = ClassicMaze.COLS.toFloat() / ClassicMaze.ROWS.toFloat()
    val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else mazeAspect
    return if (containerAspect > mazeAspect) {
        Modifier
            .fillMaxHeight()
            .aspectRatio(mazeAspect, matchHeightConstraintsFirst = true)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(mazeAspect, matchHeightConstraintsFirst = false)
    }
}

@Composable
private fun MazeWithOverlays(
    uiState: GameUiState,
    viewModel: PacManViewModel,
    mazeModifier: Modifier,
    onOpenSettings: () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        MazeCanvas(
            uiState = uiState,
            onSwipeDirection = viewModel::queueDirection,
            modifier = mazeModifier
        )

        if (uiState.phase == GamePhase.READY) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArcadeBlack.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, PacYellow)
            ) {
                Text(
                    text = stringResource(R.string.state_ready),
                    style = MaterialTheme.typography.titleLarge,
                    color = PacYellow,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        if (uiState.phase == GamePhase.LEVEL_CLEAR) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArcadeBlack.copy(alpha = 0.88f),
                border = BorderStroke(1.5.dp, InkyCyan)
            ) {
                Text(
                    text = stringResource(R.string.state_level_clear),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkyCyan,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.phase == GamePhase.TITLE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TitleAttractOverlay(
                highScore = uiState.highScore,
                hasSavedState = uiState.hasSavedState,
                onStartGame = viewModel::startNewGame,
                onLoadSaved = viewModel::loadGameState,
                onOpenSettings = onOpenSettings
            )
        }

        AnimatedVisibility(
            visible = uiState.phase == GamePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PauseOverlayCard(
                onResume = viewModel::togglePause,
                onSaveState = viewModel::saveGameState,
                onLoadState = viewModel::loadGameState,
                hasSavedState = uiState.hasSavedState,
                onRestart = viewModel::startNewGame,
                onOpenSettings = onOpenSettings
            )
        }

        AnimatedVisibility(
            visible = uiState.phase == GamePhase.GAME_OVER,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            GameOverOverlayCard(
                score = uiState.score,
                highScore = uiState.highScore,
                level = uiState.level,
                isNewHighScore = uiState.isNewHighScore,
                onPlayAgain = viewModel::startNewGame
            )
        }
    }
}

@Composable
private fun ArcadeScoreboardHeader(
    uiState: GameUiState,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.dp, ArcadeBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.hud_score_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = uiState.score.toString().padStart(5, '0'),
                        style = MaterialTheme.typography.titleLarge,
                        color = PacYellow,
                        modifier = Modifier.testTag("hud_score_text")
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.hud_high_score_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = uiState.highScore.toString().padStart(5, '0'),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkyCyan,
                        modifier = Modifier.testTag("hud_high_score_text")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("hud_sound_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(R.string.action_sound_toggle),
                            tint = if (uiState.settings.soundEnabled) PacYellow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.phase == GamePhase.PLAYING || uiState.phase == GamePhase.PAUSED) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("hud_pause_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.phase == GamePhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.action_pause),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("hud_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val livesDesc = "${stringResource(R.string.hud_lives_description)}: ${uiState.lives}"
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = livesDesc
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val livesShown = uiState.lives.coerceAtMost(5)
                    repeat(livesShown) {
                        MiniPacLifeIcon()
                    }
                }

                val fruitLabel = FruitType.forLevel(uiState.level).label.uppercase()
                Text(
                    text = "${stringResource(R.string.hud_level_label)} ${uiState.level}  •  $fruitLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniPacLifeIcon() {
    Canvas(modifier = Modifier.size(16.dp)) {
        drawArc(
            color = PacYellow,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = true,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height)
        )
    }
}

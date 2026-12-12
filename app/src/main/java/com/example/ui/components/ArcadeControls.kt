package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DPadSize
import com.example.game.Direction
import com.example.game.GamePhase
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import kotlin.math.abs

@Composable
fun ArcadeDPad(
    dpadSize: DPadSize,
    activeDirection: Direction,
    onDirectionPress: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonSize = when (dpadSize) {
        DPadSize.COMPACT -> 48.dp
        DPadSize.MEDIUM -> 54.dp
        DPadSize.LARGE -> 62.dp
    }
    val gap = when (dpadSize) {
        DPadSize.COMPACT -> 5.dp
        DPadSize.MEDIUM -> 7.dp
        DPadSize.LARGE -> 9.dp
    }
    val density = LocalDensity.current
    val slideThresholdPx = remember(density) { with(density) { 10.dp.toPx() } }

    // Sculpted circular joypad dock supporting both discrete button taps and continuous thumb-slide steering
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(ArcadeSurfaceElevated, ArcadeSurface)
                )
            )
            .border(1.5.dp, ArcadeBorder, RoundedCornerShape(28.dp))
            .padding(10.dp)
            .testTag("arcade_dpad")
            .pointerInput(slideThresholdPx) {
                var accumX = 0f
                var accumY = 0f
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                        if (abs(accumX) > slideThresholdPx || abs(accumY) > slideThresholdPx) {
                            val dir = if (abs(accumX) > abs(accumY)) {
                                if (accumX > 0) Direction.RIGHT else Direction.LEFT
                            } else {
                                if (accumY > 0) Direction.DOWN else Direction.UP
                            }
                            onDirectionPress(dir)
                            accumX = 0f
                            accumY = 0f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            DPadKeyButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.dpad_up),
                isHighlighted = activeDirection == Direction.UP,
                size = buttonSize,
                testTag = "dpad_up_button",
                onClick = { onDirectionPress(Direction.UP) }
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                @Suppress("DEPRECATION")
                DPadKeyButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.dpad_left),
                    isHighlighted = activeDirection == Direction.LEFT,
                    size = buttonSize,
                    testTag = "dpad_left_button",
                    onClick = { onDirectionPress(Direction.LEFT) }
                )

                Box(
                    modifier = Modifier
                        .size(buttonSize * 0.85f)
                        .clip(CircleShape)
                        .background(ArcadeSurface)
                        .border(1.5.dp, ArcadeBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(buttonSize * 0.32f)
                            .clip(CircleShape)
                            .background(PacYellow.copy(alpha = 0.9f))
                    )
                }

                @Suppress("DEPRECATION")
                DPadKeyButton(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.dpad_right),
                    isHighlighted = activeDirection == Direction.RIGHT,
                    size = buttonSize,
                    testTag = "dpad_right_button",
                    onClick = { onDirectionPress(Direction.RIGHT) }
                )
            }

            DPadKeyButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.dpad_down),
                isHighlighted = activeDirection == Direction.DOWN,
                size = buttonSize,
                testTag = "dpad_down_button",
                onClick = { onDirectionPress(Direction.DOWN) }
            )
        }
    }
}

@Composable
private fun DPadKeyButton(
    icon: ImageVector,
    contentDescription: String,
    isHighlighted: Boolean,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bgColor = when {
        pressed -> MazeBlueGlow.copy(alpha = 0.55f)
        isHighlighted -> ArcadeSurfaceElevated
        else -> ArcadeSurface
    }
    val borderColor = when {
        pressed || isHighlighted -> PacYellow
        else -> ArcadeBorder
    }

    Box(
        modifier = Modifier
            .size(size)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = PacYellow),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed || isHighlighted) PacYellow else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun ArcadeQuickDeck(
    phase: GamePhase,
    fastForward: Boolean,
    hasSavedState: Boolean,
    onTogglePause: () -> Unit,
    onToggleFastForward: () -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canPause = phase == GamePhase.PLAYING || phase == GamePhase.PAUSED
    val canSave = phase == GamePhase.PLAYING || phase == GamePhase.PAUSED || phase == GamePhase.READY

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DeckChipButton(
            icon = if (phase == GamePhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            label = if (phase == GamePhase.PAUSED) "PLAY" else "PAUSE",
            active = phase == GamePhase.PAUSED,
            enabled = canPause,
            testTag = "deck_pause_button",
            onClick = onTogglePause
        )
        DeckChipButton(
            icon = Icons.Rounded.FastForward,
            label = "1.5X",
            active = fastForward,
            enabled = true,
            testTag = "deck_fast_forward_button",
            onClick = onToggleFastForward
        )
        DeckChipButton(
            icon = Icons.Rounded.Save,
            label = "SAVE",
            active = false,
            enabled = canSave,
            testTag = "deck_save_button",
            onClick = onSaveState
        )
        DeckChipButton(
            icon = Icons.Rounded.UploadFile,
            label = "LOAD",
            active = false,
            enabled = hasSavedState,
            testTag = "deck_load_button",
            onClick = onLoadState
        )
        DeckChipButton(
            icon = Icons.Rounded.Settings,
            label = "CFG",
            active = false,
            enabled = true,
            testTag = "deck_settings_button",
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun DeckChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> InkyCyan
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag(testTag)
            .clickable(enabled = enabled, onClick = onClick),
        color = if (active) ArcadeSurfaceElevated else ArcadeSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) InkyCyan else ArcadeBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

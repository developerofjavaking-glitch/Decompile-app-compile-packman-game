package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ArcadeSettings
import com.example.game.ControlScheme
import com.example.game.DPadSize
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.ClydeOrange
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.MazeBlueGlow
import com.example.ui.theme.PacYellow
import com.example.ui.theme.PinkyPink

@Composable
fun TitleAttractOverlay(
    highScore: Int,
    hasSavedState: Boolean,
    onStartGame: () -> Unit,
    onLoadSaved: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSurface.copy(alpha = 0.95f),
        border = BorderStroke(2.dp, MazeBlueGlow)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.title_arcade_cabinet),
                style = MaterialTheme.typography.displayLarge,
                color = PacYellow,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.subtitle_arcade_cabinet),
                style = MaterialTheme.typography.labelLarge,
                color = InkyCyan,
                textAlign = TextAlign.Center
            )

            if (highScore > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeSurfaceElevated,
                    border = BorderStroke(1.dp, ArcadeBorder)
                ) {
                    Text(
                        text = "${stringResource(R.string.hud_high_score_label)}: $highScore",
                        style = MaterialTheme.typography.labelLarge,
                        color = PacYellow,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArcadeBlack.copy(alpha = 0.65f))
                    .border(1.dp, ArcadeBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.how_to_play_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                GhostLegendRow(color = BlinkyRed, text = stringResource(R.string.ghost_blinky_desc))
                GhostLegendRow(color = PinkyPink, text = stringResource(R.string.ghost_pinky_desc))
                GhostLegendRow(color = InkyCyan, text = stringResource(R.string.ghost_inky_desc))
                GhostLegendRow(color = ClydeOrange, text = stringResource(R.string.ghost_clyde_desc))
                HorizontalDivider(color = ArcadeBorder)
                Text(
                    text = stringResource(R.string.scoring_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_game_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PacYellow,
                    contentColor = ArcadeBlack
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_start_game),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (hasSavedState) {
                OutlinedButton(
                    onClick = onLoadSaved,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("continue_saved_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, InkyCyan)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = InkyCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_continue_saved),
                        style = MaterialTheme.typography.labelLarge,
                        color = InkyCyan
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("title_settings_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ArcadeBorder)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_settings),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun GhostLegendRow(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun PauseOverlayCard(
    onResume: () -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    hasSavedState: Boolean,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSurface.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, PacYellow)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.state_paused),
                style = MaterialTheme.typography.headlineMedium,
                color = PacYellow
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_resume_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onSaveState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_save_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_save_state), style = MaterialTheme.typography.titleMedium)
            }
            if (hasSavedState) {
                OutlinedButton(
                    onClick = onLoadState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_load_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_load_state), style = MaterialTheme.typography.titleMedium)
                }
            }
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_settings_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_settings), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_restart_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BlinkyRed)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BlinkyRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_restart),
                    style = MaterialTheme.typography.titleMedium,
                    color = BlinkyRed
                )
            }
        }
    }
}

@Composable
fun GameOverOverlayCard(
    score: Int,
    highScore: Int,
    level: Int,
    isNewHighScore: Boolean,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSurface.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, BlinkyRed)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.state_game_over),
                style = MaterialTheme.typography.headlineMedium,
                color = BlinkyRed,
                textAlign = TextAlign.Center
            )
            if (isNewHighScore) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PacYellow
                ) {
                    Text(
                        text = stringResource(R.string.new_high_score_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeBlack,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            Text(
                text = "${stringResource(R.string.hud_score_label)}: $score",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${stringResource(R.string.hud_high_score_label)}: $highScore  •  LVL $level",
                style = MaterialTheme.typography.bodyMedium,
                color = InkyCyan
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("play_again_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PacYellow, contentColor = ArcadeBlack)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeSettingsSheet(
    settings: ArcadeSettings,
    onDismiss: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleFastForward: () -> Unit,
    onSelectControlScheme: (ControlScheme) -> Unit,
    onSelectDPadSize: (DPadSize) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArcadeSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = PacYellow
            )

            SettingToggleRow(
                title = stringResource(R.string.setting_sound),
                description = stringResource(R.string.setting_sound_desc),
                checked = settings.soundEnabled,
                testTag = "setting_sound_switch",
                onCheckedChange = { onToggleSound() }
            )

            SettingToggleRow(
                title = stringResource(R.string.setting_vibration),
                description = stringResource(R.string.setting_vibration_desc),
                checked = settings.vibrationEnabled,
                testTag = "setting_vibration_switch",
                onCheckedChange = { onToggleVibration() }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.setting_speed),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !settings.fastForward,
                        onClick = { if (settings.fastForward) onToggleFastForward() },
                        label = { Text(stringResource(R.string.speed_normal)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PacYellow,
                            selectedLabelColor = ArcadeBlack
                        ),
                        modifier = Modifier.testTag("speed_normal_chip")
                    )
                    FilterChip(
                        selected = settings.fastForward,
                        onClick = { if (!settings.fastForward) onToggleFastForward() },
                        label = { Text(stringResource(R.string.speed_fast)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InkyCyan,
                            selectedLabelColor = ArcadeBlack
                        ),
                        modifier = Modifier.testTag("speed_fast_chip")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.setting_controls),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.controlScheme == ControlScheme.DPAD_AND_SWIPE,
                        onClick = { onSelectControlScheme(ControlScheme.DPAD_AND_SWIPE) },
                        label = { Text(stringResource(R.string.control_dpad_and_swipe)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PacYellow,
                            selectedLabelColor = ArcadeBlack
                        ),
                        modifier = Modifier.testTag("control_dpad_chip")
                    )
                    FilterChip(
                        selected = settings.controlScheme == ControlScheme.SWIPE_ONLY,
                        onClick = { onSelectControlScheme(ControlScheme.SWIPE_ONLY) },
                        label = { Text(stringResource(R.string.control_swipe_only)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PacYellow,
                            selectedLabelColor = ArcadeBlack
                        ),
                        modifier = Modifier.testTag("control_swipe_chip")
                    )
                }
            }

            if (settings.controlScheme == ControlScheme.DPAD_AND_SWIPE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.setting_dpad_size),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DPadSize.entries.forEach { sizeOption ->
                            val labelRes = when (sizeOption) {
                                DPadSize.COMPACT -> R.string.size_compact
                                DPadSize.MEDIUM -> R.string.size_medium
                                DPadSize.LARGE -> R.string.size_large
                            }
                            FilterChip(
                                selected = settings.dpadSize == sizeOption,
                                onClick = { onSelectDPadSize(sizeOption) },
                                label = { Text(stringResource(labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PacYellow,
                                    selectedLabelColor = ArcadeBlack
                                ),
                                modifier = Modifier.testTag("dpad_size_${sizeOption.name.lowercase()}_chip")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ArcadeSurfaceElevated)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ArcadeBlack,
                checkedTrackColor = PacYellow
            )
        )
    }
}

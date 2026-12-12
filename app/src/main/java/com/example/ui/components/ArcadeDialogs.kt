package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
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
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.PacYellow

@Composable
fun PauseOverlayCard(
    onResume: () -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    hasSavedState: Boolean,
    onRestart: () -> Unit,
    onBackToTitle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(22.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToTitle,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_title_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ArcadeBorder)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = InkyCyan)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "HOME",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkyCyan
                    )
                }
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_restart_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BlinkyRed)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BlinkyRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RESET",
                        style = MaterialTheme.typography.labelLarge,
                        color = BlinkyRed
                    )
                }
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
    onBackToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(22.dp),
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
                text = "${stringResource(R.string.hud_high_score_label)}: $highScore  •  ${stringResource(R.string.hud_level_label)} $level",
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
            OutlinedButton(
                onClick = onBackToTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gameover_title_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ArcadeBorder)
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = InkyCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_back_to_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkyCyan
                )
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

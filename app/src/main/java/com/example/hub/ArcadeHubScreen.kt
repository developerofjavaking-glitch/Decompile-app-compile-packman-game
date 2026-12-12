package com.example.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArcadeHubScores
import com.example.ui.components.AssetGifBanner
import com.example.ui.theme.ArcadeBlack
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.BonusGreenLeaf
import com.example.ui.theme.ClydeOrange
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.PacYellow

enum class ArcadeGameRoute(val route: String) {
    HUB("hub"),
    PACMAN("pacman"),
    CHESS("chess"),
    FLAPPY("flappy"),
    TICTACTOE("tictactoe"),
    RUNNER("runner"),
    CAR_RACE("carrace"),
    CODE_VIEWER("code_viewer")
}

private data class HubGameCardModel(
    val route: ArcadeGameRoute,
    val titleRes: Int,
    val descRes: Int,
    val gifAsset: String,
    val accent: Color,
    val icon: ImageVector,
    val statText: String,
    val testTag: String
)

@Composable
fun ArcadeHubScreen(
    scores: ArcadeHubScores,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenCodeViewer: () -> Unit,
    onOpenGame: (ArcadeGameRoute) -> Unit
) {
    val games = listOf(
        HubGameCardModel(
            route = ArcadeGameRoute.PACMAN,
            titleRes = R.string.game_pacman_title,
            descRes = R.string.game_pacman_desc,
            gifAsset = "gifs/pacman-banner.gif",
            accent = PacYellow,
            icon = Icons.Rounded.SportsEsports,
            statText = stringResource(R.string.hub_best_score, scores.pacmanBest),
            testTag = "hub_card_pacman"
        ),
        HubGameCardModel(
            route = ArcadeGameRoute.CHESS,
            titleRes = R.string.game_chess_title,
            descRes = R.string.game_chess_desc,
            gifAsset = "gifs/chess-banner.gif",
            accent = InkyCyan,
            icon = Icons.Rounded.SmartToy,
            statText = stringResource(R.string.hub_wins_count, scores.chessWins),
            testTag = "hub_card_chess"
        ),
        HubGameCardModel(
            route = ArcadeGameRoute.FLAPPY,
            titleRes = R.string.game_flappy_title,
            descRes = R.string.game_flappy_desc,
            gifAsset = "gifs/flappy-banner.gif",
            accent = BonusGreenLeaf,
            icon = Icons.Rounded.FlutterDash,
            statText = stringResource(R.string.hub_best_score, scores.flappyBest),
            testTag = "hub_card_flappy"
        ),
        HubGameCardModel(
            route = ArcadeGameRoute.TICTACTOE,
            titleRes = R.string.game_tictactoe_title,
            descRes = R.string.game_tictactoe_desc,
            gifAsset = "gifs/tictactoe-banner.gif",
            accent = InkyCyan,
            icon = Icons.Rounded.Grid3x3,
            statText = stringResource(R.string.hub_wins_count, scores.tictactoeWins),
            testTag = "hub_card_tictactoe"
        ),
        HubGameCardModel(
            route = ArcadeGameRoute.RUNNER,
            titleRes = R.string.game_runner_title,
            descRes = R.string.game_runner_desc,
            gifAsset = "gifs/runner-banner.gif",
            accent = ClydeOrange,
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            statText = stringResource(R.string.hub_best_score, scores.runnerBest),
            testTag = "hub_card_runner"
        ),
        HubGameCardModel(
            route = ArcadeGameRoute.CAR_RACE,
            titleRes = R.string.game_carrace_title,
            descRes = R.string.game_carrace_desc,
            gifAsset = "gifs/carrace-banner.gif",
            accent = BlinkyRed,
            icon = Icons.Rounded.DirectionsCar,
            statText = stringResource(R.string.hub_best_score, scores.carRaceBest),
            testTag = "hub_card_carrace"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ArcadeBlack, ArcadeSurface, ArcadeBlack)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ArcadeSurface,
            border = BorderStroke(1.5.dp, ArcadeBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.hub_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PacYellow
                    )
                    Text(
                        text = stringResource(R.string.hub_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkyCyan
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenCodeViewer,
                        modifier = Modifier.testTag("hub_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = stringResource(R.string.action_view_cpp_code),
                            tint = InkyCyan
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier.testTag("hub_sound_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(R.string.action_sound_toggle),
                            tint = if (soundEnabled) PacYellow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(games, key = { it.route.route }) { game ->
                HubGameCard(
                    model = game,
                    onPlay = { onOpenGame(game.route) }
                )
            }
        }
    }
}

@Composable
private fun HubGameCard(
    model: HubGameCardModel,
    onPlay: () -> Unit
) {
    val title = stringResource(model.titleRes)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .testTag(model.testTag)
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(18.dp),
        color = ArcadeSurface,
        border = BorderStroke(1.5.dp, model.accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(ArcadeBlack)
            ) {
                AssetGifBanner(
                    assetPath = model.gifAsset,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ArcadeBlack.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, model.accent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = model.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = model.statText,
                            style = MaterialTheme.typography.labelSmall,
                            color = model.accent
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArcadeSurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(model.accent.copy(alpha = 0.15f))
                            .border(1.dp, model.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = model.icon,
                            contentDescription = null,
                            tint = model.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(model.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = model.accent,
                        contentColor = ArcadeBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.hub_play_cta),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

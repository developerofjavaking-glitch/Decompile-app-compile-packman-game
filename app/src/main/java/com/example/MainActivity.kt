package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game.PacManViewModel
import com.example.games.carrace.CarRaceScreen
import com.example.games.chess.ChessScreen
import com.example.games.flappy.FlappyScreen
import com.example.games.runner.RunnerScreen
import com.example.games.tictactoe.TicTacToeScreen
import com.example.hub.ArcadeGameRoute
import com.example.hub.ArcadeHubScreen
import com.example.hub.ArcadeHubViewModel
import com.example.hub.NativeCodeViewerScreen
import com.example.ui.PacManArcadeScreen
import com.example.ui.theme.PacManTheme

class MainActivity : ComponentActivity() {

    private val pacManViewModel: PacManViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PacManTheme {
                val navController = rememberNavController()
                val hubViewModel: ArcadeHubViewModel = viewModel()
                val hubScores by hubViewModel.hubScores.collectAsStateWithLifecycle()
                val soundEnabled by hubViewModel.soundEnabled.collectAsStateWithLifecycle()

                NavHost(
                    navController = navController,
                    startDestination = ArcadeGameRoute.HUB.route
                ) {
                    composable(ArcadeGameRoute.HUB.route) {
                        ArcadeHubScreen(
                            scores = hubScores,
                            soundEnabled = soundEnabled,
                            onToggleSound = hubViewModel::toggleSound,
                            onOpenCodeViewer = {
                                navController.navigate(ArcadeGameRoute.CODE_VIEWER.route) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenGame = { target ->
                                navController.navigate(target.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(ArcadeGameRoute.CODE_VIEWER.route) {
                        NativeCodeViewerScreen(onBack = { navController.popBackStack() })
                    }
                    composable(ArcadeGameRoute.PACMAN.route) {
                        PacManArcadeScreen(
                            viewModel = pacManViewModel,
                            onBackToHub = {
                                pacManViewModel.pauseIfActive()
                                navController.popBackStack()
                            }
                        )
                    }
                    composable(ArcadeGameRoute.CHESS.route) {
                        ChessScreen(onBack = { navController.popBackStack() })
                    }
                    composable(ArcadeGameRoute.FLAPPY.route) {
                        FlappyScreen(onBack = { navController.popBackStack() })
                    }
                    composable(ArcadeGameRoute.TICTACTOE.route) {
                        TicTacToeScreen(onBack = { navController.popBackStack() })
                    }
                    composable(ArcadeGameRoute.RUNNER.route) {
                        RunnerScreen(onBack = { navController.popBackStack() })
                    }
                    composable(ArcadeGameRoute.CAR_RACE.route) {
                        CarRaceScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        pacManViewModel.pauseIfActive()
    }
}

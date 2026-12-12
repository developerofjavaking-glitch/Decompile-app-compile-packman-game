package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ArcadeSettings
import com.example.game.ControlScheme
import com.example.game.DPadSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.arcadeDataStore: DataStore<Preferences> by preferencesDataStore(name = "pacman_arcade_prefs")

data class ArcadeHubScores(
    val pacmanBest: Int = 0,
    val chessWins: Int = 0,
    val flappyBest: Int = 0,
    val tictactoeWins: Int = 0,
    val runnerBest: Int = 0,
    val carRaceBest: Int = 0
)

class ArcadePreferencesRepository(private val context: Context) {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val CHESS_WINS = intPreferencesKey("chess_wins")
        val FLAPPY_BEST = intPreferencesKey("flappy_best")
        val TICTACTOE_WINS = intPreferencesKey("tictactoe_wins")
        val RUNNER_BEST = intPreferencesKey("runner_best")
        val CAR_RACE_BEST = intPreferencesKey("car_race_best")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val CONTROL_SCHEME = stringPreferencesKey("control_scheme")
        val DPAD_SIZE = stringPreferencesKey("dpad_size")
        val FAST_FORWARD = booleanPreferencesKey("fast_forward")
        val SAVED_STATE = stringPreferencesKey("saved_game_state")
    }

    val highScoreFlow: Flow<Int> = context.arcadeDataStore.data.map { prefs ->
        prefs[Keys.HIGH_SCORE] ?: 0
    }

    val hubScoresFlow: Flow<ArcadeHubScores> = context.arcadeDataStore.data.map { prefs ->
        ArcadeHubScores(
            pacmanBest = prefs[Keys.HIGH_SCORE] ?: 0,
            chessWins = prefs[Keys.CHESS_WINS] ?: 0,
            flappyBest = prefs[Keys.FLAPPY_BEST] ?: 0,
            tictactoeWins = prefs[Keys.TICTACTOE_WINS] ?: 0,
            runnerBest = prefs[Keys.RUNNER_BEST] ?: 0,
            carRaceBest = prefs[Keys.CAR_RACE_BEST] ?: 0
        )
    }

    val settingsFlow: Flow<ArcadeSettings> = context.arcadeDataStore.data.map { prefs ->
        ArcadeSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            controlScheme = runCatching {
                ControlScheme.valueOf(prefs[Keys.CONTROL_SCHEME] ?: ControlScheme.DPAD_AND_SWIPE.name)
            }.getOrDefault(ControlScheme.DPAD_AND_SWIPE),
            dpadSize = runCatching {
                DPadSize.valueOf(prefs[Keys.DPAD_SIZE] ?: DPadSize.MEDIUM.name)
            }.getOrDefault(DPadSize.MEDIUM),
            fastForward = prefs[Keys.FAST_FORWARD] ?: false
        )
    }

    val hasSavedStateFlow: Flow<Boolean> = context.arcadeDataStore.data.map { prefs ->
        !prefs[Keys.SAVED_STATE].isNullOrEmpty()
    }

    suspend fun updateHighScoreIfHigher(score: Int) {
        context.arcadeDataStore.edit { prefs ->
            val current = prefs[Keys.HIGH_SCORE] ?: 0
            if (score > current) {
                prefs[Keys.HIGH_SCORE] = score
            }
        }
    }

    suspend fun updateFlappyBestIfHigher(score: Int) {
        context.arcadeDataStore.edit { prefs ->
            val current = prefs[Keys.FLAPPY_BEST] ?: 0
            if (score > current) prefs[Keys.FLAPPY_BEST] = score
        }
    }

    suspend fun updateRunnerBestIfHigher(score: Int) {
        context.arcadeDataStore.edit { prefs ->
            val current = prefs[Keys.RUNNER_BEST] ?: 0
            if (score > current) prefs[Keys.RUNNER_BEST] = score
        }
    }

    suspend fun updateCarRaceBestIfHigher(score: Int) {
        context.arcadeDataStore.edit { prefs ->
            val current = prefs[Keys.CAR_RACE_BEST] ?: 0
            if (score > current) prefs[Keys.CAR_RACE_BEST] = score
        }
    }

    suspend fun incrementChessWins() {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.CHESS_WINS] = (prefs[Keys.CHESS_WINS] ?: 0) + 1
        }
    }

    suspend fun incrementTicTacToeWins() {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.TICTACTOE_WINS] = (prefs[Keys.TICTACTOE_WINS] ?: 0) + 1
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun saveSettings(settings: ArcadeSettings) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.CONTROL_SCHEME] = settings.controlScheme.name
            prefs[Keys.DPAD_SIZE] = settings.dpadSize.name
            prefs[Keys.FAST_FORWARD] = settings.fastForward
        }
    }

    suspend fun saveGameSnapshot(serialized: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SAVED_STATE] = serialized
        }
    }

    suspend fun loadGameSnapshot(): String? {
        return context.arcadeDataStore.data.first()[Keys.SAVED_STATE]
    }
}

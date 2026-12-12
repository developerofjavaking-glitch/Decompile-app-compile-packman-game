package com.example.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ArcadePreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PacManViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ArcadePreferencesRepository(application)
    private val soundEngine = RetroSoundEngine()
    private val engine = PacManEngine()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _uiState = MutableStateFlow(engine.createInitialState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null

    init {
        viewModelScope.launch {
            repository.highScoreFlow.collect { high ->
                _uiState.update { state ->
                    state.copy(highScore = maxOf(state.highScore, high))
                }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.enabled = settings.soundEnabled
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.hasSavedStateFlow.collect { hasSaved ->
                _uiState.update { it.copy(hasSavedState = hasSaved) }
            }
        }
    }

    fun startNewGame() {
        val (nextState, events) = engine.startNewGame(_uiState.value)
        _uiState.value = nextState
        handleEvents(events)
        startLoopIfNeeded()
    }

    fun returnToTitle() {
        gameLoopJob?.cancel()
        _uiState.update { state ->
            engine.createInitialState().copy(
                highScore = state.highScore,
                settings = state.settings,
                hasSavedState = state.hasSavedState
            )
        }
    }

    fun togglePause() {
        val current = _uiState.value.phase
        if (current == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        } else if (current == GamePhase.PAUSED) {
            _uiState.update { it.copy(phase = GamePhase.PLAYING) }
            startLoopIfNeeded()
        }
    }

    fun pauseIfActive() {
        if (_uiState.value.phase == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun queueDirection(direction: Direction) {
        if (direction == Direction.NONE) return
        val phase = _uiState.value.phase
        if (phase != GamePhase.PLAYING && phase != GamePhase.READY) return
        _uiState.update { state ->
            if (state.pacman.nextDirection == direction) state
            else state.copy(pacman = state.pacman.copy(nextDirection = direction))
        }
    }

    fun toggleSound() {
        val next = _uiState.value.settings.copy(soundEnabled = !_uiState.value.settings.soundEnabled)
        updateSettings(next)
    }

    fun toggleVibration() {
        val next = _uiState.value.settings.copy(vibrationEnabled = !_uiState.value.settings.vibrationEnabled)
        updateSettings(next)
    }

    fun toggleFastForward() {
        val next = _uiState.value.settings.copy(fastForward = !_uiState.value.settings.fastForward)
        updateSettings(next)
    }

    fun setControlScheme(scheme: ControlScheme) {
        val next = _uiState.value.settings.copy(controlScheme = scheme)
        updateSettings(next)
    }

    fun setDPadSize(size: DPadSize) {
        val next = _uiState.value.settings.copy(dpadSize = size)
        updateSettings(next)
    }

    private fun updateSettings(settings: ArcadeSettings) {
        soundEngine.enabled = settings.soundEnabled
        _uiState.update { it.copy(settings = settings) }
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    fun saveGameState() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.PAUSED && state.phase != GamePhase.READY) {
            return
        }
        val encoded = engine.exportSnapshot(state)
        viewModelScope.launch {
            repository.saveGameSnapshot(encoded)
            showStatusBanner(getApplication<Application>().getString(R.string.msg_state_saved))
        }
    }

    fun loadGameState() {
        viewModelScope.launch {
            val encoded = repository.loadGameSnapshot()
            if (encoded.isNullOrEmpty()) {
                showStatusBanner(getApplication<Application>().getString(R.string.msg_no_saved_state))
                return@launch
            }
            val current = _uiState.value
            val loaded = engine.loadSnapshot(encoded, current)
            if (loaded == null) {
                showStatusBanner(getApplication<Application>().getString(R.string.msg_no_saved_state))
                return@launch
            }
            if (loaded.highScore > current.highScore) {
                repository.updateHighScoreIfHigher(loaded.highScore)
            }
            _uiState.value = loaded
            showStatusBanner(getApplication<Application>().getString(R.string.msg_state_loaded))
            startLoopIfNeeded()
        }
    }

    private fun showStatusBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
        viewModelScope.launch {
            delay(2200)
            _uiState.update { state ->
                if (state.statusBannerMessage == message) {
                    state.copy(statusBannerMessage = null)
                } else {
                    state
                }
            }
        }
    }

    private fun startLoopIfNeeded() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val rawDt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNs = now

                val prev = _uiState.value
                val speedMultiplier = if (prev.settings.fastForward) 1.5f else 1.0f
                val (nextState, events) = engine.step(prev, rawDt * speedMultiplier)

                if (nextState !== prev) {
                    _uiState.value = nextState
                }
                if (nextState.highScore > prev.highScore) {
                    viewModelScope.launch {
                        repository.updateHighScoreIfHigher(nextState.highScore)
                    }
                }
                if (events.isNotEmpty()) {
                    handleEvents(events)
                }

                delay(16L)
            }
        }
    }

    private fun handleEvents(events: List<EngineEvent>) {
        for (event in events) {
            when (event) {
                EngineEvent.INTRO -> soundEngine.playIntro()
                EngineEvent.WAKA_HIGH -> soundEngine.playWaka(true)
                EngineEvent.WAKA_LOW -> soundEngine.playWaka(false)
                EngineEvent.POWER_PELLET -> {
                    soundEngine.playPowerPellet()
                    vibratePulse(35L)
                }
                EngineEvent.EAT_GHOST -> {
                    soundEngine.playEatGhost()
                    vibratePulse(50L)
                }
                EngineEvent.EAT_FRUIT -> {
                    soundEngine.playEatFruit()
                    vibratePulse(40L)
                }
                EngineEvent.EXTRA_LIFE -> {
                    soundEngine.playExtraLife()
                    vibratePulse(65L)
                }
                EngineEvent.PLAYER_DEATH -> {
                    soundEngine.playDeath()
                    vibratePulse(90L)
                }
                EngineEvent.LEVEL_CLEAR -> {
                    soundEngine.playLevelClear()
                    vibratePulse(60L)
                }
            }
        }
    }

    private fun vibratePulse(durationMs: Long) {
        if (!_uiState.value.settings.vibrationEnabled) return
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Throwable) {
            // Ignore on devices without vibrator
        }
    }

    override fun onCleared() {
        gameLoopJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }
}

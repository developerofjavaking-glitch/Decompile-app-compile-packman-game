package com.example.hub

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArcadeHubScores
import com.example.data.ArcadePreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArcadeHubViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArcadePreferencesRepository(application)

    val hubScores: StateFlow<ArcadeHubScores> = repository.hubScoresFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArcadeHubScores()
    )

    val soundEnabled: StateFlow<Boolean> = repository.settingsFlow
        .map { it.soundEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    fun toggleSound() {
        val next = !soundEnabled.value
        viewModelScope.launch {
            repository.setSoundEnabled(next)
        }
    }
}

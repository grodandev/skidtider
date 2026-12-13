package com.example.skidtider

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

data class UiState(
    val schedule: Schedule? = null,
    val refreshing: Boolean = false,
    val lastChecked: Instant? = null,
    val fetchFailed: Boolean = false,
)

class ScheduleViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ScheduleRepository(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        viewModelScope.launch {
            val local = runCatching { repo.loadLocal() }.getOrNull()
            _state.update { it.copy(schedule = local) }
            refresh()
        }
    }

    /** Anropas när appen visas igen; hämtar bara om det gått en stund sedan sist. */
    fun refreshIfStale() {
        val last = _state.value.lastChecked ?: return
        if (Duration.between(last, Instant.now()) > Duration.ofMinutes(30)) refresh()
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val result = runCatching { repo.fetchRemote() }
            _state.update {
                it.copy(
                    schedule = result.getOrNull() ?: it.schedule,
                    refreshing = false,
                    lastChecked = Instant.now(),
                    fetchFailed = result.isFailure,
                )
            }
        }
    }
}

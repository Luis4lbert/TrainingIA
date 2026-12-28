package com.fuerza.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuerza.app.data.WorkoutRepository
import com.fuerza.app.domain.RunningPhase
import com.fuerza.app.domain.WorkoutDay
import com.fuerza.app.domain.nextDay
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeState(
    val phase: RunningPhase,
    val days: List<WorkoutDay>,
    val suggestedDayId: Long?,
    /** Día del entrenamiento en curso, si lo hay. */
    val openDayId: Long?,
)

@HiltViewModel
class HomeViewModel @Inject constructor(private val repository: WorkoutRepository) : ViewModel() {
    val state: StateFlow<HomeState?> = combine(
        repository.phase, repository.days, repository.lastFinishedDayId, repository.openSession,
    ) { phase, days, lastDayId, open ->
        HomeState(phase, days, nextDay(days, lastDayId)?.id, open?.dayId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    fun savePhase(phase: RunningPhase) {
        viewModelScope.launch { repository.savePhase(phase) }
    }

    fun start(dayId: Long, onReady: (Long) -> Unit) {
        viewModelScope.launch { onReady(repository.startOrResume(dayId)) }
    }
}

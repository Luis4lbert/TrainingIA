package com.fuerza.app.ui.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuerza.app.data.WorkoutRepository
import com.fuerza.app.domain.Session
import com.fuerza.app.domain.SessionExercise
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: WorkoutRepository,
) : ViewModel() {
    private val sessionId: Long = checkNotNull(savedState["sessionId"])

    val session: StateFlow<Session?> =
        repository.session(sessionId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleSet(item: SessionExercise, set: Int, weightKg: Double, reps: Int) {
        viewModelScope.launch {
            if (set in item.doneSets) {
                repository.unmarkSets(sessionId, item, listOf(set))
            } else {
                repository.markSets(sessionId, item, listOf(set), weightKg, reps)
            }
        }
    }

    /** Completa las series que falten, sin tocar las ya registradas; si están todas, las desmarca. */
    fun toggleExercise(item: SessionExercise, weightKg: Double, reps: Int) {
        val all = (1..item.sets).toList()
        viewModelScope.launch {
            if (item.isDone) {
                repository.unmarkSets(sessionId, item, all)
            } else {
                repository.markSets(sessionId, item, all - item.doneSets, weightKg, reps)
            }
        }
    }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.finish(sessionId)
            onDone()
        }
    }

    fun discard(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.discard(sessionId)
            onDone()
        }
    }
}

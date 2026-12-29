package com.fuerza.app.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.fuerza.app.data.ExerciseCatalog
import com.fuerza.app.domain.Exercise
import com.fuerza.app.ui.components.ExerciseArt
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Ejercicios que se sostienen: su dibujo no se anima. */
private val holds = setOf("plank", "side-plank", "copenhagen-plank")

@HiltViewModel
class ExerciseViewModel @Inject constructor(savedState: SavedStateHandle, catalog: ExerciseCatalog) : ViewModel() {
    val exercise: Exercise? = savedState.get<String>("exerciseId")?.let(catalog::find)
}

@Composable
fun ExerciseRoute(viewModel: ExerciseViewModel = hiltViewModel()) {
    viewModel.exercise?.let { ExerciseScreen(it) }
}

@Composable
fun ExerciseScreen(exercise: Exercise) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
        Text("${exercise.muscle} · ${exercise.equipment}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        ExerciseArt(
            exercise.id,
            "Ilustración de ${exercise.name}",
            animated = exercise.id !in holds,
            Modifier.fillMaxWidth().height(300.dp),
        )
        Text("Cómo se hace", style = MaterialTheme.typography.titleLarge)
        exercise.steps.forEachIndexed { index, step ->
            Text("${index + 1}. $step", style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            "Ilustración: Bryl Lim (Workout Guide) y Everkinetic, CC BY-SA 4.0.",
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

package com.fuerza.app.ui.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuerza.app.domain.Session
import com.fuerza.app.domain.SessionExercise
import com.fuerza.app.domain.TargetUnit
import com.fuerza.app.ui.components.ExerciseArt

@Composable
fun WorkoutRoute(
    onExercise: (String) -> Unit,
    onClose: () -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    session?.let {
        WorkoutScreen(
            session = it,
            onExercise = onExercise,
            onToggleSet = viewModel::toggleSet,
            onToggleExercise = viewModel::toggleExercise,
            onFinish = { viewModel.finish(onClose) },
            onDiscard = { viewModel.discard(onClose) },
        )
    }
}

@Composable
fun WorkoutScreen(
    session: Session,
    onExercise: (String) -> Unit,
    onToggleSet: (SessionExercise, Int, Double, Int) -> Unit,
    onToggleExercise: (SessionExercise, Double, Int) -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val complete = session.completedSets >= session.totalSets

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(session.dayName, style = MaterialTheme.typography.headlineMedium)
                Text("${session.focus} · Semana de ${session.week.label.lowercase()}")
                LinearProgressIndicator(
                    progress = { session.completedSets / session.totalSets.coerceAtLeast(1).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "${session.completedSets} de ${session.totalSets} series",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        items(session.exercises, key = { it.routineExerciseId }) { item ->
            ExerciseCard(item, onExercise, onToggleSet, onToggleExercise)
        }
        item {
            Button(
                onClick = { if (complete) onFinish() else confirm = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Terminar entrenamiento") }
        }
    }

    if (confirm) {
        IncompleteDialog(
            hasSets = session.completedSets > 0,
            onDismiss = { confirm = false },
            onFinish = onFinish,
            onDiscard = onDiscard,
        )
    }
}

@Composable
private fun IncompleteDialog(hasSets: Boolean, onDismiss: () -> Unit, onFinish: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (hasSets) "Te faltan series" else "No has marcado series") },
        text = {
            Text(
                if (hasSets) "Puedes guardar lo que hiciste o seguir entrenando."
                else "Puedes descartar este entrenamiento o seguir entrenando.",
            )
        },
        confirmButton = {
            if (hasSets) TextButton(onFinish) { Text("Guardar y terminar") }
            else TextButton(onDiscard) { Text("Descartar") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Seguir") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    item: SessionExercise,
    onExercise: (String) -> Unit,
    onToggleSet: (SessionExercise, Int, Double, Int) -> Unit,
    onToggleExercise: (SessionExercise, Double, Int) -> Unit,
) {
    // El peso se guarda en pasos de 0.5 kg para que el estado sobreviva a la rotación como entero.
    var halfKilos by rememberSaveable(item.routineExerciseId) {
        mutableIntStateOf(((item.lastWeightKg ?: 0.0) * 2).toInt())
    }
    var reps by rememberSaveable(item.routineExerciseId) { mutableIntStateOf(item.lastReps ?: item.targetMin) }
    val weight = halfKilos / 2.0
    val repStep = if (item.unit == TargetUnit.REPS) 1 else 5

    val container =
        if (item.isDone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Card(colors = CardDefaults.cardColors(container)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clickable(onClickLabel = "Ver cómo se hace") { onExercise(item.exercise.id) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExerciseArt(item.exercise.id, item.exercise.name, animated = false, Modifier.size(76.dp))
                    Column {
                        Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull("${item.sets} × ${item.targetText}", item.restText?.let { "descanso $it" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Ver cómo se hace",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Checkbox(
                    checked = item.isDone,
                    onCheckedChange = { onToggleExercise(item, weight, reps) },
                    modifier = Modifier.semantics { contentDescription = "Completar ${item.exercise.name}" },
                )
            }
            if (item.note.isNotEmpty()) Text(item.note, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Stepper("Peso", if (halfKilos % 2 == 0) "${halfKilos / 2} kg" else "$weight kg", Modifier.weight(1f)) {
                    halfKilos = (halfKilos + it * 5).coerceIn(0, 1_000)
                }
                Stepper(
                    when (item.unit) {
                        TargetUnit.REPS -> "Repeticiones"
                        TargetUnit.SECONDS -> "Tiempo"
                        TargetUnit.METERS -> "Distancia"
                    },
                    if (item.unit == TargetUnit.REPS) "$reps" else "$reps ${item.unit.short}",
                    Modifier.weight(1f),
                ) { reps = (reps + it * repStep).coerceIn(1, 600) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..item.sets).forEach { set ->
                    FilterChip(set in item.doneSets, { onToggleSet(item, set, weight, reps) }, { Text("Serie $set") })
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, modifier: Modifier, onStep: (Int) -> Unit) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            StepButton("−", "Bajar $label") { onStep(-1) }
            Text(value, Modifier.weight(1f).padding(horizontal = 4.dp), textAlign = TextAlign.Center)
            StepButton("+", "Subir $label") { onStep(1) }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        contentPadding = PaddingValues(0.dp),
    ) { Text(symbol, style = MaterialTheme.typography.titleMedium) }
}

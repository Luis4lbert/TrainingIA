package com.fuerza.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuerza.app.domain.RunCycle
import com.fuerza.app.domain.RunningPhase
import com.fuerza.app.domain.WeekType
import com.fuerza.app.domain.WorkoutDay

@Composable
fun HomeRoute(onOpenSession: (Long) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let { HomeScreen(it, viewModel::savePhase) { dayId -> viewModel.start(dayId, onOpenSession) } }
}

@Composable
fun HomeScreen(state: HomeState, onPhase: (RunningPhase) -> Unit, onStart: (Long) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Entrenamiento", style = MaterialTheme.typography.headlineMedium) }
        item { PhaseCard(state.phase, onPhase) }
        item {
            Text("Tu rutina", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
        }
        items(state.days, key = { it.id }) { day -> DayCard(day, state, onStart) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhaseCard(phase: RunningPhase, onPhase: (RunningPhase) -> Unit) {
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text("Etapa de tu plan de carrera", style = MaterialTheme.typography.titleMedium)
            Text("Ciclo", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunCycle.entries.forEach { cycle ->
                    FilterChip(cycle == phase.cycle, { onPhase(phase.copy(cycle = cycle)) }, { Text(cycle.label) })
                }
            }
            Text("Semana", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeekType.entries.forEach { week ->
                    FilterChip(week == phase.week, { onPhase(phase.copy(week = week)) }, { Text(week.label) })
                }
            }
            Text(
                weekHint(phase.week),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun weekHint(week: WeekType): String = when (week) {
    WeekType.LOAD -> "Harás todas las series del plan."
    WeekType.DELOAD -> "Harás cerca del 60 % de las series."
    WeekType.TAPER -> "Harás cerca de la mitad de las series."
    WeekType.RACE -> "Sin fuerza esta semana. Llega descansado a tu carrera."
}

@Composable
private fun DayCard(day: WorkoutDay, state: HomeState, onStart: (Long) -> Unit) {
    val inProgress = day.id == state.openDayId
    val highlighted = if (state.openDayId != null) inProgress else day.id == state.suggestedDayId
    // En curso siempre se puede continuar; empezar uno nuevo depende de la semana.
    val enabled = inProgress || (state.openDayId == null && state.phase.week != WeekType.RACE)
    val container =
        if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Card(colors = CardDefaults.cardColors(container)) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (highlighted) {
                    Text(if (inProgress) "En curso" else "Te toca hoy", style = MaterialTheme.typography.labelLarge)
                }
                Text(day.name, style = MaterialTheme.typography.titleLarge)
                Text("${day.focus} · ${day.exerciseCount} ejercicios", style = MaterialTheme.typography.bodyMedium)
            }
            val label = if (inProgress) "Continuar" else "Empezar"
            if (highlighted) {
                Button({ onStart(day.id) }, enabled = enabled) { Text(label) }
            } else {
                OutlinedButton({ onStart(day.id) }, enabled = enabled) { Text(label) }
            }
        }
    }
}

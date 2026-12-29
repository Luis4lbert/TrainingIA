package com.fuerza.app.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuerza.app.data.PlanState
import com.fuerza.app.data.assistant.ChatMessage
import com.fuerza.app.data.assistant.PlanDay
import com.fuerza.app.data.assistant.PlanExercise

class ChatActions(
    val saveKey: (String) -> Unit,
    val forgetKey: () -> Unit,
    val send: (String) -> Unit,
    val retry: () -> Unit,
    val apply: (Long) -> Unit,
    val reject: (Long) -> Unit,
    val clearChat: () -> Unit,
    val exerciseName: (String) -> String,
)

@Composable
fun ChatRoute(viewModel: ChatViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        ChatActions(
            viewModel::saveKey, viewModel::forgetKey, viewModel::send, viewModel::retry,
            viewModel::apply, viewModel::reject, viewModel::clearChat, viewModel::exerciseName,
        )
    }
    state?.let { ChatScreen(it, actions) }
}

@Composable
fun ChatScreen(state: ChatState, actions: ChatActions) {
    if (state.hasKey) Conversation(state, actions) else KeyForm(actions.saveKey)
}

@Composable
private fun KeyForm(onSave: (String) -> Unit) {
    // No se guarda en el estado de la pantalla: la clave no debe quedar fuera del almacén cifrado.
    val key = remember { TextFieldState() }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Asistente", style = MaterialTheme.typography.headlineMedium)
        Text("Para usar ChatGPT necesitas una clave de la API de OpenAI y saldo en tu cuenta.")
        Text("1. Entra a platform.openai.com y recarga saldo en Billing.")
        Text("2. Crea una clave en API keys y cópiala.")
        Text("3. Pégala aquí. Se guarda cifrada en este teléfono.")
        OutlinedSecureTextField(key, Modifier.fillMaxWidth(), label = { Text("Clave de OpenAI") })
        Button({ onSave(key.text.toString()) }, Modifier.fillMaxWidth(), enabled = key.text.isNotBlank()) { Text("Guardar clave") }
        Text(
            "Cada mensaje envía a OpenAI tu rutina, tus entrenamientos recientes y tu etapa de carrera.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Conversation(state: ChatState, actions: ChatActions) {
    var draft by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) list.animateScrollToItem(state.messages.lastIndex)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Asistente", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            TextButton({ options = true }) { Text("Opciones") }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.messages.isEmpty()) {
                item { Text("Pregunta algo sobre tu entrenamiento o pide un cambio, por ejemplo: \"Cambia el step-up, me molesta la rodilla\".") }
            }
            items(state.messages, key = { it.id }) { Message(it, state.busy, actions) }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { error ->
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(error, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                if (state.messages.lastOrNull()?.fromUser == true) TextButton(actions.retry) { Text("Reintentar") }
            }
        }
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), label = { Text("Mensaje") }, maxLines = 5)
            Button(
                onClick = {
                    actions.send(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank() && !state.busy,
            ) { Text("Enviar") }
        }
    }

    if (options) {
        AlertDialog(
            onDismissRequest = { options = false },
            title = { Text("Opciones del asistente") },
            text = { Text("Borrar la conversación no cambia tu rutina ni tu historial.") },
            confirmButton = {
                TextButton({ options = false; actions.clearChat() }) { Text("Borrar conversación") }
            },
            dismissButton = {
                TextButton({ options = false; actions.forgetKey() }) { Text("Cambiar clave") }
            },
        )
    }
}

@Composable
private fun Message(message: ChatMessage, busy: Boolean, actions: ChatActions) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Card(
            Modifier.widthIn(max = 340.dp),
            colors = CardDefaults.cardColors(if (message.fromUser) colors.primaryContainer else colors.surfaceContainerLow),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionContainer { Text(message.text) }
                message.plan?.let { Plan(it, message, busy, actions) }
            }
        }
    }
}

@Composable
private fun Plan(plan: List<PlanDay>, message: ChatMessage, busy: Boolean, actions: ChatActions) {
    Text("Rutina propuesta", style = MaterialTheme.typography.titleMedium)
    plan.forEach { day ->
        Text("${day.name}: ${day.focus}", style = MaterialTheme.typography.labelLarge)
        day.exercises.forEach {
            Text("${actions.exerciseName(it.exerciseId)}, ${it.summary()}", style = MaterialTheme.typography.bodyMedium)
        }
    }
    when (message.planState) {
        PlanState.APPLIED -> Text("Aplicada", style = MaterialTheme.typography.labelLarge)
        PlanState.REJECTED -> Text("Descartada", style = MaterialTheme.typography.labelLarge)
        else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ actions.apply(message.id) }, enabled = !busy) { Text("Usar esta rutina") }
            OutlinedButton({ actions.reject(message.id) }, enabled = !busy) { Text("Descartar") }
        }
    }
}

private fun PlanExercise.summary(): String =
    "$sets × ${if (min == max) "$min" else "$min-$max"} ${unit.short}" + if (perSide) " por lado" else ""

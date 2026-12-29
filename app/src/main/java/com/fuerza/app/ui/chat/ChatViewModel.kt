package com.fuerza.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuerza.app.data.assistant.AssistantException
import com.fuerza.app.data.assistant.AssistantRepository
import com.fuerza.app.data.assistant.ChatMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatState(
    val messages: List<ChatMessage>,
    val hasKey: Boolean,
    val busy: Boolean,
    val error: String?,
)

@HiltViewModel
class ChatViewModel @Inject constructor(private val repository: AssistantRepository) : ViewModel() {
    private data class Status(val hasKey: Boolean, val busy: Boolean = false, val error: String? = null)

    private val status = MutableStateFlow(Status(repository.hasKey()))

    val state: StateFlow<ChatState?> = combine(repository.messages, status) { messages, s ->
        ChatState(messages, s.hasKey, s.busy, s.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveKey(key: String) {
        repository.saveKey(key)
        status.value = Status(hasKey = true)
    }

    fun forgetKey() {
        repository.clearKey()
        status.value = Status(hasKey = false)
    }

    fun send(text: String) = work {
        repository.addQuestion(text)
        repository.answer()
    }

    fun retry() = work { repository.answer() }
    fun apply(messageId: Long) = work { repository.applyPlan(messageId) }
    fun reject(messageId: Long) = work { repository.rejectPlan(messageId) }
    fun clearChat() = work { repository.clearChat() }

    fun exerciseName(id: String): String = repository.exerciseName(id)

    private fun work(block: suspend () -> Unit) {
        if (status.value.busy) return
        status.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val error = try {
                block()
                null
            } catch (e: AssistantException) {
                e.message
            }
            status.update { it.copy(busy = false, error = error) }
        }
    }
}

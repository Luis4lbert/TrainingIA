package com.fuerza.app.data.assistant

import kotlinx.serialization.Serializable

class ChatTurn(val fromUser: Boolean, val text: String)

/** Respuesta del modelo. [days] vacío = no propone cambios de rutina. */
@Serializable
data class AssistantReply(val reply: String, val days: List<PlanDay> = emptyList())

/** Error con un mensaje listo para mostrar. */
class AssistantException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface AssistantClient {
    /** Lanza [AssistantException] si no se obtiene una respuesta válida. */
    suspend fun ask(apiKey: String, instructions: String, turns: List<ChatTurn>, exerciseIds: List<String>): AssistantReply
}

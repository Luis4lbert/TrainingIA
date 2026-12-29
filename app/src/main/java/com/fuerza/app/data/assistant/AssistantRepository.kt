package com.fuerza.app.data.assistant

import com.fuerza.app.data.ChatMessageEntity
import com.fuerza.app.data.ExerciseCatalog
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.PlanState
import com.fuerza.app.data.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val plan: List<PlanDay>?,
    val planState: PlanState?,
)

@Singleton
class AssistantRepository @Inject constructor(
    db: FuerzaDatabase,
    private val workouts: WorkoutRepository,
    private val catalog: ExerciseCatalog,
    private val client: AssistantClient,
    private val keys: ApiKeyStore,
) {
    private val dao = db.chatDao()

    val messages: Flow<List<ChatMessage>> = dao.messages().map { rows -> rows.map { it.toMessage() } }

    fun hasKey(): Boolean = keys.read() != null
    fun saveKey(key: String) = keys.save(key.trim())
    fun clearKey() = keys.clear()

    suspend fun clearChat() = dao.clear()

    suspend fun addQuestion(text: String) {
        dao.insert(ChatMessageEntity(fromUser = true, text = text.trim(), createdAt = System.currentTimeMillis()))
    }

    /** Responde al último mensaje. Sirve también para reintentar después de un error. */
    suspend fun answer() {
        val key = keys.read() ?: throw AssistantException("Primero agrega tu clave de OpenAI.")
        val turns = dao.latest(MAX_TURNS).reversed().dropWhile { !it.fromUser }.map { ChatTurn(it.fromUser, it.forModel()) }
        val answer = client.ask(key, instructions(), turns, catalog.all.map { it.id })
        val problem = if (answer.days.isEmpty()) null else answer.days.problem { catalog.find(it) != null }
        val plan = answer.days.takeIf { it.isNotEmpty() && problem == null }
        if (plan != null) dao.rejectPending()
        dao.insert(
            ChatMessageEntity(
                fromUser = false,
                text = if (problem == null) answer.reply
                else "${answer.reply}\n\nDescarté la rutina propuesta porque $problem. Pídeme que la corrija.",
                createdAt = System.currentTimeMillis(),
                plan = plan?.let { Json.encodeToString(it) },
                planState = plan?.let { PlanState.PENDING },
            ),
        )
    }

    /** Aplica la propuesta solo cuando el usuario la aprueba. */
    suspend fun applyPlan(messageId: Long) {
        val message = dao.message(messageId) ?: return
        if (message.planState != PlanState.PENDING) return
        val plan = message.toMessage().plan ?: return
        if (!workouts.replaceRoutine(plan.toRoutine("Plan del ${LocalDate.now()}"))) {
            throw AssistantException("Termina tu entrenamiento en curso antes de cambiar la rutina.")
        }
        dao.setPlanState(messageId, PlanState.APPLIED)
    }

    suspend fun rejectPlan(messageId: Long) = dao.setPlanState(messageId, PlanState.REJECTED)

    fun exerciseName(id: String): String = catalog.find(id)?.name ?: id

    private fun ChatMessageEntity.toMessage() =
        ChatMessage(id, fromUser, text, plan?.let { Json.decodeFromString<List<PlanDay>>(it) }, planState)

    private fun ChatMessageEntity.forModel(): String = when (planState) {
        null -> text
        PlanState.PENDING -> "$text\n[Rutina propuesta, sin aprobar: $plan]"
        PlanState.APPLIED -> "$text\n[El usuario aplicó esta rutina propuesta]"
        PlanState.REJECTED -> "$text\n[El usuario no aplicó esta rutina propuesta]"
    }

    private suspend fun instructions(): String = buildString {
        appendLine(RULES)
        val phase = workouts.phase.first()
        appendLine("\nFecha: ${LocalDate.now()}")
        appendLine("Etapa del plan de carrera: ciclo ${phase.cycle.label}, semana de ${phase.week.label}.")

        appendLine("\nRutina activa:")
        workouts.days.first().forEach { day ->
            appendLine("- ${day.name} (${day.focus}):")
            workouts.exercises(day.id).forEach {
                append("  - ${it.exerciseId}: ${it.sets} x ${it.targetMin}-${it.targetMax} ${it.unit}")
                if (it.perSide) append(" por lado")
                if (it.restMaxSeconds > 0) append(", descanso ${it.restSeconds}-${it.restMaxSeconds} s")
                appendLine(if (it.note.isEmpty()) "" else ". ${it.note}")
            }
        }

        val sessions = workouts.history.first().take(MAX_SESSIONS)
        appendLine("\nÚltimos entrenamientos de fuerza, del más reciente al más antiguo:")
        if (sessions.isEmpty()) appendLine("- Ninguno registrado todavía.")
        val logs = dao.logSummary(sessions.map { it.sessionId }).groupBy { it.sessionId }
        sessions.forEach { session ->
            val date = Instant.ofEpochMilli(session.finishedAt).atZone(ZoneId.systemDefault()).toLocalDate()
            val detail = logs[session.sessionId].orEmpty()
                .joinToString("; ") { "${it.exerciseId} ${it.sets} series, hasta ${it.maxWeightKg} kg, mínimo ${it.minReps}" }
            appendLine("- $date, ${session.dayName}, semana de ${session.phase.week.label}: $detail")
        }

        appendLine("\nCatálogo (exerciseId: nombre, músculo, equipo):")
        catalog.all.forEach { appendLine("- ${it.id}: ${it.name}, ${it.muscle}, ${it.equipment}") }
    }

    private companion object {
        const val MAX_TURNS = 20
        const val MAX_SESSIONS = 16

        val RULES = """
            Eres el asistente de fuerza de un corredor amateur que complementa su plan de carrera con pesas.
            Responde en español, de forma breve y práctica, en texto plano sin Markdown.

            Devuelve "days" vacío, salvo que el usuario pida crear, cambiar o ajustar su rutina.
            Si pide un cambio, devuelve en "days" la rutina COMPLETA, también los días y ejercicios que no cambian,
            y explica en "reply" qué cambiaste y por qué. La app le mostrará la propuesta para que la apruebe:
            nunca digas que ya la aplicaste.

            Usa solo ejercicios del catálogo. Límites: hasta 6 días, 10 ejercicios por día, 5 series por ejercicio
            y 25 series por día. "min" y "max" son repeticiones, segundos o metros según "unit".
            El descanso va en segundos; usa 0 en "restMin" y "restMax" si no aplica.
            La app ya reduce las series en semanas de descarga (60 %) y taper (50 %): no las reduzcas otra vez.

            Cuida que la fuerza no sobrecargue la carrera: progresa poco a poco y evita fatigar las piernas
            antes de sesiones intensas. Todavía no tienes sus datos de carrera de Garmin; no los inventes.
            Si menciona dolor o una lesión, sugiere parar ese ejercicio y consultar a un profesional.
        """.trimIndent()
    }
}

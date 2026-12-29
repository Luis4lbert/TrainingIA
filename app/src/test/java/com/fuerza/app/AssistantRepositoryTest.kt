package com.fuerza.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuerza.app.data.ExerciseCatalog
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.PlanState
import com.fuerza.app.data.WorkoutRepository
import com.fuerza.app.data.assistant.ApiKeyStore
import com.fuerza.app.data.assistant.AssistantClient
import com.fuerza.app.data.assistant.AssistantException
import com.fuerza.app.data.assistant.AssistantReply
import com.fuerza.app.data.assistant.AssistantRepository
import com.fuerza.app.data.assistant.ChatTurn
import com.fuerza.app.data.assistant.PlanDay
import com.fuerza.app.data.assistant.PlanExercise
import com.fuerza.app.domain.TargetUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [36])
class AssistantRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FuerzaDatabase
    private lateinit var workouts: WorkoutRepository
    private lateinit var repository: AssistantRepository

    private var reply = AssistantReply("Hola")
    private var instructions = ""
    private var turns = emptyList<ChatTurn>()

    private val client = object : AssistantClient {
        override suspend fun ask(
            apiKey: String, instructions: String, turns: List<ChatTurn>, exerciseIds: List<String>,
        ): AssistantReply {
            this@AssistantRepositoryTest.instructions = instructions
            this@AssistantRepositoryTest.turns = turns
            return reply
        }
    }
    private val keys = object : ApiKeyStore {
        var key: String? = "sk-prueba"
        override fun read() = key
        override fun save(key: String) { this.key = key }
        override fun clear() { key = null }
    }

    private fun plan(id: String = "leg-press", sets: Int = 4) =
        listOf(PlanDay("Martes", "Pierna", listOf(PlanExercise(id, sets, 6, 8, TargetUnit.REPS, false, 90, 120, ""))))

    private suspend fun ask(text: String) {
        repository.addQuestion(text)
        repository.answer()
    }

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, FuerzaDatabase::class.java).build()
        val catalog = ExerciseCatalog(context)
        workouts = WorkoutRepository(db, catalog)
        repository = AssistantRepository(db, workouts, catalog, client, keys)
        workouts.ensureSeeded()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `el contexto incluye rutina, etapa e historial`() = runBlocking {
        val sessionId = workouts.startOrResume(workouts.days.first().first().id)
        val item = workouts.session(sessionId).first()!!.exercises.first()
        workouts.markSets(sessionId, item, listOf(1, 2), 80.0, 10)
        workouts.finish(sessionId)

        ask("¿Voy bien?")
        assertTrue("ciclo Base, semana de Carga" in instructions)
        assertTrue("suitcase-carry: 2 x 20-30 METERS por lado" in instructions)
        assertTrue("leg-press 2 series, hasta 80.0 kg, mínimo 10" in instructions)
        assertEquals(listOf("¿Voy bien?"), turns.map { it.text })
        assertEquals(listOf("¿Voy bien?", "Hola"), repository.messages.first().map { it.text })
    }

    @Test
    fun `la rutina cambia solo al aprobar la propuesta`() = runBlocking {
        reply = AssistantReply("Te propongo esto", plan())
        ask("Cambia mi rutina")
        assertEquals(3, workouts.days.first().size)

        val message = repository.messages.first().last()
        assertEquals(PlanState.PENDING, message.planState)
        repository.applyPlan(message.id)
        assertEquals(listOf("Martes"), workouts.days.first().map { it.name })
        assertEquals(PlanState.APPLIED, repository.messages.first().last().planState)

        workouts.ensureSeeded()
        assertEquals("Reabrir la app no debe restaurar la inicial", 1, workouts.days.first().size)
    }

    @Test
    fun `una propuesta fuera de limites no se puede aplicar`() = runBlocking {
        listOf(plan(sets = 9), plan(id = "inventado")).forEach {
            reply = AssistantReply("Mira", it)
            ask("Dame más")
            val message = repository.messages.first().last()
            assertNull(message.plan)
            assertTrue("Descarté" in message.text)
        }
    }

    @Test
    fun `no cambia la rutina durante un entrenamiento`() = runBlocking {
        reply = AssistantReply("Mira", plan())
        ask("Cambia")
        workouts.startOrResume(workouts.days.first().first().id)
        val message = repository.messages.first().last()
        assertThrows(AssistantException::class.java) { runBlocking { repository.applyPlan(message.id) } }
        assertEquals(PlanState.PENDING, repository.messages.first().last().planState)
        assertEquals(3, workouts.days.first().size)
    }

    @Test
    fun `una propuesta nueva descarta la anterior`() = runBlocking {
        reply = AssistantReply("Mira", plan())
        ask("Uno")
        ask("Dos")
        assertEquals(
            listOf(PlanState.REJECTED, PlanState.PENDING),
            repository.messages.first().filter { !it.fromUser }.map { it.planState },
        )
    }

    @Test
    fun `sin clave la pregunta queda guardada para reintentar`() = runBlocking {
        keys.clear()
        repository.addQuestion("Hola")
        assertThrows(AssistantException::class.java) { runBlocking { repository.answer() } }
        repository.saveKey(" sk-nueva ")
        repository.answer()
        assertEquals("sk-nueva", keys.key)
        assertEquals(2, repository.messages.first().size)
    }
}

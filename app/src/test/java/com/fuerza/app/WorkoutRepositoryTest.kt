package com.fuerza.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuerza.app.data.ExerciseCatalog
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.WorkoutRepository
import com.fuerza.app.data.initialRoutine
import com.fuerza.app.domain.RunCycle
import com.fuerza.app.domain.RunningPhase
import com.fuerza.app.domain.WeekType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [36])
class WorkoutRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: FuerzaDatabase
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, FuerzaDatabase::class.java).build()
        repository = WorkoutRepository(db, ExerciseCatalog(context))
        repository.ensureSeeded()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `la rutina inicial se carga una sola vez`() = runBlocking {
        repository.ensureSeeded()
        assertEquals(initialRoutine.days.map { it.name }, repository.days.first().map { it.name })
    }

    @Test
    fun `cada ejercicio del catalogo tiene ficha e ilustracion`() {
        val catalog = ExerciseCatalog(context)
        initialRoutine.days.flatMap { it.items }.forEach { catalog.require(it.exerciseId) }
        catalog.all.forEach { item ->
            assertTrue(item.steps.isNotEmpty())
            val frames = context.assets.open("art/${item.id}.txt").bufferedReader().readLines()
            assertEquals(2, frames.count { it.startsWith("M", ignoreCase = true) })
        }
    }

    @Test
    fun `marcar series, retomar y terminar`() = runBlocking {
        repository.savePhase(RunningPhase(RunCycle.BUILD, WeekType.DELOAD))
        val dayId = repository.days.first().first().id
        val sessionId = repository.startOrResume(dayId)
        assertEquals(sessionId, repository.startOrResume(dayId))

        val item = repository.session(sessionId).first()!!.exercises.first()
        assertEquals(2, item.sets)
        repository.markSets(sessionId, item, listOf(1, 2), 20.0, 9)
        repository.unmarkSets(sessionId, item, listOf(2))
        assertEquals(setOf(1), repository.session(sessionId).first()!!.exercises.first().doneSets)

        repository.finish(sessionId)
        assertNull(repository.openSession.first())
        val saved = repository.history.first().single()
        assertEquals(1, saved.sets)
        assertEquals(RunningPhase(RunCycle.BUILD, WeekType.DELOAD), saved.phase)
        assertEquals(dayId, repository.lastFinishedDayId.first())

        val again = repository.session(repository.startOrResume(dayId)).first()!!.exercises.first()
        assertEquals(20.0, again.lastWeightKg!!, 0.0)
        assertEquals(9, again.lastReps)
        assertTrue(again.doneSets.isEmpty())
    }

    @Test
    fun `descartar borra solo el entrenamiento en curso`() = runBlocking {
        val sessionId = repository.startOrResume(repository.days.first().first().id)
        repository.discard(sessionId)
        assertNull(repository.session(sessionId).first())
        assertTrue(repository.history.first().isEmpty())
    }
}

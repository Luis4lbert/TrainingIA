package com.fuerza.app

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuerza.app.data.ExerciseCatalog
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.MIGRATION_1_2
import com.fuerza.app.data.MIGRATION_2_3
import com.fuerza.app.data.WorkoutRepository
import com.fuerza.app.data.initialRoutine
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Quien instaló la versión 0.1 recibe la rutina nueva sin perder lo que registró. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [36])
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun createVersion1() {
        val schema = File("schemas/com.fuerza.app.data.FuerzaDatabase/1.json").readText()
        val entities = Json.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
        val file = context.getDatabasePath("migration.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            entities.map { it.jsonObject }.forEach { entity ->
                val table = entity["tableName"]!!.jsonPrimitive.content
                val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(entity) + indices).forEach {
                    db.execSQL(it["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            db.execSQL("INSERT INTO routine VALUES (1, 'Rutina de ejemplo', 1, 1)")
            db.execSQL("INSERT INTO workout_day VALUES (1, 1, 0, 'Día A', 'Pierna y core')")
            db.execSQL("INSERT INTO routine_exercise VALUES (1, 1, 0, 'goblet-squat', 3, 8, 10, 'REPS', 90)")
            db.execSQL("INSERT INTO workout_session VALUES (1, 1, 1, NULL, 'BASE', 'LOAD')")
            db.execSQL("INSERT INTO set_log VALUES (1, 1, 1, 'goblet-squat', 1, 20.0, 8, 2)")
            db.version = 1
        }
    }

    @Test
    fun `pasar de la version 1 a la actual conserva el historial`() = runBlocking {
        createVersion1()
        val db = Room.databaseBuilder(context, FuerzaDatabase::class.java, "migration.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
        val repository = WorkoutRepository(db, ExerciseCatalog(context))
        repository.ensureSeeded()

        assertEquals(initialRoutine.days.map { it.name }, repository.days.first().map { it.name })
        assertNull(repository.openSession.first())
        assertEquals(listOf("Día A" to 1), repository.history.first().map { it.dayName to it.sets })

        val friday = repository.days.first().last()
        val squat = repository.session(repository.startOrResume(friday.id)).first()!!.exercises.first()
        assertEquals(20.0, squat.lastWeightKg!!, 0.0)
        assertNull(squat.restText)
        db.close()
    }
}

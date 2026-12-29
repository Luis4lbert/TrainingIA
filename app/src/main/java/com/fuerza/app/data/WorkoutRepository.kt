package com.fuerza.app.data

import androidx.room.withTransaction
import com.fuerza.app.domain.HistoryItem
import com.fuerza.app.domain.RunningPhase
import com.fuerza.app.domain.Session
import com.fuerza.app.domain.SessionExercise
import com.fuerza.app.domain.WorkoutDay
import com.fuerza.app.domain.adjustedSets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class WorkoutRepository @Inject constructor(
    private val db: FuerzaDatabase,
    private val catalog: ExerciseCatalog,
) {
    private val dao = db.workoutDao()

    val phase: Flow<RunningPhase> =
        dao.phase().map { it?.let { p -> RunningPhase(p.cycle, p.week) } ?: RunningPhase.Default }

    val days: Flow<List<WorkoutDay>> =
        dao.activeDays().map { rows -> rows.map { WorkoutDay(it.id, it.position, it.name, it.focus, it.exerciseCount) } }

    val lastFinishedDayId: Flow<Long?> = dao.lastFinishedDayId()

    val openSession: Flow<WorkoutSessionEntity?> = dao.openSession()

    val history: Flow<List<HistoryItem>> = dao.history().map { rows ->
        rows.map {
            HistoryItem(
                sessionId = it.sessionId,
                dayName = it.dayName,
                finishedAt = it.finishedAt,
                minutes = (it.finishedAt - it.startedAt) / 60_000,
                sets = it.sets,
                phase = RunningPhase(it.cycle, it.week),
            )
        }
    }

    suspend fun savePhase(phase: RunningPhase) =
        dao.savePhase(RunningPhaseEntity(cycle = phase.cycle, week = phase.week))

    /** Carga [initialRoutine] una sola vez. */
    suspend fun ensureSeeded() = db.withTransaction {
        if (dao.routineCount(initialRoutine.name) > 0) return@withTransaction
        // Un entrenamiento en curso de la rutina anterior ya no se podría retomar.
        dao.openSessionNow()?.let {
            if (dao.setCount(it.id) > 0) dao.finishSession(it.id, now()) else dao.discardSession(it.id)
        }
        activate(initialRoutine)
    }

    /** Cambia la rutina activa y conserva el historial. Devuelve false si hay un entrenamiento en curso. */
    suspend fun replaceRoutine(routine: RoutineSeed): Boolean = db.withTransaction {
        if (dao.openSessionNow() != null) return@withTransaction false
        activate(routine)
        true
    }

    private suspend fun activate(routine: RoutineSeed) {
        dao.deactivateRoutines()
        val routineId = dao.insertRoutine(RoutineEntity(name = routine.name, createdAt = now(), active = true))
        routine.days.forEachIndexed { dayIndex, day ->
            val dayId = dao.insertDay(
                WorkoutDayEntity(routineId = routineId, position = dayIndex, name = day.name, focus = day.focus),
            )
            dao.insertExercises(
                day.items.mapIndexed { index, item ->
                    RoutineExerciseEntity(
                        dayId = dayId, position = index, exerciseId = item.exerciseId, sets = item.sets,
                        targetMin = item.target.first, targetMax = item.target.last, unit = item.unit,
                        restSeconds = item.rest?.first ?: 0, restMaxSeconds = item.rest?.last ?: 0,
                        perSide = item.perSide, note = item.note,
                    )
                },
            )
        }
    }

    /** Ejercicios de un día, en el orden de la rutina. */
    suspend fun exercises(dayId: Long): List<RoutineExerciseEntity> = dao.exercises(dayId)

    /** Devuelve el entrenamiento en curso o empieza uno nuevo con la etapa actual. */
    suspend fun startOrResume(dayId: Long): Long = db.withTransaction {
        dao.openSessionNow()?.id ?: run {
            val current = dao.phaseNow()?.let { RunningPhase(it.cycle, it.week) } ?: RunningPhase.Default
            dao.insertSession(
                WorkoutSessionEntity(dayId = dayId, startedAt = now(), cycle = current.cycle, week = current.week),
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun session(id: Long): Flow<Session?> = dao.session(id).flatMapLatest { entity ->
        if (entity == null) return@flatMapLatest flowOf(null)
        flow {
            val day = dao.day(entity.dayId) ?: return@flow emit(null)
            // Los valores sugeridos se leen una vez: no deben saltar mientras se marcan series.
            val planned = dao.exercises(entity.dayId).map { it to dao.lastSet(it.exerciseId) }
            dao.sets(id).collect { logs ->
                val doneByExercise = logs.groupBy({ it.routineExerciseId }, { it.setNumber })
                emit(
                    Session(
                        id = id,
                        dayName = day.name,
                        focus = day.focus,
                        week = entity.week,
                        finished = entity.finishedAt != null,
                        exercises = planned.map { (item, last) ->
                            SessionExercise(
                                routineExerciseId = item.id,
                                exercise = catalog.require(item.exerciseId),
                                sets = adjustedSets(item.sets, entity.week),
                                targetMin = item.targetMin,
                                targetMax = item.targetMax,
                                unit = item.unit,
                                perSide = item.perSide,
                                restSeconds = item.restSeconds,
                                restMaxSeconds = item.restMaxSeconds,
                                note = item.note,
                                doneSets = doneByExercise[item.id].orEmpty().toSet(),
                                lastWeightKg = last?.weightKg,
                                lastReps = last?.reps,
                            )
                        },
                    ),
                )
            }
        }
    }

    suspend fun markSets(sessionId: Long, item: SessionExercise, sets: List<Int>, weightKg: Double, reps: Int) =
        dao.insertSets(
            sets.map {
                SetLogEntity(
                    sessionId = sessionId, routineExerciseId = item.routineExerciseId, exerciseId = item.exercise.id,
                    setNumber = it, weightKg = weightKg, reps = reps, doneAt = now(),
                )
            },
        )

    suspend fun unmarkSets(sessionId: Long, item: SessionExercise, sets: List<Int>) =
        dao.deleteSets(sessionId, item.routineExerciseId, sets)

    suspend fun finish(sessionId: Long) = dao.finishSession(sessionId, now())

    suspend fun discard(sessionId: Long) = dao.discardSession(sessionId)

    private fun now() = System.currentTimeMillis()
}

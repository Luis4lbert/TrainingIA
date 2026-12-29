package com.fuerza.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.fuerza.app.domain.RunCycle
import com.fuerza.app.domain.WeekType
import kotlinx.coroutines.flow.Flow

data class DayRow(val id: Long, val position: Int, val name: String, val focus: String, val exerciseCount: Int)

data class HistoryRow(
    val sessionId: Long,
    val dayName: String,
    val startedAt: Long,
    val finishedAt: Long,
    val cycle: RunCycle,
    val week: WeekType,
    val sets: Int,
)

@Dao
interface WorkoutDao {
    @Query("SELECT COUNT(*) FROM routine WHERE name = :name")
    suspend fun routineCount(name: String): Int

    @Query("UPDATE routine SET active = 0")
    suspend fun deactivateRoutines()

    @Query("SELECT COUNT(*) FROM set_log WHERE sessionId = :sessionId")
    suspend fun setCount(sessionId: Long): Int

    @Insert suspend fun insertRoutine(routine: RoutineEntity): Long
    @Insert suspend fun insertDay(day: WorkoutDayEntity): Long
    @Insert suspend fun insertExercises(items: List<RoutineExerciseEntity>)

    @Query(
        """
        SELECT d.id, d.position, d.name, d.focus, COUNT(e.id) AS exerciseCount
        FROM workout_day d
        JOIN routine r ON r.id = d.routineId AND r.active = 1
        LEFT JOIN routine_exercise e ON e.dayId = d.id
        GROUP BY d.id ORDER BY d.position
        """,
    )
    fun activeDays(): Flow<List<DayRow>>

    @Query("SELECT * FROM workout_day WHERE id = :id")
    suspend fun day(id: Long): WorkoutDayEntity?

    @Query("SELECT * FROM routine_exercise WHERE dayId = :dayId ORDER BY position")
    suspend fun exercises(dayId: Long): List<RoutineExerciseEntity>

    @Insert suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Query("SELECT * FROM workout_session WHERE id = :id")
    fun session(id: Long): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_session WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun openSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_session WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun openSessionNow(): WorkoutSessionEntity?

    @Query("SELECT dayId FROM workout_session WHERE finishedAt IS NOT NULL ORDER BY finishedAt DESC LIMIT 1")
    fun lastFinishedDayId(): Flow<Long?>

    @Query("UPDATE workout_session SET finishedAt = :at WHERE id = :id AND finishedAt IS NULL")
    suspend fun finishSession(id: Long, at: Long)

    @Query("DELETE FROM workout_session WHERE id = :id AND finishedAt IS NULL")
    suspend fun discardSession(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<SetLogEntity>)

    @Query("DELETE FROM set_log WHERE sessionId = :sessionId AND routineExerciseId = :exerciseId AND setNumber IN (:sets)")
    suspend fun deleteSets(sessionId: Long, exerciseId: Long, sets: List<Int>)

    @Query("SELECT * FROM set_log WHERE sessionId = :sessionId")
    fun sets(sessionId: Long): Flow<List<SetLogEntity>>

    /** Última serie registrada del mismo ejercicio, para sugerir peso y repeticiones. */
    @Query("SELECT * FROM set_log WHERE exerciseId = :exerciseId ORDER BY doneAt DESC, id DESC LIMIT 1")
    suspend fun lastSet(exerciseId: String): SetLogEntity?

    @Query(
        """
        SELECT s.id AS sessionId, d.name AS dayName, s.startedAt, s.finishedAt, s.cycle, s.week,
               (SELECT COUNT(*) FROM set_log l WHERE l.sessionId = s.id) AS sets
        FROM workout_session s JOIN workout_day d ON d.id = s.dayId
        WHERE s.finishedAt IS NOT NULL ORDER BY s.finishedAt DESC
        """,
    )
    fun history(): Flow<List<HistoryRow>>

    @Query("SELECT * FROM running_phase WHERE id = 1")
    fun phase(): Flow<RunningPhaseEntity?>

    @Query("SELECT * FROM running_phase WHERE id = 1")
    suspend fun phaseNow(): RunningPhaseEntity?

    @Upsert suspend fun savePhase(phase: RunningPhaseEntity)
}

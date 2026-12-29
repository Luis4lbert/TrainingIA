package com.fuerza.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fuerza.app.domain.RunCycle
import com.fuerza.app.domain.TargetUnit
import com.fuerza.app.domain.WeekType

@Entity(tableName = "routine")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val active: Boolean,
)

@Entity(
    tableName = "workout_day",
    foreignKeys = [ForeignKey(RoutineEntity::class, ["id"], ["routineId"])],
    indices = [Index("routineId")],
)
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val position: Int,
    val name: String,
    val focus: String,
)

@Entity(
    tableName = "routine_exercise",
    foreignKeys = [ForeignKey(WorkoutDayEntity::class, ["id"], ["dayId"])],
    indices = [Index("dayId")],
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val position: Int,
    val exerciseId: String,
    val sets: Int,
    val targetMin: Int,
    val targetMax: Int,
    val unit: TargetUnit,
    /** 0 = el plan no indica descanso. */
    val restSeconds: Int,
    @ColumnInfo(defaultValue = "0") val restMaxSeconds: Int = 0,
    @ColumnInfo(defaultValue = "0") val perSide: Boolean = false,
    @ColumnInfo(defaultValue = "") val note: String = "",
)

/** finishedAt nulo = entrenamiento en curso. Ciclo y semana se copian para el historial. */
@Entity(
    tableName = "workout_session",
    foreignKeys = [ForeignKey(WorkoutDayEntity::class, ["id"], ["dayId"])],
    indices = [Index("dayId")],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val cycle: RunCycle,
    val week: WeekType,
)

@Entity(
    tableName = "set_log",
    foreignKeys = [
        ForeignKey(WorkoutSessionEntity::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(RoutineExerciseEntity::class, ["id"], ["routineExerciseId"]),
    ],
    indices = [
        Index("sessionId", "routineExerciseId", "setNumber", unique = true),
        Index("routineExerciseId"),
        Index("exerciseId"),
    ],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val routineExerciseId: Long,
    val exerciseId: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val doneAt: Long,
)

/** Tabla de una sola fila (id = 1). */
@Entity(tableName = "running_phase")
data class RunningPhaseEntity(
    @PrimaryKey val id: Int = 1,
    val cycle: RunCycle,
    val week: WeekType,
)

enum class PlanState { PENDING, APPLIED, REJECTED }

/** [plan] es la rutina propuesta en JSON; nulo si el mensaje no propone cambios. */
@Entity(tableName = "chat_message")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromUser: Boolean,
    val text: String,
    val createdAt: Long,
    val plan: String? = null,
    val planState: PlanState? = null,
)

package com.fuerza.app.domain

import kotlinx.serialization.Serializable

/** Ficha del catálogo (assets/exercises.json). */
@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val equipment: String,
    val muscle: String,
    val steps: List<String>,
)

enum class TargetUnit(val short: String) { REPS("reps"), SECONDS("s") }

data class WorkoutDay(
    val id: Long,
    val position: Int,
    val name: String,
    val focus: String,
    val exerciseCount: Int,
)

/** Un ejercicio dentro de una sesión, con lo que ya se marcó. */
data class SessionExercise(
    val routineExerciseId: Long,
    val exercise: Exercise,
    val sets: Int,
    val targetMin: Int,
    val targetMax: Int,
    val unit: TargetUnit,
    val restSeconds: Int,
    val doneSets: Set<Int>,
    val lastWeightKg: Double?,
    val lastReps: Int?,
) {
    val isDone: Boolean get() = doneSets.size >= sets
    val targetText: String
        get() = if (targetMin == targetMax) "$targetMin ${unit.short}" else "$targetMin-$targetMax ${unit.short}"
}

data class Session(
    val id: Long,
    val dayName: String,
    val focus: String,
    val week: WeekType,
    val finished: Boolean,
    val exercises: List<SessionExercise>,
) {
    val totalSets: Int get() = exercises.sumOf { it.sets }
    val completedSets: Int get() = exercises.sumOf { it.doneSets.size }
}

data class HistoryItem(
    val sessionId: Long,
    val dayName: String,
    val finishedAt: Long,
    val minutes: Long,
    val sets: Int,
    val phase: RunningPhase,
)

/** Día que sigue al último terminado; el primero si aún no hay historial. */
fun nextDay(days: List<WorkoutDay>, lastDayId: Long?): WorkoutDay? {
    if (days.isEmpty()) return null
    val ordered = days.sortedBy { it.position }
    val index = ordered.indexOfFirst { it.id == lastDayId }
    return ordered[(index + 1) % ordered.size]
}

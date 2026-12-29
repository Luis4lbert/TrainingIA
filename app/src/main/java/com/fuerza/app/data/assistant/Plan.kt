package com.fuerza.app.data.assistant

import com.fuerza.app.data.DaySeed
import com.fuerza.app.data.ExerciseSeed
import com.fuerza.app.data.RoutineSeed
import com.fuerza.app.domain.TargetUnit
import kotlinx.serialization.Serializable

@Serializable
data class PlanDay(val name: String, val focus: String, val exercises: List<PlanExercise>)

@Serializable
data class PlanExercise(
    val exerciseId: String,
    val sets: Int,
    val min: Int,
    val max: Int,
    val unit: TargetUnit,
    val perSide: Boolean,
    val restMin: Int,
    val restMax: Int,
    val note: String,
)

/** Límites fijos: el modelo no puede saltárselos aunque el usuario se lo pida. */
object PlanLimits {
    val days = 1..6
    val exercisesPerDay = 1..10
    val setsPerExercise = 1..5
    const val MAX_SETS_PER_DAY = 25
    val rest = 0..300

    fun target(unit: TargetUnit) = when (unit) {
        TargetUnit.REPS -> 1..30
        TargetUnit.SECONDS -> 5..180
        TargetUnit.METERS -> 5..100
    }
}

/** Primer problema de la propuesta, o nulo si se puede aplicar. */
fun List<PlanDay>.problem(isKnown: (String) -> Boolean): String? {
    if (size !in PlanLimits.days) return "tiene $size días"
    forEach { day ->
        if (day.name.isBlank()) return "tiene un día sin nombre"
        if (day.exercises.size !in PlanLimits.exercisesPerDay) return "${day.name} tiene ${day.exercises.size} ejercicios"
        if (day.exercises.sumOf { it.sets } > PlanLimits.MAX_SETS_PER_DAY) return "${day.name} tiene demasiadas series"
        day.exercises.forEach {
            val range = PlanLimits.target(it.unit)
            when {
                !isKnown(it.exerciseId) -> return "usa un ejercicio que no está en la app"
                it.sets !in PlanLimits.setsPerExercise -> return "un ejercicio de ${day.name} tiene ${it.sets} series"
                it.min > it.max || it.min !in range || it.max !in range ->
                    return "un ejercicio de ${day.name} tiene un objetivo fuera de rango"
                it.restMin > it.restMax || it.restMin !in PlanLimits.rest || it.restMax !in PlanLimits.rest ->
                    return "un descanso de ${day.name} está fuera de rango"
            }
        }
    }
    return null
}

fun List<PlanDay>.toRoutine(name: String) = RoutineSeed(
    name,
    map { day ->
        DaySeed(
            day.name, day.focus,
            day.exercises.map {
                ExerciseSeed(
                    exerciseId = it.exerciseId, sets = it.sets, target = it.min..it.max,
                    rest = if (it.restMax > 0) it.restMin..it.restMax else null,
                    unit = it.unit, perSide = it.perSide, note = it.note,
                )
            },
        )
    },
)

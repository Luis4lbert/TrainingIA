package com.fuerza.app.domain

import kotlin.math.max
import kotlin.math.roundToInt

/** Ciclo del plan de carrera. Orienta la generación del siguiente plan de fuerza. */
enum class RunCycle(val label: String) {
    BASE("Base"),
    BUILD("Construcción"),
    SPECIFIC("Específico"),
    PRE_RACE("Pre carrera"),
}

/** Tipo de semana dentro del ciclo. Ajusta las series del entrenamiento de hoy. */
enum class WeekType(val label: String, val volumeFactor: Double) {
    LOAD("Carga", 1.0),
    DELOAD("Descarga", 0.6),
    TAPER("Taper", 0.5),
    RACE("Carrera", 0.0),
}

data class RunningPhase(val cycle: RunCycle, val week: WeekType) {
    companion object {
        val Default = RunningPhase(RunCycle.BASE, WeekType.LOAD)
    }
}

/** Series que tocan según la semana: al menos una, salvo en semana de carrera. */
fun adjustedSets(plannedSets: Int, week: WeekType): Int =
    if (week == WeekType.RACE) 0 else max(1, (plannedSets * week.volumeFactor).roundToInt())

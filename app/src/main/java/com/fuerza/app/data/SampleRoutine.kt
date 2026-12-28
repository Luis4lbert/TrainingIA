package com.fuerza.app.data

import com.fuerza.app.domain.TargetUnit

class SampleDay(val name: String, val focus: String, val items: List<SampleItem>)

class SampleItem(
    val exerciseId: String,
    val sets: Int,
    val min: Int,
    val max: Int,
    val rest: Int = 90,
    val unit: TargetUnit = TargetUnit.REPS,
)

/** Rutina de EJEMPLO para estrenar la app. Se reemplaza por la rutina real. */
val sampleRoutine = listOf(
    SampleDay(
        "Día A", "Pierna y core",
        listOf(
            SampleItem("goblet-squat", 3, 8, 10),
            SampleItem("dumbbell-romanian-deadlift", 3, 8, 10),
            SampleItem("step-up", 3, 8, 8),
            SampleItem("standing-calf-raise", 3, 12, 15, rest = 60),
            SampleItem("plank", 3, 30, 45, rest = 45, unit = TargetUnit.SECONDS),
        ),
    ),
    SampleDay(
        "Día B", "Torso y core",
        listOf(
            SampleItem("dumbbell-bench-press", 3, 8, 10),
            SampleItem("seated-row", 3, 10, 12),
            SampleItem("standing-dumbbell-press", 3, 8, 10),
            SampleItem("lat-pulldown", 3, 10, 12),
            SampleItem("dead-bug", 3, 8, 10, rest = 45),
        ),
    ),
    SampleDay(
        "Día C", "Fuerza a una pierna",
        listOf(
            SampleItem("bulgarian-split-squat", 3, 8, 8),
            SampleItem("single-leg-romanian-deadlift", 3, 8, 8),
            SampleItem("hip-thrust", 3, 10, 10),
            SampleItem("seated-calf-raise", 3, 12, 15, rest = 60),
            SampleItem("side-plank", 3, 20, 30, rest = 45, unit = TargetUnit.SECONDS),
        ),
    ),
)

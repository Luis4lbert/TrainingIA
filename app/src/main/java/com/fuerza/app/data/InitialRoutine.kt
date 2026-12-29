package com.fuerza.app.data

import com.fuerza.app.domain.TargetUnit

class RoutineSeed(val name: String, val days: List<DaySeed>)

class DaySeed(val name: String, val focus: String, val items: List<ExerciseSeed>)

/** [rest] nulo = el plan no indica descanso. */
class ExerciseSeed(
    val exerciseId: String,
    val sets: Int,
    val target: IntRange,
    val rest: IntRange? = null,
    val unit: TargetUnit = TargetUnit.REPS,
    val perSide: Boolean = false,
    val note: String,
)

/** Rutina actual de Luis. Para cargar otra desde el código, cambia también el nombre. */
val initialRoutine = RoutineSeed(
    name = "Rutina de diciembre 2026",
    days = listOf(
        DaySeed(
            "Lunes", "Fuerza general",
            listOf(
                ExerciseSeed(
                    "leg-press", 3, 8..12, rest = 90..120,
                    note = "Baja hasta donde puedas mantener la pelvis apoyada y el movimiento controlado.",
                ),
                ExerciseSeed(
                    "dumbbell-romanian-deadlift", 2, 8..10, rest = 90..90,
                    note = "Lleva la cadera hacia atrás con las rodillas ligeramente flexionadas. Mantén la espalda neutra y no bajes más de lo que permita tu movilidad.",
                ),
                ExerciseSeed(
                    "machine-chest-press", 3, 8..12, rest = 60..90,
                    note = "Mantén los hombros estables y evita bloquear los codos con fuerza al extender.",
                ),
                ExerciseSeed(
                    "seated-row", 3, 10..12, rest = 60..90,
                    note = "Lleva los codos hacia atrás sin balancear el tronco.",
                ),
                ExerciseSeed(
                    "standing-calf-raise", 2, 12..15, rest = 60..60,
                    note = "Haz una pausa arriba y baja lentamente. Comienza con una carga moderada para readaptar los gemelos y el tendón de Aquiles.",
                ),
            ),
        ),
        DaySeed(
            "Miércoles", "Tren superior y core",
            listOf(
                ExerciseSeed(
                    "lat-pulldown", 3, 10..12,
                    note = "Lleva la barra hacia la parte superior del pecho, sin tirar de ella detrás del cuello.",
                ),
                ExerciseSeed(
                    "incline-dumbbell-press", 3, 8..12,
                    note = "Complementa el trabajo de pecho del lunes y desarrolla hombros y tríceps.",
                ),
                ExerciseSeed(
                    "seated-leg-curl", 2, 10..12,
                    note = "Dosis moderada para los isquiotibiales, sin cargar demasiado las piernas a mitad de semana.",
                ),
                ExerciseSeed(
                    "lateral-raise", 2, 12..15,
                    note = "Usa mancuernas ligeras y evita impulsarte con el cuerpo. Puedes alternarlas con el suitcase carry y la plancha.",
                ),
                ExerciseSeed(
                    "suitcase-carry", 2, 20..30, unit = TargetUnit.METERS, perSide = true,
                    note = "Mantén el tronco recto. No permitas que el peso te incline.",
                ),
                ExerciseSeed(
                    "plank", 2, 30..45, unit = TargetUnit.SECONDS,
                    note = "Mantén el abdomen contraído, la espalda neutra y la respiración normal.",
                ),
            ),
        ),
        DaySeed(
            "Viernes", "Cadena posterior y estabilidad para correr",
            listOf(
                ExerciseSeed(
                    "goblet-squat", 2, 8..10,
                    note = "Baja de manera controlada con un peso moderado; este día no buscas agotar los cuádriceps.",
                ),
                ExerciseSeed(
                    "hip-thrust", 2, 10..12,
                    note = "Movimiento controlado, sin hiperextender la espalda al llegar arriba.",
                ),
                ExerciseSeed(
                    "step-up", 2, 8..8, perSide = true,
                    note = "Usa una plataforma baja o moderada y empieza sin peso. Evita impulsarte con la pierna que queda abajo.",
                ),
                ExerciseSeed(
                    "seated-calf-raise", 2, 12..15,
                    note = "Empieza ligero y sin molestias en el tendón de Aquiles.",
                ),
                ExerciseSeed(
                    "chest-supported-row", 2, 10..12,
                    note = "Trabaja la espalda sin tener que estabilizar tanto el tronco.",
                ),
            ),
        ),
    ),
)

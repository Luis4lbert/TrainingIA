package com.fuerza.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RoutineEntity::class, WorkoutDayEntity::class, RoutineExerciseEntity::class,
        WorkoutSessionEntity::class, SetLogEntity::class, RunningPhaseEntity::class,
    ],
    version = 1,
)
abstract class FuerzaDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
}

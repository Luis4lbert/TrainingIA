package com.fuerza.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RoutineEntity::class, WorkoutDayEntity::class, RoutineExerciseEntity::class,
        WorkoutSessionEntity::class, SetLogEntity::class, RunningPhaseEntity::class,
    ],
    version = 2,
)
abstract class FuerzaDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
}

/** Agrega el descanso máximo, "por lado" y las indicaciones de cada ejercicio. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN restMaxSeconds INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN perSide INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN note TEXT NOT NULL DEFAULT ''")
    }
}

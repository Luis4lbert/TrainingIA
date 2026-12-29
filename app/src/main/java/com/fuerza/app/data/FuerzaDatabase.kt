package com.fuerza.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RoutineEntity::class, WorkoutDayEntity::class, RoutineExerciseEntity::class,
        WorkoutSessionEntity::class, SetLogEntity::class, RunningPhaseEntity::class,
        ChatMessageEntity::class,
    ],
    version = 3,
)
abstract class FuerzaDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun chatDao(): ChatDao
}

/** Agrega el descanso máximo, "por lado" y las indicaciones de cada ejercicio. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN restMaxSeconds INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN perSide INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE routine_exercise ADD COLUMN note TEXT NOT NULL DEFAULT ''")
    }
}

/** Agrega la conversación con el asistente. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `chat_message` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`fromUser` INTEGER NOT NULL, `text` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`plan` TEXT, `planState` TEXT)",
        )
    }
}

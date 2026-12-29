package com.fuerza.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Resumen de un ejercicio en una sesión terminada, para dar contexto al asistente. */
data class LogSummaryRow(
    val sessionId: Long,
    val exerciseId: String,
    val sets: Int,
    val maxWeightKg: Double,
    val minReps: Int,
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_message ORDER BY id")
    fun messages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_message ORDER BY id DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_message WHERE id = :id")
    suspend fun message(id: Long): ChatMessageEntity?

    @Insert suspend fun insert(message: ChatMessageEntity): Long

    @Query("UPDATE chat_message SET planState = :state WHERE id = :id")
    suspend fun setPlanState(id: Long, state: PlanState)

    /** Una propuesta nueva deja sin efecto a las que seguían pendientes. */
    @Query("UPDATE chat_message SET planState = 'REJECTED' WHERE planState = 'PENDING'")
    suspend fun rejectPending()

    @Query("DELETE FROM chat_message")
    suspend fun clear()

    @Query(
        """
        SELECT sessionId, exerciseId, COUNT(*) AS sets, MAX(weightKg) AS maxWeightKg, MIN(reps) AS minReps
        FROM set_log WHERE sessionId IN (:sessionIds)
        GROUP BY sessionId, exerciseId ORDER BY MIN(id)
        """,
    )
    suspend fun logSummary(sessionIds: List<Long>): List<LogSummaryRow>
}

package com.mattanis.onesec.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InterceptionEventDao {
    @Insert
    suspend fun insert(event: InterceptionEventEntity): Long

    @Query("UPDATE interception_events SET outcome = :outcome WHERE id = :id")
    suspend fun updateOutcome(id: Long, outcome: String)

    @Query(
        "SELECT COUNT(*) FROM interception_events " +
            "WHERE package_name = :packageName AND timestamp_ms >= :sinceMs",
    )
    suspend fun countAttemptsSince(packageName: String, sinceMs: Long): Int

    @Query("SELECT * FROM interception_events ORDER BY timestamp_ms DESC")
    fun observeAll(): Flow<List<InterceptionEventEntity>>

    @Query("DELETE FROM interception_events")
    suspend fun clearAll()
}

package com.mattanis.onesec.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LimitGroupDao {
    @Query("SELECT * FROM limit_groups ORDER BY created_at_ms ASC")
    fun observeAll(): Flow<List<LimitGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: LimitGroupEntity): Long

    @Query("UPDATE limit_groups SET enabled = :enabled WHERE id = :groupId")
    suspend fun setEnabled(groupId: Long, enabled: Boolean)

    @Query("DELETE FROM limit_groups WHERE id = :groupId")
    suspend fun deleteById(groupId: Long)
}

@Dao
interface AppUsageSessionDao {
    @Insert
    suspend fun insert(session: AppUsageSessionEntity): Long

    @Query("SELECT * FROM app_usage_sessions WHERE end_ms >= :sinceMs ORDER BY start_ms DESC")
    fun observeSince(sinceMs: Long): Flow<List<AppUsageSessionEntity>>

    @Query("SELECT * FROM app_usage_sessions ORDER BY start_ms DESC")
    fun observeAll(): Flow<List<AppUsageSessionEntity>>

    @Query("DELETE FROM app_usage_sessions")
    suspend fun clearAll()
}

@Dao
interface BlockEventDao {
    @Insert
    suspend fun insert(event: BlockEventEntity): Long

    @Query("SELECT * FROM block_events ORDER BY timestamp_ms DESC")
    fun observeAll(): Flow<List<BlockEventEntity>>

    @Query("SELECT COUNT(*) FROM block_events WHERE group_id = :groupId AND timestamp_ms >= :sinceMs")
    suspend fun countForGroupSince(groupId: Long, sinceMs: Long): Int

    @Query("DELETE FROM block_events")
    suspend fun clearAll()
}

@Dao
interface PhoneUnlockDao {
    @Insert
    suspend fun insert(unlock: PhoneUnlockEntity): Long

    @Query("SELECT * FROM phone_unlocks ORDER BY timestamp_ms DESC")
    fun observeAll(): Flow<List<PhoneUnlockEntity>>

    @Query("DELETE FROM phone_unlocks")
    suspend fun clearAll()
}

package com.mattanis.onesec.core.data

import com.mattanis.onesec.core.data.db.AppUsageSessionDao
import com.mattanis.onesec.core.data.db.AppUsageSessionEntity
import com.mattanis.onesec.core.data.db.BlockEventDao
import com.mattanis.onesec.core.data.db.BlockEventEntity
import com.mattanis.onesec.core.data.db.LimitGroupDao
import com.mattanis.onesec.core.data.db.LimitGroupEntity
import com.mattanis.onesec.core.data.db.PhoneUnlockDao
import com.mattanis.onesec.core.data.db.PhoneUnlockEntity
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.PhoneUnlockRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface LimitRepository {
    fun observeGroups(): Flow<List<LimitGroup>>
    fun observeUsageSessions(): Flow<List<AppUsageSessionRecord>>
    fun observeBlockEvents(): Flow<List<BlockEventRecord>>
    fun observePhoneUnlocks(): Flow<List<PhoneUnlockRecord>>

    suspend fun saveGroup(group: LimitGroup): Long
    suspend fun setGroupEnabled(groupId: Long, enabled: Boolean)
    suspend fun deleteGroup(groupId: Long)
    suspend fun recordUsageSession(packageName: String, startMs: Long, endMs: Long)
    suspend fun recordBlockEvent(groupId: Long, groupName: String, packageName: String)
    suspend fun recordPhoneUnlock()
    suspend fun countBlocksForGroupSince(groupId: Long, sinceMs: Long): Int
    suspend fun clearHistory()
}

class RoomLimitRepository(
    private val groupDao: LimitGroupDao,
    private val sessionDao: AppUsageSessionDao,
    private val blockDao: BlockEventDao,
    private val unlockDao: PhoneUnlockDao,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : LimitRepository {

    override fun observeGroups(): Flow<List<LimitGroup>> =
        groupDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeUsageSessions(): Flow<List<AppUsageSessionRecord>> =
        sessionDao.observeAll().map { entities -> entities.map { it.toRecord() } }

    override fun observeBlockEvents(): Flow<List<BlockEventRecord>> =
        blockDao.observeAll().map { entities -> entities.map { it.toRecord() } }

    override fun observePhoneUnlocks(): Flow<List<PhoneUnlockRecord>> =
        unlockDao.observeAll().map { entities -> entities.map { it.toRecord() } }

    override suspend fun saveGroup(group: LimitGroup): Long {
        val normalized = if (group.createdAtMs <= 0L) {
            group.copy(createdAtMs = clockMs())
        } else {
            group
        }
        return groupDao.upsert(LimitGroupEntity.fromDomain(normalized))
    }

    override suspend fun setGroupEnabled(groupId: Long, enabled: Boolean) {
        groupDao.setEnabled(groupId, enabled)
    }

    override suspend fun deleteGroup(groupId: Long) {
        groupDao.deleteById(groupId)
    }

    override suspend fun recordUsageSession(packageName: String, startMs: Long, endMs: Long) {
        if (packageName.isBlank() || endMs - startMs < MIN_RECORDABLE_SESSION_MS) return
        sessionDao.insert(
            AppUsageSessionEntity(
                packageName = packageName,
                startMs = startMs,
                endMs = endMs,
            ),
        )
    }

    override suspend fun recordBlockEvent(groupId: Long, groupName: String, packageName: String) {
        blockDao.insert(
            BlockEventEntity(
                groupId = groupId,
                groupName = groupName,
                packageName = packageName,
                timestampMs = clockMs(),
            ),
        )
    }

    override suspend fun recordPhoneUnlock() {
        unlockDao.insert(PhoneUnlockEntity(timestampMs = clockMs()))
    }

    override suspend fun countBlocksForGroupSince(groupId: Long, sinceMs: Long): Int =
        blockDao.countForGroupSince(groupId, sinceMs)

    override suspend fun clearHistory() {
        sessionDao.clearAll()
        blockDao.clearAll()
        unlockDao.clearAll()
    }

    private companion object {
        const val MIN_RECORDABLE_SESSION_MS = 1_000L
    }
}

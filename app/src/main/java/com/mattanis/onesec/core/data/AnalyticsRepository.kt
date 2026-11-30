package com.mattanis.onesec.core.data

import com.mattanis.onesec.core.analytics.AnalyticsCalculator
import com.mattanis.onesec.core.analytics.AppAttemptSummary
import com.mattanis.onesec.core.analytics.InterceptionEventRecord
import com.mattanis.onesec.core.analytics.InterceptionOutcome
import com.mattanis.onesec.core.data.db.InterceptionEventDao
import com.mattanis.onesec.core.data.db.InterceptionEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AnalyticsRepository {
    suspend fun recordAttemptStart(packageName: String, delaySeconds: Int): Long
    suspend fun updateOutcome(eventId: Long, outcome: InterceptionOutcome)
    suspend fun getAppAttemptSummary(packageName: String): AppAttemptSummary
    fun observeAllEvents(): Flow<List<InterceptionEventRecord>>
    suspend fun clearAll()
}

class RoomAnalyticsRepository(
    private val dao: InterceptionEventDao,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : AnalyticsRepository {

    override suspend fun recordAttemptStart(packageName: String, delaySeconds: Int): Long {
        val now = clockMs()
        return dao.insert(
            InterceptionEventEntity(
                packageName = packageName,
                timestampMs = now,
                delaySeconds = delaySeconds,
                outcome = InterceptionOutcome.ABANDONED.name,
            ),
        )
    }

    override suspend fun updateOutcome(eventId: Long, outcome: InterceptionOutcome) {
        if (eventId <= 0L) return
        dao.updateOutcome(eventId, outcome.name)
    }

    override suspend fun getAppAttemptSummary(packageName: String): AppAttemptSummary {
        val now = clockMs()
        val count24h = dao.countAttemptsSince(packageName, now - AnalyticsCalculator.DAY_MS)
        val count7d = dao.countAttemptsSince(packageName, now - AnalyticsCalculator.WEEK_MS)
        return AppAttemptSummary(
            attemptsLast24h = count24h,
            attemptsLast7d = count7d,
        )
    }

    override fun observeAllEvents(): Flow<List<InterceptionEventRecord>> =
        dao.observeAll().map { entities -> entities.map { it.toRecord() } }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}

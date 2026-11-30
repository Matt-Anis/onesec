package com.mattanis.onesec.core.analytics

enum class InterceptionOutcome {
    ABANDONED,
    LEFT,
    CONTINUED;

    val isResisted: Boolean
        get() = this != CONTINUED

    companion object {
        fun fromRaw(raw: String): InterceptionOutcome =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ABANDONED
    }
}

data class InterceptionEventRecord(
    val id: Long,
    val packageName: String,
    val timestampMs: Long,
    val delaySeconds: Int,
    val outcome: InterceptionOutcome,
)

data class AppAttemptSummary(
    val attemptsLast24h: Int,
    val attemptsLast7d: Int,
)

data class DayBucket(
    val dayLabel: String,
    val attempts: Int,
    val resisted: Int,
    val continued: Int,
)

data class AppAnalyticsRow(
    val packageName: String,
    val attemptsLast24h: Int,
    val attemptsLast7d: Int,
    val totalAttempts: Int,
    val resisted: Int,
    val continued: Int,
    val resistanceRatePercent: Int,
)

data class TimeOfDayBucket(
    val label: String,
    val rangeLabel: String,
    val attempts: Int,
)

data class AnalyticsOverview(
    val attemptsLast24h: Int = 0,
    val attemptsLast7d: Int = 0,
    val totalAttempts: Int = 0,
    val resistedLast24h: Int = 0,
    val resistedLast7d: Int = 0,
    val totalResisted: Int = 0,
    val totalContinued: Int = 0,
    val resistanceRatePercent: Int = 0,
    val totalPauseSeconds: Int = 0,
    val estimatedMinutesSaved: Int = 0,
    val dailyAverage7d: Double = 0.0,
    val dailyTrend: List<DayBucket> = emptyList(),
    val appBreakdown: List<AppAnalyticsRow> = emptyList(),
    val timeOfDayBuckets: List<TimeOfDayBucket> = emptyList(),
    val peakTimeOfDay: TimeOfDayBucket? = null,
)

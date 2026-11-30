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

enum class AnalyticsRange(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    AVERAGE("Avg"),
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

data class HourlyPoint(
    val hour: Int,
    val value: Float,
)

data class TrendBar(
    val label: String,
    val attempts: Float,
    val resisted: Float,
    val isHighlighted: Boolean = false,
)

data class AppRangeRow(
    val packageName: String,
    val attempts: Int,
    val dailyAverage: Float,
    val resisted: Int,
    val resistanceRatePercent: Int,
)

data class RangeAnalyticsSnapshot(
    val range: AnalyticsRange = AnalyticsRange.WEEK,
    val periodOffset: Int = 0,
    val periodLabel: String = "",
    val canStepForward: Boolean = false,
    val totalAllTimeEvents: Int = 0,
    val activeDaysSpan: Int = 1,
    val attempts: Int = 0,
    val resisted: Int = 0,
    val continued: Int = 0,
    val dailyAverageAttempts: Float = 0f,
    val dailyAverageResisted: Float = 0f,
    val resistanceRatePercent: Int = 0,
    val totalPauseSeconds: Int = 0,
    val estimatedMinutesSaved: Int = 0,
    val hourlyCurve: List<HourlyPoint> = List(24) { HourlyPoint(it, 0f) },
    val allTimeHourlyAverageCurve: List<HourlyPoint> = List(24) { HourlyPoint(it, 0f) },
    val peakHour: Int? = null,
    val peakHourValue: Float = 0f,
    val trendTitle: String? = null,
    val trendBars: List<TrendBar> = emptyList(),
    val appRows: List<AppRangeRow> = emptyList(),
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

data class AnalyticsOverview(
    val attemptsLast24h: Int = 0,
    val attemptsLast7d: Int = 0,
    val totalAttempts: Int = 0,
    val resistedLast24h: Int = 0,
    val resistedLast7d: Int = 0,
    val totalResisted: Int = 0,
    val appBreakdown: List<AppAnalyticsRow> = emptyList(),
)

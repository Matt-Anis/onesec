package com.mattanis.onesec.core.model

enum class LimitScope(val label: String) {
    COMBINED("Combined"),
    PER_APP("Per app");

    companion object {
        fun fromRaw(raw: String?): LimitScope =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMBINED
    }
}

enum class LimitPeriod(val label: String, val shortLabel: String) {
    PER_HOUR("Per hour", "Hourly"),
    PER_DAY("Per day", "Daily");

    companion object {
        fun fromRaw(raw: String?): LimitPeriod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PER_DAY
    }
}

data class LimitGroup(
    val id: Long = 0L,
    val name: String,
    val packageNames: Set<String>,
    val limitMinutes: Int,
    val scope: LimitScope = LimitScope.COMBINED,
    val period: LimitPeriod = LimitPeriod.PER_DAY,
    val enabled: Boolean = true,
    val createdAtMs: Long = 0L,
) {
    val limitMs: Long
        get() = limitMinutes.coerceIn(MIN_LIMIT_MINUTES, MAX_LIMIT_MINUTES) * 60_000L

    companion object {
        const val MIN_LIMIT_MINUTES: Int = 1
        const val MAX_LIMIT_MINUTES: Int = 720
        val PresetsMinutes: List<Int> = listOf(1, 15, 30, 45, 60)

        fun clampMinutes(minutes: Int): Int =
            minutes.coerceIn(MIN_LIMIT_MINUTES, MAX_LIMIT_MINUTES)
    }
}

data class AppUsageSessionRecord(
    val id: Long = 0L,
    val packageName: String,
    val startMs: Long,
    val endMs: Long,
)

data class BlockEventRecord(
    val id: Long = 0L,
    val groupId: Long,
    val groupName: String,
    val packageName: String,
    val timestampMs: Long,
)

data class PhoneUnlockRecord(
    val id: Long = 0L,
    val timestampMs: Long,
)

data class LiveForegroundSession(
    val packageName: String,
    val startedAtMs: Long,
)

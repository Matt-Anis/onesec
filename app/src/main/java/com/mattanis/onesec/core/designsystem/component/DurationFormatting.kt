package com.mattanis.onesec.core.designsystem.component

object DurationFormatting {
    const val MIN_PAUSE_SECONDS: Int = 5
    const val MAX_PAUSE_SECONDS: Int = 300
    const val STEP_SECONDS: Int = 5

    val DefaultPresetsSeconds: List<Int> = listOf(10, 20, 30, 45, 60)

    fun clamp(seconds: Int): Int = seconds.coerceIn(MIN_PAUSE_SECONDS, MAX_PAUSE_SECONDS)

    fun stepBy(currentSeconds: Int, deltaSeconds: Int): Int =
        clamp(currentSeconds + deltaSeconds)

    fun formatCompact(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val minutes = safe / 60
        val remSeconds = safe % 60
        return when {
            minutes == 0 -> "${remSeconds}s"
            remSeconds == 0 -> "${minutes}m"
            else -> "${minutes}m ${remSeconds}s"
        }
    }

    fun formatVerbose(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val minutes = safe / 60
        val remSeconds = safe % 60
        return when {
            minutes == 0 -> "$remSeconds ${if (remSeconds == 1) "second" else "seconds"}"
            remSeconds == 0 -> "$minutes ${if (minutes == 1) "minute" else "minutes"}"
            else -> "${minutes}m ${remSeconds}s"
        }
    }
}

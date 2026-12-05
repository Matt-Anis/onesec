package com.mattanis.onesec.core.designsystem.component

import kotlin.math.ceil

data class CooldownCountdownSnapshot(
    val remainingSeconds: Int,
    val progress: Float,
    val isUnlocked: Boolean,
)

object CooldownCountdown {
    const val DEFAULT_DURATION_SECONDS: Int = 30

    fun compute(
        elapsedMs: Long,
        totalSeconds: Int = DEFAULT_DURATION_SECONDS,
    ): CooldownCountdownSnapshot {
        val safeTotalSeconds = totalSeconds.coerceAtLeast(1)
        val totalMs = safeTotalSeconds * 1_000L
        val safeElapsedMs = elapsedMs.coerceIn(0L, totalMs)
        val remainingMs = (totalMs - safeElapsedMs).coerceAtLeast(0L)
        val remainingSeconds = if (remainingMs == 0L) {
            0
        } else {
            ceil(remainingMs / 1_000.0).toInt().coerceIn(1, safeTotalSeconds)
        }
        val progress = (safeElapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        return CooldownCountdownSnapshot(
            remainingSeconds = remainingSeconds,
            progress = progress,
            isUnlocked = remainingMs == 0L,
        )
    }

    fun isWeakeningGuardDelay(
        currentCustomDelaySeconds: Int?,
        globalDelaySeconds: Int,
        nextCustomDelaySeconds: Int?,
    ): Boolean {
        val currentEffective = DurationFormatting.clamp(currentCustomDelaySeconds ?: globalDelaySeconds)
        val nextEffective = DurationFormatting.clamp(nextCustomDelaySeconds ?: globalDelaySeconds)
        return nextEffective < currentEffective
    }
}

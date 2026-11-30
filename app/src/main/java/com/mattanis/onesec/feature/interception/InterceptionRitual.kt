package com.mattanis.onesec.feature.interception

import kotlin.math.ceil
import kotlin.math.pow

data class RitualProgressSnapshot(
    val linearProgress: Float,
    val liquidFillProgress: Float,
    val remainingSeconds: Int,
    val isComplete: Boolean,
)

object InterceptionRitual {
    // Slow start, accelerating smoothly toward the end:
    // t = 0.25 -> ~3.6% | t = 0.50 -> ~19% | t = 0.75 -> ~50% | t = 1.00 -> 100%
    private const val EASE_IN_EXPONENT = 2.4

    fun visualFill(linearProgress: Float): Float {
        val t = linearProgress.coerceIn(0f, 1f)
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        return t.toDouble().pow(EASE_IN_EXPONENT).toFloat().coerceIn(0f, 1f)
    }

    fun snapshot(
        totalDelaySeconds: Int,
        elapsedMs: Long,
    ): RitualProgressSnapshot {
        val totalMs = totalDelaySeconds.coerceAtLeast(1) * 1_000L
        val clampedElapsed = elapsedMs.coerceIn(0L, totalMs)
        val remainingMs = (totalMs - clampedElapsed).coerceAtLeast(0L)
        val linear = (clampedElapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        val isComplete = remainingMs == 0L
        val remainingSeconds = if (isComplete) {
            0
        } else {
            ceil(remainingMs / 1_000.0).toInt().coerceAtLeast(1)
        }
        val fill = if (isComplete) 1f else visualFill(linear)

        return RitualProgressSnapshot(
            linearProgress = linear,
            liquidFillProgress = fill,
            remainingSeconds = remainingSeconds,
            isComplete = isComplete,
        )
    }

    /**
     * Smooth wave amplitude envelope: gentle slosh while filling, settles still at 0% and 100%.
     */
    fun waveEnvelope(liquidFillProgress: Float): Float {
        val p = liquidFillProgress.coerceIn(0f, 1f)
        if (p <= 0.01f || p >= 0.995f) return 0f
        val edgeFadeIn = (p / 0.08f).coerceIn(0f, 1f)
        val edgeFadeOut = ((1f - p) / 0.08f).coerceIn(0f, 1f)
        return minOf(edgeFadeIn, edgeFadeOut)
    }
}

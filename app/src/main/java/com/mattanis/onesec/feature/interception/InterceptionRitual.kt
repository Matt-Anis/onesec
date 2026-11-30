package com.mattanis.onesec.feature.interception

import kotlin.math.pow

data class RitualProgressSnapshot(
    val linearProgress: Float,
    val liquidFillProgress: Float,
    val isComplete: Boolean,
)

object InterceptionRitual {
    // Slow start, accelerating smoothly toward the end:
    // t = 0.25 -> ~3.6% filled | t = 0.50 -> ~19% filled | t = 0.75 -> ~50% filled | t = 1.00 -> 100%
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
        val linear = (clampedElapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        val isComplete = clampedElapsed >= totalMs
        val fill = if (isComplete) 1f else visualFill(linear)

        return RitualProgressSnapshot(
            linearProgress = linear,
            liquidFillProgress = fill,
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

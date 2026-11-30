package com.mattanis.onesec.feature.interception

import kotlin.math.ceil

data class CountdownSnapshot(
    val remainingSeconds: Int,
    val progress: Float,
    val isComplete: Boolean,
    val prompt: String,
)

object InterceptionRitual {
    private val waitingPrompts = listOf(
        "Take a quiet breath.",
        "Pause before the feed.",
        "Notice the impulse.",
        "Choose with intention.",
    )

    private const val PROMPT_ROTATION_MS = 6_000L

    fun snapshot(
        appLabel: String,
        totalDelaySeconds: Int,
        elapsedMs: Long,
    ): CountdownSnapshot {
        val safeTotalSeconds = totalDelaySeconds.coerceAtLeast(1)
        val totalMs = safeTotalSeconds * 1_000L
        val clampedElapsed = elapsedMs.coerceIn(0L, totalMs)
        val remainingMs = (totalMs - clampedElapsed).coerceAtLeast(0L)
        val isComplete = remainingMs == 0L
        val remainingSeconds = if (isComplete) {
            0
        } else {
            ceil(remainingMs / 1_000.0).toInt().coerceAtLeast(1)
        }
        val progress = (clampedElapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        val prompt = if (isComplete) {
            "Still want to open $appLabel?"
        } else {
            val index = ((clampedElapsed / PROMPT_ROTATION_MS).toInt()) % waitingPrompts.size
            waitingPrompts[index]
        }

        return CountdownSnapshot(
            remainingSeconds = remainingSeconds,
            progress = progress,
            isComplete = isComplete,
            prompt = prompt,
        )
    }
}

package com.mattanis.onesec.service

data class UsageForegroundEvent(
    val packageName: String,
    val eventType: Int,
    val timestampMs: Long,
)

data class ForegroundAppPollResult(
    val latestResumedPackage: String?,
    val latestTimestampMs: Long,
)

/**
 * Pure-Kotlin resolver over Android UsageEvents (ACTIVITY_RESUMED / legacy MOVE_TO_FOREGROUND = 1).
 * Filters out transient system/IME overlays and advances a monotonic timestamp watermark so each
 * app transition is processed exactly once without redundant churn.
 */
object ForegroundAppEventResolver {

    /** Matches android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED (and MOVE_TO_FOREGROUND on API 26-28). */
    const val EVENT_ACTIVITY_RESUMED: Int = 1

    fun resolveLatestResumed(
        events: List<UsageForegroundEvent>,
        lastProcessedTimestampMs: Long,
        transientPackages: Set<String> = InterceptionEngine.DEFAULT_TRANSIENT_PACKAGES,
    ): ForegroundAppPollResult {
        var newestPkg: String? = null
        var newestTs = lastProcessedTimestampMs

        for (event in events) {
            if (event.eventType != EVENT_ACTIVITY_RESUMED) continue
            if (event.timestampMs <= lastProcessedTimestampMs) continue

            val pkg = event.packageName.trim()
            if (pkg.isEmpty() || pkg in transientPackages) continue

            if (event.timestampMs >= newestTs) {
                newestTs = event.timestampMs
                newestPkg = pkg
            }
        }

        return ForegroundAppPollResult(
            latestResumedPackage = newestPkg,
            latestTimestampMs = newestTs,
        )
    }
}

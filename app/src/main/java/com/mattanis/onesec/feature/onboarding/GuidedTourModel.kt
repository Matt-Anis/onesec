package com.mattanis.onesec.feature.onboarding

enum class GuidedTourVisual {
    WELCOME,
    PAUSE_RITUAL,
    SESSION_RHYTHM,
    APP_LIMITS,
    INSIGHTS_AND_LIVE_STATUS,
    PERMISSIONS_READY,
}

data class GuidedTourStep(
    val id: String,
    val eyebrow: String,
    val title: String,
    val description: String,
    val highlights: List<String>,
    val visual: GuidedTourVisual,
)

object GuidedTourCatalog {

    const val GITHUB_NEW_ISSUE_URL: String = "https://github.com/Matt-Anis/onesec/issues/new"
    const val GITHUB_REPO_URL: String = "https://github.com/Matt-Anis/onesec"

    val steps: List<GuidedTourStep> = listOf(
        GuidedTourStep(
            id = "welcome",
            eyebrow = "WELCOME",
            title = "Pause before you scroll.",
            description = "onesec places a calm breath between impulse and distracting apps — 100% on-device with zero accounts and zero internet access.",
            highlights = listOf(
                "Instant launch interception with zero polling lag",
                "Private local storage — your usage never leaves your phone",
            ),
            visual = GuidedTourVisual.WELCOME,
        ),
        GuidedTourStep(
            id = "guard_ritual",
            eyebrow = "APP GUARD",
            title = "Choose apps to pause",
            description = "Select distracting apps on the Guard tab and set a global or per-app delay. After the breathing wait finishes, decide calmly whether to Leave or Continue.",
            highlights = listOf(
                "Liquid fill or Ink draw waiting animations",
                "Shows your 24h and 7-day open attempts right on the pause screen",
            ),
            visual = GuidedTourVisual.PAUSE_RITUAL,
        ),
        GuidedTourStep(
            id = "session_rhythm",
            eyebrow = "SESSION CONTROL",
            title = "Mindful rhythm, never annoying",
            description = "Optionally enable Periodic re-check to interrupt endless scrolling mid-session, and tune Re-open grace so quick app switches skip the wait.",
            highlights = listOf(
                "Optional 1m–15m mid-session check-ins while scrolling",
                "Configurable Re-open grace from Always up to 1m (default 15s)",
            ),
            visual = GuidedTourVisual.SESSION_RHYTHM,
        ),
        GuidedTourStep(
            id = "app_limits",
            eyebrow = "APP LIMITS & COOLDOWN",
            title = "Set firm time boundaries",
            description = "Group apps under hourly or daily budgets — shared across the group or applied per app. When time runs out, onesec blocks immediately, even mid-scroll.",
            highlights = listOf(
                "Combined or Per-app budgets with live mid-scroll enforcement",
                "30-second mindful cooldown before removing guards or editing limits",
            ),
            visual = GuidedTourVisual.APP_LIMITS,
        ),
        GuidedTourStep(
            id = "insights_live",
            eyebrow = "INSIGHTS & LIVE STATUS",
            title = "See patterns in real time",
            description = "Explore Guard attempts, walk-away rate, phone screen time, and pickups in Insights — plus a quiet persistent notification with a real-time timer.",
            highlights = listOf(
                "Day, Week, Month, and All-time Average views with 24h spline curves",
                "Live status bar timer for today's screen time & active limit remaining",
            ),
            visual = GuidedTourVisual.INSIGHTS_AND_LIVE_STATUS,
        ),
        GuidedTourStep(
            id = "permissions_ready",
            eyebrow = "QUICK SETUP",
            title = "Two permissions to begin",
            description = "Accessibility detects only which app opened (never reads screen text or keystrokes), and Display over apps shows your pause screen immediately.",
            highlights = listOf(
                "Skip anytime and finish setup later from Guard or Settings",
                "Replay this tour or open a GitHub issue anytime under Settings → Help",
            ),
            visual = GuidedTourVisual.PERMISSIONS_READY,
        ),
    )

    fun formatStepCounter(index: Int, total: Int = steps.size): String {
        val safeTotal = total.coerceAtLeast(1)
        val safeNumber = (index + 1).coerceIn(1, safeTotal)
        return "%02d / %02d".format(safeNumber, safeTotal)
    }

    fun progressFraction(index: Int, total: Int = steps.size): Float {
        val safeTotal = total.coerceAtLeast(1)
        val safeNumber = (index + 1).coerceIn(1, safeTotal)
        return safeNumber.toFloat() / safeTotal.toFloat()
    }
}

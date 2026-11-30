package com.mattanis.onesec.feature.interception

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.analytics.AppAttemptSummary
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun InterceptionScreen(
    appLabel: String,
    totalDelaySeconds: Int,
    attemptSummary: AppAttemptSummary?,
    sessionKey: Int = 0,
    onLeave: () -> Unit,
    onContinue: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var elapsedMs by remember(appLabel, totalDelaySeconds, sessionKey) { mutableLongStateOf(0L) }
    var animationTimeSec by remember(appLabel, totalDelaySeconds, sessionKey) { mutableFloatStateOf(0f) }

    // Smooth frame-synced animation loop (60/120Hz)
    LaunchedEffect(appLabel, totalDelaySeconds, sessionKey) {
        val totalMs = totalDelaySeconds.coerceAtLeast(1) * 1_000L
        val startNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val deltaMs = (frameNanos - startNanos) / 1_000_000L
            elapsedMs = deltaMs.coerceIn(0L, totalMs)
            animationTimeSec = deltaMs / 1_000f
            if (deltaMs >= totalMs + 1_200L) {
                break
            }
        }
    }

    val snapshot = InterceptionRitual.snapshot(
        totalDelaySeconds = totalDelaySeconds,
        elapsedMs = elapsedMs,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Minimal top app name
        OneSecText(
            text = appLabel.uppercase(),
            style = typography.label,
            color = colors.inkTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Sparse centerpiece: ghost-filled "onesec" slowly filling with liquid & small bubbles,
        // paired with small understated attempts text directly below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LiquidOnesecWordmark(
                fillProgress = snapshot.liquidFillProgress,
                timeSeconds = animationTimeSec,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
            )

            if (attemptSummary != null) {
                Spacer(modifier = Modifier.height(22.dp))
                val todayLabel = if (attemptSummary.attemptsLast24h == 1) "attempt" else "attempts"
                OneSecText(
                    text = "${attemptSummary.attemptsLast24h} $todayLabel in 24h  ·  ${attemptSummary.attemptsLast7d} in the past week",
                    style = typography.caption,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Minimal bottom controls — Leave always stays anchored; Continue fades in quietly when full
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OneSecButton(
                label = "Leave",
                onClick = onLeave,
                style = OneSecButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = snapshot.isComplete,
                    enter = fadeIn(
                        tween(
                            durationMillis = OneSecMotion.DurationRitualMs,
                            easing = OneSecMotion.EasingMeasured,
                        ),
                    ),
                ) {
                    OneSecButton(
                        label = "Continue to $appLabel",
                        onClick = onContinue,
                        style = OneSecButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

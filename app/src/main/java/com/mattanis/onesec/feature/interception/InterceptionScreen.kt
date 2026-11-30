package com.mattanis.onesec.feature.interception

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.analytics.AppAttemptSummary
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecVerticalHairline
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.PauseConfigResolver
import kotlinx.coroutines.delay

@Composable
fun InterceptionScreen(
    appLabel: String,
    totalDelaySeconds: Int,
    cooldownMinutes: Int,
    attemptSummary: AppAttemptSummary?,
    sessionKey: Int = 0,
    onLeave: () -> Unit,
    onContinue: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var elapsedMs by remember(appLabel, totalDelaySeconds, sessionKey) { mutableLongStateOf(0L) }

    LaunchedEffect(appLabel, totalDelaySeconds, sessionKey) {
        val totalMs = totalDelaySeconds.coerceAtLeast(1) * 1_000L
        val startTime = System.currentTimeMillis()
        while (true) {
            val currentElapsed = (System.currentTimeMillis() - startTime).coerceAtMost(totalMs)
            elapsedMs = currentElapsed
            if (currentElapsed >= totalMs) break
            delay(50L)
        }
    }

    val snapshot = InterceptionRitual.snapshot(
        appLabel = appLabel,
        totalDelaySeconds = totalDelaySeconds,
        elapsedMs = elapsedMs,
    )

    val breathingTransition = rememberInfiniteTransition(label = "onesec_breath")
    val breathScale by breathingTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = OneSecMotion.EasingMeasured),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "onesec_breath_scale",
    )
    val breathAlpha by breathingTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = OneSecMotion.EasingMeasured),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "onesec_breath_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Subtle architectural breathing ring in the background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.42f)
            val baseRadius = size.minDimension * 0.34f
            drawCircle(
                color = colors.accent.copy(alpha = if (snapshot.isComplete) 0.06f else breathAlpha * 0.35f),
                radius = baseRadius * breathScale,
                center = center,
            )
            drawCircle(
                color = colors.hairlineStrong.copy(alpha = if (snapshot.isComplete) 0.35f else breathAlpha + 0.25f),
                radius = baseRadius * breathScale,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top editorial header
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneSecText(
                        text = "ONESEC · PAUSE",
                        style = typography.label,
                        color = colors.accent,
                    )
                    OneSecText(
                        text = appLabel.uppercase(),
                        style = typography.label,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                OneSecHairline()
            }

            // Centerpiece ritual statement + countdown + 24h / 7d attempt awareness
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(
                    targetState = snapshot.prompt,
                    transitionSpec = {
                        fadeIn(
                            tween(
                                durationMillis = OneSecMotion.DurationRitualMs,
                                easing = OneSecMotion.EasingMeasured,
                            ),
                        ) togetherWith fadeOut(
                            tween(
                                durationMillis = OneSecMotion.DurationMeasuredMs,
                                easing = OneSecMotion.EasingMeasured,
                            ),
                        )
                    },
                    label = "onesec_ritual_prompt",
                ) { promptText ->
                    OneSecText(
                        text = promptText,
                        style = typography.ritualDisplay,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                OneSecText(
                    text = if (snapshot.isComplete) {
                        "Ready"
                    } else {
                        DurationFormatting.formatCompact(snapshot.remainingSeconds)
                    },
                    style = typography.countdown,
                    color = if (snapshot.isComplete) colors.inkSecondary else colors.accent,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                OneSecProgressLine(
                    progress = snapshot.progress,
                    progressColor = if (snapshot.isComplete) colors.inkSecondary else colors.accent,
                )

                if (attemptSummary != null) {
                    Spacer(modifier = Modifier.height(28.dp))
                    AttemptAwarenessStrip(
                        summary = attemptSummary,
                        appLabel = appLabel,
                    )
                }
            }

            // Bottom calm decision area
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

                AnimatedVisibility(
                    visible = snapshot.isComplete,
                    enter = fadeIn(
                        tween(
                            durationMillis = OneSecMotion.DurationMeasuredMs,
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

                val helperCopy = if (snapshot.isComplete) {
                    if (cooldownMinutes > 0) {
                        "Continuing grants a ${PauseConfigResolver.formatCooldownLabel(cooldownMinutes)} window."
                    } else {
                        "Next visit will pause again."
                    }
                } else {
                    "Continue unlocks in ${DurationFormatting.formatCompact(snapshot.remainingSeconds)}."
                }

                OneSecText(
                    text = helperCopy,
                    style = typography.caption,
                    color = colors.inkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun AttemptAwarenessStrip(
    summary: AppAttemptSummary,
    appLabel: String,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OneSecText(
            text = "ATTEMPTS TO OPEN ${appLabel.uppercase()}",
            style = typography.label,
            color = colors.inkTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OneSecSurface(
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OneSecText(
                        text = "${summary.attemptsLast24h}",
                        style = typography.metric,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OneSecText(
                        text = "PAST 24H",
                        style = typography.label,
                        color = colors.inkSecondary,
                    )
                }

                OneSecVerticalHairline()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OneSecText(
                        text = "${summary.attemptsLast7d}",
                        style = typography.metric,
                        color = colors.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OneSecText(
                        text = "PAST 7 DAYS",
                        style = typography.label,
                        color = colors.inkSecondary,
                    )
                }
            }
        }
    }
}

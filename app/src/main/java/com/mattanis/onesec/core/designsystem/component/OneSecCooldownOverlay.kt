package com.mattanis.onesec.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import kotlinx.coroutines.delay

@Composable
fun OneSecCooldownOverlay(
    eyebrow: String,
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmStyle: OneSecButtonStyle = OneSecButtonStyle.Primary,
    durationSeconds: Int = CooldownCountdown.DEFAULT_DURATION_SECONDS,
    countdownKey: Any = title,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var elapsedMs by remember(countdownKey, durationSeconds) { mutableLongStateOf(0L) }
    val snapshot = CooldownCountdown.compute(elapsedMs = elapsedMs, totalSeconds = durationSeconds)

    LaunchedEffect(countdownKey, durationSeconds) {
        val totalMs = durationSeconds.coerceAtLeast(1) * 1_000L
        val startedAtNanos = System.nanoTime()
        elapsedMs = 0L
        while (true) {
            val nowElapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L
            elapsedMs = nowElapsedMs.coerceAtMost(totalMs)
            if (nowElapsedMs >= totalMs) break
            delay(100L)
        }
    }

    BackHandler(onBack = onDismiss)

    val isDestructive = confirmStyle == OneSecButtonStyle.Destructive
    val accentTint = if (isDestructive) colors.destructive else colors.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0A0A0A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        OneSecSurface(
            elevated = true,
            borderColor = if (isDestructive) colors.destructive.copy(alpha = 0.5f) else colors.hairlineStrong,
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            contentPadding = PaddingValues(spacing.lg),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OneSecText(
                        text = eyebrow,
                        style = typography.label,
                        color = accentTint,
                    )
                    OneSecText(
                        text = title,
                        style = typography.sectionTitle,
                        color = colors.inkPrimary,
                    )
                    OneSecText(
                        text = description,
                        style = typography.body,
                        color = colors.inkSecondary,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    OneSecText(
                        text = if (snapshot.isUnlocked) "Ready" else "${snapshot.remainingSeconds}s",
                        style = typography.countdown,
                        color = if (snapshot.isUnlocked) accentTint else colors.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    OneSecText(
                        text = if (snapshot.isUnlocked) {
                            "You can confirm this change now."
                        } else {
                            "Take a moment before changing your boundary."
                        },
                        style = typography.caption,
                        color = colors.inkTertiary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OneSecProgressLine(
                        progress = snapshot.progress,
                        progressColor = accentTint,
                        thickness = 2.dp,
                    )
                }

                OneSecHairline()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    OneSecButton(
                        label = "Cancel",
                        onClick = onDismiss,
                        style = OneSecButtonStyle.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                    OneSecButton(
                        label = if (snapshot.isUnlocked) {
                            confirmLabel
                        } else {
                            "Wait ${snapshot.remainingSeconds}s"
                        },
                        enabled = snapshot.isUnlocked,
                        onClick = onConfirm,
                        style = confirmStyle,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

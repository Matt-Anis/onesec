package com.mattanis.onesec.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.PauseAnimationStyle
import com.mattanis.onesec.core.model.PauseSettings
import com.mattanis.onesec.feature.interception.DrawnOnesecWordmark
import com.mattanis.onesec.feature.interception.InterceptionRitual
import com.mattanis.onesec.feature.interception.LiquidOnesecWordmark

@Composable
fun PauseScreenSettingsScreen(
    settings: PauseSettings,
    onSelectAnimationStyle: (PauseAnimationStyle) -> Unit,
    onToggleShowAttempts: (Boolean) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit,
    onPreviewFullScreen: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var replayKey by remember { mutableIntStateOf(0) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    // Continuous 6-second preview loop (5s fill + 1s settle) — tap preview to replay anytime
    LaunchedEffect(settings.animationStyle, replayKey) {
        val cycleFillMs = 5_000L
        val cycleTotalMs = 6_400L
        val startNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val rawMs = (frameNanos - startNanos) / 1_000_000L
            val modMs = rawMs % cycleTotalMs
            elapsedMs = modMs.coerceAtMost(cycleFillMs)
            animTimeSec = rawMs / 1_000f
        }
    }

    val previewSnapshot = InterceptionRitual.snapshot(
        totalDelaySeconds = 5,
        elapsedMs = elapsedMs,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Pause screen",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Live interactive preview box
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneSecText(
                        text = "LIVE PREVIEW",
                        style = typography.label,
                        color = colors.inkTertiary,
                    )
                    OneSecText(
                        text = "Tap to replay",
                        style = typography.caption,
                        color = colors.inkTertiary,
                    )
                }

                val shape = RoundedCornerShape(spacing.radiusMd)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.canvas, shape)
                        .border(spacing.borderWidth, colors.hairlineStrong, shape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { replayKey += 1 },
                        )
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OneSecText(
                        text = "INSTAGRAM",
                        style = typography.label,
                        color = colors.inkTertiary,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    when (settings.animationStyle) {
                        PauseAnimationStyle.LIQUID -> LiquidOnesecWordmark(
                            fillProgress = previewSnapshot.liquidFillProgress,
                            timeSeconds = animTimeSec,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp),
                        )

                        PauseAnimationStyle.DRAW -> DrawnOnesecWordmark(
                            drawProgress = previewSnapshot.liquidFillProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp),
                        )
                    }

                    if (settings.showSecondsOnPause) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OneSecText(
                            text = if (previewSnapshot.isComplete) {
                                "0s"
                            } else {
                                DurationFormatting.formatCompact(previewSnapshot.remainingSeconds)
                            },
                            style = typography.bodyMedium,
                            color = colors.inkSecondary,
                        )
                    }

                    if (settings.showAttemptsOnPause) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OneSecText(
                            text = "4 attempts in 24h  ·  19 in the past week",
                            style = typography.caption,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Animation style selector
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "ANIMATION STYLE",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        StyleOptionRow(
                            title = "Liquid fill",
                            subtitle = "Warm liquid and rising bubbles slowly fill the silhouette",
                            selected = settings.animationStyle == PauseAnimationStyle.LIQUID,
                            onClick = { onSelectAnimationStyle(PauseAnimationStyle.LIQUID) },
                        )
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        StyleOptionRow(
                            title = "Ink draw",
                            subtitle = "Draws onesec stroke by stroke from left to right",
                            selected = settings.animationStyle == PauseAnimationStyle.DRAW,
                            onClick = { onSelectAnimationStyle(PauseAnimationStyle.DRAW) },
                        )
                    }
                }
            }

            // Display elements toggles
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OneSecText(
                    text = "DISPLAY ELEMENTS",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToggleOptionRow(
                            title = "Show open attempts",
                            subtitle = "Display 24h and past-week counts beneath onesec",
                            checked = settings.showAttemptsOnPause,
                            onCheckedChange = onToggleShowAttempts,
                        )
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        ToggleOptionRow(
                            title = "Show seconds countdown",
                            subtitle = "Keep hidden for a calmer, clock-free pause",
                            checked = settings.showSecondsOnPause,
                            onCheckedChange = onToggleShowSeconds,
                        )
                    }
                }
            }
        }

        OneSecHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
        ) {
            OneSecButton(
                label = "Preview full screen",
                onClick = onPreviewFullScreen,
                style = OneSecButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StyleOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val ringBorder by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.hairlineStrong,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "style_radio_border",
    )
    val dotFill by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "style_radio_dot",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = spacing.cardPadding, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = title,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            OneSecText(
                text = subtitle,
                style = typography.caption,
                color = colors.inkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(1.5.dp, ringBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotFill),
            )
        }
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.cardPadding, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = title,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            OneSecText(
                text = subtitle,
                style = typography.caption,
                color = colors.inkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(spacing.sm))
        OneSecToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

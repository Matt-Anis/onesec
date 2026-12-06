package com.mattanis.onesec.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.service.PermissionStatus
import kotlinx.coroutines.launch

@Composable
fun GuidedTourScreen(
    isFirstLaunch: Boolean,
    permissionStatus: PermissionStatus,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onFinishAndSetupPermissions: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val steps = GuidedTourCatalog.steps
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == steps.lastIndex

    BackHandler {
        if (currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
        } else {
            onSkip()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top editorial bar with step counter + always-accessible Skip / Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OneSecText(
                    text = "onesec",
                    style = typography.brandWordmark,
                    color = colors.inkPrimary,
                )
                OneSecText(
                    text = GuidedTourCatalog.formatStepCounter(currentPage, steps.size),
                    style = typography.label,
                    color = colors.inkTertiary,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(spacing.radiusSm))
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSkip,
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                OneSecText(
                    text = if (isFirstLaunch) "Skip" else "Close",
                    style = typography.bodyMedium,
                    color = colors.inkSecondary,
                )
            }
        }

        OneSecProgressLine(
            progress = GuidedTourCatalog.progressFraction(currentPage, steps.size),
            thickness = 1.5.dp,
        )

        // Swipeable tour slides
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            TourSlideContent(
                step = steps[page],
                permissionStatus = permissionStatus,
            )
        }

        // Page indicator strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEachIndexed { idx, _ ->
                val selected = idx == currentPage
                val width by animateDpAsState(
                    targetValue = if (selected) 20.dp else 6.dp,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "tour_dot_w",
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.hairlineStrong,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "tour_dot_c",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(3.dp)
                        .width(width)
                        .clip(RoundedCornerShape(2.dp))
                        .background(dotColor),
                )
            }
        }

        OneSecHairline()

        // Bottom controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isLastPage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    if (currentPage > 0) {
                        OneSecButton(
                            label = "Back",
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                            },
                            style = OneSecButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OneSecButton(
                        label = "Next",
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                        },
                        style = OneSecButtonStyle.Primary,
                        modifier = Modifier.weight(if (currentPage > 0) 1.5f else 1f),
                    )
                }
            } else if (!permissionStatus.allCorePermissionsGranted) {
                OneSecButton(
                    label = "Set up permissions",
                    onClick = onFinishAndSetupPermissions,
                    style = OneSecButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                OneSecButton(
                    label = "Explore app first",
                    onClick = onFinish,
                    style = OneSecButtonStyle.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OneSecButton(
                    label = "Done",
                    onClick = onFinish,
                    style = OneSecButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TourSlideContent(
    step: GuidedTourStep,
    permissionStatus: PermissionStatus,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TourVisualCard(
            visual = step.visual,
            permissionStatus = permissionStatus,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OneSecText(
                text = step.eyebrow,
                style = typography.label,
                color = colors.accent,
            )
            OneSecText(
                text = step.title,
                style = typography.screenTitle,
                color = colors.inkPrimary,
            )
            OneSecText(
                text = step.description,
                style = typography.bodyLarge,
                color = colors.inkSecondary,
            )
        }

        OneSecHairline()

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            step.highlights.forEach { bullet ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                    )
                    OneSecText(
                        text = bullet,
                        style = typography.body,
                        color = colors.inkPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TourVisualCard(
    visual: GuidedTourVisual,
    permissionStatus: PermissionStatus,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    OneSecSurface(
        borderColor = colors.hairlineStrong,
        contentPadding = PaddingValues(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        when (visual) {
            GuidedTourVisual.WELCOME -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = colors.hairline,
                            radius = size.minDimension * 0.48f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        drawCircle(
                            color = colors.accent.copy(alpha = 0.25f),
                            radius = size.minDimension * 0.34f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OneSecText(
                            text = "onesec",
                            style = typography.ritualDisplay,
                            color = colors.inkPrimary,
                        )
                        OneSecText(
                            text = "QUIET · LOCAL · INTENTIONAL",
                            style = typography.label,
                            color = colors.accent,
                        )
                    }
                }
            }

            GuidedTourVisual.PAUSE_RITUAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(spacing.radiusSm))
                        .background(colors.canvas)
                        .border(spacing.borderWidth, colors.hairline, RoundedCornerShape(spacing.radiusSm))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OneSecText(
                        text = "INSTAGRAM",
                        style = typography.label,
                        color = colors.inkTertiary,
                    )
                    OneSecText(
                        text = "onesec",
                        style = typography.ritualDisplay,
                        color = colors.accent,
                    )
                    OneSecProgressLine(progress = 0.62f, thickness = 2.dp)
                    OneSecText(
                        text = "4 attempts in 24h · 19 in the past week",
                        style = typography.caption,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniPill(
                            text = "Leave",
                            filled = true,
                            modifier = Modifier.weight(1f),
                        )
                        MiniPill(
                            text = "Continue",
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            GuidedTourVisual.SESSION_RHYTHM -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    RhythmRow(
                        badge = "15s",
                        title = "Re-open grace",
                        subtitle = "Return within 15s without re-pausing",
                        accent = true,
                    )
                    OneSecHairline()
                    RhythmRow(
                        badge = "5m",
                        title = "Periodic re-check",
                        subtitle = "Optional mid-session pause while scrolling",
                        accent = false,
                    )
                    OneSecHairline()
                    RhythmRow(
                        badge = "Lock",
                        title = "Reset on screen lock",
                        subtitle = "Starts fresh next time you unlock",
                        accent = false,
                    )
                }
            }

            GuidedTourVisual.APP_LIMITS -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            OneSecText(
                                text = "Social Media",
                                style = typography.sectionTitle,
                                color = colors.inkPrimary,
                            )
                            OneSecText(
                                text = "Combined · Daily · 3 apps",
                                style = typography.caption,
                                color = colors.inkTertiary,
                            )
                        }
                        OneSecIcon(
                            type = OneSecIconType.Limits,
                            color = colors.accent,
                            size = 20.dp,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OneSecProgressLine(progress = 0.65f, thickness = 2.5.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            OneSecText(
                                text = "19m / 30m combined",
                                style = typography.caption,
                                color = colors.inkSecondary,
                            )
                            OneSecText(
                                text = "11m left",
                                style = typography.caption,
                                color = colors.accent,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(spacing.radiusSm))
                            .background(colors.canvas)
                            .border(spacing.borderWidth, colors.hairline, RoundedCornerShape(spacing.radiusSm))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OneSecText(
                            text = "Anti-bypass edit cooldown",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                        OneSecText(
                            text = "30s wait",
                            style = typography.label,
                            color = colors.destructive,
                        )
                    }
                }
            }

            GuidedTourVisual.INSIGHTS_AND_LIVE_STATUS -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Mini persistent status notification preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(spacing.radiusSm))
                            .background(colors.canvas)
                            .border(spacing.borderWidth, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(spacing.radiusSm))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            OneSecText(
                                text = "Instagram · Social Media",
                                style = typography.bodyMedium,
                                color = colors.inkPrimary,
                            )
                            OneSecText(
                                text = "Today: 1h 24m · 16m / 30m daily",
                                style = typography.caption,
                                color = colors.inkSecondary,
                            )
                        }
                        OneSecText(
                            text = "14:23",
                            style = typography.bodyMedium,
                            color = colors.accent,
                        )
                    }

                    // Mini 24h spline curve
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val baselineY = h * 0.88f

                        drawLine(
                            color = colors.hairline,
                            start = Offset(0f, baselineY),
                            end = Offset(w, baselineY),
                            strokeWidth = 1.dp.toPx(),
                        )

                        // Dashed all-time avg curve
                        val avgPath = Path().apply {
                            moveTo(0f, baselineY)
                            cubicTo(w * 0.2f, baselineY, w * 0.35f, h * 0.45f, w * 0.55f, h * 0.52f)
                            cubicTo(w * 0.72f, h * 0.58f, w * 0.85f, h * 0.35f, w, baselineY)
                        }
                        drawPath(
                            path = avgPath,
                            color = colors.inkTertiary,
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                            ),
                        )

                        // Active champagne spline curve
                        val curvePath = Path().apply {
                            moveTo(0f, baselineY)
                            cubicTo(w * 0.18f, baselineY, w * 0.36f, h * 0.60f, w * 0.54f, h * 0.22f)
                            cubicTo(w * 0.68f, h * 0.05f, w * 0.80f, h * 0.70f, w, baselineY)
                        }
                        drawPath(
                            path = curvePath,
                            color = colors.accent,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawCircle(
                            color = colors.inkPrimary,
                            radius = 3.5.dp.toPx(),
                            center = Offset(w * 0.56f, h * 0.20f),
                        )
                    }
                }
            }

            GuidedTourVisual.PERMISSIONS_READY -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PermissionPreviewRow(
                        title = "Usage access",
                        subtitle = "Detects guarded app launches & tracks limits",
                        granted = permissionStatus.usageAccessGranted,
                    )
                    OneSecHairline()
                    PermissionPreviewRow(
                        title = "Display over other apps",
                        subtitle = "Shows the pause & block screens instantly",
                        granted = permissionStatus.overlayGranted,
                    )
                    OneSecHairline()
                    PermissionPreviewRow(
                        title = "Live status notification",
                        subtitle = "Optional · shows screen time & limits",
                        granted = permissionStatus.notificationsGranted,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPill(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusSm)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (filled) colors.inkPrimary else colors.surface, shape)
            .border(
                OneSecTheme.spacing.borderWidth,
                if (filled) colors.inkPrimary else colors.hairlineStrong,
                shape,
            )
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = text,
            style = OneSecTheme.typography.caption,
            color = if (filled) colors.inkOnPrimary else colors.inkPrimary,
        )
    }
}

@Composable
private fun RhythmRow(
    badge: String,
    title: String,
    subtitle: String,
    accent: Boolean,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val shape = RoundedCornerShape(spacing.radiusSm)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .clip(shape)
                .background(if (accent) colors.accentSubtle else colors.canvas, shape)
                .border(
                    spacing.borderWidth,
                    if (accent) colors.accent else colors.hairline,
                    shape,
                )
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            OneSecText(
                text = badge,
                style = OneSecTheme.typography.caption,
                color = if (accent) colors.accent else colors.inkSecondary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = title,
                style = OneSecTheme.typography.bodyMedium,
                color = colors.inkPrimary,
            )
            OneSecText(
                text = subtitle,
                style = OneSecTheme.typography.caption,
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun PermissionPreviewRow(
    title: String,
    subtitle: String,
    granted: Boolean,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = title,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
            )
            OneSecText(
                text = subtitle,
                style = typography.caption,
                color = colors.inkSecondary,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        OneSecText(
            text = if (granted) "READY" else "SETUP",
            style = typography.label,
            color = if (granted) colors.accent else colors.inkTertiary,
        )
    }
}

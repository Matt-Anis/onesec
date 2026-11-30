package com.mattanis.onesec.feature.analytics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.analytics.AnalyticsCalculator
import com.mattanis.onesec.core.analytics.AnalyticsRange
import com.mattanis.onesec.core.analytics.AppRangeRow
import com.mattanis.onesec.core.analytics.AppUsageBreakdownRow
import com.mattanis.onesec.core.analytics.HourlyPoint
import com.mattanis.onesec.core.analytics.InterceptionEventRecord
import com.mattanis.onesec.core.analytics.PhoneUsageCalculator
import com.mattanis.onesec.core.analytics.PhoneUsageSnapshot
import com.mattanis.onesec.core.analytics.RangeAnalyticsSnapshot
import com.mattanis.onesec.core.analytics.ScreenTimeTrendBar
import com.mattanis.onesec.core.analytics.TrendBar
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.limits.LimitRangeStats
import com.mattanis.onesec.core.limits.LimitStatsCalculator
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.PhoneUnlockRecord
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.component.OneSecVerticalHairline
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.feature.apppicker.AppIconFrame
import java.util.Locale

private enum class InsightsMode(val label: String) {
    GUARD("Guard"),
    PHONE("Phone"),
}

@Composable
fun AnalyticsScreen(
    events: List<InterceptionEventRecord>,
    limitGroups: List<LimitGroup>,
    blockEvents: List<BlockEventRecord>,
    usageSessions: List<AppUsageSessionRecord>,
    phoneUnlocks: List<PhoneUnlockRecord>,
    excludedUsagePackages: Set<String>,
    referenceNowMs: Long,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var selectedMode by remember { mutableStateOf(InsightsMode.GUARD) }
    var selectedRange by remember { mutableStateOf(AnalyticsRange.DAY) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }

    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }

    val effectiveNow = maxOf(System.currentTimeMillis(), referenceNowMs)
    val snapshot = remember(events, selectedRange, periodOffset, effectiveNow) {
        AnalyticsCalculator.computeForRange(
            events = events,
            range = selectedRange,
            periodOffset = periodOffset,
            nowMs = effectiveNow,
        )
    }
    val limitStats = remember(limitGroups, blockEvents, usageSessions, selectedRange, periodOffset, effectiveNow) {
        LimitStatsCalculator.computeForRange(
            groups = limitGroups,
            blockEvents = blockEvents,
            usageSessions = usageSessions,
            range = selectedRange,
            periodOffset = periodOffset,
            nowMs = effectiveNow,
        )
    }
    val phoneSnapshot = remember(
        usageSessions,
        phoneUnlocks,
        selectedRange,
        periodOffset,
        excludedUsagePackages,
        effectiveNow,
    ) {
        PhoneUsageCalculator.computeForRange(
            sessions = usageSessions,
            unlocks = phoneUnlocks,
            range = selectedRange,
            periodOffset = periodOffset,
            excludedPackages = excludedUsagePackages,
            nowMs = effectiveNow,
        )
    }

    val hasGuardData = snapshot.totalAllTimeEvents > 0 ||
        blockEvents.isNotEmpty() ||
        (limitGroups.isNotEmpty() && usageSessions.isNotEmpty())
    val hasPhoneData = phoneSnapshot.totalAllTimeUnlocks > 0 || phoneSnapshot.totalAllTimeSessions > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Insights",
            trailingContent = {
                InsightsModeToggle(
                    selected = selectedMode,
                    onSelect = { selectedMode = it },
                )
            },
        )

        val showEmpty = when (selectedMode) {
            InsightsMode.GUARD -> !hasGuardData
            InsightsMode.PHONE -> !hasPhoneData
        }

        if (showEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OneSecText(
                        text = if (selectedMode == InsightsMode.GUARD) {
                            "Your patterns will appear here."
                        } else {
                            "Your phone rhythm will appear here."
                        },
                        style = typography.editorialQuote,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    OneSecText(
                        text = if (selectedMode == InsightsMode.GUARD) {
                            "Once you open a guarded app, onesec logs attempts, walk-aways, and hourly impulse curves locally on your device."
                        } else {
                            "Unlock your phone and use apps as usual — onesec tracks screen time, phone unlocks, and top apps locally on your device."
                        },
                        style = typography.body,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            val activePeriodLabel = if (selectedMode == InsightsMode.GUARD) {
                snapshot.periodLabel
            } else {
                phoneSnapshot.periodLabel
            }
            val activeCanStepForward = if (selectedMode == InsightsMode.GUARD) {
                snapshot.canStepForward
            } else {
                phoneSnapshot.canStepForward
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // Shared Range selector: Day · Week · Month · Avg + Period navigator
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RangeSegmentedSelector(
                        selected = selectedRange,
                        onSelect = { next ->
                            if (next != selectedRange) {
                                selectedRange = next
                                periodOffset = 0
                            }
                        },
                    )

                    if (selectedRange != AnalyticsRange.AVERAGE) {
                        PeriodNavigatorBar(
                            label = activePeriodLabel,
                            canStepForward = activeCanStepForward,
                            onStepBack = { periodOffset += 1 },
                            onStepForward = { if (periodOffset > 0) periodOffset -= 1 },
                            onResetToCurrent = { periodOffset = 0 },
                        )
                    }
                }

                when (selectedMode) {
                    InsightsMode.GUARD -> {
                        // 1. Primary 2x2 KPI grid adapted to the selected range
                        AnalyticsKpiGrid(snapshot = snapshot)

                        // 2. Continuous 24-hour impulse curve (00:00 -> 23:00)
                        HourlyImpulseSection(snapshot = snapshot)

                        // 3. Range-adaptive trend bar chart (Week 7d, Month 30d, Avg by weekday)
                        if (snapshot.trendTitle != null && snapshot.trendBars.isNotEmpty()) {
                            TrendBarSection(
                                title = snapshot.trendTitle,
                                bars = snapshot.trendBars,
                                isDense = snapshot.range == AnalyticsRange.MONTH,
                                isAverage = snapshot.range == AnalyticsRange.AVERAGE,
                            )
                        }

                        // 3.5. App Limits & Blocking stats for the selected range
                        if (limitGroups.isNotEmpty() || blockEvents.isNotEmpty() || usageSessions.isNotEmpty()) {
                            LimitStatsSection(
                                stats = limitStats,
                                range = snapshot.range,
                            )
                        }

                        // 4. Per-app breakdown for the selected range
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OneSecText(
                                text = "BY APP",
                                style = typography.label,
                                color = colors.inkTertiary,
                            )
                            if (snapshot.appRows.isEmpty()) {
                                OneSecSurface {
                                    OneSecText(
                                        text = "No attempts recorded in this period.",
                                        style = typography.body,
                                        color = colors.inkSecondary,
                                    )
                                }
                            } else {
                                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        snapshot.appRows.forEachIndexed { index, row ->
                                            val label = installedAppMap[row.packageName]?.label
                                                ?: row.packageName.substringAfterLast('.')
                                            AppRangeItem(
                                                row = row,
                                                range = snapshot.range,
                                                appLabel = label,
                                                installedAppsProvider = installedAppsProvider,
                                            )
                                            if (index < snapshot.appRows.lastIndex) {
                                                OneSecHairline(
                                                    modifier = Modifier.padding(horizontal = spacing.cardPadding),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    InsightsMode.PHONE -> {
                        // 1. Phone usage 2x2 KPI grid (Screen time, Unlocks, Avg / unlock, Apps used)
                        PhoneKpiGrid(snapshot = phoneSnapshot)

                        // 2. Continuous 24-hour unlock curve (00:00 -> 23:00)
                        HourlyUnlocksSection(snapshot = phoneSnapshot)

                        // 3. Screen time trend bar chart (Week 7d, Month, Avg by weekday)
                        if (phoneSnapshot.trendTitle != null && phoneSnapshot.screenTimeTrendBars.isNotEmpty()) {
                            ScreenTimeTrendSection(
                                title = phoneSnapshot.trendTitle,
                                bars = phoneSnapshot.screenTimeTrendBars,
                                isDense = phoneSnapshot.range == AnalyticsRange.MONTH,
                            )
                        }

                        // 4. Most used apps across the whole phone
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            OneSecText(
                                text = "MOST USED APPS",
                                style = typography.label,
                                color = colors.inkTertiary,
                            )
                            if (phoneSnapshot.topApps.isEmpty()) {
                                OneSecSurface {
                                    OneSecText(
                                        text = "No app screen time recorded in this period.",
                                        style = typography.body,
                                        color = colors.inkSecondary,
                                    )
                                }
                            } else {
                                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        phoneSnapshot.topApps.forEachIndexed { index, row ->
                                            AppUsageItem(
                                                row = row,
                                                range = phoneSnapshot.range,
                                                knownLabel = installedAppMap[row.packageName]?.label,
                                                installedAppsProvider = installedAppsProvider,
                                            )
                                            if (index < phoneSnapshot.topApps.lastIndex) {
                                                OneSecHairline(
                                                    modifier = Modifier.padding(horizontal = spacing.cardPadding),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.xs))
            }
        }
    }
}

@Composable
private fun InsightsModeToggle(
    selected: InsightsMode,
    onSelect: (InsightsMode) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val outerShape = RoundedCornerShape(spacing.radiusMd)
    val itemShape = RoundedCornerShape(spacing.radiusSm)

    Row(
        modifier = Modifier
            .clip(outerShape)
            .background(colors.surface, outerShape)
            .border(spacing.borderWidth, colors.hairline, outerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        InsightsMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.accentSubtle else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "mode_bg",
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) colors.accent.copy(alpha = 0.7f) else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "mode_border",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.inkSecondary,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "mode_text",
            )

            Box(
                modifier = Modifier
                    .clip(itemShape)
                    .background(bg, itemShape)
                    .border(spacing.borderWidth, border, itemShape)
                    .clickable(
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(mode) },
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                OneSecText(
                    text = mode.label,
                    style = OneSecTheme.typography.caption,
                    color = textColor,
                )
            }
        }
    }
}

@Composable
private fun RangeSegmentedSelector(
    selected: AnalyticsRange,
    onSelect: (AnalyticsRange) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val outerShape = RoundedCornerShape(spacing.radiusMd)
    val itemShape = RoundedCornerShape(spacing.radiusSm)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(colors.surface, outerShape)
            .border(spacing.borderWidth, colors.hairline, outerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AnalyticsRange.entries.forEach { range ->
            val isSelected = range == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.accentSubtle else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "range_bg",
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) colors.accent.copy(alpha = 0.7f) else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "range_border",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.inkSecondary,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "range_text",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(bg, itemShape)
                    .border(spacing.borderWidth, border, itemShape)
                    .clickable(
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(range) },
                    )
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                OneSecText(
                    text = range.label,
                    style = OneSecTheme.typography.caption,
                    color = textColor,
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigatorBar(
    label: String,
    canStepForward: Boolean,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onResetToCurrent: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val shape = RoundedCornerShape(spacing.radiusMd)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface, shape)
            .border(spacing.borderWidth, colors.hairline, shape)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onStepBack,
                ),
            contentAlignment = Alignment.Center,
        ) {
            OneSecIcon(
                type = OneSecIconType.ChevronLeft,
                color = colors.inkSecondary,
                size = 18.dp,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    enabled = canStepForward,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onResetToCurrent,
                )
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OneSecText(
                text = label,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (canStepForward) {
                OneSecText(
                    text = "Tap to return to latest",
                    style = typography.caption,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .alpha(if (canStepForward) 1f else 0.25f)
                .clickable(
                    enabled = canStepForward,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onStepForward,
                ),
            contentAlignment = Alignment.Center,
        ) {
            OneSecIcon(
                type = OneSecIconType.ChevronRight,
                color = colors.inkSecondary,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun AnalyticsKpiGrid(snapshot: RangeAnalyticsSnapshot) {
    val colors = OneSecTheme.colors
    val isAverageView = snapshot.range == AnalyticsRange.AVERAGE

    val attemptsLabel = when (snapshot.range) {
        AnalyticsRange.DAY -> if (snapshot.periodOffset == 0) "ATTEMPTS · TODAY" else "ATTEMPTS · DAY"
        AnalyticsRange.WEEK -> "ATTEMPTS · WEEK"
        AnalyticsRange.MONTH -> "ATTEMPTS · MONTH"
        AnalyticsRange.AVERAGE -> "DAILY AVERAGE"
    }
    val attemptsValue = if (isAverageView) {
        String.format(Locale.US, "%.1f", snapshot.dailyAverageAttempts)
    } else {
        "${snapshot.attempts}"
    }
    val attemptsDetail = when (snapshot.range) {
        AnalyticsRange.DAY -> "${snapshot.continued} continued"
        AnalyticsRange.WEEK, AnalyticsRange.MONTH ->
            String.format(Locale.US, "avg %.1f / day", snapshot.dailyAverageAttempts)
        AnalyticsRange.AVERAGE ->
            "${snapshot.attempts} over ${snapshot.activeDaysSpan} ${if (snapshot.activeDaysSpan == 1) "day" else "days"}"
    }

    val resistedLabel = if (isAverageView) "AVG WALK-AWAYS" else "WALKED AWAY"
    val resistedValue = if (isAverageView) {
        String.format(Locale.US, "%.1f", snapshot.dailyAverageResisted)
    } else {
        "${snapshot.resisted}"
    }
    val resistedDetail = if (isAverageView) {
        "${snapshot.resisted} total resisted"
    } else {
        "${snapshot.continued} opened app"
    }

    OneSecSurface(contentPadding = PaddingValues(0.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                KpiCell(
                    label = attemptsLabel,
                    value = attemptsValue,
                    detail = attemptsDetail,
                    modifier = Modifier.weight(1f),
                )
                OneSecVerticalHairline()
                KpiCell(
                    label = resistedLabel,
                    value = resistedValue,
                    detail = resistedDetail,
                    modifier = Modifier.weight(1f),
                )
            }
            OneSecHairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                KpiCell(
                    label = "WALK-AWAY RATE",
                    value = "${snapshot.resistanceRatePercent}%",
                    detail = "${snapshot.resisted} of ${snapshot.attempts}",
                    valueColor = colors.accent,
                    modifier = Modifier.weight(1f),
                )
                OneSecVerticalHairline()
                KpiCell(
                    label = "EST. FOCUS SAVED",
                    value = AnalyticsCalculator.formatMinutesSaved(snapshot.estimatedMinutesSaved),
                    detail = "${DurationFormatting.formatCompact(snapshot.totalPauseSeconds)} paused",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HourlyImpulseSection(snapshot: RangeAnalyticsSnapshot) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val showAverageOverlay = snapshot.range != AnalyticsRange.AVERAGE

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OneSecText(
                text = "HOURLY IMPULSE CURVE",
                style = typography.label,
                color = colors.inkTertiary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(
                    color = colors.accent,
                    label = snapshot.range.label,
                )
                if (showAverageOverlay) {
                    LegendDot(
                        color = colors.inkTertiary,
                        label = "All-time avg",
                    )
                }
            }
        }

        OneSecSurface {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val peakText = if (snapshot.peakHour != null) {
                        "Peak at ${AnalyticsCalculator.formatHour(snapshot.peakHour)}"
                    } else {
                        "No activity in this window"
                    }
                    OneSecText(
                        text = peakText,
                        style = typography.bodyMedium,
                        color = colors.inkPrimary,
                    )
                    if (snapshot.peakHour != null) {
                        val peakMeta = if (snapshot.range == AnalyticsRange.DAY) {
                            "${snapshot.peakHourValue.toInt()} ${if (snapshot.peakHourValue.toInt() == 1) "attempt" else "attempts"}"
                        } else {
                            String.format(Locale.US, "%.1f / day", snapshot.peakHourValue)
                        }
                        OneSecText(
                            text = peakMeta,
                            style = typography.caption,
                            color = colors.accent,
                        )
                    }
                }

                ContinuousHourlyCurveChart(
                    primaryCurve = snapshot.hourlyCurve,
                    averageOverlayCurve = if (showAverageOverlay) snapshot.allTimeHourlyAverageCurve else null,
                    peakHour = snapshot.peakHour,
                )
            }
        }
    }
}

@Composable
private fun ContinuousHourlyCurveChart(
    primaryCurve: List<HourlyPoint>,
    averageOverlayCurve: List<HourlyPoint>?,
    peakHour: Int?,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    val maxPrimary = primaryCurve.maxOfOrNull { it.value } ?: 0f
    val maxOverlay = averageOverlayCurve?.maxOfOrNull { it.value } ?: 0f
    val maxY = maxOf(maxPrimary, maxOverlay, 0.5f) * 1.15f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp),
        ) {
            if (primaryCurve.size < 2) return@Canvas
            val topPad = 10.dp.toPx()
            val bottomPad = 4.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baselineY = size.height - bottomPad
            val stepX = size.width / (primaryCurve.size - 1).toFloat()

            // Subtle horizontal gridlines (baseline + mid)
            drawLine(
                color = colors.hairline,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = colors.hairline.copy(alpha = 0.55f),
                start = Offset(0f, topPad + chartH * 0.5f),
                end = Offset(size.width, topPad + chartH * 0.5f),
                strokeWidth = 1.dp.toPx(),
            )

            fun pointsToOffsets(points: List<HourlyPoint>): List<Offset> =
                points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val ratio = (pt.value / maxY).coerceIn(0f, 1f)
                    val y = baselineY - ratio * chartH
                    Offset(x, y)
                }

            fun buildSmoothCurvePath(offsets: List<Offset>): Path {
                val path = Path()
                if (offsets.isEmpty()) return path
                path.moveTo(offsets[0].x, offsets[0].y)
                for (i in 0 until offsets.lastIndex) {
                    val p0 = offsets[maxOf(0, i - 1)]
                    val p1 = offsets[i]
                    val p2 = offsets[i + 1]
                    val p3 = offsets[minOf(offsets.lastIndex, i + 2)]

                    // Catmull-Rom to cubic Bezier with Y clamped so curve never dips below baseline
                    val cp1x = p1.x + (p2.x - p0.x) / 6f
                    val cp1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(topPad, baselineY)
                    val cp2x = p2.x - (p3.x - p1.x) / 6f
                    val cp2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(topPad, baselineY)

                    path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }
                return path
            }

            // 1. Optional dashed all-time daily average comparison curve
            if (averageOverlayCurve != null && maxOverlay > 0f) {
                val avgOffsets = pointsToOffsets(averageOverlayCurve)
                val avgPath = buildSmoothCurvePath(avgOffsets)
                drawPath(
                    path = avgPath,
                    color = colors.inkTertiary.copy(alpha = 0.8f),
                    style = Stroke(
                        width = 1.25.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                            0f,
                        ),
                    ),
                )
            }

            // 2. Primary continuous curve + soft champagne area gradient
            val primaryOffsets = pointsToOffsets(primaryCurve)
            val strokePath = buildSmoothCurvePath(primaryOffsets)
            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(primaryOffsets.last().x, baselineY)
                lineTo(primaryOffsets.first().x, baselineY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = 0.24f),
                        colors.accent.copy(alpha = 0.02f),
                        Color.Transparent,
                    ),
                    startY = topPad,
                    endY = baselineY,
                ),
            )

            drawPath(
                path = strokePath,
                color = colors.accent,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // 3. Peak hour marker & subtle vertical guide
            if (peakHour != null && peakHour in primaryOffsets.indices && maxPrimary > 0f) {
                val peakPt = primaryOffsets[peakHour]
                drawLine(
                    color = colors.accent.copy(alpha = 0.3f),
                    start = Offset(peakPt.x, peakPt.y),
                    end = Offset(peakPt.x, baselineY),
                    strokeWidth = 1.dp.toPx(),
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.25f),
                    radius = 6.5.dp.toPx(),
                    center = peakPt,
                )
                drawCircle(
                    color = colors.inkPrimary,
                    radius = 3.dp.toPx(),
                    center = peakPt,
                )
            }
        }

        // Clean 24-hour axis ticks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("00", "06", "12", "18", "23").forEach { tick ->
                OneSecText(
                    text = tick,
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }
        }
    }
}

@Composable
private fun TrendBarSection(
    title: String,
    bars: List<TrendBar>,
    isDense: Boolean,
    isAverage: Boolean,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val maxAttempts = bars.maxOfOrNull { it.attempts }?.coerceAtLeast(1f) ?: 1f

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OneSecText(
                text = title,
                style = typography.label,
                color = colors.inkTertiary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = colors.accent, label = "Resisted")
                LegendDot(color = colors.hairlineStrong, label = "Continued")
            }
        }

        OneSecSurface {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isDense) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        bars.forEach { bar ->
                            val text = when {
                                bar.attempts <= 0f -> ""
                                isAverage -> String.format(Locale.US, "%.1f", bar.attempts)
                                else -> "${bar.attempts.toInt()}"
                            }
                            OneSecText(
                                text = text,
                                style = typography.caption,
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                ) {
                    if (bars.isEmpty()) return@Canvas
                    val slotWidth = size.width / bars.size
                    val barWidth = if (isDense) {
                        (slotWidth * 0.56f).coerceIn(3.dp.toPx(), 7.dp.toPx())
                    } else {
                        (slotWidth * 0.46f).coerceAtMost(24.dp.toPx())
                    }
                    val baselineY = size.height
                    val usableHeight = size.height - 4.dp.toPx()
                    val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

                    drawLine(
                        color = colors.hairline,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    bars.forEachIndexed { index, bar ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        if (bar.attempts <= 0f) {
                            drawRoundRect(
                                color = colors.hairline,
                                topLeft = Offset(left, baselineY - 3.dp.toPx()),
                                size = Size(barWidth, 3.dp.toPx()),
                                cornerRadius = radius,
                            )
                        } else {
                            val totalH = (bar.attempts / maxAttempts) * usableHeight
                            val resistedH = (bar.resisted / maxAttempts) * usableHeight
                            drawRoundRect(
                                color = colors.hairlineStrong,
                                topLeft = Offset(left, baselineY - totalH),
                                size = Size(barWidth, totalH),
                                cornerRadius = radius,
                            )
                            if (resistedH > 0f) {
                                drawRoundRect(
                                    color = colors.accent,
                                    topLeft = Offset(left, baselineY - resistedH),
                                    size = Size(barWidth, resistedH),
                                    cornerRadius = radius,
                                )
                            }
                        }
                    }
                }

                if (isDense) {
                    val lastDay = bars.lastOrNull()?.label ?: "30"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OneSecText("1", style = typography.caption, color = colors.inkTertiary)
                        OneSecText("15", style = typography.caption, color = colors.inkTertiary)
                        OneSecText(lastDay, style = typography.caption, color = colors.inkPrimary)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        bars.forEach { bar ->
                            OneSecText(
                                text = bar.label,
                                style = typography.caption,
                                color = if (bar.isHighlighted) colors.inkPrimary else colors.inkTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCell(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
    valueColor: Color = OneSecTheme.colors.inkPrimary,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    Column(modifier = modifier.padding(16.dp)) {
        OneSecText(
            text = label,
            style = typography.label,
            color = colors.inkTertiary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OneSecText(
            text = value,
            style = typography.metricLarge,
            color = valueColor,
        )
        Spacer(modifier = Modifier.height(2.dp))
        OneSecText(
            text = detail,
            style = typography.caption,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        OneSecText(
            text = label,
            style = OneSecTheme.typography.caption,
            color = OneSecTheme.colors.inkSecondary,
        )
    }
}

@Composable
private fun LimitStatsSection(
    stats: LimitRangeStats,
    range: AnalyticsRange,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val isAvg = range == AnalyticsRange.AVERAGE

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        OneSecText(
            text = "APP LIMITS & BLOCKS",
            style = typography.label,
            color = colors.inkTertiary,
        )
        OneSecSurface(contentPadding = PaddingValues(0.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    KpiCell(
                        label = if (isAvg) "AVG BLOCKS / DAY" else "LIMIT BLOCKS",
                        value = if (isAvg) {
                            String.format(Locale.US, "%.1f", stats.dailyAverageBlocks)
                        } else {
                            "${stats.totalBlocks}"
                        },
                        detail = if (isAvg) "${stats.totalBlocks} total blocks" else "Times stopped by limit",
                        valueColor = if (stats.totalBlocks > 0) colors.destructive else colors.inkPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    OneSecVerticalHairline()
                    KpiCell(
                        label = if (isAvg) "AVG USAGE / DAY" else "LIMITED USAGE",
                        value = LimitEvaluationEngine.formatDurationMs(
                            if (isAvg) stats.dailyAverageUsageMs else stats.totalUsageMs,
                        ),
                        detail = if (isAvg) {
                            "${LimitEvaluationEngine.formatDurationMs(stats.totalUsageMs)} total"
                        } else {
                            "Tracked across groups"
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (stats.groupRows.isNotEmpty()) {
                    OneSecHairline()
                    stats.groupRows.forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.cardPadding, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                OneSecText(
                                    text = row.groupName,
                                    style = typography.bodyMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OneSecText(
                                    text = "${LimitEvaluationEngine.formatDurationMs(row.usageMs)} used",
                                    style = typography.caption,
                                    color = colors.inkSecondary,
                                )
                            }
                            OneSecText(
                                text = "${row.blocksCount} ${if (row.blocksCount == 1) "block" else "blocks"}",
                                style = typography.caption,
                                color = if (row.blocksCount > 0) colors.destructive else colors.inkTertiary,
                            )
                        }
                        if (idx < stats.groupRows.lastIndex) {
                            OneSecHairline(
                                modifier = Modifier.padding(horizontal = spacing.cardPadding),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRangeItem(
    row: AppRangeRow,
    range: AnalyticsRange,
    appLabel: String,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = row.packageName) {
        value = installedAppsProvider.loadAppIcon(row.packageName)
    }

    val subtitle = when (range) {
        AnalyticsRange.DAY ->
            "${row.attempts} ${if (row.attempts == 1) "attempt" else "attempts"} · ${row.resisted} walked away"
        AnalyticsRange.AVERAGE ->
            String.format(Locale.US, "%.1f / day · %d total", row.dailyAverage, row.attempts)
        AnalyticsRange.WEEK, AnalyticsRange.MONTH ->
            String.format(Locale.US, "%d attempts · %.1f / day", row.attempts, row.dailyAverage)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.cardPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconFrame(label = appLabel, icon = icon)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OneSecText(
                    text = appLabel,
                    style = typography.bodyMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                OneSecText(
                    text = subtitle,
                    style = typography.caption,
                    color = colors.inkSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                OneSecText(
                    text = "${row.resistanceRatePercent}%",
                    style = typography.bodyMedium,
                    color = colors.accent,
                )
                OneSecText(
                    text = "resisted",
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }
        }
        OneSecProgressLine(
            progress = row.resistanceRatePercent / 100f,
            progressColor = colors.accent,
            thickness = 2.dp,
        )
    }
}

@Composable
private fun PhoneKpiGrid(snapshot: PhoneUsageSnapshot) {
    val colors = OneSecTheme.colors
    val isAverageView = snapshot.range == AnalyticsRange.AVERAGE

    val screenTimeLabel = when (snapshot.range) {
        AnalyticsRange.DAY -> if (snapshot.periodOffset == 0) "SCREEN TIME · TODAY" else "SCREEN TIME · DAY"
        AnalyticsRange.WEEK -> "SCREEN TIME · WEEK"
        AnalyticsRange.MONTH -> "SCREEN TIME · MONTH"
        AnalyticsRange.AVERAGE -> "AVG SCREEN TIME"
    }
    val screenTimeValue = LimitEvaluationEngine.formatDurationMs(
        if (isAverageView) snapshot.dailyAverageScreenTimeMs else snapshot.totalScreenTimeMs,
    )
    val screenTimeDetail = when (snapshot.range) {
        AnalyticsRange.DAY -> "Active foreground apps"
        AnalyticsRange.WEEK, AnalyticsRange.MONTH ->
            "avg ${LimitEvaluationEngine.formatDurationMs(snapshot.dailyAverageScreenTimeMs)} / day"
        AnalyticsRange.AVERAGE ->
            "${LimitEvaluationEngine.formatDurationMs(snapshot.totalScreenTimeMs)} over ${snapshot.activeDaysSpan} ${if (snapshot.activeDaysSpan == 1) "day" else "days"}"
    }

    val unlocksLabel = if (isAverageView) "AVG UNLOCKS / DAY" else "PHONE UNLOCKS"
    val unlocksValue = if (isAverageView) {
        String.format(Locale.US, "%.1f", snapshot.dailyAverageUnlocks)
    } else {
        "${snapshot.unlocksCount}"
    }
    val unlocksDetail = when (snapshot.range) {
        AnalyticsRange.DAY -> if (snapshot.unlocksCount == 1) "1 pickup" else "${snapshot.unlocksCount} pickups"
        AnalyticsRange.WEEK, AnalyticsRange.MONTH ->
            String.format(Locale.US, "avg %.1f / day", snapshot.dailyAverageUnlocks)
        AnalyticsRange.AVERAGE -> "${snapshot.unlocksCount} total unlocks"
    }

    val avgPerUnlockValue = if (snapshot.unlocksCount > 0 && snapshot.avgSessionPerUnlockMs > 0L) {
        LimitEvaluationEngine.formatDurationMs(snapshot.avgSessionPerUnlockMs)
    } else {
        "—"
    }

    OneSecSurface(contentPadding = PaddingValues(0.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                KpiCell(
                    label = screenTimeLabel,
                    value = screenTimeValue,
                    detail = screenTimeDetail,
                    modifier = Modifier.weight(1f),
                )
                OneSecVerticalHairline()
                KpiCell(
                    label = unlocksLabel,
                    value = unlocksValue,
                    detail = unlocksDetail,
                    valueColor = if (snapshot.unlocksCount > 0) colors.accent else colors.inkPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
            OneSecHairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                KpiCell(
                    label = "AVG PER UNLOCK",
                    value = avgPerUnlockValue,
                    detail = "Screen time per pickup",
                    modifier = Modifier.weight(1f),
                )
                OneSecVerticalHairline()
                KpiCell(
                    label = "APPS USED",
                    value = "${snapshot.uniqueAppsUsed}",
                    detail = "Distinct apps opened",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HourlyUnlocksSection(snapshot: PhoneUsageSnapshot) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val showAverageOverlay = snapshot.range != AnalyticsRange.AVERAGE

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OneSecText(
                text = "HOURLY UNLOCK CURVE",
                style = typography.label,
                color = colors.inkTertiary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(
                    color = colors.accent,
                    label = snapshot.range.label,
                )
                if (showAverageOverlay) {
                    LegendDot(
                        color = colors.inkTertiary,
                        label = "All-time avg",
                    )
                }
            }
        }

        OneSecSurface {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val peakText = if (snapshot.peakUnlockHour != null) {
                        "Peak at ${AnalyticsCalculator.formatHour(snapshot.peakUnlockHour)}"
                    } else {
                        "No unlocks in this window"
                    }
                    OneSecText(
                        text = peakText,
                        style = typography.bodyMedium,
                        color = colors.inkPrimary,
                    )
                    if (snapshot.peakUnlockHour != null) {
                        val peakMeta = if (snapshot.range == AnalyticsRange.DAY) {
                            val n = snapshot.peakUnlockHourValue.toInt()
                            "$n ${if (n == 1) "unlock" else "unlocks"}"
                        } else {
                            String.format(Locale.US, "%.1f / day", snapshot.peakUnlockHourValue)
                        }
                        OneSecText(
                            text = peakMeta,
                            style = typography.caption,
                            color = colors.accent,
                        )
                    }
                }

                ContinuousHourlyCurveChart(
                    primaryCurve = snapshot.hourlyUnlocksCurve,
                    averageOverlayCurve = if (showAverageOverlay) snapshot.allTimeHourlyUnlocksCurve else null,
                    peakHour = snapshot.peakUnlockHour,
                )
            }
        }
    }
}

@Composable
private fun ScreenTimeTrendSection(
    title: String,
    bars: List<ScreenTimeTrendBar>,
    isDense: Boolean,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val maxDuration = bars.maxOfOrNull { it.durationMs }?.coerceAtLeast(60_000L) ?: 60_000L

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        OneSecText(
            text = title,
            style = typography.label,
            color = colors.inkTertiary,
        )

        OneSecSurface {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isDense) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        bars.forEach { bar ->
                            OneSecText(
                                text = PhoneUsageCalculator.formatShortDurationBar(bar.durationMs),
                                style = typography.caption,
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                ) {
                    if (bars.isEmpty()) return@Canvas
                    val slotWidth = size.width / bars.size
                    val barWidth = if (isDense) {
                        (slotWidth * 0.56f).coerceIn(3.dp.toPx(), 7.dp.toPx())
                    } else {
                        (slotWidth * 0.46f).coerceAtMost(24.dp.toPx())
                    }
                    val baselineY = size.height
                    val usableHeight = size.height - 4.dp.toPx()
                    val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

                    drawLine(
                        color = colors.hairline,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    bars.forEachIndexed { index, bar ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        if (bar.durationMs <= 0L) {
                            drawRoundRect(
                                color = colors.hairline,
                                topLeft = Offset(left, baselineY - 3.dp.toPx()),
                                size = Size(barWidth, 3.dp.toPx()),
                                cornerRadius = radius,
                            )
                        } else {
                            val h = ((bar.durationMs.toFloat() / maxDuration.toFloat()) * usableHeight)
                                .coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = if (bar.isHighlighted) colors.accent else colors.inkSecondary.copy(alpha = 0.6f),
                                topLeft = Offset(left, baselineY - h),
                                size = Size(barWidth, h),
                                cornerRadius = radius,
                            )
                        }
                    }
                }

                if (isDense) {
                    val lastDay = bars.lastOrNull()?.label ?: "30"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OneSecText("1", style = typography.caption, color = colors.inkTertiary)
                        OneSecText("15", style = typography.caption, color = colors.inkTertiary)
                        OneSecText(lastDay, style = typography.caption, color = colors.inkPrimary)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        bars.forEach { bar ->
                            OneSecText(
                                text = bar.label,
                                style = typography.caption,
                                color = if (bar.isHighlighted) colors.inkPrimary else colors.inkTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUsageItem(
    row: AppUsageBreakdownRow,
    range: AnalyticsRange,
    knownLabel: String?,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val resolvedLabel by produceState(
        initialValue = knownLabel ?: row.packageName.substringAfterLast('.'),
        key1 = row.packageName,
        key2 = knownLabel,
    ) {
        value = knownLabel
            ?: installedAppsProvider.loadAppLabel(row.packageName)
            ?: row.packageName.substringAfterLast('.')
    }

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = row.packageName) {
        value = installedAppsProvider.loadAppIcon(row.packageName)
    }

    val primaryDuration = if (range == AnalyticsRange.AVERAGE) {
        LimitEvaluationEngine.formatDurationMs(row.dailyAverageMs)
    } else {
        LimitEvaluationEngine.formatDurationMs(row.usageMs)
    }

    val subtitle = when (range) {
        AnalyticsRange.DAY -> "${row.sharePercent}% of screen time"
        AnalyticsRange.WEEK, AnalyticsRange.MONTH ->
            "avg ${LimitEvaluationEngine.formatDurationMs(row.dailyAverageMs)} / day · ${row.sharePercent}%"
        AnalyticsRange.AVERAGE ->
            "${LimitEvaluationEngine.formatDurationMs(row.usageMs)} total · ${row.sharePercent}%"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.cardPadding, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconFrame(label = resolvedLabel, icon = icon)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OneSecText(
                    text = resolvedLabel,
                    style = typography.bodyMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                OneSecText(
                    text = subtitle,
                    style = typography.caption,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                OneSecText(
                    text = primaryDuration,
                    style = typography.bodyMedium,
                    color = colors.accent,
                )
                OneSecText(
                    text = if (range == AnalyticsRange.AVERAGE) "per day" else "${row.sharePercent}%",
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }
        }
        OneSecProgressLine(
            progress = (row.sharePercent / 100f).coerceIn(0f, 1f),
            progressColor = colors.accent,
            thickness = 2.dp,
        )
    }
}

package com.mattanis.onesec.feature.analytics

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.analytics.AnalyticsCalculator
import com.mattanis.onesec.core.analytics.AnalyticsOverview
import com.mattanis.onesec.core.analytics.AppAnalyticsRow
import com.mattanis.onesec.core.analytics.DayBucket
import com.mattanis.onesec.core.analytics.TimeOfDayBucket
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.component.OneSecVerticalHairline
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import java.util.Locale

@Composable
fun AnalyticsScreen(
    overview: AnalyticsOverview,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }
    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Insights",
            trailingContent = {
                OneSecText(
                    text = "${overview.totalAttempts} total",
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            },
        )

        if (overview.totalAttempts == 0) {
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
                        text = "Your patterns will appear here.",
                        style = typography.editorialQuote,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    OneSecText(
                        text = "Once you open a guarded app, onesec logs attempts, walk-aways, and peak impulse hours locally on your device.",
                        style = typography.body,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // 1. Essential 2x2 KPI grid
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                        ) {
                            KpiCell(
                                label = "LAST 24 HOURS",
                                value = "${overview.attemptsLast24h}",
                                detail = "${overview.resistedLast24h} walked away",
                                modifier = Modifier.weight(1f),
                            )
                            OneSecVerticalHairline()
                            KpiCell(
                                label = "PAST 7 DAYS",
                                value = "${overview.attemptsLast7d}",
                                detail = String.format(Locale.US, "avg %.1f / day", overview.dailyAverage7d),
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
                                value = "${overview.resistanceRatePercent}%",
                                detail = "${overview.totalResisted} of ${overview.totalAttempts} resisted",
                                valueColor = colors.accent,
                                modifier = Modifier.weight(1f),
                            )
                            OneSecVerticalHairline()
                            KpiCell(
                                label = "EST. FOCUS SAVED",
                                value = AnalyticsCalculator.formatMinutesSaved(overview.estimatedMinutesSaved),
                                detail = "${DurationFormatting.formatCompact(overview.totalPauseSeconds)} paused",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 2. 7-day trend bar chart
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OneSecText(
                            text = "7-DAY ACTIVITY",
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
                        WeeklyActivityChart(days = overview.dailyTrend)
                    }
                }

                // 3. Peak impulse window (Time of day)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    OneSecText(
                        text = "TIME OF DAY",
                        style = typography.label,
                        color = colors.inkTertiary,
                    )
                    OneSecSurface {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            val peak = overview.peakTimeOfDay
                            if (peak != null) {
                                OneSecText(
                                    text = "Peak impulses in the ${peak.label.lowercase()} (${peak.rangeLabel}).",
                                    style = typography.body,
                                    color = colors.inkPrimary,
                                )
                                OneSecHairline()
                            }
                            val maxBucket = overview.timeOfDayBuckets.maxOfOrNull { it.attempts }
                                ?.coerceAtLeast(1) ?: 1
                            overview.timeOfDayBuckets.forEach { bucket ->
                                TimeOfDayRow(
                                    bucket = bucket,
                                    maxAttempts = maxBucket,
                                    isPeak = bucket == peak,
                                )
                            }
                        }
                    }
                }

                // 4. Per-app breakdown
                if (overview.appBreakdown.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        OneSecText(
                            text = "BY APP",
                            style = typography.label,
                            color = colors.inkTertiary,
                        )
                        OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                overview.appBreakdown.forEachIndexed { index, row ->
                                    val label = installedAppMap[row.packageName]?.label
                                        ?: row.packageName.substringAfterLast('.')
                                    AppAnalyticsItem(
                                        row = row,
                                        appLabel = label,
                                        installedAppsProvider = installedAppsProvider,
                                    )
                                    if (index < overview.appBreakdown.lastIndex) {
                                        OneSecHairline(
                                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                                        )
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
private fun KpiCell(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
    valueColor: Color = OneSecTheme.colors.inkPrimary,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    Column(
        modifier = modifier.padding(16.dp),
    ) {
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
private fun WeeklyActivityChart(
    days: List<DayBucket>,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography
    val maxAttempts = days.maxOfOrNull { it.attempts }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Counts row
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                OneSecText(
                    text = if (day.attempts > 0) "${day.attempts}" else "",
                    style = typography.caption,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Architectural Canvas bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
        ) {
            if (days.isEmpty()) return@Canvas
            val slotWidth = size.width / days.size
            val barWidth = (slotWidth * 0.46f).coerceAtMost(24.dp.toPx())
            val baselineY = size.height
            val usableHeight = size.height - 4.dp.toPx()
            val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

            // Subtle baseline
            drawLine(
                color = colors.hairline,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx(),
            )

            days.forEachIndexed { index, day ->
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                if (day.attempts == 0) {
                    // Whisper dot on empty days
                    drawRoundRect(
                        color = colors.hairline,
                        topLeft = Offset(left, baselineY - 3.dp.toPx()),
                        size = Size(barWidth, 3.dp.toPx()),
                        cornerRadius = radius,
                    )
                } else {
                    val totalH = (day.attempts.toFloat() / maxAttempts.toFloat()) * usableHeight
                    val resistedH = (day.resisted.toFloat() / maxAttempts.toFloat()) * usableHeight
                    // Full bar (continued backdrop)
                    drawRoundRect(
                        color = colors.hairlineStrong,
                        topLeft = Offset(left, baselineY - totalH),
                        size = Size(barWidth, totalH),
                        cornerRadius = radius,
                    )
                    // Resisted portion anchored at baseline in warm champagne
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

        // Day labels
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                OneSecText(
                    text = day.dayLabel,
                    style = typography.caption,
                    color = if (day.dayLabel == "Today") colors.inkPrimary else colors.inkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TimeOfDayRow(
    bucket: TimeOfDayBucket,
    maxAttempts: Int,
    isPeak: Boolean,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OneSecText(
                    text = bucket.label,
                    style = typography.bodyMedium,
                    color = if (isPeak) colors.inkPrimary else colors.inkSecondary,
                )
                OneSecText(
                    text = bucket.rangeLabel,
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }
            OneSecText(
                text = "${bucket.attempts}",
                style = typography.caption,
                color = if (isPeak) colors.accent else colors.inkSecondary,
            )
        }
        OneSecProgressLine(
            progress = bucket.attempts.toFloat() / maxAttempts.toFloat(),
            progressColor = if (isPeak) colors.accent else colors.hairlineStrong,
            thickness = 2.dp,
        )
    }
}

@Composable
private fun AppAnalyticsItem(
    row: AppAnalyticsRow,
    appLabel: String,
    installedAppsProvider: InstalledAppsProvider,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = row.packageName) {
        value = installedAppsProvider.loadAppIcon(row.packageName)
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
            com.mattanis.onesec.feature.apppicker.AppIconFrame(label = appLabel, icon = icon)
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
                    text = "${row.attemptsLast24h} in 24h · ${row.attemptsLast7d} in 7d",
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

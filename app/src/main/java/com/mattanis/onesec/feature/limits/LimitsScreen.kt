package com.mattanis.onesec.feature.limits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.component.OneSecVerticalHairline
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.limits.GroupLimitStatus
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.core.model.LiveForegroundSession
import com.mattanis.onesec.feature.apppicker.AppIconFrame
import kotlinx.coroutines.delay

@Composable
fun LimitsScreen(
    groups: List<LimitGroup>,
    sessions: List<AppUsageSessionRecord>,
    blockEvents: List<BlockEventRecord>,
    liveSession: LiveForegroundSession?,
    installedAppsProvider: InstalledAppsProvider,
    onToggleGroup: (groupId: Long, enabled: Boolean) -> Unit,
    onCreateGroup: () -> Unit,
    onEditGroup: (LimitGroup) -> Unit,
    onDeleteGroup: (groupId: Long) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography
    val haptic = LocalHapticFeedback.current

    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var groupPendingDelete by remember { mutableStateOf<LimitGroup?>(null) }

    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val groupStatuses = remember(groups, sessions, liveSession, nowMs) {
        groups.map { group ->
            LimitEvaluationEngine.evaluateGroupStatus(
                group = group,
                sessions = sessions,
                liveSession = liveSession,
                nowMs = nowMs,
            )
        }
    }

    val (dayStartMs, _) = remember(nowMs) {
        LimitEvaluationEngine.windowBounds(LimitPeriod.PER_DAY, nowMs)
    }
    val blocksToday = remember(blockEvents, dayStartMs) {
        blockEvents.count { it.timestampMs >= dayStartMs }
    }
    val activeCount = remember(groups) { groups.count { it.enabled } }
    val todayLimitedUsageMs = remember(groups, sessions, liveSession, dayStartMs, nowMs) {
        val pkgs = groups.flatMap { it.packageNames }.toSet()
        LimitEvaluationEngine.computeUsageMsInWindow(sessions, liveSession, pkgs, dayStartMs, nowMs)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding(),
        ) {
            OneSecTopBar(
                title = "Limits",
                trailingContent = {
                    OneSecText(
                        text = "$activeCount active",
                        style = typography.caption,
                        color = if (activeCount > 0) colors.accent else colors.inkTertiary,
                    )
                },
            )

            if (groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OneSecText(
                            text = "Set firm time boundaries.",
                            style = typography.editorialQuote,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        OneSecText(
                            text = "Create named groups with hourly or daily limits — shared across all apps in the group or applied to each app individually.",
                            style = typography.body,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.lg,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "summary") {
                        OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(16.dp),
                                ) {
                                    OneSecText(
                                        text = "TRACKED TODAY",
                                        style = typography.label,
                                        color = colors.inkTertiary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OneSecText(
                                        text = LimitEvaluationEngine.formatDurationMs(todayLimitedUsageMs),
                                        style = typography.metric,
                                        color = colors.inkPrimary,
                                    )
                                }
                                OneSecVerticalHairline()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(16.dp),
                                ) {
                                    OneSecText(
                                        text = "BLOCKS TODAY",
                                        style = typography.label,
                                        color = colors.inkTertiary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OneSecText(
                                        text = "$blocksToday",
                                        style = typography.metric,
                                        color = if (blocksToday > 0) colors.accent else colors.inkPrimary,
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = groupStatuses,
                        key = { it.group.id },
                    ) { status ->
                        LimitGroupCard(
                            status = status,
                            nowMs = nowMs,
                            installedAppMap = installedAppMap,
                            installedAppsProvider = installedAppsProvider,
                            onToggle = { enabled -> onToggleGroup(status.group.id, enabled) },
                            onClick = { onEditGroup(status.group) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                groupPendingDelete = status.group
                            },
                        )
                    }

                    item(key = "hint") {
                        OneSecText(
                            text = "Tap a group to edit · hold to delete",
                            style = typography.caption,
                            color = colors.inkTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                }
            }

            // Thumb-friendly bottom CTA to create a new named limit group
            OneSecHairline()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(horizontal = spacing.screenHorizontal, vertical = 12.dp),
            ) {
                OneSecButton(
                    label = "+ New limit group",
                    onClick = onCreateGroup,
                    style = if (groups.isEmpty()) {
                        OneSecButtonStyle.Primary
                    } else {
                        OneSecButtonStyle.Secondary
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AnimatedVisibility(
            visible = groupPendingDelete != null,
            enter = fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
            exit = fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
        ) {
            val target = groupPendingDelete
            if (target != null) {
                DeleteGroupConfirmOverlay(
                    group = target,
                    onDismiss = { groupPendingDelete = null },
                    onConfirmDelete = {
                        onDeleteGroup(target.id)
                        groupPendingDelete = null
                    },
                )
            }
        }
    }
}

@Composable
private fun LimitGroupCard(
    status: GroupLimitStatus,
    nowMs: Long,
    installedAppMap: Map<String, InstalledApp>,
    installedAppsProvider: InstalledAppsProvider,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography
    val group = status.group

    val usedLabel = LimitEvaluationEngine.formatDurationMs(status.usedMs)
    val limitLabel = LimitEvaluationEngine.formatDurationMs(status.limitMs)
    val usageSummary = when {
        !group.enabled -> "Paused · $limitLabel ${group.period.shortLabel.lowercase()}"
        status.isExceeded -> "Limit reached · ${LimitEvaluationEngine.formatResetDescription(group.period, status.resetsAtMs, nowMs)}"
        group.scope == LimitScope.COMBINED -> "$usedLabel / $limitLabel combined"
        else -> "Peak app $usedLabel / $limitLabel"
    }

    OneSecSurface(
        borderColor = when {
            group.enabled && status.isExceeded -> colors.destructive.copy(alpha = 0.7f)
            else -> colors.hairline
        },
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OneSecText(
                        text = group.name,
                        style = typography.sectionTitle,
                        color = if (group.enabled) colors.inkPrimary else colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OneSecText(
                        text = "${group.scope.label} · ${group.period.shortLabel} · ${group.packageNames.size} ${if (group.packageNames.size == 1) "app" else "apps"}",
                        style = typography.caption,
                        color = colors.inkTertiary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OneSecToggle(
                    checked = group.enabled,
                    onCheckedChange = onToggle,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OneSecProgressLine(
                    progress = if (group.enabled) status.progress else 0f,
                    progressColor = if (status.isExceeded) colors.destructive else colors.accent,
                    thickness = 2.5.dp,
                )
                OneSecText(
                    text = usageSummary,
                    style = typography.caption,
                    color = when {
                        !group.enabled -> colors.inkTertiary
                        status.isExceeded -> colors.destructive
                        else -> colors.inkSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val sortedPackages = remember(group.packageNames, installedAppMap) {
                group.packageNames.sortedBy { (installedAppMap[it]?.label ?: it).lowercase() }
            }
            val visiblePackages = sortedPackages.take(6)
            val overflow = sortedPackages.size - visiblePackages.size

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                visiblePackages.forEach { pkg ->
                    val label = installedAppMap[pkg]?.label ?: pkg
                    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = pkg) {
                        value = installedAppsProvider.loadAppIcon(pkg)
                    }
                    AppIconFrame(label = label, icon = icon)
                }
                if (overflow > 0) {
                    OneSecText(
                        text = "+$overflow",
                        style = typography.caption,
                        color = colors.inkTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteGroupConfirmOverlay(
    group: LimitGroup,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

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
            borderColor = colors.destructive.copy(alpha = 0.55f),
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
                        text = "DELETE LIMIT GROUP",
                        style = typography.label,
                        color = colors.destructive,
                    )
                    OneSecText(
                        text = "Delete \"${group.name}\"?",
                        style = typography.sectionTitle,
                        color = colors.inkPrimary,
                    )
                    OneSecText(
                        text = "The ${group.packageNames.size} ${if (group.packageNames.size == 1) "app" else "apps"} in this group will no longer be blocked by this limit.",
                        style = typography.body,
                        color = colors.inkSecondary,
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
                        label = "Delete",
                        onClick = onConfirmDelete,
                        style = OneSecButtonStyle.Destructive,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

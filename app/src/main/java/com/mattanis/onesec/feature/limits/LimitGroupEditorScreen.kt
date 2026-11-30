package com.mattanis.onesec.feature.limits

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSearchField
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.feature.apppicker.AppIconFrame

@Composable
fun LimitGroupEditorScreen(
    existingGroup: LimitGroup?,
    installedAppsProvider: InstalledAppsProvider,
    onSave: (LimitGroup) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onBack: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var name by remember(existingGroup?.id) { mutableStateOf(existingGroup?.name.orEmpty()) }
    var limitMinutes by remember(existingGroup?.id) {
        mutableIntStateOf(existingGroup?.limitMinutes ?: 30)
    }
    var period by remember(existingGroup?.id) {
        mutableStateOf(existingGroup?.period ?: LimitPeriod.PER_DAY)
    }
    var scope by remember(existingGroup?.id) {
        mutableStateOf(existingGroup?.scope ?: LimitScope.COMBINED)
    }
    var selectedPackages by remember(existingGroup?.id) {
        mutableStateOf(existingGroup?.packageNames.orEmpty())
    }

    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var nameFocused by remember { mutableStateOf(false) }

    LaunchedEffect(installedAppsProvider) {
        installedApps = installedAppsProvider.loadInstalledApps()
    }

    val filteredApps = remember(installedApps, selectedPackages, searchQuery) {
        val q = searchQuery.trim()
        installedApps
            .filter { app ->
                q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledApp> { it.packageName in selectedPackages }
                    .thenBy { it.label.lowercase() },
            )
    }

    val canSave = name.trim().isNotEmpty() && selectedPackages.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OneSecTopBar(
            title = if (existingGroup == null) "New limit group" else "Edit group",
            onBack = onBack,
            trailingContent = {
                OneSecText(
                    text = "${selectedPackages.size} ${if (selectedPackages.size == 1) "app" else "apps"}",
                    style = typography.caption,
                    color = if (selectedPackages.isNotEmpty()) colors.accent else colors.inkTertiary,
                )
            },
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.lg,
            ),
        ) {
            // 1. Group Name
            item(key = "name") {
                OneSecText(
                    text = "GROUP NAME",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                val nameShape = RoundedCornerShape(spacing.radiusMd)
                val border by animateColorAsState(
                    targetValue = if (nameFocused) colors.accent else colors.hairline,
                    animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                    label = "group_name_border",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(nameShape)
                        .background(colors.surface, nameShape)
                        .border(spacing.borderWidth, border, nameShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    if (name.isEmpty()) {
                        OneSecText(
                            text = "e.g. Social Media, Short Video",
                            style = typography.body,
                            color = colors.inkTertiary,
                        )
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        singleLine = true,
                        textStyle = typography.bodyMedium.copy(color = colors.inkPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { nameFocused = it.isFocused },
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // 2. Time Limit Duration
            item(key = "duration") {
                OneSecText(
                    text = "TIME LIMIT",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            LimitGroup.PresetsMinutes.forEach { preset ->
                                LimitOptionChip(
                                    label = "${preset}m",
                                    selected = limitMinutes == preset,
                                    onClick = { limitMinutes = preset },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        val stepDelta = if (limitMinutes <= 10) 1 else 5
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MinuteStepperChip(
                                label = "− ${stepDelta}m",
                                enabled = limitMinutes > LimitGroup.MIN_LIMIT_MINUTES,
                                onClick = {
                                    limitMinutes = LimitGroup.clampMinutes(limitMinutes - stepDelta)
                                },
                            )
                            OneSecText(
                                text = LimitEvaluationEngine.formatDurationMs(limitMinutes * 60_000L),
                                style = typography.metric,
                                color = colors.inkPrimary,
                            )
                            MinuteStepperChip(
                                label = "+ ${if (limitMinutes < 10) 1 else 5}m",
                                enabled = limitMinutes < LimitGroup.MAX_LIMIT_MINUTES,
                                onClick = {
                                    val inc = if (limitMinutes < 10) 1 else 5
                                    limitMinutes = LimitGroup.clampMinutes(limitMinutes + inc)
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // 3. Period (Per hour vs Per day)
            item(key = "period") {
                OneSecText(
                    text = "RESET CADENCE",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    LimitPeriod.entries.forEach { option ->
                        LimitOptionChip(
                            label = option.label,
                            selected = period == option,
                            onClick = { period = option },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // 4. Scope (Combined vs Per App)
            item(key = "scope") {
                OneSecText(
                    text = "HOW LIMIT APPLIES",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ScopeOptionRow(
                            title = "Combined",
                            subtitle = "All apps in this group share one ${LimitEvaluationEngine.formatDurationMs(limitMinutes * 60_000L)} limit",
                            selected = scope == LimitScope.COMBINED,
                            onClick = { scope = LimitScope.COMBINED },
                        )
                        OneSecHairline(
                            modifier = Modifier.padding(horizontal = spacing.cardPadding),
                        )
                        ScopeOptionRow(
                            title = "Per app",
                            subtitle = "Each app gets its own ${LimitEvaluationEngine.formatDurationMs(limitMinutes * 60_000L)} limit",
                            selected = scope == LimitScope.PER_APP,
                            onClick = { scope = LimitScope.PER_APP },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // 5. Apps in group
            item(key = "apps_header") {
                OneSecText(
                    text = "APPS IN GROUP · ${selectedPackages.size} SELECTED",
                    style = typography.label,
                    color = colors.inkTertiary,
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                OneSecSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search installed apps",
                )
                Spacer(modifier = Modifier.height(spacing.xs))
            }

            itemsIndexed(
                items = filteredApps,
                key = { _, app -> app.packageName },
            ) { index, app ->
                val isSelected = app.packageName in selectedPackages
                val icon by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
                    value = installedAppsProvider.loadAppIcon(app.packageName)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                selectedPackages = if (isSelected) {
                                    selectedPackages - app.packageName
                                } else {
                                    selectedPackages + app.packageName
                                }
                            },
                        )
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconFrame(label = app.label, icon = icon)
                    Spacer(modifier = Modifier.width(12.dp))
                    OneSecText(
                        text = app.label,
                        style = typography.bodyMedium,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OneSecToggle(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            selectedPackages = if (checked) {
                                selectedPackages + app.packageName
                            } else {
                                selectedPackages - app.packageName
                            }
                        },
                    )
                }
                if (index < filteredApps.lastIndex) {
                    OneSecHairline()
                }
            }

            if (existingGroup != null && onDelete != null) {
                item(key = "delete") {
                    Spacer(modifier = Modifier.height(28.dp))
                    OneSecButton(
                        label = "Delete \"${existingGroup.name}\"",
                        onClick = { onDelete(existingGroup.id) },
                        style = OneSecButtonStyle.Destructive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        OneSecHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = spacing.screenHorizontal, vertical = 14.dp),
        ) {
            OneSecButton(
                label = if (existingGroup == null) "Create limit group" else "Save changes",
                enabled = canSave,
                onClick = {
                    val saved = LimitGroup(
                        id = existingGroup?.id ?: 0L,
                        name = name.trim(),
                        packageNames = selectedPackages,
                        limitMinutes = LimitGroup.clampMinutes(limitMinutes),
                        scope = scope,
                        period = period,
                        enabled = existingGroup?.enabled ?: true,
                        createdAtMs = existingGroup?.createdAtMs ?: 0L,
                    )
                    onSave(saved)
                },
                style = OneSecButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LimitOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusSm)
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentSubtle else colors.canvas,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "limit_chip_bg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.hairline,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "limit_chip_border",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.inkSecondary,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "limit_chip_text",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(bg, shape)
            .border(OneSecTheme.spacing.borderWidth, border, shape)
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = label,
            style = OneSecTheme.typography.caption,
            color = textColor,
        )
    }
}

@Composable
private fun MinuteStepperChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusSm)

    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(colors.surfaceElevated, shape)
            .border(OneSecTheme.spacing.borderWidth, colors.hairline, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        OneSecText(
            text = label,
            style = OneSecTheme.typography.caption,
            color = colors.inkPrimary,
        )
    }
}

@Composable
private fun ScopeOptionRow(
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
        label = "scope_radio_border",
    )
    val dotFill by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
        label = "scope_radio_dot",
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
                .clip(androidx.compose.foundation.shape.CircleShape)
                .border(1.5.dp, ringBorder, androidx.compose.foundation.shape.CircleShape)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(8.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(dotFill),
            )
        }
    }
}

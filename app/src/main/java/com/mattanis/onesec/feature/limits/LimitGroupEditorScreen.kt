package com.mattanis.onesec.feature.limits

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecSearchField
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.component.OneSecWheelDurationPicker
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

    var pickingApps by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }

    LaunchedEffect(installedAppsProvider) {
        installedApps = installedAppsProvider.loadInstalledApps()
    }

    BackHandler(enabled = pickingApps) {
        pickingApps = false
    }

    AnimatedContent(
        targetState = pickingApps,
        transitionSpec = {
            fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)) togetherWith
                fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured))
        },
        label = "limit_editor_step",
    ) { isPicking ->
        if (isPicking) {
            GroupAppSelectorView(
                installedApps = installedApps,
                selectedPackages = selectedPackages,
                installedAppsProvider = installedAppsProvider,
                onTogglePackage = { pkg, checked ->
                    selectedPackages = if (checked) selectedPackages + pkg else selectedPackages - pkg
                },
                onDone = { pickingApps = false },
            )
        } else {
            GroupFormView(
                existingGroup = existingGroup,
                name = name,
                onNameChange = { name = it },
                limitMinutes = limitMinutes,
                onLimitMinutesChange = { limitMinutes = it },
                period = period,
                onPeriodChange = { nextPeriod ->
                    period = nextPeriod
                    if (nextPeriod == LimitPeriod.PER_HOUR && limitMinutes > 59) {
                        limitMinutes = 59
                    }
                },
                scope = scope,
                onScopeChange = { scope = it },
                selectedPackages = selectedPackages,
                installedApps = installedApps,
                installedAppsProvider = installedAppsProvider,
                onOpenAppSelector = { pickingApps = true },
                onSave = {
                    val saved = LimitGroup(
                        id = existingGroup?.id ?: 0L,
                        name = name.trim(),
                        packageNames = selectedPackages,
                        limitMinutes = LimitGroup.clampMinutes(
                            if (period == LimitPeriod.PER_HOUR) limitMinutes.coerceAtMost(59) else limitMinutes,
                        ),
                        scope = scope,
                        period = period,
                        enabled = existingGroup?.enabled ?: true,
                        createdAtMs = existingGroup?.createdAtMs ?: 0L,
                    )
                    onSave(saved)
                },
                onDelete = onDelete,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun GroupFormView(
    existingGroup: LimitGroup?,
    name: String,
    onNameChange: (String) -> Unit,
    limitMinutes: Int,
    onLimitMinutesChange: (Int) -> Unit,
    period: LimitPeriod,
    onPeriodChange: (LimitPeriod) -> Unit,
    scope: LimitScope,
    onScopeChange: (LimitScope) -> Unit,
    selectedPackages: Set<String>,
    installedApps: List<InstalledApp>,
    installedAppsProvider: InstalledAppsProvider,
    onOpenAppSelector: () -> Unit,
    onSave: () -> Unit,
    onDelete: ((Long) -> Unit)?,
    onBack: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var nameFocused by remember { mutableStateOf(false) }
    val installedMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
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
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Slim group name input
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
                        text = "Group name (e.g. Social, Video)",
                        style = typography.body,
                        color = colors.inkTertiary,
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) onNameChange(it) },
                    singleLine = true,
                    textStyle = typography.bodyMedium.copy(color = colors.inkPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { nameFocused = it.isFocused },
                )
            }

            // 2. Sculptural 3D Hours & Minutes Wheel Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneSecText(
                        text = "TIME LIMIT",
                        style = typography.label,
                        color = colors.inkTertiary,
                    )
                    OneSecText(
                        text = "${LimitEvaluationEngine.formatDurationMs(limitMinutes * 60_000L)} ${period.label.lowercase()}",
                        style = typography.caption,
                        color = colors.accent,
                    )
                }

                OneSecWheelDurationPicker(
                    totalMinutes = limitMinutes,
                    allowHours = period == LimitPeriod.PER_DAY,
                    onTotalMinutesChange = onLimitMinutesChange,
                )
            }

            // 3. Compact segmented rules: Per hour / Per day + Combined / Per app
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactSegmentedBar(
                    options = LimitPeriod.entries,
                    selected = period,
                    labelFor = { it.label },
                    onSelect = onPeriodChange,
                )

                CompactSegmentedBar(
                    options = LimitScope.entries,
                    selected = scope,
                    labelFor = { it.label },
                    onSelect = onScopeChange,
                )

                val limitFormatted = LimitEvaluationEngine.formatDurationMs(limitMinutes * 60_000L)
                val scopeHint = when (scope) {
                    LimitScope.COMBINED -> "All selected apps share one $limitFormatted budget."
                    LimitScope.PER_APP -> "Each selected app gets its own $limitFormatted budget."
                }
                OneSecText(
                    text = scopeHint,
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }

            // 4. Compact Apps row (opens dedicated searchable app selector)
            OneSecSurface(
                onClick = onOpenAppSelector,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            OneSecText(
                                text = "Apps",
                                style = typography.bodyMedium,
                                color = colors.inkPrimary,
                            )
                            OneSecText(
                                text = if (selectedPackages.isEmpty()) {
                                    "Choose apps to limit"
                                } else {
                                    "${selectedPackages.size} ${if (selectedPackages.size == 1) "app" else "apps"} selected"
                                },
                                style = typography.caption,
                                color = if (selectedPackages.isEmpty()) colors.inkTertiary else colors.accent,
                            )
                        }
                        OneSecIcon(
                            type = OneSecIconType.ChevronRight,
                            color = colors.inkSecondary,
                            size = 18.dp,
                        )
                    }

                    if (selectedPackages.isNotEmpty()) {
                        val sorted = remember(selectedPackages, installedMap) {
                            selectedPackages.sortedBy { (installedMap[it]?.label ?: it).lowercase() }
                        }
                        val preview = sorted.take(6)
                        val overflow = sorted.size - preview.size
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            preview.forEach { pkg ->
                                val label = installedMap[pkg]?.label ?: pkg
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

            if (existingGroup != null && onDelete != null) {
                OneSecButton(
                    label = "Delete \"${existingGroup.name}\"",
                    onClick = { onDelete(existingGroup.id) },
                    style = OneSecButtonStyle.Destructive,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        OneSecHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = spacing.screenHorizontal, vertical = 12.dp),
        ) {
            OneSecButton(
                label = if (existingGroup == null) "Create limit group" else "Save changes",
                enabled = canSave,
                onClick = onSave,
                style = OneSecButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GroupAppSelectorView(
    installedApps: List<InstalledApp>,
    selectedPackages: Set<String>,
    installedAppsProvider: InstalledAppsProvider,
    onTogglePackage: (String, Boolean) -> Unit,
    onDone: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var searchQuery by remember { mutableStateOf("") }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Select apps",
            onBack = onDone,
            trailingContent = {
                OneSecText(
                    text = "${selectedPackages.size} selected",
                    style = typography.caption,
                    color = if (selectedPackages.isNotEmpty()) colors.accent else colors.inkTertiary,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
        ) {
            Spacer(modifier = Modifier.height(spacing.md))
            OneSecSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search installed apps",
            )
            Spacer(modifier = Modifier.height(spacing.xs))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = spacing.lg),
            ) {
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
                                onClick = { onTogglePackage(app.packageName, !isSelected) },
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
                            onCheckedChange = { checked -> onTogglePackage(app.packageName, checked) },
                        )
                    }
                    if (index < filteredApps.lastIndex) {
                        OneSecHairline()
                    }
                }
            }
        }

        OneSecHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = spacing.screenHorizontal, vertical = 12.dp),
        ) {
            OneSecButton(
                label = "Done (${selectedPackages.size})",
                onClick = onDone,
                style = OneSecButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun <T> CompactSegmentedBar(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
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
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.accentSubtle else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "seg_bg",
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) colors.accent.copy(alpha = 0.7f) else Color.Transparent,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "seg_border",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.inkSecondary,
                animationSpec = tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured),
                label = "seg_text",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(bg, itemShape)
                    .border(spacing.borderWidth, border, itemShape)
                    .clickable(
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                OneSecText(
                    text = labelFor(option),
                    style = OneSecTheme.typography.caption,
                    color = textColor,
                )
            }
        }
    }
}

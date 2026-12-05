package com.mattanis.onesec.feature.apppicker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecCooldownOverlay
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSearchField
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.OneSecState

@Composable
fun AppPickerScreen(
    state: OneSecState,
    installedAppsProvider: InstalledAppsProvider,
    onToggleApp: (packageName: String, guarded: Boolean) -> Unit,
    onSetCustomDelay: (packageName: String, customDelaySeconds: Int?) -> Unit,
    onBack: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppPickerItem?>(null) }
    var pendingUnguardApp by remember { mutableStateOf<AppPickerItem?>(null) }

    LaunchedEffect(installedAppsProvider) {
        isLoading = true
        installedApps = installedAppsProvider.loadInstalledApps()
        isLoading = false
    }

    val items = remember(installedApps, state, searchQuery) {
        AppPickerFilter.buildItems(installedApps, state, searchQuery)
    }
    val guardedCount = state.activeGuardedApps.size

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            OneSecTopBar(
                title = "Apps",
                onBack = onBack,
                trailingContent = {
                    OneSecText(
                        text = "$guardedCount guarded",
                        style = typography.caption,
                        color = if (guardedCount > 0) colors.accent else colors.inkTertiary,
                    )
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenHorizontal),
            ) {
                Spacer(modifier = Modifier.height(spacing.md))
                OneSecSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search apps",
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            OneSecText(
                                text = "Loading apps…",
                                style = typography.editorialQuote,
                                color = colors.inkSecondary,
                            )
                        }
                    }

                    items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            OneSecText(
                                text = if (searchQuery.isBlank()) {
                                    "No launchable apps found."
                                } else {
                                    "No apps match \"$searchQuery\"."
                                },
                                style = typography.body,
                                color = colors.inkSecondary,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = spacing.xl),
                        ) {
                            itemsIndexed(
                                items = items,
                                key = { _, item -> item.packageName },
                            ) { index, item ->
                                AppPickerRow(
                                    item = item,
                                    installedAppsProvider = installedAppsProvider,
                                    onToggle = { guarded ->
                                        if (!guarded && item.isGuarded) {
                                            pendingUnguardApp = item
                                        } else {
                                            onToggleApp(item.packageName, guarded)
                                        }
                                    },
                                    onEditDelay = { editingApp = item },
                                )
                                if (index < items.lastIndex) {
                                    OneSecHairline()
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = editingApp != null,
            enter = fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
            exit = fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
        ) {
            val target = editingApp
            if (target != null) {
                PerAppDelayOverlay(
                    appLabel = target.label,
                    packageName = target.packageName,
                    currentCustomDelaySeconds = target.customDelaySeconds,
                    globalDelaySeconds = state.settings.globalDelaySeconds,
                    onDismiss = { editingApp = null },
                    onSave = { customDelay ->
                        onSetCustomDelay(target.packageName, customDelay)
                        editingApp = null
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = pendingUnguardApp != null,
            enter = fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
            exit = fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
        ) {
            val target = pendingUnguardApp
            if (target != null) {
                OneSecCooldownOverlay(
                    eyebrow = "REMOVE FROM GUARD",
                    title = "Remove ${target.label}?",
                    description = "${target.label} will open immediately without a pause screen.",
                    confirmLabel = "Remove",
                    confirmStyle = OneSecButtonStyle.Destructive,
                    countdownKey = "unguard_${target.packageName}",
                    onDismiss = { pendingUnguardApp = null },
                    onConfirm = {
                        onToggleApp(target.packageName, false)
                        pendingUnguardApp = null
                    },
                )
            }
        }
    }
}

@Composable
private fun AppPickerRow(
    item: AppPickerItem,
    installedAppsProvider: InstalledAppsProvider,
    onToggle: (Boolean) -> Unit,
    onEditDelay: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = item.packageName) {
        value = installedAppsProvider.loadAppIcon(item.packageName)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (item.isGuarded) {
                        onEditDelay()
                    } else {
                        onToggle(true)
                    }
                },
            )
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconFrame(label = item.label, icon = icon)

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            OneSecText(
                text = item.label,
                style = typography.bodyMedium,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.isGuarded) {
                Spacer(modifier = Modifier.height(2.dp))
                val delayText = if (item.customDelaySeconds != null) {
                    "${DurationFormatting.formatCompact(item.customDelaySeconds)} · custom"
                } else {
                    "${DurationFormatting.formatCompact(item.effectiveDelaySeconds)} · default"
                }
                OneSecText(
                    text = delayText,
                    style = typography.caption,
                    color = if (item.customDelaySeconds != null) colors.accent else colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        OneSecToggle(
            checked = item.isGuarded,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
fun AppIconFrame(
    label: String,
    icon: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors
    val shape = RoundedCornerShape(OneSecTheme.spacing.radiusMd)

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(shape)
            .background(colors.surface, shape)
            .border(OneSecTheme.spacing.borderWidth, colors.hairline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = label,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        } else {
            OneSecText(
                text = label.take(1).uppercase(),
                style = OneSecTheme.typography.editorialQuote,
                color = colors.inkSecondary,
            )
        }
    }
}

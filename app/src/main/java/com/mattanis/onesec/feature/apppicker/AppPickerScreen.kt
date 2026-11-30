package com.mattanis.onesec.feature.apppicker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.data.InstalledApp
import com.mattanis.onesec.core.data.InstalledAppsProvider
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecScaffold
import com.mattanis.onesec.core.designsystem.component.OneSecSearchField
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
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
        OneSecScaffold(
            eyebrow = "Guarded Apps",
            title = "Choose your boundaries.",
            subtitle = "$guardedCount guarded · global default ${DurationFormatting.formatCompact(state.settings.globalDelaySeconds)}",
            trailingAction = {
                OneSecButton(
                    label = "Done",
                    onClick = onBack,
                    style = OneSecButtonStyle.Secondary,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenHorizontal),
            ) {
                Spacer(modifier = Modifier.height(spacing.md))
                OneSecSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search installed apps",
                )
                Spacer(modifier = Modifier.height(spacing.md))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            OneSecText(
                                text = "Reading installed apps…",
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
                                    onToggle = { guarded -> onToggleApp(item.packageName, guarded) },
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
                    item = target,
                    globalDelaySeconds = state.settings.globalDelaySeconds,
                    onDismiss = { editingApp = null },
                    onSave = { customDelay ->
                        onSetCustomDelay(target.packageName, customDelay)
                        editingApp = null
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
            .padding(vertical = 14.dp),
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
            Spacer(modifier = Modifier.height(2.dp))
            val delayText = when {
                !item.isGuarded -> "Not guarded"
                item.customDelaySeconds != null ->
                    "${DurationFormatting.formatCompact(item.customDelaySeconds)} · custom · tap to edit"
                else ->
                    "${DurationFormatting.formatCompact(item.effectiveDelaySeconds)} · global · tap to override"
            }
            OneSecText(
                text = delayText,
                style = typography.caption,
                color = when {
                    !item.isGuarded -> colors.inkTertiary
                    item.customDelaySeconds != null -> colors.accent
                    else -> colors.inkSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            .size(38.dp)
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
                    .size(28.dp)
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

@Composable
private fun PerAppDelayOverlay(
    item: AppPickerItem,
    globalDelaySeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var useCustom by remember(item.packageName) { mutableStateOf(item.customDelaySeconds != null) }
    var customDelay by remember(item.packageName) {
        mutableIntStateOf(item.customDelaySeconds ?: globalDelaySeconds)
    }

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
            borderColor = colors.hairlineStrong,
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
                Column {
                    OneSecText(
                        text = "PER-APP PAUSE",
                        style = typography.label,
                        color = colors.accent,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OneSecText(
                        text = item.label,
                        style = typography.sectionTitle,
                        color = colors.inkPrimary,
                    )
                }

                OneSecHairline()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        OneSecText(
                            text = "Custom pause duration",
                            style = typography.bodyMedium,
                            color = colors.inkPrimary,
                        )
                        OneSecText(
                            text = "Override global default (${DurationFormatting.formatCompact(globalDelaySeconds)})",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.sm))
                    OneSecToggle(
                        checked = useCustom,
                        onCheckedChange = { useCustom = it },
                    )
                }

                if (useCustom) {
                    OneSecDurationSelector(
                        seconds = customDelay,
                        onSecondsChange = { customDelay = it },
                    )
                }

                Spacer(modifier = Modifier.height(spacing.xxs))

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
                        label = "Save",
                        onClick = { onSave(if (useCustom) customDelay else null) },
                        style = OneSecButtonStyle.Primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

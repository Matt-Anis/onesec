package com.mattanis.onesec.feature.home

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
import androidx.compose.foundation.shape.CircleShape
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
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.OneSecState
import com.mattanis.onesec.core.model.PauseConfigResolver
import com.mattanis.onesec.feature.apppicker.AppIconFrame
import com.mattanis.onesec.feature.apppicker.PerAppDelayOverlay
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun HomeScreen(
    state: OneSecState,
    permissionStatus: PermissionStatus,
    installedAppsProvider: InstalledAppsProvider,
    onSetCustomDelay: (packageName: String, customDelaySeconds: Int?) -> Unit,
    onUnguardApp: (packageName: String) -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var installedAppMap by remember { mutableStateOf<Map<String, InstalledApp>>(emptyMap()) }
    var editingApp by remember { mutableStateOf<Pair<GuardedAppConfig, String>?>(null) }

    LaunchedEffect(installedAppsProvider) {
        installedAppMap = installedAppsProvider.loadInstalledApps().associateBy { it.packageName }
    }

    val activeGuarded = remember(state.guardedApps, installedAppMap) {
        state.activeGuardedApps.sortedBy { cfg ->
            (installedAppMap[cfg.packageName]?.label ?: cfg.packageName).lowercase()
        }
    }

    val isActive = permissionStatus.allCorePermissionsGranted &&
        state.settings.guardingEnabled &&
        activeGuarded.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Minimal top bar: wordmark + status dot on left, Settings on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OneSecText(
                        text = "onesec",
                        style = typography.sectionTitle,
                        color = colors.inkPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isActive) colors.accent else colors.inkTertiary),
                    )
                }

                OneSecText(
                    text = "Settings",
                    style = typography.bodyMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenSettings,
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                )
            }

            OneSecHairline()

            // Quiet scrollable body — hero statement + guarded apps ONLY
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = spacing.screenHorizontal,
                    vertical = 28.dp,
                ),
            ) {
                item(key = "hero") {
                    val headline = when {
                        !permissionStatus.allCorePermissionsGranted -> "Finish setup to begin."
                        !state.settings.guardingEnabled -> "Guarding is paused."
                        activeGuarded.isEmpty() -> "Choose an app to pause."
                        else -> "${DurationFormatting.formatVerbose(state.settings.globalDelaySeconds)} before opening."
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (!permissionStatus.allCorePermissionsGranted) {
                                        onOpenPermissions()
                                    } else {
                                        onOpenSettings()
                                    }
                                },
                            ),
                    ) {
                        OneSecText(
                            text = headline,
                            style = typography.screenTitle,
                            color = colors.inkPrimary,
                        )

                        val subline = when {
                            !permissionStatus.allCorePermissionsGranted ->
                                "Accessibility & display permissions required"
                            !state.settings.guardingEnabled ->
                                "Resume anytime in Settings"
                            state.stats.mindfulExits > 0 ->
                                "${state.stats.mindfulExits} mindful ${if (state.stats.mindfulExits == 1) "exit" else "exits"}"
                            activeGuarded.isNotEmpty() ->
                                "Tap an app below to customize its delay"
                            else ->
                                "A calm pause interrupts automatic scrolling."
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OneSecText(
                            text = subline,
                            style = typography.body,
                            color = colors.inkSecondary,
                        )
                    }

                    if (!permissionStatus.allCorePermissionsGranted) {
                        Spacer(modifier = Modifier.height(20.dp))
                        OneSecSurface(
                            borderColor = colors.accent.copy(alpha = 0.6f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            onClick = onOpenPermissions,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OneSecText(
                                    text = "Complete permissions",
                                    style = typography.bodyMedium,
                                    color = colors.accent,
                                )
                                OneSecText(
                                    text = "→",
                                    style = typography.bodyMedium,
                                    color = colors.accent,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }

                if (activeGuarded.isNotEmpty()) {
                    item(key = "guarded_label") {
                        OneSecText(
                            text = "GUARDED · ${activeGuarded.size}",
                            style = typography.label,
                            color = colors.inkTertiary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OneSecHairline()
                    }

                    itemsIndexed(
                        items = activeGuarded,
                        key = { _, config -> config.packageName },
                    ) { _, config ->
                        val label = installedAppMap[config.packageName]?.label
                            ?: config.packageName
                        HomeGuardedAppRow(
                            config = config,
                            appLabel = label,
                            globalDelaySeconds = state.settings.globalDelaySeconds,
                            installedAppsProvider = installedAppsProvider,
                            onClick = { editingApp = config to label },
                        )
                        OneSecHairline()
                    }
                }
            }

            // Quiet single-action footer
            OneSecHairline()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            ) {
                OneSecButton(
                    label = if (activeGuarded.isEmpty()) "Select apps to guard" else "Manage apps",
                    onClick = onOpenAppPicker,
                    style = if (activeGuarded.isEmpty()) {
                        OneSecButtonStyle.Primary
                    } else {
                        OneSecButtonStyle.Secondary
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AnimatedVisibility(
            visible = editingApp != null,
            enter = fadeIn(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
            exit = fadeOut(tween(OneSecMotion.DurationShortMs, easing = OneSecMotion.EasingMeasured)),
        ) {
            val target = editingApp
            if (target != null) {
                val (config, label) = target
                PerAppDelayOverlay(
                    appLabel = label,
                    packageName = config.packageName,
                    currentCustomDelaySeconds = config.customDelaySeconds,
                    globalDelaySeconds = state.settings.globalDelaySeconds,
                    onDismiss = { editingApp = null },
                    onSave = { customDelay ->
                        onSetCustomDelay(config.packageName, customDelay)
                        editingApp = null
                    },
                    onRemove = {
                        onUnguardApp(config.packageName)
                        editingApp = null
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeGuardedAppRow(
    config: GuardedAppConfig,
    appLabel: String,
    globalDelaySeconds: Int,
    installedAppsProvider: InstalledAppsProvider,
    onClick: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = config.packageName) {
        value = installedAppsProvider.loadAppIcon(config.packageName)
    }

    val effectiveDelay = PauseConfigResolver.clampDelaySeconds(
        config.customDelaySeconds ?: globalDelaySeconds,
    )
    val isCustom = config.customDelaySeconds != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconFrame(label = appLabel, icon = icon)
        Spacer(modifier = Modifier.width(14.dp))
        OneSecText(
            text = appLabel,
            style = typography.bodyLarge,
            color = colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        OneSecText(
            text = DurationFormatting.formatCompact(effectiveDelay),
            style = typography.caption,
            color = if (isCustom) colors.accent else colors.inkSecondary,
        )
    }
}

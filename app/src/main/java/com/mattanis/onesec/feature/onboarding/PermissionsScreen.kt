package com.mattanis.onesec.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecScaffold
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun PermissionsScreen(
    status: PermissionStatus,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing

    OneSecScaffold(
        eyebrow = "Permissions",
        title = "Enable quiet guarding.",
        subtitle = "Android requires two permissions so onesec can pause guarded apps the moment they open.",
        trailingAction = {
            OneSecButton(
                label = "Done",
                onClick = onDone,
                style = OneSecButtonStyle.Secondary,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            )
        },
        bottomBar = {
            OneSecButton(
                label = if (status.allCorePermissionsGranted) {
                    "All set — return home"
                } else {
                    "Continue for now"
                },
                onClick = onDone,
                style = if (status.allCorePermissionsGranted) {
                    OneSecButtonStyle.Primary
                } else {
                    OneSecButtonStyle.Secondary
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            PermissionStepCard(
                stepLabel = "01 · REQUIRED",
                title = "Accessibility Service",
                description = "Detects only which app just opened. onesec never reads screen text, messages, or keystrokes.",
                hint = "In Settings, look under Downloaded apps → onesec Pause Guard.",
                granted = status.accessibilityEnabled,
                actionLabel = if (status.accessibilityEnabled) "Manage in Settings" else "Open Accessibility",
                onAction = onOpenAccessibilitySettings,
            )

            PermissionStepCard(
                stepLabel = "02 · REQUIRED",
                title = "Display over other apps",
                description = "Permits onesec to present the full-screen charcoal pause immediately above a guarded app.",
                hint = null,
                granted = status.overlayGranted,
                actionLabel = if (status.overlayGranted) "Manage in Settings" else "Allow Display Over Apps",
                onAction = onOpenOverlaySettings,
            )

            PermissionStepCard(
                stepLabel = "03 · OPTIONAL",
                title = "Unrestricted battery",
                description = "Prevents Android or OEM battery savers from silently stopping the pause guard in the background.",
                hint = "Recommended on Realme, Xiaomi, OnePlus, and Samsung devices.",
                granted = status.ignoringBatteryOptimizations,
                actionLabel = if (status.ignoringBatteryOptimizations) "Unrestricted" else "Battery Settings",
                onAction = onOpenBatterySettings,
            )

            Spacer(modifier = Modifier.height(spacing.xs))
            OneSecText(
                text = "Status refreshes automatically when you return from Settings.",
                style = OneSecTheme.typography.caption,
                color = colors.inkTertiary,
            )
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepLabel: String,
    title: String,
    description: String,
    hint: String?,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    OneSecSurface(
        borderColor = if (granted) colors.accent.copy(alpha = 0.55f) else colors.hairline,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OneSecText(
                    text = stepLabel,
                    style = typography.label,
                    color = colors.inkSecondary,
                )
                OneSecText(
                    text = if (granted) "ENABLED" else "PENDING",
                    style = typography.label,
                    color = if (granted) colors.accent else colors.inkTertiary,
                )
            }

            OneSecText(
                text = title,
                style = typography.sectionTitle,
                color = colors.inkPrimary,
            )

            OneSecText(
                text = description,
                style = typography.body,
                color = colors.inkSecondary,
            )

            if (hint != null) {
                OneSecText(
                    text = hint,
                    style = typography.caption,
                    color = colors.inkTertiary,
                )
            }

            OneSecHairline()

            OneSecButton(
                label = actionLabel,
                onClick = onAction,
                style = if (granted) OneSecButtonStyle.Ghost else OneSecButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

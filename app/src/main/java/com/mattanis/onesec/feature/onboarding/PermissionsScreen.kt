package com.mattanis.onesec.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecTopBar
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.service.PermissionStatus

@Composable
fun PermissionsScreen(
    status: PermissionStatus,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OneSecTopBar(
            title = "Permissions",
            onBack = onDone,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            OneSecText(
                text = "Two system permissions let onesec pause guarded apps the moment they open.",
                style = OneSecTheme.typography.body,
                color = colors.inkSecondary,
            )

            PermissionStepCard(
                stepLabel = "01 · REQUIRED",
                title = "Usage access",
                description = "Detects which app opened and tracks screen time locally. Never reads screen content or keystrokes.",
                hint = "Find onesec and turn on Permit usage access.",
                granted = status.usageAccessGranted,
                actionLabel = if (status.usageAccessGranted) "Manage in Settings" else "Open Usage Access",
                onAction = onOpenUsageAccessSettings,
            )

            PermissionStepCard(
                stepLabel = "02 · REQUIRED",
                title = "Display over other apps",
                description = "Allows the pause screen to appear immediately over a guarded app.",
                hint = null,
                granted = status.overlayGranted,
                actionLabel = if (status.overlayGranted) "Manage in Settings" else "Allow Display Over Apps",
                onAction = onOpenOverlaySettings,
            )

            PermissionStepCard(
                stepLabel = "03 · OPTIONAL",
                title = "Unrestricted battery",
                description = "Keeps the guard running reliably in the background on OEM battery savers.",
                hint = null,
                granted = status.ignoringBatteryOptimizations,
                actionLabel = if (status.ignoringBatteryOptimizations) "Unrestricted" else "Battery Settings",
                onAction = onOpenBatterySettings,
            )

            PermissionStepCard(
                stepLabel = "04 · OPTIONAL",
                title = "Live status notification",
                description = "Displays today's phone screen time and remaining limit time when a limited app is open.",
                hint = null,
                granted = status.notificationsGranted,
                actionLabel = if (status.notificationsGranted) "Notification Settings" else "Allow Notifications",
                onAction = onRequestNotifications,
            )

            Spacer(modifier = Modifier.height(spacing.xxs))
            OneSecText(
                text = "Updates automatically when you return from Settings.",
                style = OneSecTheme.typography.caption,
                color = colors.inkTertiary,
            )
        }

        OneSecHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
        ) {
            OneSecButton(
                label = if (status.allCorePermissionsGranted) "Done" else "Continue for now",
                onClick = onDone,
                style = if (status.allCorePermissionsGranted) {
                    OneSecButtonStyle.Primary
                } else {
                    OneSecButtonStyle.Secondary
                },
                modifier = Modifier.fillMaxWidth(),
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

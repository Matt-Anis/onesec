package com.mattanis.onesec.feature.limits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecIcon
import com.mattanis.onesec.core.designsystem.component.OneSecIconType
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme
import com.mattanis.onesec.core.limits.LimitEvaluationEngine
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope

@Composable
fun BlockedScreen(
    groupName: String,
    appLabel: String,
    scope: LimitScope,
    period: LimitPeriod,
    usedMs: Long,
    limitMs: Long,
    resetsAtMs: Long,
    blocksToday: Int,
    onReturnHome: () -> Unit,
) {
    val colors = OneSecTheme.colors
    val typography = OneSecTheme.typography

    val usedLabel = LimitEvaluationEngine.formatDurationMs(usedMs)
    val limitLabel = LimitEvaluationEngine.formatDurationMs(limitMs)
    val scopeDetail = when (scope) {
        LimitScope.COMBINED -> "$groupName · $usedLabel / $limitLabel combined"
        LimitScope.PER_APP -> "$appLabel · $usedLabel / $limitLabel"
    }
    val resetLine = if (resetsAtMs > 0L) {
        LimitEvaluationEngine.formatResetDescription(period, resetsAtMs)
    } else {
        when (period) {
            LimitPeriod.PER_HOUR -> "Resets next hour"
            LimitPeriod.PER_DAY -> "Resets at midnight"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Minimal top label
        OneSecText(
            text = "LIMIT REACHED  ·  ${groupName.uppercase()}",
            style = typography.label,
            color = colors.inkTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Calm editorial centerpiece
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            OneSecIcon(
                type = OneSecIconType.Limits,
                color = colors.accent,
                size = 34.dp,
                strokeWidth = 1.6.dp,
            )

            Spacer(modifier = Modifier.height(22.dp))

            OneSecText(
                text = "Time's up for now.",
                style = typography.ritualDisplay,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(14.dp))

            OneSecText(
                text = scopeDetail,
                style = typography.bodyLarge,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            OneSecProgressLine(
                progress = 1f,
                progressColor = colors.destructive,
                modifier = Modifier.fillMaxWidth(0.7f),
            )

            Spacer(modifier = Modifier.height(18.dp))

            OneSecText(
                text = resetLine,
                style = typography.body,
                color = colors.accent,
                textAlign = TextAlign.Center,
            )

            if (blocksToday > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                OneSecText(
                    text = "Blocked $blocksToday ${if (blocksToday == 1) "time" else "times"} today",
                    style = typography.caption,
                    color = colors.inkTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Strict exit — no bypass button
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OneSecHairline()
            Spacer(modifier = Modifier.height(4.dp))
            OneSecButton(
                label = "Return home",
                onClick = onReturnHome,
                style = OneSecButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

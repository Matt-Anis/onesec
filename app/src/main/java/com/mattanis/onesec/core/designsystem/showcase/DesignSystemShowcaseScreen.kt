package com.mattanis.onesec.core.designsystem.showcase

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.component.DurationFormatting
import com.mattanis.onesec.core.designsystem.component.OneSecButton
import com.mattanis.onesec.core.designsystem.component.OneSecButtonStyle
import com.mattanis.onesec.core.designsystem.component.OneSecDurationSelector
import com.mattanis.onesec.core.designsystem.component.OneSecHairline
import com.mattanis.onesec.core.designsystem.component.OneSecProgressLine
import com.mattanis.onesec.core.designsystem.component.OneSecScaffold
import com.mattanis.onesec.core.designsystem.component.OneSecSearchField
import com.mattanis.onesec.core.designsystem.component.OneSecSurface
import com.mattanis.onesec.core.designsystem.component.OneSecText
import com.mattanis.onesec.core.designsystem.component.OneSecToggle
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun DesignSystemShowcaseScreen() {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    var globalDelaySeconds by remember { mutableIntStateOf(30) }
    var searchQuery by remember { mutableStateOf("") }
    var previewCompleted by remember { mutableStateOf(false) }

    val sampleApps = remember {
        listOf(
            "Instagram" to "30s · global",
            "YouTube" to "20s · custom",
            "X" to "45s · custom",
            "Reddit" to "30s · global",
        )
    }
    val guardedState = remember {
        mutableStateMapOf(
            "Instagram" to true,
            "YouTube" to true,
            "X" to false,
            "Reddit" to true,
        )
    }

    OneSecScaffold(
        eyebrow = "onesec · design system",
        title = "Pause before impulse.",
        subtitle = "Charcoal monochrome, hairline geometry, and editorial serif restraint.",
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            SectionBlock(label = "Global Pause Duration") {
                OneSecSurface {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        OneSecText(
                            text = "Default breathing window before guarded apps open.",
                            style = typography.caption,
                            color = colors.inkSecondary,
                        )
                        OneSecDurationSelector(
                            seconds = globalDelaySeconds,
                            onSecondsChange = { globalDelaySeconds = it },
                        )
                    }
                }
            }

            SectionBlock(label = "Interception Ritual Preview") {
                OneSecSurface(elevated = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        OneSecText(
                            text = "INSTAGRAM",
                            style = typography.label,
                            color = colors.inkSecondary,
                        )
                        OneSecText(
                            text = if (previewCompleted) {
                                "Still want to open it?"
                            } else {
                                "Take a quiet breath."
                            },
                            style = typography.ritualDisplay,
                            color = colors.inkPrimary,
                        )
                        OneSecText(
                            text = if (previewCompleted) {
                                "0s"
                            } else {
                                DurationFormatting.formatCompact(globalDelaySeconds)
                            },
                            style = typography.countdown,
                            color = if (previewCompleted) colors.inkSecondary else colors.accent,
                        )
                        OneSecProgressLine(
                            progress = if (previewCompleted) 1f else 0.38f,
                        )
                        Spacer(modifier = Modifier.height(spacing.xxs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            OneSecButton(
                                label = "Leave",
                                onClick = { previewCompleted = false },
                                style = OneSecButtonStyle.Primary,
                                modifier = Modifier.weight(1f),
                            )
                            OneSecButton(
                                label = if (previewCompleted) "Continue" else "Finish preview",
                                onClick = { previewCompleted = !previewCompleted },
                                style = OneSecButtonStyle.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            SectionBlock(label = "Guarded Apps Preview") {
                OneSecSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Filter sample apps",
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                OneSecSurface(contentPadding = PaddingValues(0.dp)) {
                    val filtered = sampleApps.filter { (name, _) ->
                        searchQuery.isBlank() || name.contains(searchQuery, ignoreCase = true)
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        filtered.forEachIndexed { index, (name, meta) ->
                            val isGuarded = guardedState[name] ?: false
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.cardPadding, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    OneSecText(
                                        text = name,
                                        style = typography.bodyMedium,
                                        color = colors.inkPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    OneSecText(
                                        text = if (isGuarded) meta else "Not guarded",
                                        style = typography.caption,
                                        color = if (isGuarded) colors.inkSecondary else colors.inkTertiary,
                                    )
                                }
                                OneSecToggle(
                                    checked = isGuarded,
                                    onCheckedChange = { guardedState[name] = it },
                                )
                            }
                            if (index < filtered.lastIndex) {
                                OneSecHairline(
                                    modifier = Modifier.padding(horizontal = spacing.cardPadding),
                                )
                            }
                        }
                    }
                }
            }

            OneSecButton(
                label = "Reset showcase state",
                onClick = {
                    globalDelaySeconds = 30
                    searchQuery = ""
                    previewCompleted = false
                },
                style = OneSecButtonStyle.Ghost,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionBlock(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OneSecText(
            text = label.uppercase(),
            style = OneSecTheme.typography.label,
            color = OneSecTheme.colors.inkSecondary,
        )
        Spacer(modifier = Modifier.height(OneSecTheme.spacing.sm))
        content()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101010)
@Composable
private fun DesignSystemShowcasePreview() {
    OneSecTheme {
        DesignSystemShowcaseScreen()
    }
}

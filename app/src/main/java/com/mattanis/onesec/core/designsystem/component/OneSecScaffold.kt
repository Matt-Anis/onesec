package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecScaffold(
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (eyebrow != null || title != null || trailingAction != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = 20.dp,
                        bottom = 18.dp,
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (eyebrow != null) {
                            OneSecText(
                                text = eyebrow.uppercase(),
                                style = OneSecTheme.typography.label,
                                color = colors.accent,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (title != null) {
                            OneSecText(
                                text = title,
                                style = OneSecTheme.typography.screenTitle,
                                color = colors.inkPrimary,
                            )
                        }
                    }
                    if (trailingAction != null) {
                        Box(modifier = Modifier.padding(start = spacing.md, top = 4.dp)) {
                            trailingAction()
                        }
                    }
                }
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OneSecText(
                        text = subtitle,
                        style = OneSecTheme.typography.body,
                        color = colors.inkSecondary,
                    )
                }
            }
            OneSecHairline()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            content = content,
        )

        if (bottomBar != null) {
            OneSecHairline()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            ) {
                bottomBar()
            }
        }
    }
}

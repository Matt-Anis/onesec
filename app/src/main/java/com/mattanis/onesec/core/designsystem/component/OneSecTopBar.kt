package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecTopBar(
    title: String,
    modifier: Modifier = Modifier,
    leadingActionLabel: String? = null,
    onLeadingAction: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showHairline: Boolean = true,
) {
    val colors = OneSecTheme.colors
    val spacing = OneSecTheme.spacing
    val typography = OneSecTheme.typography

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = spacing.screenHorizontal, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (leadingActionLabel != null && onLeadingAction != null) {
                    OneSecText(
                        text = leadingActionLabel,
                        style = typography.bodyMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onLeadingAction,
                            )
                            .padding(vertical = 4.dp),
                    )
                }
                OneSecText(
                    text = title,
                    style = typography.sectionTitle,
                    color = colors.inkPrimary,
                )
            }

            if (trailingContent != null) {
                Box(modifier = Modifier.padding(start = spacing.sm)) {
                    trailingContent()
                }
            }
        }
        if (showHairline) {
            OneSecHairline()
        }
    }
}

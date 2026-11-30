package com.mattanis.onesec.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mattanis.onesec.core.designsystem.theme.OneSecMotion
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

data class OneSecNavItem<T>(
    val route: T,
    val label: String,
    val icon: OneSecIconType,
)

@Composable
fun <T> OneSecBottomBar(
    items: List<OneSecNavItem<T>>,
    selectedRoute: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OneSecTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF141414))
            .navigationBarsPadding(),
    ) {
        OneSecHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.route == selectedRoute
                val contentColor by animateColorAsState(
                    targetValue = if (selected) colors.inkPrimary else colors.inkTertiary,
                    animationSpec = tween(
                        durationMillis = OneSecMotion.DurationShortMs,
                        easing = OneSecMotion.EasingMeasured,
                    ),
                    label = "onesec_nav_color",
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (selected) colors.accent else Color.Transparent,
                    animationSpec = tween(
                        durationMillis = OneSecMotion.DurationShortMs,
                        easing = OneSecMotion.EasingMeasured,
                    ),
                    label = "onesec_nav_indicator",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(item.route) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(indicatorColor, RoundedCornerShape(1.dp)),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OneSecIcon(
                        type = item.icon,
                        color = if (selected) colors.accent else contentColor,
                        size = 20.dp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OneSecText(
                        text = item.label,
                        style = OneSecTheme.typography.navLabel,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

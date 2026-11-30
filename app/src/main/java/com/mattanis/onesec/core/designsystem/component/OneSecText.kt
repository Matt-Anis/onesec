package com.mattanis.onesec.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.mattanis.onesec.core.designsystem.theme.LocalOneSecContentColor
import com.mattanis.onesec.core.designsystem.theme.OneSecTheme

@Composable
fun OneSecText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = OneSecTheme.typography.body,
    color: Color = LocalOneSecContentColor.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(
            color = color,
            textAlign = textAlign ?: style.textAlign,
        ),
        maxLines = maxLines,
        overflow = overflow,
    )
}

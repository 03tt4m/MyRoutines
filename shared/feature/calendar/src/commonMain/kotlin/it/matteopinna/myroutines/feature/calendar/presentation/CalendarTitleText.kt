package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
internal fun CalendarTitleText(
    text: String,
    style: TextStyle,
    color: Color,
    maxLines: Int,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    textDecoration: TextDecoration? = null,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BoxWithConstraints(modifier) {
        var fontSize by remember(text, style.fontSize, maxWidth) { mutableStateOf(style.fontSize) }
        val minimumFontSize = 9.sp
        Text(
            text = text,
            style = style.copy(fontSize = fontSize),
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            textDecoration = textDecoration,
            onTextLayout = { layout ->
                if (layout.didOverflowWidth && fontSize > minimumFontSize) {
                    fontSize = (fontSize.value - 0.5f).coerceAtLeast(minimumFontSize.value).sp
                }
            },
        )
    }
}

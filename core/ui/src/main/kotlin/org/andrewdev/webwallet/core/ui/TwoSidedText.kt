package org.andrewdev.webwallet.core.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * Two texts on one line with [separator] between them: "from → to", "category · account". Each is cut on its
 * own, so neither disappears and the separator is never lost. [first] takes what it needs up to half of the line,
 * or more when [second] leaves room; [second] takes the rest. As one ellipsized text the line lost its end: where
 * the money went, which account paid.
 */
@Composable
fun TwoSidedText(
    first: String,
    second: String,
    separator: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    Layout(
        content = {
            listOf(first, separator, second).forEach {
                Text(it, style = style, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val wantFirst = measurables[0].maxIntrinsicWidth(constraints.maxHeight)
        val wantSecond = measurables[2].maxIntrinsicWidth(constraints.maxHeight)
        val middle = measurables[1].measure(loose)
        val room = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - middle.width).coerceAtLeast(0)
        } else {
            wantFirst + wantSecond
        }
        val start = measurables[0].measure(
            loose.copy(maxWidth = minOf(wantFirst, maxOf(room / 2, room - wantSecond))),
        )
        val end = measurables[2].measure(loose.copy(maxWidth = room - start.width))
        layout(start.width + middle.width + end.width, maxOf(start.height, middle.height, end.height)) {
            start.placeRelative(0, 0)
            middle.placeRelative(start.width, 0)
            end.placeRelative(start.width + middle.width, 0)
        }
    }
}

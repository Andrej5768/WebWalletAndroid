package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

private val MIN_SIZE = 11.sp
private val DEFAULT_SIZE = 14.sp
private val STEP = 0.5.sp

/**
 * The label of a segmented button: always one line. With larger system text or a long word it gets smaller, down to
 * [MIN_SIZE], before it is cut: a label broken in the middle of a word reads worse than a slightly smaller one.
 *
 * [selected] makes the label heavier. Rows of four segments drop the check mark to leave room for the words, and
 * the weight keeps the choice visible without relying on the fill colour alone.
 */
@Composable
fun SegmentLabel(text: String, modifier: Modifier = Modifier, selected: Boolean = false) {
    val size: TextUnit = LocalTextStyle.current.fontSize.takeIf { it.isSpecified } ?: DEFAULT_SIZE
    Text(
        text = text,
        modifier = modifier,
        fontWeight = if (selected) FontWeight.SemiBold else null,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = MIN_SIZE, maxFontSize = size, stepSize = STEP),
    )
}

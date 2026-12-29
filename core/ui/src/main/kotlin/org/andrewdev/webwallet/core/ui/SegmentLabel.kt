package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.floor

private val MIN_HEIGHT = 11.dp
private val DEFAULT_SIZE = 14.sp
private val STEP = 0.5.sp

/**
 * The label of a segmented button: always one line. With larger system text or a long word it gets smaller until
 * it fits, before it is cut: a label broken or cut in the middle of a word reads worse than a smaller whole one.
 *
 * The floor is [MIN_HEIGHT] on the screen, not a text size: at 200 % text a floor in sp would still be twice the
 * normal size, and "Expense" would be cut to "Expe…" in a row of four.
 *
 * [selected] makes the label heavier. Rows of four segments drop the check mark to leave room for the words, and
 * the weight keeps the choice visible without relying on the fill colour alone.
 */
/**
 * The smallest size not below [least] that is a whole number of [step]s under [size]. The sizes tried are counted
 * up from the smallest one, so a floor off that grid would leave the full size untried and make every text a
 * fraction of a step smaller than asked, also where it fits.
 */
internal fun steppedFloor(size: TextUnit, least: TextUnit, step: TextUnit): TextUnit {
    val steps = floor((size.value - least.value) / step.value)
    return (size.value - steps * step.value).sp
}

@Composable
fun SegmentLabel(text: String, modifier: Modifier = Modifier, selected: Boolean = false) {
    val size: TextUnit = LocalTextStyle.current.fontSize.takeIf { it.isSpecified } ?: DEFAULT_SIZE
    val floor = with(LocalDensity.current) { MIN_HEIGHT.toSp() }
    Text(
        text = text,
        modifier = modifier,
        fontWeight = if (selected) FontWeight.SemiBold else null,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            // With text made smaller than normal the floor could be above the size itself
            minFontSize = if (floor.value < size.value) steppedFloor(size, floor, STEP) else size,
            maxFontSize = size,
            stepSize = STEP,
        ),
    )
}

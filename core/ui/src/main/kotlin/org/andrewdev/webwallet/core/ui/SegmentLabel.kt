package org.andrewdev.webwallet.core.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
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
 * The labels of one control share [sizes], so a long name does not come out smaller than a short one beside it.
 *
 * [selected] makes the label heavier and draws it in the accent. Rows of segments with long names drop the check
 * mark to leave room for the words; the weight and the accent keep the choice visible without the fill alone.
 */
@Composable
fun SegmentLabel(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    sizes: SharedTextSize? = null,
) {
    val size: TextUnit = LocalTextStyle.current.fontSize.takeIf { it.isSpecified } ?: DEFAULT_SIZE
    val floor = with(LocalDensity.current) { MIN_HEIGHT.toSp() }
    // With text made smaller than normal the floor could be above the size itself
    val autoSize = rememberSharedAutoSize(size, if (floor.value < size.value) floor else size, STEP, sizes)
    // A text that is already laid out does not take a new auto-size (seen with the shared one, 2026-12): a new
    // share makes a new text
    key(autoSize) {
        Text(
            text = text,
            modifier = modifier,
            color = if (selected) WwTheme.colors.accentText else Color.Unspecified,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = autoSize,
        )
    }
}

/**
 * The smallest size not below [least] that is a whole number of [step]s under [size]. The sizes tried are counted
 * up from the smallest one, so a floor off that grid would leave the full size untried and make every text a
 * fraction of a step smaller than asked, also where it fits.
 */
internal fun steppedFloor(size: TextUnit, least: TextUnit, step: TextUnit): TextUnit {
    val steps = floor((size.value - least.value) / step.value)
    return (size.value - steps * step.value).sp
}

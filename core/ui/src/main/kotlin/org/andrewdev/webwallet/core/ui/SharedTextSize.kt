package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The amounts of one card that are read together. Each of them fits its own room, so at large system text a long
 * one would come out smaller than a short one beside it and look like the lesser sum; in a group all of them take
 * the share of their size that the tightest one needs. Made by [rememberSharedTextSize], handed to each [Amount].
 */
class SharedTextSize internal constructor() {
    private val shares = mutableStateMapOf<Any, Float>()

    /** The share of its full size that every text of the group is drawn at. */
    internal val share: Float get() = shares.values.minOrNull() ?: 1f

    internal fun report(member: Any, share: Float) {
        if (shares[member] != share) shares[member] = share
    }

    internal fun forget(member: Any) {
        shares.remove(member)
    }
}

/** One size for the amounts of a card: every [Amount] given the result is drawn at the same share of its size. */
@Composable
fun rememberSharedTextSize(): SharedTextSize = remember { SharedTextSize() }

/** The auto-size of a one-line text: its own fit alone, or in a group the fit the whole group agreed on. */
@Composable
internal fun rememberSharedAutoSize(
    size: TextUnit,
    least: TextUnit,
    step: TextUnit,
    sizes: SharedTextSize?,
): TextAutoSize {
    val own = remember(size, least, step) {
        TextAutoSize.StepBased(minFontSize = steppedFloor(size, least, step), maxFontSize = size, stepSize = step)
    }
    if (sizes == null) return own
    val member = remember { Any() }
    DisposableEffect(sizes, member) { onDispose { sizes.forget(member) } }
    // Read here, not while measuring: a text keeps its layout while its room and its auto-size stay the same, so a
    // new share has to arrive as a new auto-size
    val share = sizes.share
    return remember(own, sizes, member, size, share) { GroupedAutoSize(own, sizes, member, size, share) }
}

private class GroupedAutoSize(
    private val own: TextAutoSize,
    private val sizes: SharedTextSize,
    private val member: Any,
    private val size: TextUnit,
    private val share: Float,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        val fit = with(own) { getFontSize(constraints, text) }
        val needed = fit.value / size.value
        sizes.report(member, needed)
        return if (share < needed) (size.value * share).sp else fit
    }

    override fun equals(other: Any?): Boolean =
        other is GroupedAutoSize && other.own == own && other.sizes === sizes && other.member === member &&
            other.size == size && other.share == share

    override fun hashCode(): Int = 31 * (31 * own.hashCode() + member.hashCode()) + share.hashCode()
}

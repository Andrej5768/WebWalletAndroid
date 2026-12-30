package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import org.andrewdev.webwallet.core.designsystem.theme.Spacing

/** The system text scale from which a row of a list puts its amounts under its text. */
private const val STACKED_FROM = 1.3f

/**
 * Whether a list row stacks: at large system text a name and a sum do not fit one line ("Рах…" beside the sum),
 * so the amounts go on a line of their own under the name and its details, drawn by [StackedAmounts].
 */
@Composable
fun rowStacks(): Boolean = LocalDensity.current.fontScale >= STACKED_FROM

/**
 * The amounts of a stacked row, end-aligned on their own line, each at full size: a second amount (the worth in
 * the main currency, the other side of a transfer) goes under the first where both do not fit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StackedAmounts(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.End),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/**
 * A heading with sums at its end: on one line while both fit at full size, otherwise the sums go under the heading,
 * end-aligned, and wrap there. Unlike a row of a list it does not go by the text scale: a heading is short, and a
 * second line under every one of them costs the list more than it gives.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeadingWithAmounts(
    heading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    amounts: @Composable () -> Unit,
) {
    Layout(
        content = {
            Box { heading() }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.End),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) { amounts() }
        },
        modifier = modifier,
    ) { (heading, amounts), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val sums = amounts.measure(loose)
        val room = width - sums.width - Spacing.sm.roundToPx()
        val fits = heading.maxIntrinsicWidth(constraints.maxHeight) <= room
        val title = heading.measure(if (fits) loose.copy(maxWidth = room) else loose)
        val height = if (fits) maxOf(title.height, sums.height) else title.height + sums.height
        layout(width, height) {
            title.placeRelative(0, if (fits) (height - title.height) / 2 else 0)
            sums.placeRelative(width - sums.width, if (fits) (height - sums.height) / 2 else title.height)
        }
    }
}

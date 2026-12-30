@file:Suppress("MatchingDeclarationName")

package org.andrewdev.webwallet.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.TransactionType
import java.math.BigDecimal

/** How an amount is coloured: by its sign, by the transaction type, or not at all. */
sealed interface AmountTone {
    data object Neutral : AmountTone

    data object BySign : AmountTone

    data class ByType(val type: TransactionType) : AmountTone
}

private const val MIN_SHARE = 0.6f
private val AMOUNT_STEP = 0.5.sp

/**
 * A formatted amount with tabular digits (docs/05 §5): expense red, income green, transfer neutral, always with
 * its sign when [signed]; TalkBack reads the formatted text, which says the currency in words enough.
 *
 * A headline figure may be [animated]: it counts to its value when it arrives and whenever the value changes, each
 * frame through the same formatter. TalkBack and the colour always follow the final value.
 *
 * An amount is never cut to "2 145 17…": where it has less room than it needs (half a card at large system text)
 * it gets smaller, down to [MIN_SHARE] of its size, and only then ends in an ellipsis.
 * Amounts read together (the figures of one card) share [sizes] and get smaller together.
 */
@Composable
fun Amount(
    amount: BigDecimal,
    currency: String,
    modifier: Modifier = Modifier,
    style: TextStyle = WwTheme.type.amountM,
    tone: AmountTone = AmountTone.Neutral,
    signed: Boolean = false,
    decimals: Int = 2,
    compact: Boolean = false,
    color: Color = Color.Unspecified,
    animated: Boolean = false,
    sizes: SharedTextSize? = null,
) {
    val money = formatters.money
    val format = { value: BigDecimal ->
        if (compact) money.formatCompact(value, currency) else money.format(value, currency, signed, decimals)
    }
    val final = format(amount)
    val text = if (animated) format(rememberArrivingAmount(amount).value) else final
    val colors = WwTheme.colors
    val resolved = when {
        color != Color.Unspecified -> color
        tone is AmountTone.ByType -> when (tone.type) {
            TransactionType.EXPENSE -> colors.expense
            TransactionType.INCOME -> colors.income
            TransactionType.TRANSFER -> colors.transfer
        }
        tone is AmountTone.BySign && amount.signum() < 0 -> colors.expense
        tone is AmountTone.BySign && amount.signum() > 0 -> colors.income
        else -> MaterialTheme.colorScheme.onSurface
    }
    val autoSize = if (style.fontSize.isSpecified) {
        rememberSharedAutoSize(style.fontSize, style.fontSize * MIN_SHARE, AMOUNT_STEP, sizes)
    } else {
        null
    }
    // A text that is already laid out does not take a new auto-size (seen with the shared one, 2026-12): a new
    // share makes a new text
    key(autoSize) {
        Text(
            text = text,
            style = style,
            color = resolved,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            autoSize = autoSize,
            modifier = modifier.semantics { contentDescription = final.replace('\u00a0', ' ') },
        )
    }
}

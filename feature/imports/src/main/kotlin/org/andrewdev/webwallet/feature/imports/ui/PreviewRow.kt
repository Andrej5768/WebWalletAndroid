package org.andrewdev.webwallet.feature.imports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WebWalletTheme
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.ImportAccount
import org.andrewdev.webwallet.core.model.ImportOperation
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.AmountTone
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.core.ui.rowStacks
import org.andrewdev.webwallet.feature.imports.PreviewEdits
import org.andrewdev.webwallet.feature.imports.R
import org.andrewdev.webwallet.feature.imports.RowEdit
import org.andrewdev.webwallet.feature.imports.RowMark
import java.math.BigDecimal
import java.time.LocalDate

private const val DIMMED = 0.5f

/** The most a category pill takes of a row at usual text: about half of a phone, the details keep the rest. */
private val PILL_MAX = 200.dp

/**
 * One operation of the preview in two lines (docs/04 §13.3a): who and how much, then when, where and the category.
 * The category is the only control in the row; everything else opens with a tap on the row. [selection] is null
 * outside the selection mode.
 */
@Composable
internal fun PreviewRow(
    operation: ImportOperation,
    edit: RowEdit,
    category: String?,
    categoryNew: Boolean,
    selection: Boolean?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCategory: () -> Unit,
) {
    val duplicate = operation.duplicate
    val mark = PreviewEdits.mark(operation, edit)
    val signed = if (operation.type == TransactionType.EXPENSE) operation.amount.negate() else operation.amount
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = !duplicate,
                onClickLabel = stringResource(R.string.feature_imports_row_more),
                onLongClickLabel = stringResource(R.string.feature_imports_select),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .alpha(if (edit.include && !duplicate) 1f else DIMMED)
            .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selection != null) {
            Checkbox(
                checked = selection,
                onCheckedChange = null,
                enabled = !duplicate,
                modifier = Modifier.padding(end = Spacing.md),
            )
        }
        Column(Modifier.weight(1f)) {
            val stacked = rowStacks()
            val title = @Composable { modifier: Modifier ->
                Text(
                    operationTitle(operation),
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (edit.include) null else TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = modifier,
                )
            }
            val amount = @Composable {
                Amount(
                    amount = signed,
                    currency = operation.currency,
                    tone = if (operation.type == TransactionType.TRANSFER) AmountTone.Neutral else AmountTone.BySign,
                    signed = operation.type != TransactionType.TRANSFER,
                    modifier = Modifier.padding(start = Spacing.sm),
                )
            }
            val details = @Composable { modifier: Modifier ->
                Text(
                    // That an account is new stays for the sheet: here it stood on every row of a first import
                    whenAndWhere(operation, markCreated = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = modifier,
                )
            }
            val categoryMark = @Composable { modifier: Modifier, alignment: Alignment ->
                if (mark == RowMark.CATEGORY) {
                    CategoryPill(
                        text = category ?: stringResource(R.string.feature_imports_uncategorized),
                        note = if (categoryNew) stringResource(R.string.feature_imports_category_new) else null,
                        warn = PreviewEdits.isUncategorized(operation, edit),
                        // While rows are being selected a tap anywhere in the row marks it.
                        enabled = edit.include && selection == null,
                        opens = selection == null,
                        onClick = onCategory,
                        modifier = modifier,
                        alignment = alignment,
                    )
                } else {
                    MarkText(mark, modifier, alignment)
                }
            }
            if (stacked) {
                // At large text the title and the details take the whole width; the category shares the last
                // line with the amount, which is never cut
                title(Modifier.fillMaxWidth())
                details(Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { categoryMark(Modifier, Alignment.CenterStart) }
                    amount()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    title(Modifier.weight(1f))
                    amount()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    details(Modifier.weight(1f))
                    // The pill takes what its text needs, up to a share of the row; the details keep the rest
                    categoryMark(Modifier.padding(start = Spacing.sm).widthIn(max = PILL_MAX), Alignment.CenterEnd)
                }
            }
            if (PreviewEdits.offersPair(operation, edit)) {
                Text(
                    stringResource(R.string.feature_imports_pair_with),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = Spacing.sm),
                )
            }
        }
    }
    HorizontalDivider()
}

/** A transfer nobody named is called by where the money goes; its details then leave that account out. */
private fun namedByTarget(operation: ImportOperation): Boolean =
    operation.payee == null && operation.comment == null && operation.toAccount != null

/** Who was paid, else the comment, else where the money went: never a dash. */
@Composable
internal fun operationTitle(operation: ImportOperation): String = when {
    namedByTarget(operation) -> "→ " + operation.toAccount?.name.orEmpty()
    else -> operation.payee ?: operation.comment ?: stringResource(R.string.feature_imports_no_payee)
}

/** "30 лист. · Картка (новий) → Готівка". */
@Composable
internal fun whenAndWhere(operation: ImportOperation, markCreated: Boolean = true): String {
    val created = stringResource(R.string.feature_imports_new_account)
    val target = operation.toAccount?.takeIf { !namedByTarget(operation) }
    val account = operation.account.name +
        (if (operation.account.created && markCreated) " ($created)" else "") +
        (target?.let { " → ${it.name}" } ?: "")
    return formatters.date.dayMonth(operation.date) + " · " + account
}

/**
 * The category of a row; the touch target is taller than the pill it draws. Without [opens] the pill is a label:
 * no chevron, because a tap does something else.
 */
@Composable
private fun CategoryPill(
    text: String,
    note: String?,
    warn: Boolean,
    enabled: Boolean,
    opens: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.CenterEnd,
) {
    val content = if (warn) WwTheme.colors.warnText else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(
                enabled = enabled,
                onClickLabel = stringResource(R.string.feature_imports_bulk_category),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = alignment,
    ) {
        Row(
            modifier = Modifier
                .background(
                    if (warn) WwTheme.colors.warnBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                    CircleShape,
                )
                .padding(horizontal = Spacing.md, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            // Its own text: a long name is cut before the mark, not together with it
            if (note != null) {
                Text(" $note", style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
            }
            if (opens) {
                Icon(
                    Lucide.ChevronDown,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.padding(start = Spacing.xs).size(16.dp),
                )
            }
        }
    }
}

/** What a row without a category to choose says instead of it, on the line of the pills. */
@Composable
private fun MarkText(mark: RowMark, modifier: Modifier = Modifier, alignment: Alignment = Alignment.CenterEnd) {
    Box(modifier = modifier.heightIn(min = 48.dp), contentAlignment = alignment) { MarkLabel(mark) }
}

@Composable
private fun MarkLabel(mark: RowMark) {
    Text(
        stringResource(
            when (mark) {
                RowMark.NO_ACCOUNT -> R.string.feature_imports_transfer_required
                RowMark.DUPLICATE -> R.string.feature_imports_duplicate
                else -> R.string.feature_imports_type_transfer
            },
        ),
        style = MaterialTheme.typography.labelLarge,
        color = if (mark == RowMark.NO_ACCOUNT) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = Spacing.md),
    )
}

@PreviewLightDark
@Composable
@Suppress("MagicNumber")
private fun PreviewRowsPreview() {
    val card = ImportAccount(1, "Картка", "UAH", created = false)
    val cash = ImportAccount(2, "Готівка", "UAH", created = false)
    fun operation(key: String, payee: String, amount: String, type: TransactionType = TransactionType.EXPENSE) =
        ImportOperation(
            key = key,
            date = LocalDate.of(2026, 11, 30),
            type = type,
            amount = BigDecimal(amount),
            currency = "UAH",
            account = card,
            toAccount = cash.takeIf { type == TransactionType.TRANSFER },
            payee = payee,
            comment = null,
            categoryId = null,
            categoryName = null,
            tagIds = emptyList(),
            duplicate = key == "d",
            transferSuggestions = emptyList(),
        )
    val rows = listOf(
        operation("a", "Поповнення мобільного", "200") to null,
        operation("b", "Кав’ярня", "95") to "Кафе",
        operation("c", "Зняття готівки", "1000", TransactionType.TRANSFER) to null,
        operation("d", "Супермаркет", "640.50") to "Продукти",
    )
    WebWalletTheme {
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            rows.forEachIndexed { index, (operation, category) ->
                val edit = PreviewEdits.initialEdit(operation, emptyMap())
                PreviewRow(
                    operation = operation,
                    edit = if (index == 1) edit.copy(include = false) else edit,
                    category = category,
                    categoryNew = false,
                    selection = null,
                    onClick = {},
                    onLongClick = {},
                    onCategory = {},
                )
            }
        }
    }
}

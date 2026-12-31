package org.andrewdev.webwallet.feature.imports.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.andrewdev.webwallet.core.designsystem.component.WwFilterChip
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.model.Account
import org.andrewdev.webwallet.core.model.ImportOperation
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.model.TransferSuggestion
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.AmountTone
import org.andrewdev.webwallet.core.ui.SwitchRow
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.feature.imports.PreviewEdits
import org.andrewdev.webwallet.feature.imports.PreviewUiState
import org.andrewdev.webwallet.feature.imports.R
import org.andrewdev.webwallet.feature.imports.RowEdit
import org.andrewdev.webwallet.feature.imports.TransferHalf

/**
 * Everything about one previewed operation that is changed rarely (docs/04 §13.3a): whether it is imported, its
 * type, the other account of a transfer, the half it merges with, the rule and the tags. [category] is what the
 * row shows; choosing another one is [onCategory], the same sheet the row's category opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongParameterList")
internal fun OperationSheet(
    operation: ImportOperation,
    edit: RowEdit,
    category: String?,
    state: PreviewUiState,
    onChange: ((RowEdit) -> RowEdit) -> Unit,
    onCategory: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            SheetTitle(operation)
            SwitchRow(
                label = stringResource(R.string.feature_imports_include),
                checked = edit.include,
                onCheckedChange = { include -> onChange { it.copy(include = include) } },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                PreviewEdits.allowedTypes(operation.type).forEach { type ->
                    WwFilterChip(
                        selected = edit.type == type,
                        onClick = { onChange { it.copy(type = type) } },
                        label = { Text(typeName(type)) },
                    )
                }
            }
            if (edit.type == TransactionType.TRANSFER) {
                if (operation.type != TransactionType.TRANSFER) TransferAccountField(operation, edit, state, onChange)
            } else {
                PairAndCategory(operation, edit, category, onChange, onCategory)
            }
            TagsField(edit, state.tags.map { it.name }, onChange)
        }
    }
}

@Composable
private fun SheetTitle(operation: ImportOperation) {
    val signed = if (operation.type == TransactionType.EXPENSE) operation.amount.negate() else operation.amount
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            operationTitle(operation),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Amount(
            amount = signed,
            currency = operation.currency,
            tone = if (operation.type == TransactionType.TRANSFER) AmountTone.Neutral else AmountTone.BySign,
            signed = operation.type != TransactionType.TRANSFER,
            modifier = Modifier.padding(start = Spacing.sm),
        )
    }
    Text(
        whenAndWhere(operation),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The other account of an expense or income turned into a transfer. */
@Composable
private fun TransferAccountField(
    operation: ImportOperation,
    edit: RowEdit,
    state: PreviewUiState,
    onChange: ((RowEdit) -> RowEdit) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val missing = state.showErrors && PreviewEdits.needsTransferAccount(operation, edit)
    ChoiceField(
        label = stringResource(R.string.feature_imports_transfer_account),
        value = state.accounts.firstOrNull { it.id == edit.transferAccountId }?.name ?: "—",
        onClick = { picking = true },
        error = if (missing) stringResource(R.string.feature_imports_transfer_required) else null,
    )
    if (picking) {
        PickerSheet(
            title = stringResource(R.string.feature_imports_transfer_account),
            options = transferOptions(state.accounts, operation),
            selected = edit.transferAccountId,
            onPick = { id -> onChange { it.copy(transferAccountId = id) } },
            onDismiss = { picking = false },
        )
    }
}

/** An expense or income either merges with the other half of a transfer or has a category. */
@Composable
private fun PairAndCategory(
    operation: ImportOperation,
    edit: RowEdit,
    category: String?,
    onChange: ((RowEdit) -> RowEdit) -> Unit,
    onCategory: () -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val pairing = PreviewEdits.canPair(operation, edit)
    val outgoing = operation.type == TransactionType.EXPENSE
    if (pairing) {
        CheckRow(
            text = stringResource(R.string.feature_imports_pair_with),
            checked = edit.pair != null,
            onCheckedChange = { on ->
                val first = operation.transferSuggestions.first()
                onChange { it.copy(pair = if (on) TransferHalf.of(first) else null) }
            },
        )
    }
    if (pairing && edit.pair != null) {
        val chosen = operation.transferSuggestions.firstOrNull { TransferHalf.of(it) == edit.pair }
        ChoiceField(
            label = stringResource(R.string.feature_imports_pair_operation),
            value = chosen?.let { suggestionLabel(it, outgoing) } ?: "—",
            onClick = { picking = true },
        )
    } else {
        ChoiceField(
            label = stringResource(R.string.feature_imports_bulk_category),
            value = category ?: stringResource(R.string.feature_imports_uncategorized),
            onClick = onCategory,
            warn = PreviewEdits.isUncategorized(operation, edit),
        )
        val payee = operation.payee
        if (edit.categoryChanged && edit.categoryId != null && payee != null) {
            CheckRow(
                text = stringResource(R.string.feature_imports_remember_rule, category.orEmpty(), payee),
                checked = edit.rememberRule,
                onCheckedChange = { on -> onChange { it.copy(rememberRule = on) } },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (picking) {
        PickerSheet(
            title = stringResource(R.string.feature_imports_pair_operation),
            options = operation.transferSuggestions.map {
                PickerOption(TransferHalf.of(it), suggestionLabel(it, outgoing))
            },
            selected = edit.pair,
            onPick = { half -> onChange { it.copy(pair = half) } },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun TagsField(edit: RowEdit, known: List<String>, onChange: ((RowEdit) -> RowEdit) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        edit.tags.forEach { tag ->
            InputChip(
                selected = false,
                onClick = { onChange { it.copy(tags = it.tags - tag) } },
                label = { Text(tag) },
                trailingIcon = {
                    Icon(Lucide.X, contentDescription = stringResource(R.string.feature_imports_remove_tag))
                },
            )
        }
        // No padding of its own: the text starts on the edge the other lines of the sheet share
        TextButton(onClick = { adding = true }, contentPadding = PaddingValues(0.dp)) {
            Text(stringResource(R.string.feature_imports_add_tag))
        }
    }
    if (adding) {
        TagDialog(
            known = known,
            onAdd = { name ->
                onChange { current ->
                    if (current.tags.any { it.equals(name, ignoreCase = true) }) {
                        current
                    } else {
                        current.copy(tags = current.tags + name)
                    }
                }
            },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun typeName(type: TransactionType): String = stringResource(
    when (type) {
        TransactionType.EXPENSE -> R.string.feature_imports_type_expense
        TransactionType.INCOME -> R.string.feature_imports_type_income
        TransactionType.TRANSFER -> R.string.feature_imports_type_transfer
    },
)

/** "Monobank · +5 000,00 ₴ · 20 жовт. · уже в обліку · та сама сума", like the web. */
@Composable
private fun suggestionLabel(suggestion: TransferSuggestion, outgoing: Boolean): String {
    val f = formatters
    val amount = f.money.format(
        if (outgoing) suggestion.amount else suggestion.amount.negate(),
        suggestion.currency,
        signed = true,
    )
    val source = stringResource(
        if (suggestion.transactionId != null) {
            R.string.feature_imports_pair_in_ledger
        } else {
            R.string.feature_imports_pair_in_file
        },
    )
    val difference = when {
        suggestion.exact -> stringResource(R.string.feature_imports_pair_exact)
        suggestion.difference.signum() < 0 ->
            stringResource(R.string.feature_imports_pair_less, f.money.formatPercent(suggestion.difference.abs()))
        else -> stringResource(R.string.feature_imports_pair_more, f.money.formatPercent(suggestion.difference.abs()))
    }
    return listOf(
        suggestion.accountName,
        amount,
        f.date.dayMonth(suggestion.date),
        source,
        difference,
    ).joinToString(" · ")
}

private fun transferOptions(accounts: List<Account>, operation: ImportOperation): List<PickerOption<Long?>> =
    accounts.filter { it.currency.code == operation.currency && it.id != operation.account.id }
        .map { PickerOption(it.id, it.name) }

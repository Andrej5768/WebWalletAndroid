package org.andrewdev.webwallet.feature.accounts.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WebWalletTheme
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.ui.AccountTypeIcon
import org.andrewdev.webwallet.core.ui.ConfirmDialog
import org.andrewdev.webwallet.core.ui.MoneyField
import org.andrewdev.webwallet.core.ui.SwitchRow
import org.andrewdev.webwallet.core.ui.message
import org.andrewdev.webwallet.feature.accounts.AccountEditorUiState
import org.andrewdev.webwallet.feature.accounts.AccountEditorViewModel
import org.andrewdev.webwallet.feature.accounts.R
import java.math.BigDecimal
import java.util.Currency

/** UAH and the currencies people here keep money in first, then the whole ISO list (docs/04 §5.2). */
private val COMMON_CURRENCIES =
    listOf(
        "UAH", "USD", "EUR", "GBP", "PLN", "CZK", "CHF", "CAD", "TRY", "GEL", "KZT",
        "JPY", "CNY", "SEK", "NOK", "DKK", "HUF", "RON", "BGN", "ILS", "AUD",
    )

fun allCurrencies(): List<String> = COMMON_CURRENCIES + Currency.getAvailableCurrencies()
    .map { it.currencyCode }
    .filter { it !in COMMON_CURRENCIES && it.all { c -> c in 'A'..'Z' } }
    .sorted()

@Composable
fun AccountEditorRoute(id: Long?, onClose: () -> Unit, viewModel: AccountEditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(id) { viewModel.load(id) }
    AccountEditorScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onTypeChange = viewModel::onTypeChange,
        onCurrencyChange = viewModel::onCurrencyChange,
        onOpeningBalanceChange = viewModel::onOpeningBalanceChange,
        onCreditLimitChange = viewModel::onCreditLimitChange,
        onInterestRateChange = viewModel::onInterestRateChange,
        onInBudgetChange = viewModel::onInBudgetChange,
        onArchivedChange = viewModel::onArchivedChange,
        onSave = { viewModel.save(onClose) },
        onDelete = { viewModel.delete(onClose) },
        onClose = onClose,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
@Suppress("CyclomaticComplexMethod", "LongMethod")
fun AccountEditorScreen(
    state: AccountEditorUiState,
    onNameChange: (String) -> Unit,
    onTypeChange: (AccountType) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onOpeningBalanceChange: (String, BigDecimal?) -> Unit,
    onCreditLimitChange: (String, BigDecimal?) -> Unit,
    onInterestRateChange: (String) -> Unit,
    onInBudgetChange: (Boolean) -> Unit,
    onArchivedChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickCurrency by remember { mutableStateOf(false) }
    val close = { if (state.dirty) confirmDiscard = true else onClose() }
    val nameRequired = stringResource(R.string.feature_accounts_form_name_required)
    // Nothing to lose while the form is untouched, so the system back gesture stays predictive.
    BackHandler(enabled = state.dirty, onBack = close)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isNew) {
                                R.string.feature_accounts_form_new
                            } else {
                                R.string.feature_accounts_form_edit
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = close) {
                        Icon(Lucide.X, contentDescription = stringResource(R.string.feature_accounts_form_close))
                    }
                },
                actions = {
                    if (!state.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Lucide.Trash2,
                                contentDescription = stringResource(R.string.feature_accounts_form_delete),
                            )
                        }
                    }
                    TextButton(onClick = onSave, enabled = !state.saving && state.loaded) {
                        Text(stringResource(R.string.feature_accounts_form_save))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.feature_accounts_form_name)) },
                isError = state.nameMissing || "name" in state.fieldErrors,
                supportingText = (state.fieldErrors["name"] ?: nameRequired.takeIf { state.nameMissing })
                    ?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.feature_accounts_form_type),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                AccountType.entries.forEach { type ->
                    FilterChip(
                        selected = state.type == type,
                        onClick = { onTypeChange(type) },
                        label = { Text(typeName(type)) },
                        leadingIcon = { AccountTypeIcon(type, size = 20.dp) },
                    )
                }
            }
            OutlinedTextField(
                value = state.currency,
                onValueChange = {},
                readOnly = true,
                enabled = state.isNew,
                label = { Text(stringResource(R.string.feature_accounts_form_currency)) },
                supportingText = if (!state.isNew) {
                    (
                        {
                            Text(
                                stringResource(R.string.feature_accounts_form_currency_locked),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        )
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = state.isNew, role = Role.Button) { pickCurrency = true },
            )
            MoneyField(
                text = state.openingBalanceText,
                onChange = onOpeningBalanceChange,
                currency = state.currency,
                label = stringResource(R.string.feature_accounts_form_opening_balance),
                allowNegative = true,
                imeAction = if (state.type.hasCreditLimit || state.type.hasInterest) ImeAction.Next else ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.type.hasCreditLimit) {
                MoneyField(
                    text = state.creditLimitText,
                    onChange = onCreditLimitChange,
                    currency = state.currency,
                    label = stringResource(R.string.feature_accounts_form_credit_limit),
                    error = null,
                    imeAction = if (state.type.hasInterest) ImeAction.Next else ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.feature_accounts_form_credit_limit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.type.hasInterest) {
                OutlinedTextField(
                    value = state.interestRateText,
                    onValueChange = onInterestRateChange,
                    label = { Text(stringResource(R.string.feature_accounts_form_interest_rate)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SwitchRow(
                label = stringResource(R.string.feature_accounts_form_in_budget),
                checked = state.inBudget,
                onCheckedChange = onInBudgetChange,
                hint = stringResource(R.string.feature_accounts_form_in_budget_hint),
            )
            if (!state.isNew) {
                SwitchRow(
                    label = stringResource(R.string.feature_accounts_form_archived),
                    checked = state.archived,
                    onCheckedChange = onArchivedChange,
                )
            }
            state.error?.let {
                Text(it.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (state.deleteBlocked) {
                Text(
                    stringResource(R.string.feature_accounts_form_delete_blocked),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
    if (pickCurrency) {
        CurrencySheet(onPick = {
            onCurrencyChange(it)
            pickCurrency = false
        }, onDismiss = { pickCurrency = false }, selected = state.currency)
    }
    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.feature_accounts_form_discard_title),
            confirmText = stringResource(R.string.feature_accounts_form_discard),
            destructive = true,
            onConfirm = {
                confirmDiscard = false
                onClose()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.feature_accounts_form_delete_title, state.name),
            body = stringResource(R.string.feature_accounts_form_delete_text),
            confirmText = stringResource(R.string.feature_accounts_form_delete),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencySheet(onPick: (String) -> Unit, onDismiss: () -> Unit, selected: String? = null) {
    var query by remember { mutableStateOf("") }
    val all = remember { allCurrencies() }
    val shown = remember(all, query) { all.filter { it.contains(query.trim(), ignoreCase = true) } }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.imePadding()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.feature_accounts_form_search_currency)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(shown, key = { it }) { code ->
                    ListItem(
                        headlineContent = { Text(code) },
                        supportingContent = {
                            Text(
                                runCatching { Currency.getInstance(code).displayName }.getOrDefault(""),
                            )
                        },
                        modifier = Modifier.selectable(selected = code == selected, role = Role.RadioButton) {
                            onPick(code)
                        },
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AccountEditorPreview() {
    WebWalletTheme {
        AccountEditorScreen(
            AccountEditorUiState(
                loaded = true,
                name = "Кредитка",
                type = AccountType.CREDIT_CARD,
                creditLimitText = "20000",
            ),
            {}, {}, {}, { _, _ -> }, { _, _ -> }, {}, {}, {}, {}, {}, {},
        )
    }
}

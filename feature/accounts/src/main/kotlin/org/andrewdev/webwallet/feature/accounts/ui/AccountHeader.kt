package org.andrewdev.webwallet.feature.accounts.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CircleDashed
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import org.andrewdev.webwallet.core.common.KyivClock
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WebWalletTheme
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.Account
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.AmountTone
import org.andrewdev.webwallet.core.ui.BottomSheetMenu
import org.andrewdev.webwallet.core.ui.ConfirmDialog
import org.andrewdev.webwallet.core.ui.MenuItem
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.feature.accounts.AccountScreenViewModel
import org.andrewdev.webwallet.feature.accounts.R
import org.andrewdev.webwallet.feature.accounts.SyncState
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/** The header of the account screen (docs/04 §5.1a): it sits above the feed of the account. */
@Composable
fun AccountHeaderRoute(
    accountId: Long,
    onOpenImports: () -> Unit,
    viewModel: AccountScreenViewModel = hiltViewModel(),
) {
    LaunchedEffect(accountId) { viewModel.bind(accountId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state.account?.let { AccountHeader(it, state.baseCurrency, state.sync, onOpenImports) }
}

/** The balance, what kind of account it is, and whether the bank keeps it up to date. */
@Composable
fun AccountHeader(account: Account, baseCurrency: String?, sync: SyncState, onOpenImports: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm)) {
        Amount(account.balance, account.currency.code, style = WwTheme.type.amountL, tone = AmountTone.BySign)
        val inBase = account.balanceInBase
        if (inBase != null && baseCurrency != null && account.currency.code != baseCurrency) {
            Amount(
                inBase,
                baseCurrency,
                style = WwTheme.type.amountS,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            accountDetails(account),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SyncLine(sync, account.currency, onOpenImports)
    }
    HorizontalDivider()
}

/** "Кредитна картка · Ліміт 10 000,00 ₴ · Поза бюджетом". */
@Composable
private fun accountDetails(account: Account): String {
    val limit = account.creditLimit?.takeIf { account.type == AccountType.CREDIT_CARD && it.signum() > 0 }
    return listOfNotNull(
        typeName(account.type),
        limit?.let {
            stringResource(R.string.feature_accounts_limit, formatters.money.format(it, account.currency.code))
        },
        stringResource(R.string.feature_accounts_not_in_budget).takeIf { !account.inBudget },
        stringResource(R.string.feature_accounts_archived).takeIf { account.archived },
    ).joinToString(" · ")
}

/** The state of the synchronization as a line of text; a tap leads to Import, where the cards are linked. */
@Composable
private fun SyncLine(sync: SyncState, currency: CurrencyCode, onClick: () -> Unit) {
    val text = when (sync) {
        SyncState.Manual -> stringResource(R.string.feature_accounts_sync_manual)
        is SyncState.Synced -> sync.until?.let { stringResource(R.string.feature_accounts_sync_updated, dateTime(it)) }
            ?: stringResource(R.string.feature_accounts_sync_on)
        is SyncState.Differs -> stringResource(
            R.string.feature_accounts_sync_differs,
            formatters.money.format(sync.difference, currency.code, signed = true),
        )
        is SyncState.Failed -> sync.until?.let { stringResource(R.string.feature_accounts_sync_failed, dateTime(it)) }
            ?: stringResource(R.string.feature_accounts_monobank_error)
    }
    val color = when (sync) {
        SyncState.Manual -> WwTheme.colors.faint
        is SyncState.Synced -> MaterialTheme.colorScheme.onSurfaceVariant
        is SyncState.Differs, is SyncState.Failed -> WwTheme.colors.warnText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.feature_accounts_sync_open),
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(
            if (sync == SyncState.Manual) Lucide.CircleDashed else Lucide.RefreshCw,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

private val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** "5 лист. 14:30" in Kyiv time. */
@Composable
private fun dateTime(value: OffsetDateTime): String {
    val local = value.atZoneSameInstant(KyivClock.ZONE)
    return formatters.date.dayMonth(local.toLocalDate()) + " " + local.format(HHMM)
}

/**
 * The menu of the account screen in its top bar: what is done to the account as a whole. Deleting an account
 * that has transactions is not sent to the server: the menu says so and offers the archive instead.
 */
@Composable
fun AccountMenuAction(
    accountId: Long,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onError: (ApiError) -> Unit,
    viewModel: AccountScreenViewModel = hiltViewModel(),
) {
    LaunchedEffect(accountId) { viewModel.bind(accountId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val account = state.account ?: return
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    IconButton(onClick = { menu = true }) {
        Icon(Lucide.EllipsisVertical, contentDescription = stringResource(R.string.feature_accounts_actions))
    }
    if (menu) {
        BottomSheetMenu(
            title = account.name,
            items = listOf(
                MenuItem(stringResource(R.string.feature_accounts_menu_edit), onClick = onEdit),
                MenuItem(
                    stringResource(
                        if (account.archived) {
                            R.string.feature_accounts_menu_unarchive
                        } else {
                            R.string.feature_accounts_menu_archive
                        },
                    ),
                ) { viewModel.setArchived(account, !account.archived, onError) },
                MenuItem(
                    stringResource(
                        if (account.inBudget) {
                            R.string.feature_accounts_menu_budget_off
                        } else {
                            R.string.feature_accounts_form_in_budget
                        },
                    ),
                ) { viewModel.setInBudget(account, !account.inBudget, onError) },
                MenuItem(stringResource(R.string.feature_accounts_form_delete), destructive = true) { deleting = true },
            ),
            onDismiss = { menu = false },
        )
    }
    if (deleting) {
        DeleteDialog(
            account = account,
            onArchive = { viewModel.setArchived(account, true, onError) },
            onDelete = { viewModel.delete(account, onDeleted, onError) },
            onDismiss = { deleting = false },
        )
    }
}

@Composable
private fun DeleteDialog(account: Account, onArchive: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val blocked = account.operations > 0
    ConfirmDialog(
        title = if (blocked) {
            stringResource(R.string.feature_accounts_form_delete_blocked)
        } else {
            stringResource(R.string.feature_accounts_form_delete_title, account.name)
        },
        body = stringResource(R.string.feature_accounts_form_delete_text).takeIf { !blocked },
        confirmText = stringResource(
            when {
                !blocked -> R.string.feature_accounts_form_delete
                account.archived -> org.andrewdev.webwallet.core.ui.R.string.core_ui_ok
                else -> R.string.feature_accounts_menu_archive
            },
        ),
        destructive = !blocked,
        onConfirm = {
            onDismiss()
            when {
                !blocked -> onDelete()
                !account.archived -> onArchive()
            }
        },
        onDismiss = onDismiss,
    )
}

@PreviewLightDark
@Composable
@Suppress("MagicNumber")
private fun AccountHeaderPreview() {
    val account = Account(
        id = 1,
        name = "Картка на щодень",
        type = AccountType.CARD,
        currency = CurrencyCode.UAH,
        balance = BigDecimal("1250.00"),
        balanceInBase = null,
        openingBalance = BigDecimal.ZERO,
        creditLimit = null,
        availableCredit = null,
        interestRate = null,
        inBudget = true,
        archived = false,
        sortOrder = 0,
        operations = 12,
    )
    WebWalletTheme {
        Column {
            AccountHeader(account, "UAH", SyncState.Differs(BigDecimal("-100")), onOpenImports = {})
            AccountHeader(account.copy(inBudget = false), "UAH", SyncState.Manual, onOpenImports = {})
        }
    }
}

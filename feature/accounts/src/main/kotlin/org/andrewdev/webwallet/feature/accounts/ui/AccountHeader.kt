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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronRight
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
    showName: Boolean = false,
    viewModel: AccountScreenViewModel = hiltViewModel(),
) {
    LaunchedEffect(accountId) { viewModel.bind(accountId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state.account?.let { AccountHeader(it, state.baseCurrency, state.sync, onOpenImports, showName) }
}

/**
 * The balance, what kind of account it is, and whether the bank keeps it up to date. With [showName] it starts
 * with the name in full: the top bar had no room for it.
 */
@Composable
fun AccountHeader(
    account: Account,
    baseCurrency: String?,
    sync: SyncState,
    onOpenImports: () -> Unit,
    showName: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm)) {
        if (showName) {
            Text(
                account.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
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

/** "Кредитна картка · доступно 7 500,00 ₴ з 10 000,00 ₴ · Поза бюджетом". */
@Composable
private fun accountDetails(account: Account): String {
    val money = formatters.money
    val code = account.currency.code
    val limit = account.creditLimit?.takeIf { account.type == AccountType.CREDIT_CARD && it.signum() > 0 }
    val available = account.availableCredit
    return listOfNotNull(
        typeName(account.type),
        limit?.let {
            // What can still be spent says more than the limit alone
            if (available != null) {
                stringResource(
                    R.string.feature_accounts_credit_available,
                    money.format(available, code),
                    money.format(it, code),
                )
            } else {
                stringResource(R.string.feature_accounts_limit, money.format(it, code))
            }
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
        // Which side has more, in words: a bare sign does not say whose balance is the larger one
        is SyncState.Differs -> stringResource(
            if (sync.difference.signum() > 0) {
                R.string.feature_accounts_sync_bank_more
            } else {
                R.string.feature_accounts_sync_bank_less
            },
            formatters.money.format(sync.difference.abs(), currency.code),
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
            )
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(
            if (sync == SyncState.Manual) Lucide.CircleDashed else Lucide.RefreshCw,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            modifier = Modifier.weight(1f),
        )
        // The line leads somewhere: without the arrow at its end it reads as a plain note
        Icon(
            Lucide.ChevronRight,
            contentDescription = null,
            tint = WwTheme.colors.faint,
            modifier = Modifier.size(16.dp),
        )
    }
}

private val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** "5 лист. 14:30" in Kyiv time. */
@Composable
private fun dateTime(value: OffsetDateTime): String {
    val local = value.atZoneSameInstant(KyivClock.ZONE)
    // Kept together: a line breaks before the date, not inside it
    return (formatters.date.dayMonth(local.toLocalDate()) + " " + local.format(HHMM)).replace(' ', '\u00A0')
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
        body = stringResource(
            when {
                !blocked -> R.string.feature_accounts_form_delete_text
                account.archived -> R.string.feature_accounts_form_delete_blocked_archived
                else -> R.string.feature_accounts_form_delete_blocked_text
            },
        ),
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

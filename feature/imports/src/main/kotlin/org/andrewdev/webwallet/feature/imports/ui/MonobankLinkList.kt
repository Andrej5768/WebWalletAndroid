package org.andrewdev.webwallet.feature.imports.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleDashed
import com.composables.icons.lucide.Lucide
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WebWalletTheme
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.Account
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.MonobankLink
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.ui.AccountTypeIcon
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.IconTile
import org.andrewdev.webwallet.core.ui.StackedAmounts
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.core.ui.rowStacks
import org.andrewdev.webwallet.feature.imports.LinkState
import org.andrewdev.webwallet.feature.imports.MonobankLinks
import org.andrewdev.webwallet.feature.imports.R
import java.math.BigDecimal

private val ICON = 40.dp

/** What the list of cards and jars can do; the screen routes these to its view model. */
internal class LinkActions(
    val link: (MonobankLink, Long?) -> Unit,
    val adjust: (MonobankLink) -> Unit,
    val addOperation: (TransactionType, Long, BigDecimal) -> Unit,
)

/**
 * The cards and jars of the bank as list rows (docs/04 §13.1b): what needs attention first, the ones that are not
 * synced last. A tap opens the sheet with the account, the balances and what to do about a difference.
 */
@Composable
internal fun MonobankLinkList(
    links: List<MonobankLink>,
    accounts: List<Account>,
    adjusting: Long?,
    actions: LinkActions,
) {
    // The id, not the link: the open sheet shows the card as the last refresh left it.
    var opened by rememberSaveable { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.feature_imports_mono_cards),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                links.size.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MonobankLinks.ordered(links).forEachIndexed { index, link ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = ICON + Spacing.md))
            LinkRow(link, accounts.firstOrNull { it.id == link.accountId }?.type, onClick = { opened = link.id })
        }
    }
    links.firstOrNull { it.id == opened }?.let { link ->
        LinkSheet(
            link = link,
            accounts = accounts,
            adjusting = adjusting == link.id,
            actions = LinkActions(
                link = actions.link,
                adjust = actions.adjust,
                // Adding the operation leaves the screen; coming back should not land in the sheet.
                addOperation = { type, accountId, amount ->
                    opened = null
                    actions.addOperation(type, accountId, amount)
                },
            ),
            onDismiss = { opened = null },
        )
    }
}

@Composable
private fun LinkRow(link: MonobankLink, accountType: AccountType?, onClick: () -> Unit) {
    val state = MonobankLinks.state(link)
    val faint = WwTheme.colors.faint
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.feature_imports_mono_account_for, link.title),
                onClick = onClick,
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        val stacked = rowStacks()
        if (state == LinkState.UNLINKED) {
            IconTile(Lucide.CircleDashed, faint, MaterialTheme.colorScheme.surfaceContainerHigh, size = ICON)
        } else {
            AccountTypeIcon(accountType ?: AccountType.CARD, size = ICON)
        }
        Column(Modifier.weight(1f)) {
            Text(
                link.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LinkStatus(link, state)
            if (stacked) StackedAmounts { LinkBalance(link, state) }
        }
        if (!stacked) LinkBalance(link, state)
    }
}

@Composable
private fun LinkBalance(link: MonobankLink, state: LinkState) {
    link.bankBalance?.let {
        Amount(
            it,
            link.currency.code,
            color = if (state == LinkState.UNLINKED) WwTheme.colors.faint else Color.Unspecified,
        )
    }
}

/**
 * One line: "→ Картка"; where the balances differ, "На 100,00 ₴ менше в банку" in the warning colour instead (the
 * sheet the row opens names the account); or that the card is not synced.
 */
@Composable
private fun LinkStatus(link: MonobankLink, state: LinkState) {
    val differs = link.difference?.takeIf { state == LinkState.DIFFERS }?.let {
        stringResource(
            if (it.signum() > 0) R.string.feature_imports_mono_bank_more else R.string.feature_imports_mono_bank_less,
            formatters.money.format(it.abs(), link.currency.code),
        )
    }
    Text(
        when {
            state == LinkState.UNLINKED -> stringResource(R.string.feature_imports_mono_unlinked)
            differs != null -> differs
            else -> "→ " + link.accountName.orEmpty()
        },
        style = MaterialTheme.typography.bodySmall,
        color = when {
            state == LinkState.UNLINKED -> WwTheme.colors.faint
            differs != null -> WwTheme.colors.warnText
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** One card or jar: which account it fills, both balances, and what to do when they differ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkSheet(
    link: MonobankLink,
    accounts: List<Account>,
    adjusting: Boolean,
    actions: LinkActions,
    onDismiss: () -> Unit,
) {
    val money = formatters.money
    var picking by remember { mutableStateOf(false) }
    val notSynced = stringResource(R.string.feature_imports_mono_not_synced)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text("${link.title} · ${link.currency.code}", style = MaterialTheme.typography.titleMedium)
            ChoiceField(
                label = stringResource(R.string.feature_imports_mono_account_for, link.title),
                value = link.accountName ?: notSynced,
                onClick = { picking = true },
            )
            if (link.accountId != null) {
                val ours = link.balance?.let { money.format(it, link.currency.code) } ?: "—"
                val bank = link.bankBalance?.let { money.format(it, link.currency.code) } ?: "—"
                Text(stringResource(R.string.feature_imports_mono_ours, ours))
                Text(stringResource(R.string.feature_imports_mono_bank, bank))
                Hint(
                    link.syncedUntil?.let { stringResource(R.string.feature_imports_mono_synced_until, dateTime(it)) }
                        ?: stringResource(R.string.feature_imports_mono_loading),
                )
                if (MonobankLinks.state(link) == LinkState.DIFFERS) DifferenceActions(link, adjusting, actions)
            }
        }
    }
    if (picking) {
        val options = listOf(PickerOption<Long?>(null, notSynced)) +
            accounts.filter { it.currency == link.currency }.map { PickerOption<Long?>(it.id, it.name) }
        PickerSheet(
            title = stringResource(R.string.feature_imports_mono_account_for, link.title),
            options = options,
            selected = link.accountId,
            onPick = { actions.link(link, it) },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun DifferenceActions(link: MonobankLink, adjusting: Boolean, actions: LinkActions) {
    val accountId = link.accountId ?: return
    val difference = link.difference ?: return
    val income = difference.signum() > 0
    Text(
        formatters.money.format(difference, link.currency.code, signed = true) + " · " + stringResource(
            if (income) {
                R.string.feature_imports_mono_missing_income
            } else {
                R.string.feature_imports_mono_missing_expenses
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = WwTheme.colors.warnText,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        OutlinedButton(onClick = {
            actions.addOperation(
                if (income) TransactionType.INCOME else TransactionType.EXPENSE,
                accountId,
                difference.abs(),
            )
        }) {
            Text(
                stringResource(
                    if (income) R.string.feature_imports_mono_add_income else R.string.feature_imports_mono_add_expense,
                ),
            )
        }
        TextButton(onClick = { actions.adjust(link) }, enabled = !adjusting) {
            Text(stringResource(R.string.feature_imports_mono_adjust))
        }
    }
    Hint(stringResource(R.string.feature_imports_mono_adjust_hint))
}

@PreviewLightDark
@Composable
@Suppress("MagicNumber")
private fun MonobankLinkListPreview() {
    val uah = CurrencyCode("UAH")
    fun link(id: Long, title: String, account: String?, bank: String, difference: String = "0") = MonobankLink(
        id = id,
        title = title,
        currency = uah,
        accountId = account?.let { id },
        accountName = account,
        balance = BigDecimal(bank).subtract(BigDecimal(difference)),
        bankBalance = BigDecimal(bank),
        difference = BigDecimal(difference),
        syncedUntil = null,
    )
    WebWalletTheme {
        MonobankLinkList(
            links = listOf(
                link(1, "Банка «Відпустка»", null, "0"),
                link(2, "Чорна *1234", "Картка на щодень", "1250"),
                link(3, "Біла *5678", "Запасна картка", "300", difference = "-100"),
            ),
            accounts = emptyList(),
            adjusting = null,
            actions = LinkActions({ _, _ -> }, {}, { _, _, _ -> }),
        )
    }
}

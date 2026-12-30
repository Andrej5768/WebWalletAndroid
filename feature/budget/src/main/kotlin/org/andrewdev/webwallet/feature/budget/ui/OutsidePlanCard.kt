package org.andrewdev.webwallet.feature.budget.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.AccountAmount
import org.andrewdev.webwallet.core.model.BudgetMonth
import org.andrewdev.webwallet.core.model.OffBudgetAccount
import org.andrewdev.webwallet.core.model.OutsidePlan
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.StackedAmounts
import org.andrewdev.webwallet.core.ui.WwCard
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.core.ui.rowStacks
import org.andrewdev.webwallet.core.ui.sectionHeading
import org.andrewdev.webwallet.feature.budget.OutsideKind
import org.andrewdev.webwallet.feature.budget.OutsideLine
import org.andrewdev.webwallet.feature.budget.R
import java.math.BigDecimal
import java.time.YearMonth

/**
 * The terms of "Free after the plan" that are in no category (docs/04 §7): spending without a category, money moved
 * across the edge of the budget, overspending brought from last month. Each row shows what it does to the free
 * money, with its sign, and opens what it is made of.
 */
@Composable
internal fun OutsidePlanCard(
    lines: List<OutsideLine>,
    month: YearMonth,
    currency: String,
    onOpen: (OutsideKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    WwCard(modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = Spacing.md)) {
            CardHeading(
                title = stringResource(R.string.feature_budget_outside_title),
                note = stringResource(R.string.feature_budget_outside_note),
            )
            lines.forEach { line ->
                HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.md))
                SumRow(name = line.kind.title(month), note = line.note(), onClick = { onOpen(line.kind) }) {
                    Amount(line.effect, currency, signed = true)
                }
            }
        }
    }
}

/** What the Overview counts and the budget does not: income and spending of the accounts outside the budget. */
@Composable
internal fun OffBudgetCard(plan: OutsidePlan, currency: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    WwCard(modifier = modifier, onClick = onOpen) {
        Column(modifier = Modifier.padding(vertical = Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardHeading(
                    title = stringResource(R.string.feature_budget_off_title),
                    note = stringResource(R.string.feature_budget_off_note),
                    modifier = Modifier.weight(1f),
                )
                Chevron(modifier = Modifier.padding(end = Spacing.md))
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.md))
            SumRow(name = stringResource(R.string.feature_budget_off_income), note = null, onClick = null) {
                OffBudgetIncome(plan.offBudgetIncome, currency)
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.md))
            SumRow(name = stringResource(R.string.feature_budget_off_spending), note = null, onClick = null) {
                OffBudgetSpending(plan.offBudgetSpending, currency)
            }
        }
    }
}

/** The accounts or envelopes behind a row of "Outside the plan". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OutsideSheet(
    kind: OutsideKind,
    data: BudgetMonth,
    onAccount: (AccountAmount) -> Unit,
    onPreviousMonth: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        OutsideSheetContent(kind, data, onAccount, onPreviousMonth)
    }
}

@Composable
internal fun OutsideSheetContent(
    kind: OutsideKind,
    data: BudgetMonth,
    onAccount: (AccountAmount) -> Unit,
    onPreviousMonth: () -> Unit,
) {
    val plan = data.outsidePlan
    val currency = data.currency.code
    val total = when (kind) {
        OutsideKind.MOVED_OUT -> plan.movedOut
        OutsideKind.MOVED_IN -> plan.movedIn
        OutsideKind.OVERSPENT -> plan.carriedOverspending
        OutsideKind.UNCATEGORIZED -> plan.uncategorizedSpending
    }
    // A sum without its month says little once the sheet covers the month switcher; the overspending instead says
    // why the month before is charged to this one
    val caption = if (kind == OutsideKind.OVERSPENT) {
        stringResource(R.string.feature_budget_outside_overspent_note)
    } else {
        formatters.date.month(data.month)
    }
    SheetColumn(title = kind.title(data.month), caption = caption, total = total, currency = currency) {
        when (kind) {
            OutsideKind.MOVED_OUT, OutsideKind.MOVED_IN -> {
                val accounts = if (kind == OutsideKind.MOVED_OUT) plan.movedOutTo else plan.movedInFrom
                accounts.forEach { account ->
                    HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.lg))
                    SheetRow(name = account.name, onClick = { onAccount(account) }) {
                        Amount(account.amount, currency)
                    }
                }
            }
            OutsideKind.OVERSPENT -> {
                plan.overspentEnvelopes.forEach { envelope ->
                    HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.lg))
                    SheetRow(name = envelope.name, onClick = null) { Amount(envelope.amount, currency) }
                }
                // The overspending is spending of the month before: that is where it can be seen and covered.
                // The label of a text button starts 12 dp inside it: 4 dp more puts it on the edge of the rows
                TextButton(onClick = onPreviousMonth, modifier = Modifier.padding(horizontal = Spacing.xs)) {
                    Text(
                        stringResource(
                            R.string.feature_budget_outside_open_month,
                            formatters.date.monthInText(data.month.minusMonths(1)),
                        ),
                    )
                }
            }
            OutsideKind.UNCATEGORIZED -> Unit
        }
    }
}

/** Income and spending of each account outside the budget. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OffBudgetSheet(data: BudgetMonth, onAccount: (OffBudgetAccount) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) { OffBudgetSheetContent(data, onAccount) }
}

@Composable
internal fun OffBudgetSheetContent(data: BudgetMonth, onAccount: (OffBudgetAccount) -> Unit) {
    val currency = data.currency.code
    SheetColumn(
        title = stringResource(R.string.feature_budget_off_title),
        caption = formatters.date.month(data.month),
        total = null,
        currency = currency,
    ) {
        data.outsidePlan.offBudgetAccounts.forEach { account ->
            HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.lg))
            SheetRow(name = account.name, onClick = { onAccount(account) }) {
                if (account.income.signum() != 0) OffBudgetIncome(account.income, currency)
                if (account.spending.signum() != 0) OffBudgetSpending(account.spending, currency)
            }
        }
    }
}

/**
 * Income and spending of accounts outside the budget stand in pairs, on the card and in the sheet behind it: the
 * income in its colour with a plus, the spending plain with a minus, so the two are told apart the same way in both.
 */
@Composable
private fun OffBudgetIncome(amount: BigDecimal, currency: String) {
    Amount(amount, currency, signed = true, color = WwTheme.colors.income)
}

@Composable
private fun OffBudgetSpending(amount: BigDecimal, currency: String) {
    Amount(amount.negate(), currency, signed = true)
}

@Composable
private fun SheetColumn(
    title: String,
    caption: String,
    total: BigDecimal?,
    currency: String,
    rows: @Composable () -> Unit,
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xxl)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = Spacing.lg).sectionHeading(),
        )
        Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.xs, bottom = Spacing.sm),
        )
        if (total != null) {
            Amount(
                total,
                currency,
                style = WwTheme.type.amountL,
                modifier = Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.sm),
            )
        }
        rows()
    }
}

/** A row of a sheet: the name of an account or a category, which is the user's own and may be long. */
@Composable
private fun SheetRow(name: String, onClick: (() -> Unit)?, amounts: @Composable () -> Unit) {
    SumRow(name = name, note = null, onClick = onClick, edge = Spacing.lg, nameLines = 2, amounts = amounts)
}

@Composable
private fun CardHeading(title: String, note: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = Spacing.md).padding(bottom = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.sectionHeading())
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * A name with sums at its end; the sums go under the name at large text, as in the lists of the app. A row that
 * opens something says so with a chevron. The note is one line: what does not fit is behind the tap.
 */
@Composable
private fun SumRow(
    name: String,
    note: String?,
    onClick: (() -> Unit)?,
    edge: Dp = Spacing.md,
    nameLines: Int = Int.MAX_VALUE,
    amounts: @Composable () -> Unit,
) {
    val tap = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    val texts: @Composable () -> Unit = {
        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = nameLines, overflow = TextOverflow.Ellipsis)
        if (!note.isNullOrEmpty()) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(tap)
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = edge, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (rowStacks()) {
            Column(modifier = Modifier.weight(1f)) {
                texts()
                StackedAmounts(amounts)
            }
        } else {
            Column(modifier = Modifier.weight(1f)) { texts() }
            Column(horizontalAlignment = Alignment.End) { amounts() }
        }
        if (onClick != null) Chevron()
    }
}

@Composable
private fun Chevron(modifier: Modifier = Modifier) {
    Icon(
        Lucide.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(CHEVRON),
    )
}

/** The row of [month]; the overspending names the month it comes from, which is the one before. */
@Composable
private fun OutsideKind.title(month: YearMonth): String = when (this) {
    OutsideKind.UNCATEGORIZED -> stringResource(R.string.feature_budget_outside_uncategorized)
    OutsideKind.MOVED_OUT -> stringResource(R.string.feature_budget_outside_moved_out)
    OutsideKind.MOVED_IN -> stringResource(R.string.feature_budget_outside_moved_in)
    OutsideKind.OVERSPENT -> stringResource(
        R.string.feature_budget_outside_overspent,
        formatters.date.monthName(month.minusMonths(1)),
    )
}

/**
 * What is under the name of a row: the next step for the expenses without a category, else the accounts or the
 * categories behind the sum. Several of them start with their number, so a cut end loses names and not the fact
 * that there are more.
 */
@Composable
private fun OutsideLine.note(): String = when {
    kind == OutsideKind.UNCATEGORIZED -> stringResource(R.string.feature_budget_outside_uncategorized_note)
    names.size < 2 -> names.joinToString()
    else -> pluralStringResource(
        if (kind == OutsideKind.OVERSPENT) {
            R.plurals.feature_budget_outside_categories
        } else {
            R.plurals.feature_budget_outside_accounts
        },
        names.size,
        names.size,
        names.joinToString(),
    )
}

private val ROW_MIN_HEIGHT = 48.dp
private val CHEVRON = 16.dp

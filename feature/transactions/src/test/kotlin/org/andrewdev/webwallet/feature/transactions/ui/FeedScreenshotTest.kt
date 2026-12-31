package org.andrewdev.webwallet.feature.transactions.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.andrewdev.webwallet.core.data.TransferPair
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.model.PeriodPreset
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.transactions.FeedFilters
import org.andrewdev.webwallet.feature.transactions.FeedRow
import org.andrewdev.webwallet.feature.transactions.FeedUiState
import org.andrewdev.webwallet.feature.transactions.FeedViewModel
import org.andrewdev.webwallet.feature.transactions.Planned
import org.andrewdev.webwallet.feature.transactions.PlannedActions
import org.andrewdev.webwallet.feature.transactions.PlannedUiState
import org.andrewdev.webwallet.feature.transactions.R
import org.andrewdev.webwallet.feature.transactions.debtDirection
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException
import java.math.BigDecimal

/** The feed of all transactions on the heavy profile with the planned group above it, then empty and on an error. */
class FeedScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("transactions", "loaded", Variant.MATRIX) { Screen(loaded, planned) } +
                shots("transactions", "earlier-days", listOf(Variant.BASE) + Variant.STACKED) { Screen(earlier) } +
                shots("transactions", "account", listOf(Variant.BASE) + Variant.STACKED) {
                    Screen(ofAccount, ownAccountId = OWN)
                } +
                shots("transactions", "filters", listOf(Variant.BASE) + Variant.STACKED) { Filters() } +
                // A sheet lower than its fields: they scroll, Reset and Apply stay in sight
                shots("transactions", "filters-short", listOf(Variant.BASE) + Variant.STACKED) {
                    // The test surface hands its own height down as the least one, hence the column
                    Column { Box(Modifier.height(SHORT_SHEET)) { Filters() } }
                } +
                shots("transactions", "empty") { Screen(loaded.copy(days = emptyList(), totalItems = 0)) } +
                shots("transactions", "error") { Screen(FeedUiState.Error(ApiError.Network(IOException()))) }

        private val accounts = HeavyData.accounts.associateBy { it.id }
        private val categories = HeavyData.categories.flatMap { it.flatten() }.associateBy { it.id }
        private val tags = HeavyData.tags.associateBy { it.id }
        private val debtAccounts = HeavyData.accounts.filter { it.type == AccountType.DEBT }.map { it.id }.toSet()
        private val transactions = HeavyData.transactions.sortedByDescending { it.date }

        private val SHORT_SHEET = 420.dp

        /** An account that money is moved to and from: its screen shows the other side of every transfer. */
        private val OWN = transactions.first { it.isTransfer }.accountId

        /** The two halves of a transfer the bank sync brought as an expense and an income. */
        private val pair = HeavyData.transferHalves.let { (expense, income) ->
            TransferPair(
                expenseId = expense.id,
                incomeId = income.id,
                date = expense.date,
                difference = BigDecimal.ZERO,
                exact = true,
            )
        }

        private val loaded = FeedUiState.Content(
            days = FeedViewModel.groupByDay(transactions),
            rows = transactions.associate { transaction ->
                transaction.id to FeedRow(
                    transaction = transaction,
                    category = transaction.categoryId?.let(categories::get),
                    account = accounts[transaction.accountId],
                    toAccount = transaction.toAccountId?.let(accounts::get),
                    tags = transaction.tagIds.mapNotNull(tags::get),
                    debt = debtDirection(transaction, debtAccounts),
                    pair = pair.takeIf { it.expenseId == transaction.id },
                )
            },
            totalItems = HeavyData.accounts.sumOf { it.operations },
            hasMore = true,
            loadingMore = false,
            refreshing = false,
            stale = false,
            fetchedAt = null,
            offline = false,
            categories = HeavyData.categories,
        )

        /**
         * What the first screen of the feed does not reach: the days before today without their plain expenses,
         * which leaves the transfers (one of them between currencies, with both amounts), the income and the
         * headings of days with totals in three currencies.
         */
        /** The screen of [OWN]: its operations only. */
        private val ofAccount = loaded.copy(
            days = FeedViewModel.groupByDay(transactions.filter { it.accountId == OWN || it.toAccountId == OWN }),
        )

        private val earlier = loaded.copy(
            days = loaded.days.drop(1)
                .map { day -> day.copy(transactions = day.transactions.filter { it.type != TransactionType.EXPENSE }) }
                .filter { it.transactions.isNotEmpty() },
        )

        /** Collapsed, as the feed opens: the overdue payment and the nearest one, the rest behind "show all". */
        private val planned = Planned.rows(HeavyData.occurrences).let { rows ->
            PlannedUiState(
                days = Planned.byDayDescending(rows.take(2)),
                total = rows.size,
                until = rows.last().occurrence.date,
                hidden = rows.size - 2,
                expanded = false,
                accountsById = accounts,
                categoriesById = categories,
                today = HeavyData.TODAY,
                busy = emptySet(),
            )
        }
    }
}

@Composable
private fun Filters() {
    Surface {
        FilterForm(
            draft = FeedFilters(preset = PeriodPreset.MONTH),
            options = FilterOptions(HeavyData.accounts, HeavyData.categories, HeavyData.payees, HeavyData.tags),
            lockAccount = false,
            onChange = {},
            onPick = {},
            onApply = {},
            onReset = {},
        )
    }
}

@Composable
private fun Screen(state: FeedUiState, planned: PlannedUiState? = null, ownAccountId: Long? = null) {
    FeedScreen(
        title = HeavyData.accounts.firstOrNull { it.id == ownAccountId }?.name
            ?: stringResource(R.string.feature_transactions_title),
        scoped = ownAccountId != null,
        state = state,
        filters = FeedFilters(accountId = ownAccountId),
        query = "",
        snackbar = SnackbarHostState(),
        actions = FeedActions({}, {}, {}, {}, {}, {}),
        onQueryChange = {},
        onFilters = {},
        onResetFilters = {},
        onRefresh = {},
        onLoadMore = {},
        onCategorize = { _, _ -> },
        onDelete = {},
        onMerge = {},
        onDismissPair = {},
        filterOptions = FilterOptions(HeavyData.accounts, HeavyData.categories, HeavyData.payees, HeavyData.tags),
        planned = planned,
        plannedActions = PlannedActions({ _, _, _ -> }, { _, _ -> }, {}, { _, _ -> }, {}, {}),
        base = FeedFilters(accountId = ownAccountId),
        ownAccountId = ownAccountId,
    )
}

package org.andrewdev.webwallet.feature.overview.ui

import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.data.BankDifference
import org.andrewdev.webwallet.core.data.Forecast
import org.andrewdev.webwallet.core.data.ForecastDay
import org.andrewdev.webwallet.core.data.ForecastEvent
import org.andrewdev.webwallet.core.data.MonthFigures
import org.andrewdev.webwallet.core.data.MonthIncomeExpense
import org.andrewdev.webwallet.core.data.MonthSpending
import org.andrewdev.webwallet.core.data.SpendingRow
import org.andrewdev.webwallet.core.model.BalanceMode
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.Occurrence
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.overview.OverviewUiState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * The overview of the heavy profile with every card it can show, also scrolled down to the charts. Then a new
 * account without anything and the overview failing to load.
 */
@Suppress("MagicNumber")
class OverviewScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("overview", "loaded", Variant.MATRIX) { Screen(loaded) } +
                shots("overview", "loaded", pages = 2..3) { Screen(loaded) } +
                shots("overview", "empty") { Screen(empty) } +
                shots("overview", "feed-loading") { Screen(feedLoading) } +
                shots("overview", "error") { Screen(OverviewUiState.Error(ApiError.Network(IOException()))) }

        private val UAH = CurrencyCode.UAH
        private val budget = HeavyData.budget
        private val spent = budget.activity.negate()

        /** What a planned operation does to the money at hand: only income adds, a loan payment takes away. */
        private val Occurrence.outOfPocket: BigDecimal
            get() = if (type == TransactionType.INCOME) amount else amount.negate()

        /** The month so far, then the rest of it with the planned payments taken off on their days. */
        private val forecastDays: List<ForecastDay> = (1..HeavyData.MONTH.lengthOfMonth()).map { day ->
            val date = HeavyData.MONTH.atDay(day)
            val past = !date.isAfter(HeavyData.TODAY)
            val planned = HeavyData.occurrences
                .filter { !it.date.isAfter(date) && it.date.isAfter(HeavyData.TODAY) }
                .sumOf { it.outOfPocket }
            val drift = BigDecimal(if (past) (day % 7 - 3) * 4100 else (HeavyData.TODAY.dayOfMonth - day) * 2150)
            ForecastDay(date, BigDecimal("48215.37") + drift + planned, actual = past, operations = day % 4)
        }

        private val forecast = Forecast(
            currency = UAH,
            today = HeavyData.TODAY,
            balance = BigDecimal("48215.37"),
            dailySpending = BigDecimal("2150.00"),
            days = forecastDays,
            events = HeavyData.occurrences.map {
                ForecastEvent(it.recurringId, it.name, it.date, it.outOfPocket, it.categoryId, it.overdue)
            },
            lowest = forecastDays.minBy { it.balance },
            unconvertedCurrencies = listOf("PLN"),
        )

        private val loaded = OverviewUiState.Content(
            summary = HeavyData.summary,
            balanceMode = BalanceMode.NET_WORTH,
            month = MonthFigures(UAH, budget.income, spent, BigDecimal("0.89"), listOf("PLN")),
            recent = HeavyData.transactions.take(5),
            recentLoading = false,
            accountsById = HeavyData.accounts.associateBy { it.id },
            categoriesById = HeavyData.categories.flatMap { it.flatten() }.associateBy { it.id },
            differences = HeavyData.monobank.links.filter { it.difference != null && it.difference?.signum() != 0 }
                .map { link ->
                    BankDifference(
                        accountId = checkNotNull(link.accountId),
                        accountName = checkNotNull(link.accountName),
                        difference = checkNotNull(link.difference),
                        currency = link.currency,
                    )
                },
            overdueCount = HeavyData.occurrences.count { it.overdue },
            updateAvailable = null,
            hasAccounts = true,
            forecast = forecast,
            forecastMinimum = BigDecimal("20000.00"),
            spending = MonthSpending(
                currency = UAH,
                total = spent,
                rows = budget.rows.filter { it.activity.signum() != 0 }.sortedBy { it.activity }.map { row ->
                    val amount = row.activity.negate()
                    SpendingRow(row.categoryId, row.name, amount, amount.divide(spent, 4, RoundingMode.HALF_UP))
                },
            ),
            sixMonths = UAH to listOf("06", "07", "08", "09", "10", "11").mapIndexed { index, month ->
                MonthIncomeExpense(
                    month = "2026-$month",
                    income = BigDecimal(64000 + index * 211000),
                    expense = BigDecimal(58000 + (index % 3) * 46000),
                )
            },
            budget = budget,
            monthProgress = HeavyData.TODAY.dayOfMonth.toFloat() / HeavyData.MONTH.lengthOfMonth(),
            currentMonth = HeavyData.MONTH,
            stale = false,
            fetchedAt = null,
            offline = false,
            refreshing = false,
        )

        /** Seconds after sign-in: the accounts and the month are here, the feed and the charts are still read. */
        private val feedLoading = loaded.copy(
            recent = emptyList(),
            recentLoading = true,
            differences = emptyList(),
            overdueCount = 0,
            forecast = null,
            forecastMinimum = null,
            spending = null,
            sixMonths = null,
            budget = null,
        )

        /** Right after registration: no accounts, so no figures and no charts. */
        private val empty = loaded.copy(
            summary = null,
            month = null,
            recent = emptyList(),
            differences = emptyList(),
            overdueCount = 0,
            hasAccounts = false,
            forecast = null,
            forecastMinimum = null,
            spending = null,
            sixMonths = null,
            budget = null,
        )
    }
}

@Composable
private fun Screen(state: OverviewUiState) {
    OverviewScreen(
        state = state,
        actions = OverviewActions({}, {}, {}, {}, {}),
        onRefresh = {},
        onBalanceMode = {},
    )
}

package org.andrewdev.webwallet.feature.goals.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.datastore.CalculatorInputs
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.Goal
import org.andrewdev.webwallet.core.model.GoalStatus
import org.andrewdev.webwallet.core.model.GoalsSummary
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.goals.Calculators
import org.andrewdev.webwallet.feature.goals.GoalsActions
import org.andrewdev.webwallet.feature.goals.GoalsUiState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * The goals list under its four tabs: seven-digit sums beside each status, a long name, a goal behind its pace,
 * one without a date and one reached. At large text the status has no room beside the sums.
 */
@Suppress("MagicNumber")
class GoalsScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("goals", "list", listOf(Variant.BASE, Variant.LARGE_DARK) + Variant.STACKED) { Screen() } +
                shots("goals", "list", listOf(Variant.LARGE_DARK), pages = 2..2) { Screen() }

        private val UAH = CurrencyCode.UAH
        private val inHalfAYear: LocalDate = HeavyData.TODAY.plusMonths(6)

        private fun goal(
            id: Long,
            name: String,
            target: String,
            saved: String,
            status: GoalStatus,
            date: LocalDate? = inHalfAYear,
            currency: CurrencyCode = UAH,
        ): Goal {
            val goal = BigDecimal(target)
            val now = BigDecimal(saved)
            val left = (goal - now).max(BigDecimal.ZERO)
            return Goal(
                id = id,
                name = name,
                targetAmount = goal,
                currency = currency,
                targetDate = date,
                accountId = HeavyData.accounts[id.toInt() % HeavyData.accounts.size].id,
                saved = now,
                remaining = left,
                progress = now.divide(goal, 4, RoundingMode.HALF_UP).min(BigDecimal.ONE),
                startDate = HeavyData.TODAY.minusMonths(6),
                startAmount = BigDecimal.ZERO,
                expected = date?.let { goal.divide(BigDecimal(2), 2, RoundingMode.HALF_UP) },
                monthsLeft = date?.let { 6 },
                monthlyNeeded = date?.let { left.divide(BigDecimal(6), 2, RoundingMode.HALF_UP) },
                status = status,
                achievedOn = HeavyData.TODAY.minusDays(3).takeIf { status == GoalStatus.ACHIEVED },
                icon = null,
                color = null,
                sortOrder = id.toInt(),
            )
        }

        private val goals = listOf(
            goal(1, "Відпустка", "60000.00", "34000.00", GoalStatus.ON_TRACK),
            goal(2, "Перший внесок за квартиру в новобудові", HeavyData.LARGEST, "417283.95", GoalStatus.BEHIND),
            goal(3, "Подорож до Італії", "3000.00", "1350.00", GoalStatus.OVERDUE, currency = CurrencyCode.EUR),
            goal(4, "Подушка безпеки", "250000.00", "66000.00", GoalStatus.NO_DATE, date = null),
            goal(5, "Новий ноутбук", "85000.00", "85000.00", GoalStatus.ACHIEVED),
        )

        private val content = GoalsUiState.Content(
            summary = GoalsSummary(
                currency = UAH,
                saved = BigDecimal("892201.96"),
                target = BigDecimal("2081016.69"),
                monthlyNeeded = BigDecimal("52249.49"),
                goals = goals,
                unconvertedCurrencies = emptyList(),
            ),
            accountsById = HeavyData.accounts.associateBy { it.id },
            accounts = HeavyData.accounts,
            accountSummary = HeavyData.summary,
            averages = Calculators.Averages(
                months = 11,
                monthlyExpenses = 58000.0,
                monthlySavings = 60830.0,
                savingsRate = 0.44,
            ),
            baseCurrency = "UAH",
            calculators = CalculatorInputs(),
            busy = emptySet(),
            stale = false,
            fetchedAt = null,
            offline = false,
            refreshing = false,
        )

        @Composable
        private fun Screen() {
            GoalsScreen(
                state = content,
                snackbar = SnackbarHostState(),
                actions = GoalsActions({}, {}),
                onRefresh = {},
                onSetAchieved = { _, _ -> },
                onDelete = {},
                onContribute = { _, _, _ -> },
                onSaveCalculators = {},
            )
        }
    }
}

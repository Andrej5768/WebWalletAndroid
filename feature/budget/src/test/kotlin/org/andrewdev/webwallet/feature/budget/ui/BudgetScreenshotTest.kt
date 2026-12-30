package org.andrewdev.webwallet.feature.budget.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.model.BudgetMonth
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.budget.BudgetModel
import org.andrewdev.webwallet.feature.budget.BudgetUiState
import org.andrewdev.webwallet.feature.budget.OutsideKind
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException

/**
 * The budget of the heavy profile: eighteen envelopes, some overspent, a plan bigger than the income. Then a month
 * with nothing planned and the month failing to load.
 */
class BudgetScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("budget", "loaded", Variant.MATRIX) { Screen(content(HeavyData.budget)) } +
                shots("budget", "loaded", pages = 2..LAST_PAGE) { Screen(content(HeavyData.budget)) } +
                // The total of the income card at the largest text: its sums leave the word no room beside them
                shots("budget", "loaded", listOf(Variant.LARGE_DARK) + Variant.STACKED, pages = 2..3) {
                    Screen(content(HeavyData.budget))
                } +
                // The rows under the last category and what a tap on them opens, at every size that stacks
                shots("budget", "outside-plan", OUTSIDE) { OutsideCard { OutsidePlan() } } +
                shots("budget", "outside-off", OUTSIDE) { OutsideCard { OffBudget() } } +
                shots("budget", "outside-moved-out", OUTSIDE) {
                    Surface { OutsideSheetContent(OutsideKind.MOVED_OUT, HeavyData.budget, {}, {}) }
                } +
                shots("budget", "outside-overspent", OUTSIDE) {
                    Surface { OutsideSheetContent(OutsideKind.OVERSPENT, HeavyData.budget, {}, {}) }
                } +
                shots("budget", "outside-accounts", OUTSIDE) {
                    Surface { OffBudgetSheetContent(HeavyData.budget) {} }
                } +
                shots("budget", "empty") { Screen(content(HeavyData.emptyBudget)) } +
                shots("budget", "error") {
                    Screen(BudgetUiState.Error(HeavyData.MONTH, ApiError.Network(IOException())))
                }

        private val OUTSIDE = listOf(Variant.BASE, Variant.LARGE_DARK) + Variant.STACKED

        /** The screen that reaches the end of the list, where "Outside the plan" is. */
        private const val LAST_PAGE = 5

        private fun content(data: BudgetMonth) = BudgetUiState.Content(
            month = data.month,
            data = data,
            groups = BudgetModel.groupEnvelopes(data.rows),
            income = BudgetModel.incomeLines(data.incomeRows),
            overspent = BudgetModel.overspent(data.rows),
            progress = BudgetModel.monthProgress(data.month, HeavyData.TODAY),
            categoriesById = HeavyData.categories.flatMap { it.flatten() }.associateBy { it.id },
            pending = emptySet(),
            stale = false,
            fetchedAt = null,
            offline = false,
            refreshing = false,
            busy = false,
        )
    }
}

@Composable
private fun OutsideCard(card: @Composable () -> Unit) {
    Surface { Column(modifier = Modifier.padding(Spacing.lg)) { card() } }
}

@Composable
private fun OutsidePlan() {
    val budget = HeavyData.budget
    OutsidePlanCard(BudgetModel.outsideLines(budget.outsidePlan), budget.month, budget.currency.code, onOpen = {})
}

@Composable
private fun OffBudget() {
    OffBudgetCard(HeavyData.budget.outsidePlan, HeavyData.budget.currency.code, onOpen = {})
}

@Composable
private fun Screen(state: BudgetUiState) {
    BudgetScreen(
        state = state,
        snackbar = SnackbarHostState(),
        actions = BudgetActions(openCategoryTransactions = { _, _, _ -> }),
        callbacks = BudgetCallbacks({}, {}, { _, _ -> }, { _, _, _, _ -> }, {}, { _, _ -> }),
    )
}

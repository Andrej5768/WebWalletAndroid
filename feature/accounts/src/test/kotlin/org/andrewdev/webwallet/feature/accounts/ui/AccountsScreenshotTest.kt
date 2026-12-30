package org.andrewdev.webwallet.feature.accounts.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.accounts.AccountsUiState
import org.andrewdev.webwallet.feature.accounts.AccountsViewModel
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException

/** The accounts list on the heavy profile, then what it shows with stale data, without accounts and on an error. */
class AccountsScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("accounts", "loaded", Variant.MATRIX) { Screen(loaded) } +
                shots("accounts", "loaded", pages = 2..3) { Screen(loaded) } +
                // The debts close the list, pages below at large text: here they are what the screen opens with
                shots("accounts", "debts", Variant.STACKED) { Screen(loaded.copy(groups = emptyList())) } +
                shots("accounts", "stale-bank-error") {
                    Screen(
                        loaded.copy(
                            monobankError = "Too many requests",
                            stale = true,
                            fetchedAt = HeavyData.FETCHED_AT,
                            offline = true,
                        ),
                    )
                } +
                shots("accounts", "empty") {
                    Screen(loaded.copy(groups = emptyList(), debts = emptyList(), hasArchived = false))
                } +
                shots("accounts", "error") { Screen(AccountsUiState.Error(ApiError.Network(IOException()))) }

        private val links = HeavyData.monobank.links.filter { it.accountId != null }

        private val loaded = AccountsUiState.Content(
            summary = HeavyData.summary,
            groups = AccountsViewModel.groupAccounts(HeavyData.accounts, showArchived = false, collapsed = emptySet()),
            debts = HeavyData.debts,
            baseCurrency = HeavyData.summary.currency.code,
            showArchived = false,
            hasArchived = true,
            differences = links.filter { it.difference?.signum() != 0 }
                .associate { checkNotNull(it.accountId) to checkNotNull(it.difference) },
            linked = links.mapNotNull { it.accountId }.toSet(),
            monobankError = null,
            stale = false,
            fetchedAt = null,
            offline = false,
            refreshing = false,
        )
    }
}

@Composable
private fun Screen(state: AccountsUiState) {
    AccountsScreen(
        state = state,
        snackbar = SnackbarHostState(),
        actions = AccountsActions({}, {}, { _, _ -> }, { _, _ -> }),
        onRefresh = {},
        onToggleArchived = {},
        onToggleGroup = {},
        onSetArchived = { _, _ -> },
        onSyncMonobank = {},
    )
}

package org.andrewdev.webwallet.feature.accounts.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.accounts.AccountsUiState
import org.andrewdev.webwallet.feature.accounts.AccountsViewModel
import org.andrewdev.webwallet.feature.accounts.SyncState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.time.ZoneOffset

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
                shots("accounts", "account-header", listOf(Variant.BASE) + Variant.STACKED) { Headers() } +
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

/**
 * The header of the account screen: a name the top bar had no room for, a credit card with what is left of its
 * limit, an account in another currency, and every line the synchronization can say.
 */
@Composable
@Suppress("MagicNumber")
private fun Headers() {
    val card = HeavyData.accounts.first()
    val credit = HeavyData.accounts.first { it.type == AccountType.CREDIT_CARD }
    val foreign = HeavyData.accounts.first { it.type == AccountType.SAVINGS && it.balanceInBase != null }
    val updated = OffsetDateTime.of(2026, 11, 5, 14, 30, 0, 0, ZoneOffset.ofHours(2))
    Surface {
        Column {
            AccountHeader(credit, "UAH", SyncState.Manual, onOpenImports = {}, showName = true)
            AccountHeader(foreign, "UAH", SyncState.Synced(updated), onOpenImports = {}, showName = true)
            AccountHeader(card, "UAH", SyncState.Differs(BigDecimal("-152.40")), onOpenImports = {})
            AccountHeader(card, "UAH", SyncState.Failed(updated), onOpenImports = {})
        }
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

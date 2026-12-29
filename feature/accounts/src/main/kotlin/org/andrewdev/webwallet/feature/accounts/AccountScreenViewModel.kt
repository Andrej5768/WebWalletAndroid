package org.andrewdev.webwallet.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.andrewdev.webwallet.core.common.WhileUiSubscribed
import org.andrewdev.webwallet.core.data.AccountsRepository
import org.andrewdev.webwallet.core.data.MonobankStatus
import org.andrewdev.webwallet.core.data.OverviewRepository
import org.andrewdev.webwallet.core.model.Account
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.network.ApiResult
import java.math.BigDecimal
import java.time.OffsetDateTime
import javax.inject.Inject

/** How an account is kept up to date: by hand or from the bank, and how the bank stands (docs/04 §5.1a). */
sealed interface SyncState {
    data object Manual : SyncState

    data class Synced(val until: OffsetDateTime?) : SyncState

    data class Differs(val difference: BigDecimal) : SyncState

    /** The last update from the bank failed, so the balance may be behind. */
    data class Failed(val until: OffsetDateTime?) : SyncState

    companion object {
        /** A failed update comes first: with it neither the difference nor the time can be trusted. */
        fun of(accountId: Long, status: MonobankStatus?): SyncState {
            if (status == null || accountId !in status.linkedAccountIds) return Manual
            val until = status.syncedUntil[accountId]
            val difference = status.differences.firstOrNull { it.accountId == accountId }?.difference
            return when {
                status.lastError != null -> Failed(until)
                difference != null && difference.signum() != 0 -> Differs(difference)
                else -> Synced(until)
            }
        }
    }
}

data class AccountScreenState(
    val account: Account? = null,
    val baseCurrency: String? = null,
    val sync: SyncState = SyncState.Manual,
)

/** The header and the menu of the account screen (docs/04 §5.1a); the feed under them has its own view model. */
@HiltViewModel
class AccountScreenViewModel @Inject constructor(
    private val accounts: AccountsRepository,
    overview: OverviewRepository,
) : ViewModel() {

    private val accountId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<AccountScreenState> = combine(
        accountId,
        accounts.accounts,
        accounts.summary,
        overview.monobank,
    ) { id, list, summary, monobank ->
        val account = list.dataOrNull.orEmpty().firstOrNull { it.id == id }
        AccountScreenState(
            account = account,
            baseCurrency = summary.dataOrNull?.currency?.code,
            sync = if (account == null) SyncState.Manual else SyncState.of(account.id, monobank.dataOrNull),
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, AccountScreenState())

    fun bind(id: Long) = accountId.update { id }

    fun setArchived(account: Account, archived: Boolean, onError: (ApiError) -> Unit) {
        viewModelScope.launch {
            val result = accounts.setArchived(account, archived)
            if (result is ApiResult.Err) onError(result.error)
        }
    }

    fun setInBudget(account: Account, inBudget: Boolean, onError: (ApiError) -> Unit) {
        viewModelScope.launch {
            val result = accounts.setInBudget(account, inBudget)
            if (result is ApiResult.Err) onError(result.error)
        }
    }

    fun delete(account: Account, onDeleted: () -> Unit, onError: (ApiError) -> Unit) {
        viewModelScope.launch {
            when (val result = accounts.delete(account.id)) {
                is ApiResult.Ok -> onDeleted()
                is ApiResult.Err -> onError(result.error)
            }
        }
    }
}

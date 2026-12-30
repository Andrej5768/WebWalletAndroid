package org.andrewdev.webwallet.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import org.andrewdev.webwallet.core.model.AccountAmount
import org.andrewdev.webwallet.core.model.BudgetMonth
import org.andrewdev.webwallet.core.model.BudgetRow
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.EnvelopeAmount
import org.andrewdev.webwallet.core.model.IncomeRow
import org.andrewdev.webwallet.core.model.OffBudgetAccount
import org.andrewdev.webwallet.core.model.OutsidePlan
import org.andrewdev.webwallet.core.network.ApiResult
import org.andrewdev.webwallet.core.network.apiCall
import org.andrewdev.webwallet.core.network.generated.api.BudgetApi
import org.andrewdev.webwallet.core.network.generated.model.AssignRequest
import org.andrewdev.webwallet.core.network.generated.model.CategoryRow
import org.andrewdev.webwallet.core.network.generated.model.MonthResponse
import org.andrewdev.webwallet.core.network.generated.model.MoveRequest
import org.andrewdev.webwallet.core.network.map
import java.math.BigDecimal
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import org.andrewdev.webwallet.core.network.generated.model.AccountAmount as AccountAmountResponse
import org.andrewdev.webwallet.core.network.generated.model.IncomeRow as IncomeRowResponse

@Serializable
internal data class BudgetMonthJson(
    val month: String,
    val currency: String,
    val readyToAssign: String,
    val inflow: String,
    val assigned: String,
    val activity: String,
    val available: String,
    val rows: List<BudgetRowJson>,
    val unconverted: List<String>,
    // Defaults keep months cached before the income was added readable
    val plannedIncome: String = "0",
    val income: String = "0",
    val uncategorizedIncome: String = "0",
    val incomeRows: List<IncomeRowJson> = emptyList(),
    // A month cached before the money outside the plan was added has none
    val outsidePlan: OutsidePlanJson = OutsidePlanJson(),
)

@Serializable
internal data class OutsidePlanJson(
    val uncategorizedSpending: String = "0",
    val movedOut: String = "0",
    val movedOutTo: List<AccountAmountJson> = emptyList(),
    val movedIn: String = "0",
    val movedInFrom: List<AccountAmountJson> = emptyList(),
    val carriedOverspending: String = "0",
    val overspentEnvelopes: List<EnvelopeAmountJson> = emptyList(),
    val offBudgetIncome: String = "0",
    val offBudgetSpending: String = "0",
    val offBudgetAccounts: List<OffBudgetAccountJson> = emptyList(),
)

@Serializable
internal data class AccountAmountJson(val accountId: Long, val name: String, val amount: String)

@Serializable
internal data class EnvelopeAmountJson(val categoryId: Long, val name: String, val amount: String)

@Serializable
internal data class OffBudgetAccountJson(
    val accountId: Long,
    val name: String,
    val income: String,
    val spending: String,
)

@Serializable
internal data class IncomeRowJson(
    val categoryId: Long,
    val name: String,
    val parentId: Long?,
    val archived: Boolean,
    val planned: String,
    val received: String,
    val ownPlanned: String,
    val ownReceived: String,
    val children: List<IncomeRowJson>,
)

@Serializable
internal data class BudgetRowJson(
    val categoryId: Long,
    val name: String,
    val parentId: Long?,
    val archived: Boolean,
    val assigned: String,
    val activity: String,
    val available: String,
    val ownAssigned: String,
    val ownActivity: String,
    val ownAvailable: String,
    val children: List<BudgetRowJson>,
)

/** The budget of a month (docs/04 §7), cached whole per month; every write stores the month the server returns. */
@Singleton
class BudgetRepository @Inject constructor(
    private val api: BudgetApi,
    private val jsonCache: JsonCache,
    private val cache: Cache,
) {
    fun month(month: YearMonth): Flow<CacheState<BudgetMonth>> = cache.observe(
        key = key(month),
        ttl = Cache.SHORT,
        local = jsonCache.observe(key(month), BudgetMonthJson.serializer()).map { it?.toModel() },
        fetch = { apiCall { api.month(month.toString()) }.map { store(it) } },
    )

    /** Sets the own plan of a category; 0 removes it. */
    suspend fun assign(month: YearMonth, categoryId: Long, assigned: BigDecimal): ApiResult<BudgetMonth> =
        apiCall { api.assign(month.toString(), categoryId, AssignRequest(assigned)) }.map { stored(it) }

    suspend fun move(month: YearMonth, from: Long, to: Long, amount: BigDecimal): ApiResult<BudgetMonth> =
        apiCall { api.move(month.toString(), MoveRequest(amount, from, to)) }.map { stored(it) }

    /** Gives every category without a plan this month the plan it had the month before. */
    suspend fun copyPrevious(month: YearMonth): ApiResult<BudgetMonth> =
        apiCall { api.copyPrevious(month.toString()) }.map { stored(it) }

    /** The own plan of the category in the month before, for the "same as last month" shortcut. */
    suspend fun previousAssigned(month: YearMonth, categoryId: Long): ApiResult<BigDecimal> {
        val previous = month.minusMonths(1)
        return apiCall { api.month(previous.toString()) }.map { response ->
            val stored = stored(response)
            stored.flatten().firstOrNull { it.categoryId == categoryId }?.ownAssigned
                ?: stored.flattenIncome().firstOrNull { it.categoryId == categoryId }?.ownPlanned
                ?: BigDecimal.ZERO
        }
    }

    fun invalidate(month: YearMonth) = cache.invalidate(key(month))

    /** After a write: the server's month replaces the cached one and counts as fresh. */
    private suspend fun stored(response: MonthResponse): BudgetMonth {
        cache.markFresh(key(YearMonth.parse(response.month)))
        store(response)
        return response.toJson().toModel()
    }

    private suspend fun store(response: MonthResponse) {
        jsonCache.put(key(YearMonth.parse(response.month)), BudgetMonthJson.serializer(), response.toJson())
    }

    private fun key(month: YearMonth) = PREFIX + month

    private fun MonthResponse.toJson() = BudgetMonthJson(
        month = month,
        currency = currency,
        readyToAssign = readyToAssign.toPlainString(),
        inflow = inflow.toPlainString(),
        assigned = assigned.toPlainString(),
        activity = activity.toPlainString(),
        available = available.toPlainString(),
        rows = categories.map { it.toJson() },
        unconverted = unconvertedCurrencies,
        plannedIncome = plannedIncome.toPlainString(),
        income = income.toPlainString(),
        uncategorizedIncome = uncategorizedIncome.toPlainString(),
        incomeRows = incomeCategories.map { it.toJson() },
        outsidePlan = OutsidePlanJson(
            uncategorizedSpending = outsidePlan.uncategorizedSpending.toPlainString(),
            movedOut = outsidePlan.movedOut.toPlainString(),
            movedOutTo = outsidePlan.movedOutTo.map { it.toJson() },
            movedIn = outsidePlan.movedIn.toPlainString(),
            movedInFrom = outsidePlan.movedInFrom.map { it.toJson() },
            carriedOverspending = outsidePlan.carriedOverspending.toPlainString(),
            overspentEnvelopes = outsidePlan.overspentEnvelopes.map {
                EnvelopeAmountJson(it.categoryId, it.name, it.amount.toPlainString())
            },
            offBudgetIncome = outsidePlan.offBudgetIncome.toPlainString(),
            offBudgetSpending = outsidePlan.offBudgetSpending.toPlainString(),
            offBudgetAccounts = outsidePlan.offBudgetAccounts.map {
                OffBudgetAccountJson(it.accountId, it.name, it.income.toPlainString(), it.spending.toPlainString())
            },
        ),
    )

    private fun AccountAmountResponse.toJson() = AccountAmountJson(accountId, name, amount.toPlainString())

    private fun IncomeRowResponse.toJson(): IncomeRowJson = IncomeRowJson(
        categoryId = categoryId,
        name = name,
        parentId = parentId,
        archived = archived,
        planned = planned.toPlainString(),
        received = received.toPlainString(),
        ownPlanned = ownPlanned.toPlainString(),
        ownReceived = ownReceived.toPlainString(),
        children = children.map { it.toJson() },
    )

    private fun CategoryRow.toJson(): BudgetRowJson = BudgetRowJson(
        categoryId = categoryId,
        name = name,
        parentId = parentId,
        archived = archived,
        assigned = assigned.toPlainString(),
        activity = activity.toPlainString(),
        available = available.toPlainString(),
        ownAssigned = ownAssigned.toPlainString(),
        ownActivity = ownActivity.toPlainString(),
        ownAvailable = ownAvailable.toPlainString(),
        children = children.map { it.toJson() },
    )

    companion object {
        /** Every cached month starts with it, so a transaction write can drop them all. */
        const val PREFIX = "budget:"
    }
}

internal fun BudgetMonthJson.toModel() = BudgetMonth(
    month = YearMonth.parse(month),
    currency = CurrencyCode(currency),
    readyToAssign = BigDecimal(readyToAssign),
    inflow = BigDecimal(inflow),
    assigned = BigDecimal(assigned),
    activity = BigDecimal(activity),
    available = BigDecimal(available),
    rows = rows.map { it.toModel() },
    unconvertedCurrencies = unconverted,
    plannedIncome = BigDecimal(plannedIncome),
    income = BigDecimal(income),
    uncategorizedIncome = BigDecimal(uncategorizedIncome),
    incomeRows = incomeRows.map { it.toModel() },
    outsidePlan = outsidePlan.toModel(),
)

internal fun OutsidePlanJson.toModel() = OutsidePlan(
    uncategorizedSpending = BigDecimal(uncategorizedSpending),
    movedOut = BigDecimal(movedOut),
    movedOutTo = movedOutTo.map { AccountAmount(it.accountId, it.name, BigDecimal(it.amount)) },
    movedIn = BigDecimal(movedIn),
    movedInFrom = movedInFrom.map { AccountAmount(it.accountId, it.name, BigDecimal(it.amount)) },
    carriedOverspending = BigDecimal(carriedOverspending),
    overspentEnvelopes = overspentEnvelopes.map { EnvelopeAmount(it.categoryId, it.name, BigDecimal(it.amount)) },
    offBudgetIncome = BigDecimal(offBudgetIncome),
    offBudgetSpending = BigDecimal(offBudgetSpending),
    offBudgetAccounts = offBudgetAccounts.map {
        OffBudgetAccount(it.accountId, it.name, BigDecimal(it.income), BigDecimal(it.spending))
    },
)

internal fun IncomeRowJson.toModel(): IncomeRow = IncomeRow(
    categoryId = categoryId,
    name = name,
    parentId = parentId,
    archived = archived,
    planned = BigDecimal(planned),
    received = BigDecimal(received),
    ownPlanned = BigDecimal(ownPlanned),
    ownReceived = BigDecimal(ownReceived),
    children = children.map { it.toModel() },
)

internal fun BudgetRowJson.toModel(): BudgetRow = BudgetRow(
    categoryId = categoryId,
    name = name,
    parentId = parentId,
    archived = archived,
    assigned = BigDecimal(assigned),
    activity = BigDecimal(activity),
    available = BigDecimal(available),
    ownAssigned = BigDecimal(ownAssigned),
    ownActivity = BigDecimal(ownActivity),
    ownAvailable = BigDecimal(ownAvailable),
    children = children.map { it.toModel() },
)

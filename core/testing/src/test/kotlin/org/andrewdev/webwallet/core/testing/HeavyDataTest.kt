package org.andrewdev.webwallet.core.testing

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

/** The profile stays as heavy as the design rubric asks (§7): a tidier one would hide what the screenshots show. */
class HeavyDataTest {

    @Test
    fun `accounts are many, in several currencies and with names that do not fit a row`() {
        val accounts = HeavyData.accounts + HeavyData.archivedAccount
        assertTrue(accounts.size >= MIN_ACCOUNTS)
        assertTrue(accounts.map { it.currency }.distinct().size >= MIN_CURRENCIES)
        accounts.forEach { assertTrue(it.name.length in LONG_NAME, "${it.name}: ${it.name.length}") }
        assertEquals(accounts.size, accounts.map { it.id }.distinct().size)
    }

    @Test
    fun `the bank has ten cards and jars with long titles, linked to the accounts they name`() {
        val links = HeavyData.monobank.links
        assertEquals(BANK_LINKS, links.size)
        links.forEach { link ->
            assertTrue(link.title.length in LONG_NAME, "${link.title}: ${link.title.length}")
            val account = HeavyData.accounts.firstOrNull { it.id == link.accountId } ?: return@forEach
            assertEquals(account.name, link.accountName)
            assertEquals(account.currency, link.currency)
            assertEquals(0, account.balance.compareTo(link.balance), link.title)
        }
    }

    @Test
    fun `the import has thirty new rows without a category`() {
        val uncategorized = HeavyData.importOperations.count {
            !it.duplicate && it.categoryId == null && it.categoryName == null && it.toAccount == null
        }
        assertEquals(UNCATEGORIZED_ROWS, uncategorized)
        val keys = HeavyData.importOperations.map { it.key }
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `amounts run from a kopeck to seven digits`() {
        val amounts = HeavyData.transactions.map { it.amount } + HeavyData.importOperations.map { it.amount } +
            HeavyData.accounts.map { it.balance }
        assertEquals(BigDecimal(HeavyData.SMALLEST), amounts.filter { it.signum() > 0 }.min())
        assertEquals(BigDecimal(HeavyData.LARGEST), amounts.max())
    }

    @Test
    fun `transactions point at accounts and categories that exist`() {
        val accounts = HeavyData.accounts.map { it.id }.toSet()
        val categories = HeavyData.categories.flatMap { it.flatten() }.map { it.id }.toSet()
        HeavyData.transactions.forEach { transaction ->
            assertTrue(transaction.accountId in accounts)
            transaction.toAccountId?.let { assertTrue(it in accounts) }
            transaction.categoryId?.let { assertTrue(it in categories) }
        }
        HeavyData.budget.flatten().forEach { assertTrue(it.categoryId in categories, it.name) }
        HeavyData.occurrences.forEach { occurrence ->
            assertTrue(occurrence.accountId in accounts)
            occurrence.categoryId?.let { assertTrue(it in categories, occurrence.name) }
        }
    }

    @Test
    fun `the totals follow from the rows under them`() {
        val budget = HeavyData.budget
        assertEquals(budget.incomeRows.sumOf { it.received } + budget.uncategorizedIncome, budget.income)
        // The free money is the income less the plan and less what the month has outside the plan
        val outside = budget.outsidePlan
        assertEquals(
            budget.income - outside.movedOut + outside.movedIn - budget.assigned -
                outside.uncategorizedSpending - outside.carriedOverspending,
            budget.readyToAssign,
        )
        assertEquals(outside.movedOutTo.sumOf { it.amount }, outside.movedOut)
        assertEquals(outside.movedInFrom.sumOf { it.amount }, outside.movedIn)
        assertEquals(outside.overspentEnvelopes.sumOf { it.amount }, outside.carriedOverspending)
        assertEquals(outside.offBudgetAccounts.sumOf { it.income }, outside.offBudgetIncome)
        assertEquals(outside.offBudgetAccounts.sumOf { it.spending }, outside.offBudgetSpending)
        assertEquals(HeavyData.accounts.mapNotNull { it.balanceInBase }.sumOf { it }, HeavyData.summary.netWorth)
        assertEquals(budget.readyToAssign, HeavyData.summary.readyToAssign)
        val (expense, income) = HeavyData.transferHalves
        assertEquals(expense.amount, income.amount)
        assertEquals(expense.date, income.date)
    }

    private companion object {
        const val MIN_ACCOUNTS = 15
        const val MIN_CURRENCIES = 4
        const val BANK_LINKS = 10
        const val UNCATEGORIZED_ROWS = 30
        val LONG_NAME = 35..40
    }
}

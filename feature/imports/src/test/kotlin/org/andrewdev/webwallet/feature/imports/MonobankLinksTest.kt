package org.andrewdev.webwallet.feature.imports

import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.MonobankLink
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class MonobankLinksTest {

    private fun link(id: Long, accountId: Long?, difference: String? = "0") = MonobankLink(
        id = id,
        title = "Card $id",
        currency = CurrencyCode("UAH"),
        accountId = accountId,
        accountName = accountId?.let { "Account $it" },
        balance = null,
        bankBalance = BigDecimal("100"),
        difference = difference?.let { BigDecimal(it) },
        syncedUntil = null,
    )

    @Test
    fun `a card differs only when it is linked and the balances are apart`() {
        assertEquals(LinkState.LINKED, MonobankLinks.state(link(1, 10)))
        assertEquals(LinkState.LINKED, MonobankLinks.state(link(1, 10, difference = "0.00")))
        assertEquals(LinkState.LINKED, MonobankLinks.state(link(1, 10, difference = null)))
        assertEquals(LinkState.DIFFERS, MonobankLinks.state(link(1, 10, difference = "-100")))
        assertEquals(LinkState.UNLINKED, MonobankLinks.state(link(1, null, difference = "50")))
    }

    @Test
    fun `the list starts with the differences and ends with the cards that are not synced`() {
        val links = listOf(
            link(1, null),
            link(2, 20),
            link(3, 30, difference = "12.50"),
            link(4, null),
            link(5, 50),
            link(6, 60, difference = "-1"),
        )
        assertEquals(listOf(3L, 6L, 2L, 5L, 1L, 4L), MonobankLinks.ordered(links).map { it.id })
    }
}

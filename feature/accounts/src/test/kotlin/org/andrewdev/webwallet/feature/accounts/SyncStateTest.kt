package org.andrewdev.webwallet.feature.accounts

import org.andrewdev.webwallet.core.data.BankDifference
import org.andrewdev.webwallet.core.data.MonobankStatus
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.OffsetDateTime

class SyncStateTest {

    private val loaded = OffsetDateTime.parse("2026-12-29T06:00:00+02:00")

    private fun status(error: String? = null, difference: String? = null) = MonobankStatus(
        connected = true,
        lastError = error,
        differences = listOfNotNull(
            difference?.let { BankDifference(1, "Card", BigDecimal(it), CurrencyCode.UAH) },
        ),
        linkedAccountIds = setOf(1, 2),
        syncedUntil = mapOf(1L to loaded),
    )

    @Test
    fun `an account no card fills is a manual one`() {
        assertEquals(SyncState.Manual, SyncState.of(1, null))
        assertEquals(SyncState.Manual, SyncState.of(3, status()))
        assertEquals(SyncState.Manual, SyncState.of(3, status(error = "429")))
    }

    @Test
    fun `a linked account says up to when the bank is loaded`() {
        assertEquals(SyncState.Synced(loaded), SyncState.of(1, status()))
        assertEquals(SyncState.Synced(null), SyncState.of(2, status()))
    }

    @Test
    fun `a difference with the bank shows on its account only`() {
        assertEquals(SyncState.Differs(BigDecimal("-100")), SyncState.of(1, status(difference = "-100")))
        assertEquals(SyncState.Synced(null), SyncState.of(2, status(difference = "-100")))
        assertEquals(SyncState.Synced(loaded), SyncState.of(1, status(difference = "0.00")))
    }

    @Test
    fun `a failed update comes before the difference`() {
        assertEquals(SyncState.Failed(loaded), SyncState.of(1, status(error = "429", difference = "-100")))
        assertEquals(SyncState.Failed(null), SyncState.of(2, status(error = "429")))
    }
}

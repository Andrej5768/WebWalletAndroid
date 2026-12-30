package org.andrewdev.webwallet.feature.overview

import org.andrewdev.webwallet.core.data.CacheState
import org.andrewdev.webwallet.core.data.Feed
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.testing.HeavyData
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

/** When the recent transactions of the overview are a skeleton and when "No transactions yet". */
class AwaitsFirstAnswerTest {

    private val empty = Feed(emptyList(), totalItems = 0, pagesLoaded = 1, totalPages = 1)
    private val filled = Feed(HeavyData.transactions.take(3), totalItems = 3, pagesLoaded = 1, totalPages = 1)

    @Test
    fun `nothing stored and no answer yet is a load, asked for or not`() {
        assertTrue(CacheState.Missing(loading = true, error = null).awaitsFirstAnswer())
        assertTrue(CacheState.Missing(loading = false, error = null).awaitsFirstAnswer())
    }

    @Test
    fun `a stored empty page the backend has not confirmed in this run is a load`() {
        assertTrue(CacheState.Stale(empty, fetchedAt = null, refreshing = true, error = null).awaitsFirstAnswer())
    }

    @Test
    fun `an answer with nothing in it is no transactions`() {
        assertFalse(CacheState.Fresh(empty).awaitsFirstAnswer())
        val later = CacheState.Stale(empty, fetchedAt = HeavyData.FETCHED_AT, refreshing = true, error = null)
        assertFalse(later.awaitsFirstAnswer())
    }

    @Test
    fun `stored rows are shown while they are refreshed`() {
        assertFalse(CacheState.Stale(filled, fetchedAt = null, refreshing = true, error = null).awaitsFirstAnswer())
    }

    @Test
    fun `a failed read does not keep the skeleton for ever`() {
        val failed = ApiError.Network(IOException())
        assertFalse(CacheState.Missing(loading = false, error = failed).awaitsFirstAnswer())
        assertFalse(CacheState.Stale(empty, fetchedAt = null, refreshing = false, error = failed).awaitsFirstAnswer())
    }
}

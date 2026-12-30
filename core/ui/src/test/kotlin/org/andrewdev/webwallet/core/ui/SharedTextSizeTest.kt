package org.andrewdev.webwallet.core.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SharedTextSizeTest {
    @Test
    fun `texts that all fit keep their full size`() {
        val sizes = SharedTextSize()
        assertEquals(1f, sizes.share)
        sizes.report("income", 1f)
        sizes.report("expenses", 1f)
        assertEquals(1f, sizes.share)
    }

    @Test
    fun `the tightest text sets the size of all`() {
        val sizes = SharedTextSize()
        sizes.report("income", 0.69f)
        sizes.report("expenses", 0.81f)
        sizes.report("free", 1f)
        assertEquals(0.69f, sizes.share)
    }

    @Test
    fun `the size comes back when the tight text gets shorter or leaves`() {
        val sizes = SharedTextSize()
        sizes.report("income", 0.69f)
        sizes.report("expenses", 0.81f)
        sizes.report("income", 0.9f)
        assertEquals(0.81f, sizes.share)
        sizes.forget("expenses")
        assertEquals(0.9f, sizes.share)
    }
}

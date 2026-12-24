package org.andrewdev.webwallet.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class AmountLerpTest {

    @Test
    fun `the ends are the exact values`() {
        val from = BigDecimal("0")
        val to = BigDecimal("1234.56")
        assertSame(from, lerpAmount(from, to, 0f))
        assertSame(to, lerpAmount(from, to, 1f))
        assertSame(from, lerpAmount(from, to, -0.2f))
        assertSame(to, lerpAmount(from, to, 1.4f))
        assertSame(from, lerpAmount(from, to, Float.NaN))
    }

    @Test
    fun `the middle is halfway at the finer scale`() {
        assertEquals(BigDecimal("50.00"), lerpAmount(BigDecimal.ZERO, BigDecimal("100.00"), 0.5f))
        assertEquals(BigDecimal("150.0"), lerpAmount(BigDecimal("200.0"), BigDecimal("100"), 0.5f))
    }

    @Test
    fun `counts down and through zero`() {
        assertEquals(BigDecimal("-25.00"), lerpAmount(BigDecimal("50.00"), BigDecimal("-100.00"), 0.5f))
        assertEquals(BigDecimal("75"), lerpAmount(BigDecimal("100"), BigDecimal("0"), 0.25f))
    }

    @Test
    fun `the stagger grows by a step and stops at the cap`() {
        assertEquals(0, staggerDelayMillis(0))
        assertEquals(40, staggerDelayMillis(1))
        assertEquals(280, staggerDelayMillis(7))
        assertEquals(300, staggerDelayMillis(8))
        assertEquals(300, staggerDelayMillis(500))
        assertEquals(0, staggerDelayMillis(-3))
    }

    @Test
    fun `a slice is drawn only up to the revealed angle`() {
        assertEquals(0f, revealedSweep(start = 90f, sweep = 60f, limit = 45f))
        assertEquals(30f, revealedSweep(start = 90f, sweep = 60f, limit = 120f))
        assertEquals(60f, revealedSweep(start = 90f, sweep = 60f, limit = 360f))
        assertEquals(0f, revealedSweep(start = 0f, sweep = -5f, limit = 360f))
    }
}

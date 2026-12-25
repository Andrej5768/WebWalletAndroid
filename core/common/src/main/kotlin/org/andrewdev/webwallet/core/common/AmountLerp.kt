package org.andrewdev.webwallet.core.common

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * The amount shown part of the way from [from] to [to] while a figure counts up or down. The ends are returned as
 * they are, so that the last frame is the exact value and never a rounding of it; in between the result keeps the
 * finer scale of the two.
 */
fun lerpAmount(from: BigDecimal, to: BigDecimal, fraction: Float): BigDecimal = when {
    fraction <= 0f || fraction.isNaN() -> from
    fraction >= 1f -> to
    else -> {
        val scale = maxOf(from.scale(), to.scale(), 0)
        from.add(to.subtract(from).multiply(BigDecimal(fraction.toDouble()))).setScale(scale, RoundingMode.HALF_UP)
    }
}

/**
 * The delay before the [index]-th bar of a list starts to fill: a small step per row, capped so that a long list
 * does not keep the eye waiting.
 */
fun staggerDelayMillis(index: Int, stepMillis: Int = STAGGER_STEP_MILLIS, capMillis: Int = STAGGER_CAP_MILLIS): Int =
    (index.coerceAtLeast(0).toLong() * stepMillis).coerceAtMost(capMillis.toLong()).toInt()

/** How far a donut slice that starts at [start] and spans [sweep] degrees is drawn when [limit] degrees are shown. */
fun revealedSweep(start: Float, sweep: Float, limit: Float): Float =
    (limit - start).coerceIn(0f, sweep.coerceAtLeast(0f))

private const val STAGGER_STEP_MILLIS = 40
private const val STAGGER_CAP_MILLIS = 300

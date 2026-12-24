@file:Suppress("MatchingDeclarationName")

package org.andrewdev.webwallet.core.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.andrewdev.webwallet.core.common.lerpAmount
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicInteger

/**
 * The motion of the app: figures and charts arrive, nothing else moves. One decelerating curve without overshoot,
 * and everything shows its final state at once when the system has animations removed.
 */
object WwMotion {
    val Arrive = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    const val AMOUNT_MILLIS = 600
    const val CHART_MILLIS = 700
    const val BAR_MILLIS = 500
}

/** Whether the system setting "Remove animations" is on (the animator duration scale is zero). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Identifies one visit to a screen: what has arrived during the visit does not arrive again when scrolled back. */
val LocalArrivalVisit = compositionLocalOf { 0 }

private val visits = AtomicInteger()

/** Wraps a screen, so that its figures and charts arrive anew every time the screen is opened. */
@Composable
fun ArrivalScope(content: @Composable () -> Unit) {
    val visit = remember { visits.incrementAndGet() }
    CompositionLocalProvider(LocalArrivalVisit provides visit, content = content)
}

/**
 * A progress from 0 to 1 that runs once per visit of the screen for the given [key] (the data of a chart), and again
 * when the key changes. Read the value in the draw phase. With animations removed it is 1 from the first frame.
 */
@Composable
fun rememberArrival(
    key: Any?,
    durationMillis: Int = WwMotion.CHART_MILLIS,
    delayMillis: Int = 0,
): State<Float> {
    val reduced = rememberReducedMotion()
    val stamp = LocalArrivalVisit.current * STAMP_PRIME + key.hashCode()
    var played by rememberSaveable { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(if (reduced || played == stamp) 1f else 0f) }
    LaunchedEffect(stamp, reduced) {
        if (reduced || played == stamp) {
            progress.snapTo(1f)
        } else {
            played = stamp
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis, delayMillis, WwMotion.Arrive))
        }
    }
    return progress.asState()
}

/**
 * The amount to draw while a headline figure counts from what it showed before to [target]; from zero the first
 * time during a visit. With animations removed, and once the count is over, it is [target] itself.
 */
@Composable
fun rememberArrivingAmount(target: BigDecimal): State<BigDecimal> {
    val reduced = rememberReducedMotion()
    val visit = LocalArrivalVisit.current
    var settled by rememberSaveable { mutableStateOf<String?>(null) }
    val arrival = remember { AmountArrival(if (reduced) target else settledAmount(settled, visit) ?: BigDecimal.ZERO) }
    LaunchedEffect(target, reduced) {
        settled = "$visit$SEPARATOR${target.toPlainString()}"
        arrival.arrive(target, animate = !reduced)
    }
    return arrival.shown
}

private fun settledAmount(saved: String?, visit: Int): BigDecimal? {
    val parts = saved?.split(SEPARATOR) ?: return null
    return parts.getOrNull(1)?.takeIf { parts[0] == visit.toString() }?.toBigDecimalOrNull()
}

@Stable
private class AmountArrival(start: BigDecimal) {
    private val state = mutableStateOf(start)
    val shown: State<BigDecimal> = state

    suspend fun arrive(target: BigDecimal, animate: Boolean) {
        val from = state.value
        if (!animate || from.compareTo(target) == 0) {
            state.value = target
            return
        }
        Animatable(0f).animateTo(1f, tween(WwMotion.AMOUNT_MILLIS, easing = WwMotion.Arrive)) {
            state.value = lerpAmount(from, target, value)
        }
        state.value = target
    }
}

private const val STAMP_PRIME = 31
private const val SEPARATOR = "|"

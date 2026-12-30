package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException
import java.math.BigDecimal

/** The amount in every size and tone at both ends of its range, and the states every screen shares. */
class CoreUiScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("core-ui-amount", "sizes-and-tones", Variant.MATRIX) { Amounts() } +
                shots("core-ui-states", "error") { ErrorState(ApiError.Network(IOException()), onRetry = {}) } +
                shots("core-ui-states", "stale-warning-skeleton") { SharedStates() }
    }
}

@Composable
private fun Amounts() {
    val largest = BigDecimal(HeavyData.LARGEST)
    val smallest = BigDecimal(HeavyData.SMALLEST)
    Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        listOf(WwTheme.type.amountL, WwTheme.type.amountM, WwTheme.type.amountS).forEach { style ->
            Amount(largest, "UAH", style = style)
            Amount(largest.negate(), "USD", style = style, tone = AmountTone.BySign, signed = true)
            Amount(smallest, "EUR", style = style, tone = AmountTone.ByType(TransactionType.INCOME), signed = true)
            Amount(largest, "PLN", style = style, tone = AmountTone.ByType(TransactionType.TRANSFER), compact = true)
        }
    }
}

@Composable
private fun SharedStates() {
    Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        StaleBanner(fetchedAt = HeavyData.FETCHED_AT, offline = true, onRetry = {})
        HeavyData.importPreview.summary.warnings.forEach { WarnCard(it) }
        SkeletonList(rows = 6)
    }
}

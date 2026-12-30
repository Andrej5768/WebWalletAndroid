package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Lucide
import org.andrewdev.webwallet.core.common.UiLanguage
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
                shots("core-ui-labels", "five-tabs", TAB_VARIANTS) { Tabs() } +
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

/** The longest names of the bottom bar are the English ones; the largest text is where they were cut. */
private val TAB_VARIANTS = listOf(1f, 1.3f, 2f).map { Variant(dark = it == 2f, UiLanguage.EN, it) }

/** The bottom bar as the app builds it: five names of one size, each on one line and whole. */
@Composable
private fun Tabs() {
    NavigationBar {
        val sizes = rememberSharedTextSize()
        listOf("Overview", "Transactions", "Budget", "Accounts", "More").forEachIndexed { index, name ->
            NavigationBarItem(
                selected = index == 1,
                onClick = {},
                icon = { Icon(Lucide.CircleHelp, contentDescription = null) },
                label = { SegmentLabel(name, sizes = sizes) },
            )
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

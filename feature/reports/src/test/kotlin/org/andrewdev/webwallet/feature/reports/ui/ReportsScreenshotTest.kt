package org.andrewdev.webwallet.feature.reports.ui

import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.feature.reports.ReportsActions
import org.andrewdev.webwallet.feature.reports.ReportsUiState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters

/**
 * The head of the reports as they open: the tabs and the period chips over a report still loading. The period a
 * report opens with (twelve months) is the fifth chip, past the edge of a phone unless the row brings it into view.
 */
class ReportsScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> = shots("reports", "opening", listOf(Variant.BASE, Variant.LARGE_DARK)) { Screen() }

        @Composable
        private fun Screen() {
            ReportsScreen(
                state = ReportsUiState(),
                actions = ReportsActions({ _, _, _ -> }, { _, _ -> }, {}),
                onTab = {},
                onPreset = { _, _ -> },
                onRefresh = {},
                analytics = {},
            )
        }
    }
}

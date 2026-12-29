package org.andrewdev.webwallet.feature.imports.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.imports.ImportsUiState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException

/**
 * The imports screen with a connected bank of ten cards and jars. The list of cards is below the schedule, so the
 * state is also taken scrolled down, in the plain variant and in the hardest one. Then the screen before a bank is
 * connected and with the bank's state failing to load.
 */
class ImportsScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("imports", "connected", Variant.MATRIX) { Screen(connected) } +
                shots("imports", "connected", pages = 2..3) { Screen(connected) } +
                shots("imports", "connected", listOf(Variant.LARGE_DARK), pages = 2..5) { Screen(connected) } +
                shots("imports", "not-connected") { Screen(connected.copy(connection = null)) } +
                shots("imports", "error") {
                    Screen(connected.copy(connection = null, error = ApiError.Network(IOException())))
                }

        private val connected = ImportsUiState(
            loading = false,
            providerAvailable = true,
            connection = HeavyData.monobank,
            accounts = HeavyData.accounts,
        )
    }
}

@Composable
private fun Screen(state: ImportsUiState) {
    ImportsScreen(
        state = state,
        snackbar = SnackbarHostState(),
        back = {},
        callbacks = ImportsCallbacks(
            refresh = {},
            openConnect = {},
            closeConnect = {},
            toggleManual = {},
            connect = { _, _, _ -> },
            openAcceptUrl = {},
            editSchedule = {},
            saveSchedule = {},
            syncNow = {},
            link = { _, _ -> },
            adjust = {},
            addOperation = { _, _, _ -> },
            disconnect = {},
            forms = {},
            preview = {},
            fileProblem = {},
            importAs = { _, _ -> },
        ),
    )
}

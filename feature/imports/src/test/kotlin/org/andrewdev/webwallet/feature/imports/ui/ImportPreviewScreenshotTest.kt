package org.andrewdev.webwallet.feature.imports.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.mockk.mockk
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.screenshottesting.ScreenshotTest
import org.andrewdev.webwallet.core.screenshottesting.Shot
import org.andrewdev.webwallet.core.screenshottesting.Variant
import org.andrewdev.webwallet.core.screenshottesting.shots
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.feature.imports.ImportPreviewViewModel
import org.andrewdev.webwallet.feature.imports.PreviewEditState
import org.andrewdev.webwallet.feature.imports.PreviewFilter
import org.andrewdev.webwallet.feature.imports.PreviewUiState
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import java.io.IOException

/**
 * The preview before an import with thirty rows that have no category: as it opens, scrolled down, filtered to the
 * rows without a category, with rows selected for a bulk action, expired and failing to load.
 */
class ImportPreviewScreenshotTest(shot: Shot) : ScreenshotTest(shot) {

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun shots(): List<Shot> =
            shots("import-preview", "loaded", Variant.MATRIX) { Screen(loaded) } +
                shots("import-preview", "loaded", listOf(Variant.BASE, Variant.LARGE_DARK), pages = 2..3) {
                    Screen(loaded)
                } +
                shots("import-preview", "uncategorized") {
                    Screen(loaded.copy(filter = PreviewFilter.UNCATEGORIZED))
                } +
                // A category the import creates and a transfer, which the heavy list has far below its first pages
                shots("import-preview", "kinds", listOf(Variant.BASE) + Variant.STACKED) {
                    Screen(loaded.copy(operations = KINDS_FIRST))
                } +
                shots("import-preview", "excluded") {
                    Screen(loaded.copy(edits = loaded.edits.exclude(SELECTED)))
                } +
                shots("import-preview", "selecting") {
                    Screen(loaded.copy(selecting = true, selected = SELECTED))
                } +
                shots("import-preview", "expired") { Screen(PreviewUiState(loading = false, expired = true)) } +
                shots("import-preview", "error") {
                    Screen(PreviewUiState(loading = false, error = ApiError.Network(IOException())))
                }

        private val KINDS_FIRST = HeavyData.importOperations.sortedByDescending {
            it.categoryName != null || it.type == TransactionType.TRANSFER
        }

        private val SELECTED = HeavyData.importOperations.take(4).map { it.key }.toSet()

        private val loaded = PreviewUiState(
            loading = false,
            first = HeavyData.importPreview,
            operations = HeavyData.importOperations,
            pagesLoaded = 1,
            edits = PreviewEditState().withOperations(HeavyData.importOperations),
            categories = HeavyData.categories,
            tags = HeavyData.tags,
            accounts = HeavyData.accounts,
        )
    }
}

/** The screen takes its view model only to call it back, so a stand-in that does nothing is enough. */
@Composable
private fun Screen(state: PreviewUiState) {
    val viewModel = remember { mockk<ImportPreviewViewModel>(relaxed = true) }
    PreviewScreen(state = state, onBack = {}, viewModel = viewModel)
}

package org.andrewdev.webwallet.core.screenshottesting

import androidx.compose.runtime.Composable
import org.andrewdev.webwallet.core.common.UiLanguage

/** The theme, the language and the font scale of one image. */
data class Variant(val dark: Boolean, val language: UiLanguage, val fontScale: Float) {

    /** `dark_uk_font2.0`: the end of the file name. */
    val suffix: String get() = "${if (dark) "dark" else "light"}_${language.tag}_font$fontScale"

    companion object {
        /** The one image of a state that does not get the whole matrix. */
        val BASE = Variant(dark = false, language = UiLanguage.UK, fontScale = 1f)

        /** The hardest one for a layout: the largest font, and the theme where contrast slips first. */
        val LARGE_DARK = Variant(dark = true, language = UiLanguage.UK, fontScale = 2f)

        /** The two text scales at which a row of a list puts its amounts under its text, in both themes and languages. */
        val STACKED: List<Variant> = listOf(Variant(false, UiLanguage.UK, 1.3f), Variant(true, UiLanguage.EN, 2f))

        /** Light and dark, Ukrainian and English, font scale 1.0, 1.3 and 2.0: what the design gate looks at. */
        val MATRIX: List<Variant> = listOf(false, true).flatMap { dark ->
            listOf(UiLanguage.UK, UiLanguage.EN).flatMap { language ->
                listOf(1f, 1.3f, 2f).map { scale -> Variant(dark, language, scale) }
            }
        }
    }
}

/**
 * One image: a state of a screen in one variant, written as `<screen>_<state>_<theme>_<language>_font<scale>.png`.
 * [screen] and [state] are lowercase words joined with hyphens, so the underscores split the name into its parts.
 * A [page] after the first is the same state scrolled down by that many screens less one; its state ends in
 * `-page2`, `-page3` and so on.
 */
class Shot(
    val screen: String,
    val state: String,
    val variant: Variant,
    val page: Int = 1,
    val content: @Composable () -> Unit,
) {
    val name: String get() = "${screen}_$state${if (page > 1) "-page$page" else ""}_${variant.suffix}"

    /** The name of the test case in the report. */
    override fun toString(): String = name
}

/**
 * A state of a screen in every one of the [variants]; without them, the one light Ukrainian image. [pages] adds
 * what is below the first screen of a list that scrolls.
 */
fun shots(
    screen: String,
    state: String,
    variants: List<Variant> = listOf(Variant.BASE),
    pages: IntRange = 1..1,
    content: @Composable () -> Unit,
): List<Shot> = variants.flatMap { variant -> pages.map { page -> Shot(screen, state, variant, page, content) } }

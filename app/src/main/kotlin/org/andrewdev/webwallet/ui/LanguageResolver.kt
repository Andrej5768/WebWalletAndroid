package org.andrewdev.webwallet.ui

import android.os.LocaleList
import org.andrewdev.webwallet.core.common.UiLanguage
import org.andrewdev.webwallet.core.datastore.LanguageSetting
import java.util.Locale

/**
 * The UI language right now (docs/01 §6): the setting when fixed; else the first language of the phone that is
 * ours, else Ukrainian in Ukraine and English for the rest of the world. Read by the network layer for
 * `Accept-Language` and by the root for the resources.
 */
fun interface LanguageResolver {
    fun setting(): LanguageSetting

    fun current(): UiLanguage = resolve(setting())

    companion object {
        fun resolve(setting: LanguageSetting, systemLocales: List<Locale> = systemLocales()): UiLanguage =
            when (setting) {
                LanguageSetting.UK -> UiLanguage.UK
                LanguageSetting.EN -> UiLanguage.EN
                LanguageSetting.SYSTEM -> UiLanguage.forSystem(systemLocales)
            }

        /** Every language the person has chosen for the phone, the preferred one first. */
        private fun systemLocales(): List<Locale> = LocaleList.getDefault().let { list ->
            List(list.size()) { list[it] }
        }
    }
}

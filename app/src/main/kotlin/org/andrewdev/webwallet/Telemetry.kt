package org.andrewdev.webwallet

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.navigation3.runtime.NavKey
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.andrewdev.webwallet.core.datastore.SettingsStore
import org.andrewdev.webwallet.core.navigation.screenName
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Crash reports and usage statistics (docs/02 §9, docs/08 §6). The manifest keeps both off; they are switched on
 * here only while the person allows it, and off again the moment they change their mind. What leaves the device is
 * the name of a screen and what crashed: never an amount, a name or an id.
 */
@Singleton
class Telemetry @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
) {
    // Without google-services.json (a fresh checkout, a fork PR) the build has no Firebase app at all
    private val available: Boolean by lazy { FirebaseApp.getApps(context).isNotEmpty() }

    @Volatile
    private var allowed = false

    /** Follows the consent for as long as the process lives. */
    fun start(scope: CoroutineScope) {
        if (!available) return
        scope.launch {
            settings.data.map { it.telemetryConsent == true }.distinctUntilChanged().collect(::apply)
        }
    }

    /** A screen was opened. */
    fun screen(key: NavKey) {
        if (!allowed) return
        val name = key.screenName() ?: return
        FirebaseCrashlytics.getInstance().setCustomKey(SCREEN_KEY, name)
        FirebaseAnalytics.getInstance(context).logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply { putString(FirebaseAnalytics.Param.SCREEN_NAME, name) },
        )
    }

    /** Something went wrong without crashing the app. */
    fun problem(error: Throwable) {
        if (allowed) FirebaseCrashlytics.getInstance().recordException(error)
    }

    private fun apply(allow: Boolean) {
        allowed = allow
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.setCrashlyticsCollectionEnabled(allow)
        // A report written before the answer changed must not go out after it
        if (!allow) crashlytics.deleteUnsentReports()
        FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(allow)
    }

    /** What release builds log to: the exception of a warning or an error, without the message next to it. */
    fun tree(): Timber.Tree = object : Timber.Tree() {
        override fun isLoggable(tag: String?, priority: Int): Boolean = priority >= Log.WARN

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            t?.let(::problem)
        }
    }

    private companion object {
        const val SCREEN_KEY = "screen"
    }
}

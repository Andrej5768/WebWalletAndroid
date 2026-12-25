package org.andrewdev.webwallet

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class WebWalletApplication : Application() {

    @Inject
    lateinit var telemetry: Telemetry

    override fun onCreate() {
        super.onCreate()
        // Debug builds log to Logcat; release builds only hand exceptions to the crash reports, once allowed
        Timber.plant(if (BuildConfig.DEBUG) Timber.DebugTree() else telemetry.tree())
        telemetry.start(ProcessLifecycleOwner.get().lifecycleScope)
    }
}

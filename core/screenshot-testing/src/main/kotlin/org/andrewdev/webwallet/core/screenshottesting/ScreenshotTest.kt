package org.andrewdev.webwallet.core.screenshottesting

import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.fontScale
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.github.takahirom.roborazzi.uiMode
import org.andrewdev.webwallet.core.common.KyivClock
import org.andrewdev.webwallet.core.designsystem.theme.WebWalletTheme
import org.andrewdev.webwallet.core.testing.HeavyData
import org.andrewdev.webwallet.core.ui.ProvideFormatters
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import java.util.TimeZone

/**
 * The base of a screenshot test: every [Shot] of the subclass is one test case that renders the composable on a
 * Pixel 6 sized screen under the app theme, as the app's root does, and hands the image to Roborazzi. The subclass
 * is named `*ScreenshotTest` (the build runs such classes only with a Roborazzi task) and lists its shots in a
 * static method annotated with `ParameterizedRobolectricTestRunner.Parameters(name = "{0}")`.
 *
 * "Today" is [HeavyData.TODAY] and the zone is Kyiv, so an image does not depend on the day or the machine.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [ScreenshotTest.SDK], qualifiers = RobolectricDeviceQualifiers.Pixel6)
@Suppress("UnnecessaryAbstractClass") // Abstract so that the runner never takes the base for a test of its own
abstract class ScreenshotTest(private val shot: Shot) {

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun render() {
        // Both are the JVM's own and outlive the test: other tests of the module may run in the same process
        val locale = Locale.getDefault()
        val zone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(KyivClock.ZONE))
        // "Remove animations": figures and charts show their final state in the first frame (core:ui, WwMotion)
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            captureRoboImage(
                file = File(roborazziSystemPropertyOutputDirectory(), "${shot.name}.png"),
                roborazziComposeOptions = RoborazziComposeOptions {
                    locale(shot.variant.language.tag)
                    uiMode(if (shot.variant.dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
                    fontScale(shot.variant.fontScale)
                    addOption(ScrollDown(screens = shot.page - 1))
                },
            ) {
                ProvideFormatters(language = shot.variant.language, today = HeavyData.TODAY) {
                    WebWalletTheme(darkTheme = shot.variant.dark) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            shot.content()
                        }
                    }
                }
            }
        } finally {
            TimeZone.setDefault(zone)
            Locale.setDefault(locale)
        }
    }

    companion object {
        /** The Android release Robolectric imitates (docs/09 §1). */
        const val SDK = 34
    }
}

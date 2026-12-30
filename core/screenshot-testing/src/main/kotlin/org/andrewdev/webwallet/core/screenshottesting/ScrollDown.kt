package org.andrewdev.webwallet.core.screenshottesting

import android.app.Activity
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeActivityScenarioOption
import com.github.takahirom.roborazzi.RoborazziComposeCaptureOption
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/**
 * Scrolls the list of the screen down by whole screens of that list before the image is taken, so that a page
 * starts where the one before it ended. A screen has one list that scrolls down; the first one found is taken.
 * A page the list cannot reach is an error: its image would repeat the one before it.
 */
@OptIn(ExperimentalRoborazziApi::class)
@Suppress("VisibleForTests") // ViewRootForTest: this module is test code that lives in a main source set
internal class ScrollDown(private val screens: Int) :
    RoborazziComposeActivityScenarioOption,
    RoborazziComposeCaptureOption {

    private var scenario: ActivityScenario<out Activity>? = null

    override fun configureWithActivityScenario(scenario: ActivityScenario<out Activity>) {
        this.scenario = scenario
    }

    override fun beforeCapture() {
        checkNotNull(scenario).onActivity { activity ->
            val looper = shadowOf(Looper.getMainLooper())
            // The first page waits too: texts that take one size together (SharedTextSize) settle a frame later
            looper.idleFor(SETTLE)
            if (screens <= 0) return@onActivity
            val root = checkNotNull(activity.window.decorView.composeRoot()) { "No Compose content to scroll" }
            repeat(screens) { done ->
                val list = checkNotNull(root.semanticsOwner.rootSemanticsNode.firstScrollable()) {
                    "Nothing on the screen scrolls: the state has no page ${screens + 1}"
                }
                val before = list.position()
                checkNotNull(list.config.getOrNull(SemanticsActions.ScrollBy)?.action)(0f, list.size.height.toFloat())
                // The scroll runs in a coroutine of the list and lands over the next frames
                looper.idleFor(SETTLE)
                check(root.semanticsOwner.rootSemanticsNode.firstScrollable()?.position() != before) {
                    "The list ends on page ${done + 1}: the state has no page ${screens + 1}"
                }
            }
        }
    }

    private fun SemanticsNode.position(): Float? =
        config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

    override fun afterCapture() = Unit

    private fun View.composeRoot(): ViewRootForTest? = when (this) {
        is ViewRootForTest -> this
        is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).composeRoot() }
        else -> null
    }

    private fun SemanticsNode.firstScrollable(): SemanticsNode? {
        val scrollsDown = SemanticsActions.ScrollBy in config && SemanticsProperties.VerticalScrollAxisRange in config
        return if (scrollsDown) this else children.firstNotNullOfOrNull { it.firstScrollable() }
    }

    private companion object {
        val SETTLE: Duration = Duration.ofSeconds(1)
    }
}

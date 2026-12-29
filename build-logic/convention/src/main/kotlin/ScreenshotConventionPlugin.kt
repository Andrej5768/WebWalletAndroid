import io.github.takahirom.roborazzi.RoborazziExtension
import org.andrewdev.webwallet.buildlogic.libs
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project
import org.gradle.kotlin.dsl.withType

/**
 * Screenshot tests for a Compose module: Robolectric renders the screens on the JVM and Roborazzi writes or
 * compares the images. The tests are the classes named `*ScreenshotTest`; they run only with a Roborazzi task
 * named in full on the command line (`recordRoborazziDebug`, `verifyRoborazziDebug`) or with one of Roborazzi's
 * own switches (`-Proborazzi.test.record=true`), so the plain unit-test run stays as fast as it was.
 *
 * Images go to `build/outputs/roborazzi`, to look at after a UI change. With `-PscreenshotGoldens=true` the
 * directory is `src/test/screenshots` instead: the committed images CI compares with, recorded on Linux only
 * because an image drawn on another system is not sure to match pixel for pixel. Only a test that ran writes there.
 */
class ScreenshotConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("io.github.takahirom.roborazzi")

            val goldens = providers.gradleProperty("screenshotGoldens").map { it.toBoolean() }.getOrElse(false)
            extensions.configure<RoborazziExtension> {
                val look = layout.buildDirectory.dir(LOOK)
                if (goldens) outputDir.set(layout.projectDirectory.dir(GOLDENS)) else outputDir.set(look)
                // What a comparison found (the difference images) never lands next to the goldens
                compare.outputDir.set(look)
            }

            // Known while the build is configured, which the task graph is not: the words of the command line
            val requested = gradle.startParameter.taskNames.any { "Roborazzi" in it } ||
                providers.gradlePropertiesPrefixedBy("roborazzi.test").get().values.any { it.toBoolean() }
            tasks.withType<Test>().configureEach {
                if (!requested) exclude("**/*ScreenshotTest*")
                if (goldens) {
                    // A comparison is never taken from an earlier run or from the build cache
                    outputs.upToDateWhen { false }
                    outputs.cacheIf { false }
                }
            }
            // A shortened task name (`verRobDebug`) would leave the tests out and pass without comparing anything
            tasks.matching { ENTRY_TASK.containsMatchIn(it.name) }.configureEach {
                if (!requested) {
                    doFirst { throw GradleException("Run $name under its full name: the screenshots were left out") }
                }
            }
            if (goldens) {
                // Roborazzi refills an empty output directory with the images of the last run, whatever they
                // were recorded for: images made here to look at would turn into goldens
                tasks.matching { it.name.startsWith("restoreOutputDirRoborazzi") }.configureEach { enabled = false }
            }

            dependencies {
                add("testImplementation", project(":core:screenshot-testing"))
                // Robolectric has a JUnit 4 runner only; the vintage engine runs it on the JUnit Platform
                add("testRuntimeOnly", libs.findLibrary("junit-vintage-engine").get())
            }
        }
    }

    private companion object {
        const val LOOK = "outputs/roborazzi"
        const val GOLDENS = "src/test/screenshots"
        val ENTRY_TASK = Regex("^(record|verify|verifyAndRecord|compare)Roborazzi")
    }
}

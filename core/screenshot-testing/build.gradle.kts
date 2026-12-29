plugins {
    alias(libs.plugins.webwallet.android.library)
    alias(libs.plugins.webwallet.compose)
}

android {
    namespace = "org.andrewdev.webwallet.core.screenshottesting"
}

dependencies {
    api(projects.core.common)
    api(projects.core.designsystem)
    api(projects.core.testing)
    api(projects.core.ui)

    api(libs.junit4)
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
}

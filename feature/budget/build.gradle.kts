plugins {
    alias(libs.plugins.webwallet.android.feature)
    alias(libs.plugins.webwallet.screenshots)
}

android {
    namespace = "org.andrewdev.webwallet.feature.budget"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.navigation)
    implementation(projects.core.ui)
}

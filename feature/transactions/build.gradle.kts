plugins {
    alias(libs.plugins.webwallet.android.feature)
    alias(libs.plugins.webwallet.screenshots)
}

android {
    namespace = "org.andrewdev.webwallet.feature.transactions"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.datastore)
    implementation(projects.core.navigation)
    implementation(projects.core.ui)
}

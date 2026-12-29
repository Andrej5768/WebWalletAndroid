plugins {
    alias(libs.plugins.webwallet.android.library)
    alias(libs.plugins.webwallet.compose)
    alias(libs.plugins.webwallet.screenshots)
}

android {
    namespace = "org.andrewdev.webwallet.core.ui"
}

dependencies {
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.timber)
    api(projects.core.designsystem)
    api(projects.core.common)
    api(projects.core.model)
    implementation(projects.core.network)

    implementation(libs.androidx.core.ktx)
}

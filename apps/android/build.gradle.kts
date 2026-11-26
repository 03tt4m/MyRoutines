plugins {
    alias(libs.plugins.myroutines.android.application)
}

dependencies {
    implementation(projects.shared.app)
    implementation(projects.shared.feature.timer)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
}

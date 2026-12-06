plugins {
    alias(libs.plugins.myroutines.android.application)
}

dependencies {
    implementation(projects.shared.app)
    implementation(projects.shared.core)
    implementation(projects.shared.designsystem)
    implementation(projects.shared.feature.calendar)
    implementation(libs.kotlinx.datetime)
    implementation(projects.shared.feature.tasks)
    implementation(projects.shared.feature.timer)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
}

plugins {
    alias(libs.plugins.myroutines.desktop.application)
}

dependencies {
    implementation(projects.shared.app)
    implementation(projects.shared.feature.timer)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
}

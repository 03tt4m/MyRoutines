plugins {
    alias(libs.plugins.myroutines.desktop.application)
}

dependencies {
    implementation(projects.shared.app)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
}

plugins {
    alias(libs.plugins.myroutines.desktop.application)
}

dependencies {
    implementation(projects.shared.app)
    implementation(projects.shared.feature.timer)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    // Global shortcuts: RegisterHotKey from user32.dll, nothing else (ADR 0005).
    implementation(libs.jna)
}

package it.matteopinna.myroutines.designsystem.theme

/** Text size chosen in the app, on top of the one of the system (Windows has none the app can follow). */
enum class TextSize(
    val scale: Float,
) {
    NORMAL(1f),
    LARGE(1.15f),
    LARGEST(1.3f),
}

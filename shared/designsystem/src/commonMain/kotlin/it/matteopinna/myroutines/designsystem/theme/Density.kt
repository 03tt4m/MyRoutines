package it.matteopinna.myroutines.designsystem.theme

/** How tight lists and cards are (spec §11). Scales the gaps and paddings of [Spacing]. */
enum class Density(
    val factor: Float,
) {
    COMPACT(0.8f),
    STANDARD(1f),
    COMFORTABLE(1.25f),
}

package it.matteopinna.myroutines.feature.timer.domain

/** How the app alerts at a target or a change of phase (spec §6 Sounds, ADR 0027). Kept by name in storage. */
enum class SoundProfile(
    val plays: Boolean,
    val vibrates: Boolean,
) {
    STANDARD(plays = true, vibrates = true),
    SOFT(plays = true, vibrates = false),
    STRONG(plays = true, vibrates = true),
    VIBRATION(plays = false, vibrates = true),
    SILENT(plays = false, vibrates = false),
    ;

    companion object {
        fun fromStorage(value: String?): SoundProfile = entries.firstOrNull { it.name == value } ?: STANDARD
    }
}

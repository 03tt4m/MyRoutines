package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlin.time.Duration.Companion.minutes

/** Spec §6 Modes. Each preset belongs to one; the mode only labels it for now. */
enum class FocusMode {
    STUDY,
    PROGRAMMING,
    READING,
    WRITING,
    WORK,
    GYM,
    ROUTINE,
    CUSTOM,
    ;

    companion object {
        fun fromStorage(value: String): FocusMode = entries.firstOrNull { it.name == value } ?: CUSTOM
    }
}

data class TimerPreset(
    val id: String,
    val name: String,
    val mode: FocusMode,
    val workMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int,
    val cycles: Int,
    val autoStartBreak: Boolean = false,
    val autoStartWork: Boolean = false,
) {
    val settings: PomodoroSettings
        get() =
            PomodoroSettings(
                work = workMinutes.minutes,
                shortBreak = shortBreakMinutes.minutes,
                longBreak = longBreakMinutes.minutes,
                cyclesBeforeLongBreak = cycles,
                autoStartBreak = autoStartBreak,
                autoStartWork = autoStartWork,
            )

    fun validate(): AppError.Validation? =
        when {
            name.isBlank() -> {
                AppError.Validation("name", "Name is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            workMinutes !in 1..MAX_MINUTES -> {
                AppError.Validation(
                    "workMinutes",
                    "Out of range",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            shortBreakMinutes !in 1..MAX_MINUTES -> {
                AppError.Validation(
                    "shortBreakMinutes",
                    "Out of range",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            longBreakMinutes !in 1..MAX_MINUTES -> {
                AppError.Validation(
                    "longBreakMinutes",
                    "Out of range",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            cycles !in 1..MAX_CYCLES -> {
                AppError.Validation(
                    "cycles",
                    "Out of range",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            else -> {
                null
            }
        }

    companion object {
        const val MAX_MINUTES = 240
        const val MAX_CYCLES = 12

        /**
         * Shipped presets. Fixed UUID v7-shaped ids: every device seeds the same rows, so sync merges
         * them instead of creating copies.
         */
        val BUILT_IN =
            listOf(
                TimerPreset("01900000-0000-7000-8000-000000000001", "Studio", FocusMode.STUDY, 25, 5, 15, 4),
                TimerPreset(
                    "01900000-0000-7000-8000-000000000002",
                    "Programmazione",
                    FocusMode.PROGRAMMING,
                    50,
                    10,
                    20,
                    3,
                ),
                TimerPreset("01900000-0000-7000-8000-000000000003", "Lettura", FocusMode.READING, 30, 5, 15, 4),
                TimerPreset("01900000-0000-7000-8000-000000000004", "Scrittura", FocusMode.WRITING, 45, 10, 20, 3),
                TimerPreset("01900000-0000-7000-8000-000000000005", "Lavoro", FocusMode.WORK, 50, 10, 30, 3),
            )
    }
}

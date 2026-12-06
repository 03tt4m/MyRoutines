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

/** What a preset describes: a Pomodoro series, or an interval or progressive plan (ADR 0027). */
enum class PresetScheme { POMODORO, INTERVALS, PROGRESSIVE }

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
    /** Set for interval and progressive presets; the Pomodoro durations above are then unused. */
    val plan: IntervalPlan? = null,
    val sound: SoundProfile = SoundProfile.STANDARD,
) {
    val scheme: PresetScheme
        get() =
            when {
                plan == null -> PresetScheme.POMODORO
                plan.isProgressive -> PresetScheme.PROGRESSIVE
                else -> PresetScheme.INTERVALS
            }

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

            plan != null -> {
                plan.validate()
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
                planPreset("01900000-0000-7000-8000-000000000006", "Intervalli 40/20", IntervalPlan(40, 20, 8)),
                planPreset("01900000-0000-7000-8000-000000000007", "Tabata", IntervalPlan(20, 10, 8)),
                planPreset("01900000-0000-7000-8000-000000000008", "Progressivo", IntervalPlan(60, 30, 5, 30)),
            )

        /** A new preset with the usual Pomodoro durations; the caller names it and may give it a plan. */
        fun blank(mode: FocusMode) =
            TimerPreset(
                id = "",
                name = "",
                mode = mode,
                workMinutes = DEFAULT_WORK_MINUTES,
                shortBreakMinutes = DEFAULT_SHORT_BREAK_MINUTES,
                longBreakMinutes = DEFAULT_LONG_BREAK_MINUTES,
                cycles = DEFAULT_CYCLES,
            )

        private fun planPreset(id: String, name: String, plan: IntervalPlan) =
            TimerPreset(
                id = id,
                name = name,
                mode = FocusMode.GYM,
                workMinutes = DEFAULT_WORK_MINUTES,
                shortBreakMinutes = DEFAULT_SHORT_BREAK_MINUTES,
                longBreakMinutes = DEFAULT_LONG_BREAK_MINUTES,
                cycles = DEFAULT_CYCLES,
                plan = plan,
            )

        private const val DEFAULT_WORK_MINUTES = 25
        private const val DEFAULT_SHORT_BREAK_MINUTES = 5
        private const val DEFAULT_LONG_BREAK_MINUTES = 15
        private const val DEFAULT_CYCLES = 4
    }
}

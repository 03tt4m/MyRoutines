package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.AppError
import kotlin.time.Duration
import kotlin.time.Instant

enum class ActivitySource {
    TIMER,
    MANUAL,
    ROUTINE,
    ;

    companion object {
        fun fromStorage(value: String): ActivitySource = entries.firstOrNull { it.name == value } ?: TIMER
    }
}

enum class ActivityOutcome {
    COMPLETED,
    PARTIAL,
    INTERRUPTED,
    ABANDONED,
    ;

    companion object {
        fun fromStorage(value: String): ActivityOutcome = entries.firstOrNull { it.name == value } ?: COMPLETED
    }
}

/** One entry of the Activity Ledger: what was actually done (spec §5). */
data class Activity(
    val id: String,
    val source: ActivitySource,
    val title: String,
    val taskId: String?,
    val startedAt: Instant,
    val endedAt: Instant,
    /** Productive time, pauses excluded. */
    val duration: Duration,
    val pause: Duration,
    val outcome: ActivityOutcome,
    val notes: String,
    val corrected: Boolean,
    val interruptions: Int = 0,
)

/** Values the user enters when adding or correcting an activity. */
data class ActivityDraft(
    val title: String,
    val taskId: String?,
    val startedAt: Instant,
    val endedAt: Instant,
    val pause: Duration,
    val outcome: ActivityOutcome,
    val notes: String = "",
) {
    val duration: Duration get() = endedAt - startedAt - pause

    fun validate(): AppError.Validation? =
        when {
            title.isBlank() -> {
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT)
            }

            endedAt <= startedAt -> {
                AppError.Validation(
                    "endedAt",
                    "End is not after start",
                    AppError.Validation.Reason.END_BEFORE_START,
                )
            }

            pause.isNegative() -> {
                AppError.Validation(
                    "pause",
                    "Pause is negative",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            duration <= Duration.ZERO -> {
                AppError.Validation(
                    "pause",
                    "Pause is longer than the activity",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                )
            }

            else -> {
                null
            }
        }
}

fun Activity.toDraft() = ActivityDraft(title, taskId, startedAt, endedAt, pause, outcome, notes)

data class TaskOption(
    val id: String,
    val title: String,
    val isSubtask: Boolean,
)

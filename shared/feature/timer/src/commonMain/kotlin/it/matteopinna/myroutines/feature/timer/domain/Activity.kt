package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.core.ledger.validAttributions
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
    val details: EntryDetails = EntryDetails(),
    /** What the entry counts for (ADR 0020); empty means its task alone. */
    val attributions: List<Attribution> = emptyList(),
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
    val details: EntryDetails = EntryDetails(),
    val attributions: List<Attribution> = emptyList(),
) {
    val duration: Duration get() = endedAt - startedAt - pause

    fun validate(): AppError.Validation? = validateTimes() ?: validateExtras()

    private fun validateExtras(): AppError.Validation? =
        when {
            !details.isValid -> {
                AppError.Validation("details", "Quantity, quality or energy", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            !validAttributions(attributions) -> {
                AppError.Validation("attributions", "Weights", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                null
            }
        }

    private fun validateTimes(): AppError.Validation? =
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

fun Activity.toDraft() =
    ActivityDraft(title, taskId, startedAt, endedAt, pause, outcome, notes, details, attributions)

data class TaskOption(
    val id: String,
    val title: String,
    val isSubtask: Boolean,
)

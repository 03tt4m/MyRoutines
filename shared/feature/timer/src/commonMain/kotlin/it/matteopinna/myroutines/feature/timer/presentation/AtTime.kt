package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.outcome_abandoned
import it.matteopinna.myroutines.feature.timer.resources.outcome_completed
import it.matteopinna.myroutines.feature.timer.resources.outcome_interrupted
import it.matteopinna.myroutines.feature.timer.resources.outcome_partial
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

internal fun ActivityOutcome.label(): StringResource =
    when (this) {
        ActivityOutcome.COMPLETED -> Res.string.outcome_completed
        ActivityOutcome.PARTIAL -> Res.string.outcome_partial
        ActivityOutcome.INTERRUPTED -> Res.string.outcome_interrupted
        ActivityOutcome.ABANDONED -> Res.string.outcome_abandoned
    }

/** The same instant's day at [time]; for an end time, the next day if it would not come after [after]. */
internal fun atTime(day: LocalDate, time: LocalTime, timeZone: TimeZone, after: Instant? = null): Instant {
    val sameDay = LocalDateTime(day, time).toInstant(timeZone)
    return if (after != null && sameDay <= after) {
        LocalDateTime(day.plus(DatePeriod(days = 1)), time).toInstant(timeZone)
    } else {
        sameDay
    }
}

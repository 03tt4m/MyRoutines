package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

private const val MINUTES_PER_HOUR = 60

/**
 * Turns a Google commitment into a task at the same day and time (ADR 0046). From then on the app owns it:
 * the calendar sync moves or removes the event as the task changes.
 */
class CommitmentConversion(
    private val tasks: ExternalTaskWriter,
    private val ids: IdGenerator,
    private val zones: ZoneProvider,
) {
    suspend fun convert(commitment: GoogleEvent, title: String): Outcome<Unit> {
        val task = commitment.asTask(ids.newId(), title, zones.current()) ?: return Outcome.Success(Unit)
        return tasks.create(task)
    }
}

/** Only a timed commitment of one's own, without guests, can become a task. */
internal val GoogleEvent.canBecomeTask: Boolean
    get() = editable && guests == 0 && projectReference != null && event.startTime != null

/** The task keeps the instant of the commitment, written as day and time of this device ([zone]). */
internal fun GoogleEvent.asTask(id: String, title: String, zone: TimeZone): ImportedTask? {
    val start = event.startTime?.takeIf { canBecomeTask } ?: return null
    val from = LocalDateTime(event.startDate, start).toInstant(event.timeZone)
    val to = LocalDateTime(event.endDate, event.endTime ?: start).toInstant(event.timeZone)
    val local = from.toLocalDateTime(zone)
    return ImportedTask(
        id = id,
        parentId = null,
        title = event.title.ifBlank { title },
        notes = event.notes,
        dueDate = null,
        plannedDate = local.date.toString(),
        plannedMinute = local.hour * MINUTES_PER_HOUR + local.minute,
        durationMinutes = (to - from).inWholeMinutes.toInt().coerceAtLeast(0),
        originEvent = projectReference?.encode(),
    )
}

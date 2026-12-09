package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.task.OriginCopy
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
    private val colorLabels: GoogleColorLabels,
) {
    suspend fun convert(commitment: GoogleEvent, title: String): Outcome<Unit> {
        val task = commitment.asTask(ids.newId(), title, zones.current()) ?: return Outcome.Success(Unit)
        // The colour the user gave a category on Google brings the category along.
        val category = colorLabels.categoryOf(GoogleEventColors.idFor(commitment.event.color))
        return tasks.create(if (category == null) task else task.copy(categoryId = category))
    }
}

/** Only a timed commitment the app may change can become a task; with guests the user is asked first. */
internal val GoogleEvent.canBecomeTask: Boolean
    get() = editable && projectReference != null && event.startTime != null

/** What the commitment says, as the sync compares it: title, notes, start and end in epoch milliseconds. */
fun commitmentFingerprint(title: String, notes: String, startMillis: Long, endMillis: Long): String =
    "$title|$notes|$startMillis|$endMillis"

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
        originCopy =
            projectReference?.calendarId?.let {
                OriginCopy(
                    calendarId = it,
                    fingerprint =
                        commitmentFingerprint(
                            event.title.ifBlank {
                                title
                            },
                            event.notes,
                            from.toEpochMilliseconds(),
                            to.toEpochMilliseconds(),
                        ),
                    guestsConfirmed = guests > 0,
                )
            },
    )
}

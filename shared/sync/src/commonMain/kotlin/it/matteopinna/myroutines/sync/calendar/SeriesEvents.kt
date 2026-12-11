package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.GoogleColorLabels
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.task.SeriesContent
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal const val SERIES_COPY_PREFIX = "series:"

/** Starts the hash of a task whose copy is an occurrence of a recurring event, with no event of its own. */
internal const val SERIES_MARK = "s|"

/** The start minute of a whole-day series, which has none. */
internal const val ALL_DAY_MINUTE = -1

private const val SHORT_UP_TO_MINUTES = 15
private const val QUICK_MINUTES = 5
private const val MINUTES_PER_DAY = 24 * 60
private const val MINUTES_PER_HOUR = 60

/** What a stretch or an occurrence looks like on Google. */
internal class SeriesLook(
    val calendar: String,
    val signature: String,
    val minute: Int,
    private val length: Int,
    private val source: CopySource,
    private val color: String?,
) {
    /** The event whose Google id comes from [uuid], on [day]; with a [recurrence] it is the whole series. */
    fun body(uuid: String, day: LocalDate, recurrence: JsonArray? = null): JsonObject {
        val end = minute + length
        val dated =
            if (minute == ALL_DAY_MINUTE) {
                source.copy(id = uuid, startDate = day.toString(), endDate = day.toString(), endMinute = null)
            } else {
                source.copy(
                    id = uuid,
                    startDate = day.toString(),
                    endDate = day.plus(end / MINUTES_PER_DAY, DateTimeUnit.DAY).toString(),
                    endMinute = (end % MINUTES_PER_DAY).toLong(),
                )
            }
        val body = EventCopies.copyOf(dated, calendar, includeBlocks = false, colorId = color)!!.body
        return if (recurrence == null) body else JsonObject(body + ("recurrence" to recurrence))
    }
}

internal object SeriesEvents {
    /** The id the Google event of [key], a google_copy row, is made from. */
    fun uuid(key: String): String = UuidV7Generator.derived(0, key)

    fun googleId(key: String): String = EventCopies.googleId(uuid(key))

    /** How Google names one occurrence: the series id and the original start in UTC. */
    fun instanceId(key: String, date: LocalDate, minute: Int, zone: TimeZone): String {
        if (minute == ALL_DAY_MINUTE) return "${googleId(key)}_${date.toString().replace("-", "")}"
        val time = LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)
        return "${googleId(key)}_${stamp(LocalDateTime(date, time), zone)}"
    }

    fun recurrence(rule: String, until: String, zone: TimeZone, allDay: Boolean = false): JsonArray {
        val end =
            if (until.isEmpty()) {
                ""
            } else if (allDay) {
                ";UNTIL=" + until.replace("-", "")
            } else {
                ";UNTIL=" + stamp(LocalDateTime(LocalDate.parse(until), LocalTime(23, 59, 59)), zone)
            }
        return JsonArray(listOf(JsonPrimitive("RRULE:$rule$end")))
    }

    private fun stamp(local: LocalDateTime, zone: TimeZone): String {
        val utc = local.toInstant(zone).toLocalDateTime(TimeZone.UTC)
        val time = listOf(utc.hour, utc.minute, utc.second).joinToString("") { it.toString().padStart(2, '0') }
        return "${utc.date.toString().replace("-", "")}T${time}Z"
    }
}

/** Applies the choices of the Calendar settings to the content of a series, as for a task of its own. */
internal class SeriesLooks(
    private val database: MyRoutinesDatabase,
    private val zones: ZoneProvider,
    private val choices: TaskCopyChoices,
    private val colors: GoogleColorLabels,
) {
    /** Null when nothing of it belongs on Calendar; [SeriesLook.calendar] is blank while its copy is off. */
    suspend fun of(taskId: String, content: SeriesContent, done: Boolean = false): SeriesLook? {
        val short = isShort(content)
        val minute = if (content.allDay) ALL_DAY_MINUTE else content.minute
        val length =
            content.durationMinutes?.takeIf { it > 0 } ?: if (content.quick) QUICK_MINUTES else SHORT_UP_TO_MINUTES
        val source = source(taskId, content.markedIf(done), short)
        if (!choices.rules.shouldCopy(source)) return null
        val calendar = calendarOf(taskId, source.categoryIds, short)
        val color =
            choices.projects.copyColor(calendar, source.projectIds)
                ?: if (short) choices.events.color else colors.colorOf(source.categoryIds)
        val signature =
            listOf(calendar, source.title, source.notes, source.location, minute, length, color)
                .joinToString("\u0000")
                .hashCode()
                .toUInt()
                .toString(radix = 16)
        return SeriesLook(calendar, signature, minute, length, source, color)
    }

    private fun SeriesContent.markedIf(done: Boolean) = if (done) copy(title = DONE_PREFIX + title) else this

    /** True when [content] is short and the events of the short tasks are off. */
    fun isOff(content: SeriesContent): Boolean = isShort(content) && choices.events.calendar.isBlank()

    // A whole-day series is not a short task: it has no length, and it goes where the longer ones go.
    private fun isShort(content: SeriesContent) =
        !content.allDay && (content.durationMinutes ?: 0) <= SHORT_UP_TO_MINUTES

    private fun calendarOf(taskId: String, categories: Set<String>, short: Boolean): String =
        when {
            short -> {
                choices.events.calendar
            }

            choices.target.isBlank() -> {
                ""
            }

            else -> {
                CategoryCalendars.destination(
                    choices.categoryCalendars,
                    categories,
                    choices.target,
                    choices.writable,
                    choices.itemCalendars[taskId],
                )
            }
        }

    private fun source(taskId: String, content: SeriesContent, short: Boolean): CopySource {
        val project = content.projectId?.let { database.projectQueries.selectById(it).executeAsOneOrNull() }
        val place = content.placeId?.let { database.placeQueries.selectById(it).executeAsOneOrNull() }
        return CopySource(
            id = taskId,
            title = if (short) choices.events.prefix + content.title else content.title,
            notes = content.notes,
            location = choices.addresses.resolve(place?.takeIf { it.deleted_at == null }?.title.orEmpty()),
            kind = "EVENT",
            startDate = "",
            startMinute = content.minute.toLong().takeIf { !content.allDay },
            endDate = "",
            endMinute = null,
            timeZone = zones.current().id,
            recurrence = "NONE",
            interval = 1,
            days = 0,
            until = null,
            excludedDates = "",
            projectIds = setOfNotNull(content.projectId),
            categoryIds = setOfNotNull(content.categoryId, project?.takeIf { it.deleted_at == null }?.category_id),
        )
    }
}

package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** The fields of an internal event (calendar_event) that its Google copy carries. */
internal data class CopySource(
    val id: String,
    val title: String,
    val notes: String,
    val location: String,
    val kind: String,
    val startDate: String,
    val startMinute: Long?,
    val endDate: String,
    val endMinute: Long?,
    val timeZone: String,
    val recurrence: String,
    val interval: Long,
    val days: Long,
    val until: String?,
    val excludedDates: String,
    val projectIds: Set<String> = emptySet(),
    val categoryIds: Set<String> = emptySet(),
)

@Serializable
internal data class CopyRulePreferences(
    val categories: Map<String, Boolean> = emptyMap(),
    val projects: Map<String, Boolean> = emptyMap(),
) {
    fun shouldCopy(source: CopySource, fallback: Boolean = true): Boolean {
        val projectRules = source.projectIds.mapNotNull(projects::get)
        if (projectRules.isNotEmpty()) return projectRules.all { it }

        val categoryRules = source.categoryIds.mapNotNull(categories::get)
        if (categoryRules.isNotEmpty()) return categoryRules.all { it }
        return fallback
    }

    fun encode(): String =
        RULES_JSON.encodeToString(
            serializer(),
            copy(categories = categories.toSortedMap(), projects = projects.toSortedMap()),
        )

    companion object {
        private val RULES_JSON = Json { ignoreUnknownKeys = true }

        fun decode(value: String?): CopyRulePreferences =
            if (value.isNullOrBlank()) {
                CopyRulePreferences()
            } else {
                RULES_JSON.decodeFromString(serializer(), value)
            }
    }
}

/** What goes to Google for one internal event (ADR 0008, step 22e): the body and a hash to skip unchanged ones. */
internal data class EventCopy(
    val googleId: String,
    val body: JsonObject,
    val hash: String,
)

/**
 * Builds Google copies of internal events. One way, MyRoutines to Google; the Google id is derived from the
 * event id, so two devices copying the same event end up on the same Google event.
 */
internal object EventCopies {
    private const val PREFIX = "mr"
    private val COPY_ID = Regex("^mr[0-9a-f]{32}(_.*)?$")
    private const val MINUTES_PER_HOUR = 60
    private const val DAYS_PER_WEEK = 7

    /** "mr" and the UUID without dashes: base32hex as Google requires, 34 characters. */
    fun googleId(eventId: String): String = PREFIX + eventId.replace("-", "").lowercase()

    /** A copy, or one of its occurrences once Google expands the series. */
    fun isCopy(googleId: String): Boolean = COPY_ID.matches(googleId)

    /** Null when the event is not copied: margins, travel, blocks unless asked, a series with no occurrence left. */
    fun copyOf(source: CopySource, calendarId: String, includeBlocks: Boolean): EventCopy? {
        val copied = source.kind == "EVENT" || (source.kind == "BLOCK" && includeBlocks)
        if (!copied) return null
        val zone = runCatching { TimeZone.of(source.timeZone) }.getOrDefault(TimeZone.UTC)
        var start = LocalDate.parse(source.startDate)
        var end = LocalDate.parse(source.endDate)
        val days = weekDays(source.days)
        // Google always counts the first day as an occurrence; the app counts only the chosen weekdays.
        if (source.recurrence == "WEEKLY" && days.isNotEmpty() && start.dayOfWeek !in days) {
            val shift = (1 until DAYS_PER_WEEK).first { start.plus(it, DateTimeUnit.DAY).dayOfWeek in days }
            start = start.plus(shift, DateTimeUnit.DAY)
            end = end.plus(shift, DateTimeUnit.DAY)
        }
        val until = source.until?.let(LocalDate::parse)
        if (source.recurrence != "NONE" && until != null && until < start) return null
        val allDay = source.startMinute == null
        val body =
            buildJsonObject {
                put("id", googleId(source.id))
                put("status", "confirmed")
                put("summary", source.title)
                put("description", source.notes)
                put("location", source.location)
                if (allDay) {
                    putJsonObject("start") { put("date", start.toString()) }
                    putJsonObject("end") { put("date", end.plus(1, DateTimeUnit.DAY).toString()) }
                } else {
                    putJsonObject("start") {
                        put("dateTime", wallClock(start, source.startMinute))
                        put("timeZone", zone.id)
                    }
                    putJsonObject("end") {
                        put("dateTime", wallClock(end, source.endMinute ?: source.startMinute))
                        put("timeZone", zone.id)
                    }
                }
                rules(source, days, until, allDay, zone)?.let { put("recurrence", it) }
                putJsonObject("reminders") { put("useDefault", false) }
                putJsonObject("extendedProperties") { putJsonObject("private") { put("myroutinesId", source.id) } }
            }
        return EventCopy(googleId(source.id), body, hash("$calendarId|$body"))
    }

    private fun rules(
        source: CopySource,
        days: Set<DayOfWeek>,
        until: LocalDate?,
        allDay: Boolean,
        zone: TimeZone,
    ) = if (source.recurrence == "NONE") {
        null
    } else {
        buildJsonArray {
            val rule =
                buildList {
                    add("FREQ=${source.recurrence}")
                    if (source.interval > 1) add("INTERVAL=${source.interval}")
                    if (source.recurrence == "WEEKLY" && days.isNotEmpty()) {
                        add("BYDAY=" + days.sortedBy { it.ordinal }.joinToString(",") { it.name.take(2) })
                    }
                    if (until != null) add("UNTIL=" + untilValue(until, allDay, zone))
                    add("WKST=MO")
                }
            add(JsonPrimitive("RRULE:" + rule.joinToString(";")))
            val excluded =
                source.excludedDates
                    .split(',')
                    .filter { it.isNotBlank() }
                    .map(LocalDate::parse)
                    .sorted()
            if (excluded.isNotEmpty()) {
                val line =
                    if (allDay) {
                        "EXDATE;VALUE=DATE:" + excluded.joinToString(",") { it.compact() }
                    } else {
                        val time = minuteTime(source.startMinute)
                        "EXDATE;TZID=${zone.id}:" + excluded.joinToString(",") { "${it.compact()}T${time.compact()}" }
                    }
                add(JsonPrimitive(line))
            }
        }
    }

    /** All-day: the last date. Timed: the end of the last day in the event's zone, in UTC as RFC 5545 wants. */
    private fun untilValue(until: LocalDate, allDay: Boolean, zone: TimeZone): String {
        if (allDay) return until.compact()
        val last = LocalDateTime(until, LocalTime(23, 59, 59)).toInstant(zone).toLocalDateTime(TimeZone.UTC)
        return "${last.date.compact()}T${last.time.compact()}Z"
    }

    private fun wallClock(date: LocalDate, minute: Long?): String {
        val time = minuteTime(minute)
        return "${date}T${time.hour.twoDigits()}:${time.minute.twoDigits()}:00"
    }

    private fun Int.twoDigits(): String = toString().padStart(2, '0')

    private fun minuteTime(minute: Long?): LocalTime {
        val value = (minute ?: 0L).toInt()
        return LocalTime(value / MINUTES_PER_HOUR % 24, value % MINUTES_PER_HOUR)
    }

    private fun weekDays(bits: Long): Set<DayOfWeek> =
        DayOfWeek.entries.filterTo(mutableSetOf()) { bits and (1L shl it.ordinal) != 0L }

    private fun LocalDate.compact(): String = toString().replace("-", "")

    private fun LocalTime.compact(): String =
        hour.twoDigits() + minute.twoDigits() + second.twoDigits()

    /** FNV-1a 64: only compares what was sent with what would be sent now. */
    private fun hash(text: String): String {
        var value = -0x340d631b7bdddcdbL
        text.encodeToByteArray().forEach { byte ->
            value = value xor (byte.toLong() and 0xff)
            value *= 0x100000001b3L
        }
        return value.toULong().toString(16)
    }
}

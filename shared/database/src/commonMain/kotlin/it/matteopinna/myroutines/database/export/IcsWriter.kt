package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

private const val MINUTES_PER_HOUR = 60
private const val FOLD_BYTES = 74
private const val HOURS_PER_DAY = 24

/** The last second of a day, for a series that ends with it. */
private val DAY_END = LocalTime(hour = 23, minute = 59, second = 59)

/** The internal calendar as an iCalendar file (RFC 5545), for any other calendar app. */
internal object IcsWriter {
    fun build(events: TableData, now: Instant): ByteArray {
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//MyRoutines//IT")
        liveRows(events).forEach { lines += event(events.columns.zip(it).toMap(), stamp(now)) }
        lines += "END:VCALENDAR"
        return lines.joinToString("") { fold(it) + "\r\n" }.encodeToByteArray()
    }

    private fun event(row: Map<String, JsonPrimitive>, stamp: String): List<String> =
        buildList {
            add("BEGIN:VEVENT")
            add("UID:${row.text("id")}@myroutines")
            add("DTSTAMP:$stamp")
            add("SUMMARY:${escape(row.text("title").orEmpty())}")
            row.text("notes")?.takeIf { it.isNotEmpty() }?.let { add("DESCRIPTION:${escape(it)}") }
            row.text("location")?.takeIf { it.isNotEmpty() }?.let { add("LOCATION:${escape(it)}") }
            addAll(times(row))
            addAll(repetition(row))
            add("END:VEVENT")
        }

    /** All-day events end on the day after the last one, as the format wants. */
    private fun times(row: Map<String, JsonPrimitive>): List<String> {
        val start = LocalDate.parse(row.text("start_date")!!)
        val end = LocalDate.parse(row.text("end_date")!!)
        val from = row.text("start_minute")?.toInt()
        if (from == null) {
            val after = end.plus(1, DateTimeUnit.DAY)
            return listOf("DTSTART;VALUE=DATE:${compact(start)}", "DTEND;VALUE=DATE:${compact(after)}")
        }
        val zone = row.text("time_zone")
        val to = row.text("end_minute")?.toInt() ?: from
        return listOf(
            "DTSTART;TZID=$zone:${compact(start)}T${compact(time(from))}",
            "DTEND;TZID=$zone:${compact(end)}T${compact(time(to))}",
        )
    }

    private fun repetition(row: Map<String, JsonPrimitive>): List<String> {
        val frequency = row.text("recurrence")?.takeIf { it != "NONE" } ?: return emptyList()
        val from = row.text("start_minute")?.toInt()
        val interval = row.text("repeat_interval")?.toInt() ?: 1
        val days = row.text("repeat_days")?.toInt() ?: 0
        val rule =
            buildList {
                add("FREQ=$frequency")
                if (interval > 1) add("INTERVAL=$interval")
                if (frequency == "WEEKLY" && days != 0) {
                    val names = DayOfWeek.entries.filter { days and (1 shl it.ordinal) != 0 }
                    add("BYDAY=" + names.joinToString(",") { it.name.take(2) })
                }
                row.text("repeat_until")?.let { add("UNTIL=" + until(LocalDate.parse(it), from, row)) }
                add("WKST=MO")
            }
        val excluded =
            row
                .text("excluded_dates")
                .orEmpty()
                .split(',')
                .filter { it.isNotBlank() }
                .map(LocalDate::parse)
                .sorted()
        val exceptions =
            when {
                excluded.isEmpty() -> {
                    null
                }

                from == null -> {
                    "EXDATE;VALUE=DATE:" + excluded.joinToString(",") { compact(it) }
                }

                else -> {
                    "EXDATE;TZID=${row.text("time_zone")}:" +
                        excluded.joinToString(",") { "${compact(it)}T${compact(time(from))}" }
                }
            }
        return listOfNotNull("RRULE:" + rule.joinToString(";"), exceptions)
    }

    /** All-day: the last date. Timed: the end of that day in the event's zone, written in UTC. */
    private fun until(date: LocalDate, startMinute: Int?, row: Map<String, JsonPrimitive>): String {
        if (startMinute == null) return compact(date)
        val zone = runCatching { TimeZone.of(row.text("time_zone")!!) }.getOrDefault(TimeZone.UTC)
        return stamp(date.atTime(DAY_END).toInstant(zone))
    }

    private fun stamp(instant: Instant): String {
        val utc = instant.toLocalDateTime(TimeZone.UTC)
        return "${compact(utc.date)}T${compact(utc.time)}Z"
    }

    private fun time(minute: Int) = LocalTime(minute / MINUTES_PER_HOUR % HOURS_PER_DAY, minute % MINUTES_PER_HOUR)

    private fun compact(date: LocalDate): String = date.toString().replace("-", "")

    private fun compact(time: LocalTime): String =
        listOf(time.hour, time.minute, time.second).joinToString("") { it.toString().padStart(2, '0') }

    private fun Map<String, JsonPrimitive>.text(column: String): String? =
        this[column]?.takeIf { it !is JsonNull }?.content

    private fun escape(text: String): String =
        text
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace("\r", "\\n")

    /** Long lines continue on the next one after a space, without splitting a character. */
    private fun fold(line: String): String {
        val out = StringBuilder()
        var used = 0
        var index = 0
        while (index < line.length) {
            val width = if (line[index].isHighSurrogate() && index + 1 < line.length) 2 else 1
            val piece = line.substring(index, index + width)
            val size = piece.encodeToByteArray().size
            if (used + size > FOLD_BYTES) {
                out.append("\r\n ")
                used = 1
            }
            out.append(piece)
            used += size
            index += width
        }
        return out.toString()
    }
}

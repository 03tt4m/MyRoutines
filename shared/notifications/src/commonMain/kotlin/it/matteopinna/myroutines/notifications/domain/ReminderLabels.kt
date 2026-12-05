package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.shortDateLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Spoken Italian for reminders: "10 minuti prima", "il giorno prima alle 9:00". */
object ReminderLabels {
    fun clock(time: LocalTime): String = "${time.hour}:${time.minute.toString().padStart(2, '0')}"

    fun clock(minute: Int): String = clock(timeOfDay(minute))

    /** [timed] tells whether the anchor has a time of day; otherwise the offset is in whole days. */
    fun describe(spec: ReminderSpec, timed: Boolean, defaultMinute: Int): String {
        if (!timed) {
            val days = spec.offsetMinutes / MINUTES_PER_DAY
            val at = clock(spec.atMinute ?: defaultMinute)
            val day =
                when (days) {
                    0 -> "Il giorno stesso"
                    1 -> "Il giorno prima"
                    7 -> "Una settimana prima"
                    else -> "$days giorni prima"
                }
            return "$day alle $at"
        }
        return if (spec.offsetMinutes == 0) "All'inizio" else "${duration(spec.offsetMinutes)} prima"
    }

    /** "10 minuti", "1 ora e 30 minuti", "2 giorni". */
    fun duration(minutes: Int): String {
        val days = minutes / MINUTES_PER_DAY
        val hours = minutes % MINUTES_PER_DAY / 60
        val rest = minutes % 60
        val parts =
            listOfNotNull(
                days.takeIf { it > 0 }?.let { if (it == 1) "1 giorno" else "$it giorni" },
                hours.takeIf { it > 0 }?.let { if (it == 1) "1 ora" else "$it ore" },
                rest.takeIf { it > 0 }?.let { if (it == 1) "1 minuto" else "$it minuti" },
            )
        return when (parts.size) {
            0 -> "0 minuti"
            1 -> parts[0]
            else -> parts.dropLast(1).joinToString(", ") + " e " + parts.last()
        }
    }

    fun anchorLabel(anchor: ReminderAnchor): String =
        when (anchor) {
            ReminderAnchor.DUE -> "Scadenza"
            ReminderAnchor.PLANNED -> "Giorno pianificato"
            ReminderAnchor.START -> "Inizio"
        }

    /** The text under the title of a delivered reminder. */
    fun body(type: ReminderTargetType, occurrence: AnchorOccurrence, today: LocalDate): String {
        val day = shortDateLabel(occurrence.date, today)
        val time = occurrence.time?.let(::clock)
        return when (type) {
            ReminderTargetType.TASK -> {
                if (occurrence.anchor == ReminderAnchor.DUE) "Scade $day" else "In programma $day"
            }

            ReminderTargetType.EVENT -> {
                if (time == null) "Tutto il giorno, $day" else "Inizia alle $time, $day"
            }

            ReminderTargetType.ROUTINE -> {
                if (time == null) "Routine di $day" else "Routine alle $time, $day"
            }
        }
    }

    /** "1 attività in ritardo", "4 attività in ritardo". */
    fun overdueTitle(count: Int): String = "$count attività in ritardo"

    /** Date shown beneath an individual overdue task notification. */
    fun overdueTaskBody(
        task: OverdueTask,
        today: LocalDate,
    ): String = "In ritardo dal ${shortDateLabel(task.dueDate, today)}"

    /** The first titles, then how many more: "Bolletta, Mail a Luca e altre 2". */
    fun overdueBody(titles: List<String>): String {
        val shown = titles.take(OVERDUE_SHOWN).joinToString(", ")
        val rest = titles.size - OVERDUE_SHOWN
        return when {
            rest <= 0 -> shown
            rest == 1 -> "$shown e un'altra"
            else -> "$shown e altre $rest"
        }
    }

    private const val OVERDUE_SHOWN = 3
}

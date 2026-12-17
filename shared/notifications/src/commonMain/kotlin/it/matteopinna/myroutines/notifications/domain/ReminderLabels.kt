package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.shortDateLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Spoken text for reminders, in the app's language: "10 minuti prima", "il giorno prima alle 9:00". */
object ReminderLabels {
    private val language get() = AppLanguage.current()

    fun clock(time: LocalTime): String = "${time.hour}:${time.minute.toString().padStart(2, '0')}"

    fun clock(minute: Int): String = clock(timeOfDay(minute))

    /** [timed] tells whether the anchor has a time of day; otherwise the offset is in whole days. */
    fun describe(spec: ReminderSpec, timed: Boolean, defaultMinute: Int): String {
        if (!timed) {
            val at = clock(spec.atMinute ?: defaultMinute)
            return "${day(spec)} ${language.pick("alle", "at", "a las")} $at"
        }
        if (spec.offsetMinutes == 0) return language.pick("All'inizio", "At the start", "Al empezar")
        return "${duration(spec.offsetMinutes)} ${language.pick("prima", "before", "antes")}"
    }

    /** Which day a reminder without a time of day rings, without the hour. */
    fun day(spec: ReminderSpec): String =
        when (val days = spec.offsetMinutes / MINUTES_PER_DAY) {
            0 -> language.pick("Il giorno stesso", "On the day", "El mismo día")
            1 -> language.pick("Il giorno prima", "The day before", "El día anterior")
            DAYS_PER_WEEK -> language.pick("Una settimana prima", "A week before", "Una semana antes")
            else -> language.pick("$days giorni prima", "$days days before", "$days días antes")
        }

    /** "10 minuti", "1 ora e 30 minuti", "2 giorni". */
    fun duration(minutes: Int): String {
        val days = minutes / MINUTES_PER_DAY
        val hours = minutes % MINUTES_PER_DAY / MINUTES_PER_HOUR
        val rest = minutes % MINUTES_PER_HOUR
        val parts =
            listOfNotNull(
                days.takeIf { it > 0 }?.let(::days),
                hours.takeIf { it > 0 }?.let(::hours),
                rest.takeIf { it > 0 }?.let(::minutes),
            )
        return when (parts.size) {
            0 -> minutes(0)
            1 -> parts[0]
            else -> parts.dropLast(1).joinToString(", ") + " ${language.pick("e", "and", "y")} " + parts.last()
        }
    }

    private fun days(count: Int): String =
        if (count == 1) {
            language.pick("1 giorno", "1 day", "1 día")
        } else {
            language.pick("$count giorni", "$count days", "$count días")
        }

    private fun hours(count: Int): String =
        if (count == 1) {
            language.pick("1 ora", "1 hour", "1 hora")
        } else {
            language.pick("$count ore", "$count hours", "$count horas")
        }

    private fun minutes(count: Int): String =
        if (count == 1) {
            language.pick("1 minuto", "1 minute", "1 minuto")
        } else {
            language.pick("$count minuti", "$count minutes", "$count minutos")
        }

    fun anchorLabel(anchor: ReminderAnchor): String =
        when (anchor) {
            ReminderAnchor.DUE -> language.pick("Scadenza", "Due date", "Vencimiento")
            ReminderAnchor.PLANNED -> language.pick("Giorno pianificato", "Planned day", "Día planificado")
            ReminderAnchor.START -> language.pick("Inizio", "Start", "Inicio")
        }

    /** The text under the title of a delivered reminder. */
    fun body(type: ReminderTargetType, occurrence: AnchorOccurrence, today: LocalDate): String {
        val day = shortDateLabel(occurrence.date, today)
        val time = occurrence.time?.let(::clock)
        return when (type) {
            ReminderTargetType.TASK -> {
                val body = taskBody(occurrence.anchor, day)
                if (time == null) body else body + language.pick(" alle $time", " at $time", " a las $time")
            }

            ReminderTargetType.EVENT -> {
                if (time == null) {
                    language.pick("Tutto il giorno, $day", "All day, $day", "Todo el día, $day")
                } else {
                    language.pick("Inizia alle $time, $day", "Starts at $time, $day", "Empieza a las $time, $day")
                }
            }

            ReminderTargetType.ROUTINE -> {
                if (time == null) {
                    language.pick("Routine di $day", "Routine for $day", "Rutina de $day")
                } else {
                    language.pick("Routine alle $time, $day", "Routine at $time, $day", "Rutina a las $time, $day")
                }
            }
        }
    }

    private fun taskBody(anchor: ReminderAnchor, day: String): String =
        if (anchor == ReminderAnchor.DUE) {
            language.pick("Scade $day", "Due $day", "Vence $day")
        } else {
            language.pick("In programma $day", "Planned for $day", "Prevista para $day")
        }

    /** "1 attività in ritardo", "4 attività in ritardo". */
    fun overdueTitle(count: Int): String =
        language.pick(
            "$count attività in ritardo",
            if (count == 1) "1 overdue task" else "$count overdue tasks",
            if (count == 1) "1 tarea atrasada" else "$count tareas atrasadas",
        )

    /** Date shown beneath an individual overdue task notification. */
    fun overdueTaskBody(
        task: OverdueTask,
        today: LocalDate,
    ): String {
        val day = shortDateLabel(task.dueDate, today)
        return language.pick("In ritardo dal $day", "Overdue since $day", "Atrasada desde $day")
    }

    /** The first titles, then how many more: "Bolletta, Mail a Luca e altre 2". */
    fun overdueBody(titles: List<String>): String {
        val shown = titles.take(OVERDUE_SHOWN).joinToString(", ")
        val rest = titles.size - OVERDUE_SHOWN
        return when {
            rest <= 0 -> shown
            rest == 1 -> shown + language.pick(" e un'altra", " and one more", " y una más")
            else -> shown + language.pick(" e altre $rest", " and $rest more", " y $rest más")
        }
    }

    private const val OVERDUE_SHOWN = 3
    private const val DAYS_PER_WEEK = 7
    private const val MINUTES_PER_HOUR = 60
}

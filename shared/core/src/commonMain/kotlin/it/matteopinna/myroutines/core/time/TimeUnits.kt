package it.matteopinna.myroutines.core.time

import kotlinx.datetime.LocalTime

/** Millisecondi in un minuto. */
const val MS_PER_MINUTE = 60_000L

/** Minutes in an hour. */
const val MINUTES_PER_HOUR = 60

/** Hours in a day. */
const val HOURS_PER_DAY = 24

/** Days in a week. */
const val DAYS_PER_WEEK = 7

/** Minuti in un giorno (24 ore per 60 minuti). */
const val MINUTES_PER_DAY = 24 * 60

/** Minuti dall'inizio del giorno fino a questo orario. */
fun LocalTime.minuteOfDay(): Int = hour * MINUTES_PER_HOUR + minute

/** The time of day [minute] minutes after midnight; a value out of range (a corrupt or foreign row) is brought into the day. */
fun timeOfMinute(minute: Int): LocalTime {
    val inDay = minute.coerceIn(0, MINUTES_PER_DAY - 1)
    return LocalTime(inDay / MINUTES_PER_HOUR, inDay % MINUTES_PER_HOUR)
}

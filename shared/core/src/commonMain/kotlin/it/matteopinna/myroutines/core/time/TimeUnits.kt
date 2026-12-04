package it.matteopinna.myroutines.core.time

import kotlinx.datetime.LocalTime

/** Millisecondi in un minuto. */
const val MS_PER_MINUTE = 60_000L

/** Minuti in un giorno (24 ore per 60 minuti). */
const val MINUTES_PER_DAY = 24 * 60

/** Minuti dall'inizio del giorno fino a questo orario. */
fun LocalTime.minuteOfDay(): Int = hour * 60 + minute

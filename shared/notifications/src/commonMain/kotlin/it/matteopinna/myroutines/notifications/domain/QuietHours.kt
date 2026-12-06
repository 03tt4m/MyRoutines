package it.matteopinna.myroutines.notifications.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime

fun List<QuietPeriod>.covers(time: LocalDateTime): Boolean = any { it.covers(time) }

/** Storage bitmask: Monday = 1 ... Sunday = 64, as in routines and events. */
fun Set<DayOfWeek>.toBits(): Long = sumOf { 1L shl it.ordinal }

fun daysFromBits(bits: Long): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) {
        bits and (1L shl it.ordinal) !=
            0L
    }

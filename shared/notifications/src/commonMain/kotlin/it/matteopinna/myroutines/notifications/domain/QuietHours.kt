package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.time.minuteOfDay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus

/**
 * A range of quiet hours on some days. [endMinute] before [startMinute] crosses midnight, and the
 * night belongs to the day it starts: "Friday 23:00-7:00" covers Saturday 6:00. Equal ends mean the
 * whole day.
 */
data class QuietPeriod(
    val id: String,
    val startMinute: Int,
    val endMinute: Int,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val enabled: Boolean = true,
) {
    val crossesMidnight: Boolean get() = endMinute < startMinute

    fun covers(time: LocalDateTime): Boolean {
        if (!enabled) return false
        val minute = time.time.minuteOfDay()
        val today = time.date.dayOfWeek
        val yesterday = time.date.minus(1, DateTimeUnit.DAY).dayOfWeek
        return when {
            startMinute == endMinute -> today in days
            !crossesMidnight -> today in days && minute >= startMinute && minute < endMinute
            else -> (today in days && minute >= startMinute) || (yesterday in days && minute < endMinute)
        }
    }
}

fun List<QuietPeriod>.covers(time: LocalDateTime): Boolean = any { it.covers(time) }

/** Storage bitmask: Monday = 1 ... Sunday = 64, as in routines and events. */
fun Set<DayOfWeek>.toBits(): Long = sumOf { 1L shl it.ordinal }

fun daysFromBits(bits: Long): Set<DayOfWeek> =
    DayOfWeek.entries.filterTo(mutableSetOf()) {
        bits and (1L shl it.ordinal) !=
            0L
    }

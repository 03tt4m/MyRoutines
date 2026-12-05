package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

/** Weekday bitmask as stored: Monday = 1 ... Sunday = 64, like routine.days. */
fun Set<DayOfWeek>.toMask(): Long = fold(0L) { mask, day -> mask or (1L shl (day.isoDayNumber - 1)) }

fun daysFromMask(mask: Long): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1L shl (it.isoDayNumber - 1)) != 0L }.toSet()

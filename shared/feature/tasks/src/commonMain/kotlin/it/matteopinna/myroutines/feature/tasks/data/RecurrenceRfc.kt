package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/** The last day every month has: later ones fall back to the last day of a shorter month. */
private const val SHORTEST_MONTH = 28
private const val LAST_WEEK = 5

/** The rule as RFC 5545 writes it, without its end, giving the same dates as [RecurrenceRule.nextAfter]. */
internal fun RecurrenceRule.toRfc(start: LocalDate): String =
    buildList {
        add("FREQ=${frequency.name}")
        if (interval > 1) add("INTERVAL=$interval")
        when (frequency) {
            RepeatFrequency.DAILY -> {
                Unit
            }

            RepeatFrequency.WEEKLY -> {
                add("BYDAY=" + effectiveDays(start).sortedBy { it.ordinal }.joinToString(",") { it.code() })
                add("WKST=MO")
            }

            RepeatFrequency.MONTHLY -> {
                addAll(monthly(start))
            }

            RepeatFrequency.YEARLY -> {
                add("BYMONTH=${start.month.number}")
                addAll(onDay(start.day))
            }
        }
    }.joinToString(";")

private fun RecurrenceRule.monthly(start: LocalDate): List<String> =
    when (monthlyBy) {
        MonthlyBy.DAY -> {
            onDay(start.day)
        }

        MonthlyBy.LAST_WEEKDAY -> {
            listOf("BYDAY=-1${start.dayOfWeek.code()}")
        }

        MonthlyBy.WEEKDAY -> {
            // A month without a fifth one uses its last.
            val week = RecurrenceRule.weekOfMonth(start).takeIf { it < LAST_WEEK } ?: -1
            listOf("BYDAY=$week${start.dayOfWeek.code()}")
        }
    }

private fun onDay(day: Int): List<String> =
    if (day <= SHORTEST_MONTH) {
        listOf("BYMONTHDAY=$day")
    } else {
        listOf("BYMONTHDAY=" + (SHORTEST_MONTH..day).joinToString(","), "BYSETPOS=-1")
    }

private fun DayOfWeek.code(): String = name.take(2)

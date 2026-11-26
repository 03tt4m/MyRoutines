package it.matteopinna.myroutines.feature.tasks.presentation.common

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val SHORT_MONTHS = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")

/** "oggi", "domani", "ieri", otherwise "3 dic" (or "3 dic 2027" outside the current year). */
fun shortDateLabel(date: LocalDate, today: LocalDate): String =
    when (date) {
        today -> {
            "oggi"
        }

        today.plus(DatePeriod(days = 1)) -> {
            "domani"
        }

        today.minus(DatePeriod(days = 1)) -> {
            "ieri"
        }

        else -> {
            buildString {
                append(date.day)
                append(' ')
                append(SHORT_MONTHS[date.month.ordinal])
                if (date.year != today.year) append(" ${date.year}")
            }
        }
    }

fun Clock.today(timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDate = now().toLocalDateTime(timeZone).date

fun Instant.localDate(timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDate = toLocalDateTime(timeZone).date

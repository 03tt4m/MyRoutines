package it.matteopinna.myroutines.core.time

import it.matteopinna.myroutines.core.i18n.AppLanguage
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val SHORT_MONTHS =
    mapOf(
        AppLanguage.ITALIAN to "gen feb mar apr mag giu lug ago set ott nov dic".split(' '),
        AppLanguage.ENGLISH to "Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(' '),
        AppLanguage.SPANISH to "ene feb mar abr may jun jul ago sept oct nov dic".split(' '),
    )

private val MONTHS =
    mapOf(
        AppLanguage.ITALIAN to
            "gennaio febbraio marzo aprile maggio giugno luglio agosto settembre ottobre novembre dicembre"
                .split(' '),
        AppLanguage.ENGLISH to
            "January February March April May June July August September October November December".split(' '),
        AppLanguage.SPANISH to
            "enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre".split(' '),
    )

/** "dicembre 2026", the heading of a month. */
fun monthLabel(date: LocalDate, language: AppLanguage = AppLanguage.current()): String =
    "${MONTHS.getValue(language)[date.month.ordinal]} ${date.year}"

/** "oggi", "domani", "ieri", otherwise "3 dic" (or "3 dic 2027" outside the current year), in the app's language. */
fun shortDateLabel(date: LocalDate, today: LocalDate, language: AppLanguage = AppLanguage.current()): String =
    when (date) {
        today -> {
            language.pick("oggi", "today", "hoy")
        }

        today.plus(DatePeriod(days = 1)) -> {
            language.pick("domani", "tomorrow", "mañana")
        }

        today.minus(DatePeriod(days = 1)) -> {
            language.pick("ieri", "yesterday", "ayer")
        }

        else -> {
            buildString {
                append(date.day)
                append(' ')
                append(SHORT_MONTHS.getValue(language)[date.month.ordinal])
                if (date.year != today.year) append(" ${date.year}")
            }
        }
    }

fun Clock.today(timeZone: TimeZone): LocalDate = now().toLocalDateTime(timeZone).date

fun Instant.localDate(timeZone: TimeZone): LocalDate = toLocalDateTime(timeZone).date

/** "oggi, 09:05" or "3 dic, 18:30": when a change in a history happened. */
fun historyStamp(
    at: Instant,
    zone: TimeZone,
    today: LocalDate,
    language: AppLanguage = AppLanguage.current(),
): String {
    val local = at.toLocalDateTime(zone)
    val time = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    return "${shortDateLabel(local.date, today, language)}, $time"
}

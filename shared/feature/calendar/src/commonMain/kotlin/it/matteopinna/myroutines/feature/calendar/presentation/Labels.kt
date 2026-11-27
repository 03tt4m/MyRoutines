package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.layer_activity
import it.matteopinna.myroutines.feature.calendar.resources.layer_blocks
import it.matteopinna.myroutines.feature.calendar.resources.layer_events
import it.matteopinna.myroutines.feature.calendar.resources.layer_routines
import it.matteopinna.myroutines.feature.calendar.resources.layer_tasks
import it.matteopinna.myroutines.feature.calendar.resources.repeat_daily
import it.matteopinna.myroutines.feature.calendar.resources.repeat_monthly
import it.matteopinna.myroutines.feature.calendar.resources.repeat_none
import it.matteopinna.myroutines.feature.calendar.resources.repeat_weekly
import it.matteopinna.myroutines.feature.calendar.resources.repeat_yearly
import it.matteopinna.myroutines.feature.calendar.resources.type_activity
import it.matteopinna.myroutines.feature.calendar.resources.type_block
import it.matteopinna.myroutines.feature.calendar.resources.type_buffer
import it.matteopinna.myroutines.feature.calendar.resources.type_deadline
import it.matteopinna.myroutines.feature.calendar.resources.type_event
import it.matteopinna.myroutines.feature.calendar.resources.type_google
import it.matteopinna.myroutines.feature.calendar.resources.type_google_free
import it.matteopinna.myroutines.feature.calendar.resources.type_hard_deadline
import it.matteopinna.myroutines.feature.calendar.resources.type_planned
import it.matteopinna.myroutines.feature.calendar.resources.type_routine
import it.matteopinna.myroutines.feature.calendar.resources.type_travel
import it.matteopinna.myroutines.feature.calendar.resources.view_agenda
import it.matteopinna.myroutines.feature.calendar.resources.view_day
import it.matteopinna.myroutines.feature.calendar.resources.view_month
import it.matteopinna.myroutines.feature.calendar.resources.view_three_days
import it.matteopinna.myroutines.feature.calendar.resources.view_week
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.StringResource

private val MONTHS =
    listOf(
        "gennaio",
        "febbraio",
        "marzo",
        "aprile",
        "maggio",
        "giugno",
        "luglio",
        "agosto",
        "settembre",
        "ottobre",
        "novembre",
        "dicembre",
    )
private val SHORT_MONTHS = listOf("gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic")
private val WEEKDAYS = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
private val SHORT_WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

internal fun DayOfWeek.shortName(): String = SHORT_WEEKDAYS[ordinal]

internal fun LocalDate.monthName(): String = MONTHS[month.ordinal]

/** "giovedì 26 novembre", with the year only when it is not the current one. */
internal fun LocalDate.longLabel(today: LocalDate): String =
    buildString {
        append(WEEKDAYS[dayOfWeek.ordinal])
        append(' ')
        append(day)
        append(' ')
        append(MONTHS[month.ordinal])
        if (year != today.year) append(" $year")
    }

/** The visible period: "26 novembre 2026", "23 – 29 novembre 2026", "30 nov – 6 dic 2026", "novembre 2026". */
internal fun periodLabel(view: CalendarView, from: LocalDate, to: LocalDate, anchor: LocalDate): String =
    when (view) {
        CalendarView.DAY -> {
            "${WEEKDAYS[from.dayOfWeek.ordinal]} ${from.day} ${from.monthName()} ${from.year}"
        }

        CalendarView.MONTH -> {
            "${anchor.monthName()} ${anchor.year}"
        }

        else -> {
            when {
                from.year != to.year -> {
                    "${from.day} ${SHORT_MONTHS[from.month.ordinal]} ${from.year} – " +
                        "${to.day} ${SHORT_MONTHS[to.month.ordinal]} ${to.year}"
                }

                from.month != to.month -> {
                    "${from.day} ${SHORT_MONTHS[from.month.ordinal]} – ${to.day} ${SHORT_MONTHS[to.month.ordinal]} ${to.year}"
                }

                else -> {
                    "${from.day} – ${to.day} ${to.monthName()} ${to.year}"
                }
            }
        }
    }

internal fun timeText(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

/** "09:00 – 10:30"; a part on another day gets its date, "23:00 – 01:00 (27 nov)". */
internal fun timeRange(start: LocalDateTime, end: LocalDateTime): String {
    val endText =
        if (end.date == start.date ||
            (end.date == start.date.plus(1, DateTimeUnit.DAY) && end.time == LocalTime(0, 0))
        ) {
            timeText(end.time)
        } else {
            "${timeText(end.time)} (${end.date.day} ${SHORT_MONTHS[end.date.month.ordinal]})"
        }
    return "${timeText(start.time)} – $endText"
}

internal fun CalendarView.label(): StringResource =
    when (this) {
        CalendarView.DAY -> Res.string.view_day
        CalendarView.THREE_DAYS -> Res.string.view_three_days
        CalendarView.WEEK -> Res.string.view_week
        CalendarView.MONTH -> Res.string.view_month
        CalendarView.AGENDA -> Res.string.view_agenda
    }

internal fun CalendarLayer.label(): StringResource =
    when (this) {
        CalendarLayer.EVENTS -> Res.string.layer_events
        CalendarLayer.BLOCKS -> Res.string.layer_blocks
        CalendarLayer.TASKS -> Res.string.layer_tasks
        CalendarLayer.ROUTINES -> Res.string.layer_routines
        CalendarLayer.ACTIVITY -> Res.string.layer_activity
    }

internal fun EventKind.label(): StringResource =
    when (this) {
        EventKind.EVENT -> Res.string.type_event
        EventKind.BLOCK -> Res.string.type_block
        EventKind.BUFFER -> Res.string.type_buffer
        EventKind.TRAVEL -> Res.string.type_travel
    }

internal fun Frequency.label(): StringResource =
    when (this) {
        Frequency.NONE -> Res.string.repeat_none
        Frequency.DAILY -> Res.string.repeat_daily
        Frequency.WEEKLY -> Res.string.repeat_weekly
        Frequency.MONTHLY -> Res.string.repeat_monthly
        Frequency.YEARLY -> Res.string.repeat_yearly
    }

internal fun CalendarItem.typeLabel(): StringResource =
    when (type) {
        ItemType.EVENT -> Res.string.type_event
        ItemType.BLOCK -> Res.string.type_block
        ItemType.BUFFER -> Res.string.type_buffer
        ItemType.TRAVEL -> Res.string.type_travel
        ItemType.DEADLINE -> if (hardDeadline) Res.string.type_hard_deadline else Res.string.type_deadline
        ItemType.PLANNED_TASK -> Res.string.type_planned
        ItemType.ROUTINE -> Res.string.type_routine
        ItemType.ACTIVITY -> Res.string.type_activity
        ItemType.GOOGLE -> Res.string.type_google
        ItemType.GOOGLE_FREE -> Res.string.type_google_free
    }

internal data class ItemColors(
    val container: Color,
    val content: Color,
)

/** Each kind of item keeps its own look, so an event, a deadline and what was actually done never get confused. */
@Composable
internal fun CalendarItem.colors(): ItemColors {
    val scheme = MaterialTheme.colorScheme
    val semantic = AppTheme.semanticColors
    val base =
        when (type) {
            ItemType.EVENT -> {
                val color = labelColor(color ?: 0)
                ItemColors(color, if (color.luminance() > 0.5f) Color.Black else Color.White)
            }

            ItemType.BLOCK -> {
                ItemColors(scheme.primaryContainer, scheme.onPrimaryContainer)
            }

            ItemType.BUFFER, ItemType.TRAVEL -> {
                ItemColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
            }

            ItemType.DEADLINE -> {
                val tone = if (hardDeadline) semantic.negative else semantic.warning
                ItemColors(tone.copy(alpha = 0.2f), scheme.onSurface)
            }

            ItemType.PLANNED_TASK -> {
                ItemColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
            }

            ItemType.ROUTINE -> {
                ItemColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
            }

            ItemType.ACTIVITY -> {
                ItemColors(semantic.positive.copy(alpha = 0.22f), scheme.onSurface)
            }

            ItemType.GOOGLE -> {
                val color = googleColor()
                ItemColors(color, if (color.luminance() > 0.5f) Color.Black else Color.White)
            }

            ItemType.GOOGLE_FREE -> {
                // Free time stays readable but light: it does not take time away from anything.
                ItemColors(googleColor().copy(alpha = 0.25f), scheme.onSurface)
            }
        }
    return if (done && type != ItemType.ACTIVITY) {
        base.copy(
            container = base.container.copy(alpha = base.container.alpha * 0.5f),
            content = base.content.copy(alpha = 0.7f),
        )
    } else {
        base
    }
}

/** The colour that marks the item in lists and month cells. */
@Composable
internal fun CalendarItem.markColor(): Color =
    when (type) {
        ItemType.EVENT -> labelColor(color ?: 0)
        ItemType.DEADLINE -> if (hardDeadline) AppTheme.semanticColors.negative else AppTheme.semanticColors.warning
        ItemType.ACTIVITY -> AppTheme.semanticColors.positive
        ItemType.BLOCK -> MaterialTheme.colorScheme.primary
        ItemType.ROUTINE -> MaterialTheme.colorScheme.tertiary
        ItemType.PLANNED_TASK -> MaterialTheme.colorScheme.secondary
        ItemType.BUFFER, ItemType.TRAVEL -> MaterialTheme.colorScheme.outline
        ItemType.GOOGLE, ItemType.GOOGLE_FREE -> googleColor()
    }

/** Google calendars bring their own colour (ARGB); without one they take the theme's primary. */
@Composable
private fun CalendarItem.googleColor(): Color {
    val argb = color ?: 0
    return if (argb == 0) MaterialTheme.colorScheme.primary else Color(argb)
}

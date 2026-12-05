package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.withAllDay
import it.matteopinna.myroutines.feature.calendar.domain.withSeriesStart
import it.matteopinna.myroutines.feature.calendar.domain.withStart
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

fun GoogleEventEditorViewModel.setAllDay(allDay: Boolean) = update { it.withAllDay(allDay) }

fun GoogleEventEditorViewModel.setStart(date: LocalDate, time: LocalTime?) = update { it.withStart(date, time) }

/** Moving the selected occurrence moves the whole series by the same number of days. */
fun GoogleEventEditorViewModel.setSeriesStart(
    date: LocalDate,
    time: LocalTime?,
) = update { it.withSeriesStart(date, time) }

fun GoogleEventEditorViewModel.setEnd(date: LocalDate, time: LocalTime?) =
    update {
        it.copy(
            endDate = date,
            endTime =
                time ?: it.endTime,
        )
    }

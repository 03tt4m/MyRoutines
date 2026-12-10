package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelPalette
import it.matteopinna.myroutines.core.calendar.CalendarLabelWriter
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.data.GoogleLabels
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** A calendar whose labels the user can change, with what is on screen. */
internal data class CalendarLabelsRow(
    val calendarId: String,
    val title: String,
    val labels: List<CalendarLabel>,
    /** Changed here and not yet on Google. */
    val changed: Boolean,
    val failed: Boolean,
)

/** The labels of the account's own calendars: edited here, saved to Google one calendar at a time. */
internal class CalendarLabelsViewModel(
    stored: GoogleLabels,
    database: MyRoutinesDatabase,
    private val writer: CalendarLabelWriter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val drafts = MutableStateFlow(emptyMap<String, List<CalendarLabel>>())
    private val failures = MutableStateFlow(emptySet<String>())

    val calendars: StateFlow<List<CalendarLabelsRow>> =
        combine(
            database.googleCalendarQueries
                .selectCalendars()
                .asFlow()
                .mapToList(dispatchers.io),
            stored.observe(),
            drafts,
            failures,
        ) { calendars, labels, edited, failed ->
            // Only the owner of a calendar may change its labels.
            calendars.filter { it.selected == 1L && it.access_role == "owner" }.map {
                val draft = edited[it.id]
                CalendarLabelsRow(
                    it.id,
                    it.title,
                    draft ?: labels[it.id].orEmpty(),
                    draft != null,
                    it.id in failed,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun add(calendarId: String) =
        edit(calendarId) { labels ->
            val color = CalendarLabelPalette.colors[labels.size % CalendarLabelPalette.colors.size]
            if (labels.size >= CalendarLabel.MAX_PER_CALENDAR) labels else labels + CalendarLabel("", "", color)
        }

    fun change(calendarId: String, index: Int, label: CalendarLabel) =
        edit(calendarId) { labels -> labels.mapIndexed { at, old -> if (at == index) label else old } }

    fun remove(calendarId: String, index: Int) =
        edit(calendarId) { labels -> labels.filterIndexed { at, _ -> at != index } }

    fun save(calendarId: String) {
        val labels = drafts.value[calendarId] ?: return
        viewModelScope.launch {
            failures.update { it - calendarId }
            when (writer.save(calendarId, labels)) {
                is Outcome.Success -> drafts.update { it - calendarId }
                is Outcome.Failure -> failures.update { it + calendarId }
            }
        }
    }

    private fun edit(calendarId: String, transform: (List<CalendarLabel>) -> List<CalendarLabel>) {
        val shown = calendars.value.firstOrNull { it.calendarId == calendarId } ?: return
        drafts.update { it + (calendarId to transform(it[calendarId] ?: shown.labels)) }
    }
}

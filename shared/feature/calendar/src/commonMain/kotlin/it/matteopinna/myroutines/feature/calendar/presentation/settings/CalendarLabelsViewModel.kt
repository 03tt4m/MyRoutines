package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.calendar.CalendarLabel
import it.matteopinna.myroutines.core.calendar.CalendarLabelWriter
import it.matteopinna.myroutines.core.calendar.ProjectLabels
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
    val failed: Boolean,
    /** Google's id of the calendar, the one project labels are kept by. */
    val googleId: String = "",
    /** Label id of each project that has one in this calendar. */
    val projectLabels: Map<String, String> = emptyMap(),
    val projects: List<LabelProject> = emptyList(),
) {
    fun projectsOf(label: CalendarLabel): List<LabelProject> =
        projects.filter { label.id.isNotBlank() && projectLabels[it.id] == label.id }
}

internal data class LabelProject(
    val id: String,
    val name: String,
)

/** The labels of the account's own calendars: each change goes to Google at once; a failed one stays here. */
internal class CalendarLabelsViewModel(
    stored: GoogleLabels,
    database: MyRoutinesDatabase,
    private val writer: CalendarLabelWriter,
    private val assigned: ProjectLabels,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val drafts = MutableStateFlow(emptyMap<String, List<CalendarLabel>>())
    private val failures = MutableStateFlow(emptySet<String>())

    private val projects =
        combine(
            database.googleCopyQueries
                .selectCopyRuleProjects()
                .asFlow()
                .mapToList(dispatchers.io),
            assigned.observe(),
        ) { rows, labels -> rows.map { LabelProject(it.id, it.name) } to labels }

    val calendars: StateFlow<List<CalendarLabelsRow>> =
        combine(
            database.googleCalendarQueries
                .selectCalendars()
                .asFlow()
                .mapToList(dispatchers.io),
            stored.observe(),
            drafts,
            combine(failures, projects) { failed, choices -> failed to choices },
        ) { calendars, labels, edited, (failed, choices) ->
            // Only the owner of a calendar may change its labels.
            calendars.filter { it.selected == 1L && it.access_role == "owner" }.map {
                val draft = edited[it.id]
                CalendarLabelsRow(
                    it.id,
                    it.title,
                    draft ?: labels[it.id].orEmpty(),
                    it.id in failed,
                    it.google_id,
                    choices.second
                        .filter { choice -> choice.calendarId == it.google_id }
                        .associate { choice -> choice.projectId to choice.labelId },
                    choices.first,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Adds a label ([index] null) or replaces one, and writes the calendar to Google. */
    fun put(calendarId: String, index: Int?, label: CalendarLabel) {
        edit(calendarId) { labels ->
            if (index == null) labels + label else labels.mapIndexed { at, old -> if (at == index) label else old }
        }
        save(calendarId)
    }

    /** Which projects take this label; kept in the app, applied at the next pass with Google. */
    fun setProjects(calendarGoogleId: String, labelId: String, projectIds: Set<String>) {
        viewModelScope.launch { assigned.assign(calendarGoogleId, labelId, projectIds) }
    }

    fun remove(calendarId: String, index: Int) {
        edit(calendarId) { labels -> labels.filterIndexed { at, _ -> at != index } }
        save(calendarId)
    }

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

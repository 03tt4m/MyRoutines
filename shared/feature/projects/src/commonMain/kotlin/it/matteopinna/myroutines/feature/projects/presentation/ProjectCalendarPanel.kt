package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarEventSource
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.projects.domain.projectMonth
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.calendar_events_link
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

internal val WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

/** The month of the project: tasks on their planned and due days, milestones on their dates. */
@Composable
internal fun ProjectCalendarPanel(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    eventLinks: List<ProjectCalendarLink>,
    today: LocalDate,
    onToggle: (Task) -> Unit,
    onOpenTask: (String) -> Unit,
    onLinkEvent: (ProjectCalendarEventReference) -> Unit,
    onUnlinkEvent: (ProjectCalendarEventReference) -> Unit,
    canEdit: Boolean = true,
) {
    var shownText by rememberSaveable { mutableStateOf(today.toString()) }
    var selectedText by rememberSaveable { mutableStateOf(today.toString()) }
    var addingEvent by rememberSaveable { mutableStateOf(false) }
    val shown = LocalDate.parse(shownText)
    val selected = LocalDate.parse(selectedText)
    val first = LocalDate(shown.year, shown.month, 1)
    val last = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    val eventSource = koinInject<ProjectCalendarEventSource>()
    val zone = koinInject<ZoneProvider>().current()
    val availableEvents by remember(shown, zone) {
        eventSource.observeBetween(first, last, zone)
    }.collectAsStateWithLifecycle(emptyList())
    val linkedReferences = eventLinks.map { it.reference }.toSet()
    val linkedEvents = availableEvents.filter { it.reference in linkedReferences }
    val candidates = availableEvents.distinctBy { it.reference }.filterNot { it.reference in linkedReferences }
    val weeks = projectMonth(tasks, milestones, shown, linkedEvents)

    MonthNavigation(shown, today, onShow = { shownText = it.toString() }) {
        shownText = today.toString()
        selectedText = today.toString()
    }
    MonthGrid(weeks, shown, selected, today) { selectedText = it.toString() }
    if (canEdit) TextButton(onClick = { addingEvent = true }) { Text(stringResource(Res.string.calendar_events_link)) }
    DayAgenda(
        weeks.flatten().firstOrNull {
            it.date == selected
        },
        selected,
        today,
        onToggle,
        onOpenTask,
        onUnlinkEvent.takeIf { canEdit },
    )

    if (addingEvent) {
        LinkEventDialog(candidates, onLink = onLinkEvent, onDismiss = { addingEvent = false })
    }
}

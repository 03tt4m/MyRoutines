package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import it.matteopinna.myroutines.core.project.ProjectCalendarEvent
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectDay
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.calendar_day_empty
import it.matteopinna.myroutines.feature.projects.resources.calendar_due
import it.matteopinna.myroutines.feature.projects.resources.calendar_event_unlink
import it.matteopinna.myroutines.feature.projects.resources.calendar_events
import it.matteopinna.myroutines.feature.projects.resources.calendar_milestone
import it.matteopinna.myroutines.feature.projects.resources.calendar_planned
import it.matteopinna.myroutines.feature.projects.resources.calendar_source_google
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** What the selected day holds: linked events, milestones, tasks due and planned. */
@Composable
internal fun DayAgenda(
    day: ProjectDay?,
    selected: LocalDate,
    today: LocalDate,
    onToggle: (Task) -> Unit,
    onOpenTask: (String) -> Unit,
    onUnlinkEvent: ((ProjectCalendarEventReference) -> Unit)?,
) {
    SectionHeader(shortDateLabel(selected, today).replaceFirstChar { it.uppercase() })
    if (day == null || day.isEmpty) {
        EmptyState(stringResource(Res.string.calendar_day_empty))
    } else {
        if (day.calendarEvents.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_events))
        day.calendarEvents.forEach { event -> LinkedEventRow(event, onUnlinkEvent) }
        day.milestones.forEach { milestone -> MilestoneDayRow(milestone, today) }
        if (day.due.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_due))
        day.due.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
        if (day.planned.isNotEmpty()) SectionHeader(stringResource(Res.string.calendar_planned))
        day.planned.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
    }
}

@Composable
internal fun LinkedEventRow(
    event: ProjectCalendarEvent,
    onUnlinkEvent: ((ProjectCalendarEventReference) -> Unit)?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Column(Modifier.weight(1f)) {
            Text(event.title, style = MaterialTheme.typography.bodyLarge)
            if (event.reference.source == ProjectCalendarSource.GOOGLE) {
                Text(
                    stringResource(Res.string.calendar_source_google),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        if (onUnlinkEvent != null) {
            TextButton(onClick = { onUnlinkEvent(event.reference) }) {
                Text(stringResource(Res.string.calendar_event_unlink))
            }
        }
    }
}

@Composable
internal fun MilestoneDayRow(
    milestone: ProjectMilestone,
    today: LocalDate,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(ProjectIcons.Flag, contentDescription = null, tint = milestone.status(today).color())
        Text(
            "${stringResource(Res.string.calendar_milestone)}: ${milestone.title}",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SummaryCard
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_end
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_done
import it.matteopinna.myroutines.feature.calendar.resources.event_location
import it.matteopinna.myroutines.feature.calendar.resources.event_notes
import it.matteopinna.myroutines.feature.calendar.resources.event_open_task
import it.matteopinna.myroutines.feature.calendar.resources.event_project
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat
import it.matteopinna.myroutines.feature.calendar.resources.event_start
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The event as it is; "Modifica" opens the form. */
@Composable
internal fun EventPage(
    event: CalendarEvent,
    today: LocalDate,
    projectName: String?,
) {
    Text(event.title, style = MaterialTheme.typography.titleLarge)
    SummaryCard(
        listOf(
            stringResource(Res.string.event_start) to whenLabel(event.startDate, event.startTime, today),
            stringResource(Res.string.event_end) to whenLabel(event.endDate, event.endTime, today),
            stringResource(Res.string.event_repeat) to
                event.recurrence.takeIf { it.repeats }?.let { stringResource(it.frequency.label()) },
            stringResource(Res.string.event_location) to event.location,
            stringResource(Res.string.event_project) to projectName,
            stringResource(Res.string.event_notes) to event.notes,
        ),
    )
}

private const val CLOCK_LENGTH = 5

private fun whenLabel(date: LocalDate, time: LocalTime?, today: LocalDate): String =
    listOfNotNull(shortDateLabel(date, today), time?.toString()?.take(CLOCK_LENGTH)).joinToString(" ")

/** What can be done with a Planner block without editing it. */
@Composable
internal fun EventPageActions(
    event: CalendarEvent,
    onOpenTask: (String) -> Unit,
    onGoalDone: () -> Unit,
) {
    if (event.kind != EventKind.BLOCK) return
    event.taskId?.let { taskId ->
        OutlinedButton(onClick = { onOpenTask(taskId) }) { Text(stringResource(Res.string.event_open_task)) }
    }
    if (event.goalId != null) {
        OutlinedButton(onClick = onGoalDone) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Text(stringResource(Res.string.event_goal_done))
        }
    }
}

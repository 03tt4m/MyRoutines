package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.historyStamp
import it.matteopinna.myroutines.designsystem.component.FilledTonalButton
import it.matteopinna.myroutines.designsystem.component.HistoryDialog
import it.matteopinna.myroutines.designsystem.component.HistoryLine
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.event_abandoned
import it.matteopinna.myroutines.feature.goals.resources.event_archived
import it.matteopinna.myroutines.feature.goals.resources.event_completed
import it.matteopinna.myroutines.feature.goals.resources.event_paused
import it.matteopinna.myroutines.feature.goals.resources.event_reactivated
import it.matteopinna.myroutines.feature.goals.resources.event_reason
import it.matteopinna.myroutines.feature.goals.resources.event_rescheduled
import it.matteopinna.myroutines.feature.goals.resources.event_resized
import it.matteopinna.myroutines.feature.goals.resources.event_resumed
import it.matteopinna.myroutines.feature.goals.resources.events_empty
import it.matteopinna.myroutines.feature.goals.resources.no_deadline
import it.matteopinna.myroutines.feature.goals.resources.section_events
import it.matteopinna.myroutines.feature.goals.resources.section_notes
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** What changed in the goal, newest first. */
@Composable
internal fun GoalHistoryDialog(goal: Goal, events: List<GoalEvent>, today: LocalDate, onDismiss: () -> Unit) {
    val zone = koinInject<ZoneProvider>().current()
    val lines =
        events.sortedByDescending { it.at }.map { event ->
            HistoryLine(
                at = historyStamp(event.at, zone, today),
                change = eventText(goal, event, today),
                note = event.reason.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.event_reason, it) },
            )
        }
    HistoryDialog(
        title = stringResource(Res.string.section_events),
        lines = lines,
        emptyText = stringResource(Res.string.events_empty),
        closeLabel = stringResource(Res.string.close),
        onDismiss = onDismiss,
    )
}

@Composable
internal fun SectionTitle(text: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
        SectionHeader(text, Modifier.weight(1f))
        FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = 12.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(action, Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
internal fun NotesSection(goal: Goal) {
    if (goal.notes.isBlank()) return
    Card {
        SectionHeader(stringResource(Res.string.section_notes))
        Text(goal.notes, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun eventText(goal: Goal, event: GoalEvent, today: LocalDate): String =
    when (event.kind) {
        GoalEventKind.RESIZED -> resizedText(goal, event)
        GoalEventKind.RESCHEDULED -> rescheduledText(event, today)
        else -> stringResource(PLAIN_EVENTS.getValue(event.kind))
    }

/** The events described by a fixed sentence. */
private val PLAIN_EVENTS =
    mapOf(
        GoalEventKind.PAUSED to Res.string.event_paused,
        GoalEventKind.RESUMED to Res.string.event_resumed,
        GoalEventKind.COMPLETED to Res.string.event_completed,
        GoalEventKind.ABANDONED to Res.string.event_abandoned,
        GoalEventKind.ARCHIVED to Res.string.event_archived,
        GoalEventKind.REACTIVATED to Res.string.event_reactivated,
    )

@Composable
private fun resizedText(goal: Goal, event: GoalEvent): String =
    stringResource(
        Res.string.event_resized,
        event.oldLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
        event.newLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
    )

@Composable
private fun rescheduledText(event: GoalEvent, today: LocalDate): String {
    val none = stringResource(Res.string.no_deadline)
    return stringResource(
        Res.string.event_rescheduled,
        event.oldDueDate?.let { dateLabel(it, today) } ?: none,
        event.newDueDate?.let { dateLabel(it, today) } ?: none,
    )
}

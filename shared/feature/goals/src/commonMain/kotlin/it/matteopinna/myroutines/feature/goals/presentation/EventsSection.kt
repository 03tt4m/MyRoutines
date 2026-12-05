package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.resources.Res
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

@Composable
internal fun EventsSection(goal: Goal, events: List<GoalEvent>, today: LocalDate) {
    val zone = koinInject<ZoneProvider>().current()
    SectionHeader(stringResource(Res.string.section_events))
    if (events.isEmpty()) {
        Hint(stringResource(Res.string.events_empty))
        return
    }
    events.forEach { event ->
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            val text =
                when (event.kind) {
                    GoalEventKind.RESIZED -> {
                        stringResource(
                            Res.string.event_resized,
                            event.oldLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
                            event.newLevels?.let { levelsText(goal.kind, goal.unit, it) }.orEmpty(),
                        )
                    }

                    GoalEventKind.RESCHEDULED -> {
                        val none = stringResource(Res.string.no_deadline)
                        stringResource(
                            Res.string.event_rescheduled,
                            event.oldDueDate?.let { dateLabel(it, today) } ?: none,
                            event.newDueDate?.let { dateLabel(it, today) } ?: none,
                        )
                    }

                    GoalEventKind.PAUSED -> {
                        stringResource(Res.string.event_paused)
                    }

                    GoalEventKind.RESUMED -> {
                        stringResource(Res.string.event_resumed)
                    }

                    GoalEventKind.COMPLETED -> {
                        stringResource(Res.string.event_completed)
                    }

                    GoalEventKind.ABANDONED -> {
                        stringResource(Res.string.event_abandoned)
                    }

                    GoalEventKind.ARCHIVED -> {
                        stringResource(Res.string.event_archived)
                    }

                    GoalEventKind.REACTIVATED -> {
                        stringResource(Res.string.event_reactivated)
                    }
                }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Hint(
                listOfNotNull(
                    dateLabel(event.at.localDate(zone), today),
                    event.reason.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.event_reason, it) },
                ).joinToString(" · "),
            )
        }
    }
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

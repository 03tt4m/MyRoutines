package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.localDate
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalEventKind
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_delete
import it.matteopinna.myroutines.feature.goals.resources.entry_add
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
import it.matteopinna.myroutines.feature.goals.resources.link_add
import it.matteopinna.myroutines.feature.goals.resources.link_deleted
import it.matteopinna.myroutines.feature.goals.resources.link_remove
import it.matteopinna.myroutines.feature.goals.resources.links_empty
import it.matteopinna.myroutines.feature.goals.resources.milestone_new
import it.matteopinna.myroutines.feature.goals.resources.milestones_empty
import it.matteopinna.myroutines.feature.goals.resources.milestones_manual_only
import it.matteopinna.myroutines.feature.goals.resources.no_deadline
import it.matteopinna.myroutines.feature.goals.resources.section_entries
import it.matteopinna.myroutines.feature.goals.resources.section_events
import it.matteopinna.myroutines.feature.goals.resources.section_links
import it.matteopinna.myroutines.feature.goals.resources.section_milestones
import it.matteopinna.myroutines.feature.goals.resources.section_notes
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

// Lists of the goal page: milestones, links, logged entries, history and notes.

@Composable
internal fun MilestonesSection(
    status: GoalStatus,
    today: LocalDate,
    onAdd: () -> Unit,
    onToggle: (MilestoneStatus) -> Unit,
    onDelete: (MilestoneStatus) -> Unit,
) {
    val goal = status.goal
    SectionTitle(stringResource(Res.string.section_milestones), stringResource(Res.string.milestone_new), onAdd)
    if (status.milestones.isEmpty()) {
        Hint(
            stringResource(
                if (goal.period ==
                    GoalPeriod.NONE
                ) {
                    Res.string.milestones_empty
                } else {
                    Res.string.milestones_manual_only
                },
            ),
        )
        return
    }
    val colorScheme = MaterialTheme.colorScheme
    status.milestones.forEach { item ->
        val milestone = item.milestone
        val automatic = milestone.threshold != null && goal.period == GoalPeriod.NONE
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Checkbox(checked = item.reached, onCheckedChange = if (automatic) null else { _ -> onToggle(item) })
            Column(Modifier.weight(1f)) {
                Text(
                    milestone.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.reached) TextDecoration.LineThrough else null,
                )
                val meta = milestoneMeta(item, goal, automatic, today)
                if (meta.isNotEmpty()) {
                    Text(
                        meta.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.overdue) AppTheme.semanticColors.negative else colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { onDelete(item) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.action_delete))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinksSection(links: List<GoalLink>, onAdd: () -> Unit, onRemove: (GoalLink) -> Unit) {
    SectionTitle(stringResource(Res.string.section_links), stringResource(Res.string.link_add), onAdd)
    if (links.isEmpty()) {
        Hint(stringResource(Res.string.links_empty))
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        links.forEach { link ->
            InputChip(
                selected = false,
                onClick = { onRemove(link) },
                label = {
                    val name = link.title ?: stringResource(Res.string.link_deleted)
                    Text(
                        stringResource(link.type.label()) + ": " + name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.link_remove))
                },
            )
        }
    }
}

@Composable
internal fun EntriesSection(
    status: GoalStatus,
    today: LocalDate,
    onAdd: () -> Unit,
    onDelete: (ManualEntry) -> Unit,
) {
    val goal = status.goal
    SectionTitle(stringResource(Res.string.section_entries), stringResource(Res.string.entry_add), onAdd)
    status.data.entries.take(ENTRIES_SHOWN).forEach { entry ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                // Outcome entries are measurements, not amounts added.
                val sign = if (entry.amount > 0 && goal.kind != GoalKind.OUTCOME) "+" else ""
                Text(
                    sign + formatAmount(goal.kind, goal.unit, entry.amount),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Hint(listOf(dateLabel(entry.day, today), entry.note).filter { it.isNotBlank() }.joinToString(" · "))
            }
            IconButton(onClick = { onDelete(entry) }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.action_delete))
            }
        }
    }
}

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

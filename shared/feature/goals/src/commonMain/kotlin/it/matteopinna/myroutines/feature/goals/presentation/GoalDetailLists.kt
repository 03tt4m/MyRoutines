package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.ManualEntry
import it.matteopinna.myroutines.feature.goals.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_delete
import it.matteopinna.myroutines.feature.goals.resources.entry_add
import it.matteopinna.myroutines.feature.goals.resources.link_add
import it.matteopinna.myroutines.feature.goals.resources.link_deleted
import it.matteopinna.myroutines.feature.goals.resources.link_remove
import it.matteopinna.myroutines.feature.goals.resources.links_empty
import it.matteopinna.myroutines.feature.goals.resources.milestone_new
import it.matteopinna.myroutines.feature.goals.resources.milestones_empty
import it.matteopinna.myroutines.feature.goals.resources.milestones_manual_only
import it.matteopinna.myroutines.feature.goals.resources.section_entries
import it.matteopinna.myroutines.feature.goals.resources.section_links
import it.matteopinna.myroutines.feature.goals.resources.section_milestones
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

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
            val fixed = automatic || item.waitingFor != null
            Checkbox(checked = item.reached, onCheckedChange = if (fixed) null else { _ -> onToggle(item) })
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

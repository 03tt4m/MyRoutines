package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_empty
import it.matteopinna.myroutines.feature.calendar.resources.planner_exclude
import it.matteopinna.myroutines.feature.calendar.resources.planner_excluded_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_for_this_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_in_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_include
import it.matteopinna.myroutines.feature.calendar.resources.planner_left_out
import it.matteopinna.myroutines.feature.calendar.resources.planner_score
import it.matteopinna.myroutines.feature.calendar.resources.planner_to_reschedule
import it.matteopinna.myroutines.feature.calendar.resources.planner_why
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PriorityList(
    state: PlannerUiState,
    toReschedule: List<ScheduledTask>,
    onOpenTask: (String) -> Unit,
    onToggleExcluded: (String) -> Unit,
    modifier: Modifier,
) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        if (toReschedule.isNotEmpty()) {
            item(key = "late-header") { SectionHeader(stringResource(Res.string.planner_to_reschedule)) }
            items(toReschedule, key = { "late-${it.id}" }) { task ->
                TextButton(onClick = { onOpenTask(task.id) }) {
                    Text("${task.title} · ${task.day}", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (state.ranked.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.planner_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }
        items(state.ranked, key = { it.first.candidate.id }) { (scored, block) ->
            PriorityRow(
                scored = scored,
                block = block,
                // A goal block has no task behind it: nothing to open.
                onOpen = { if (!scored.candidate.forGoal) onOpenTask(scored.candidate.id) },
                onExclude = { onToggleExcluded(scored.candidate.id) },
            )
        }
        if (state.excluded.isNotEmpty()) {
            item(key = "excluded-header") { SectionHeader(stringResource(Res.string.planner_excluded_title)) }
            items(state.excluded, key = { "excluded-${it.id}" }) { candidate ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        candidate.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { onToggleExcluded(candidate.id) },
                    ) { Text(stringResource(Res.string.planner_include)) }
                }
            }
        }
    }
}

@Composable
private fun PriorityRow(scored: Scored, block: ProposedBlock?, onOpen: () -> Unit, onExclude: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    scored.candidate.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (block != null) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (scored.candidate.plannedDate != null) {
                    Text(
                        stringResource(Res.string.planner_for_this_day),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    listOf(
                        if (block != null) {
                            stringResource(Res.string.planner_in_plan, timeText(block.startMinute.toTime()))
                        } else {
                            stringResource(Res.string.planner_left_out)
                        },
                        stringResource(Res.string.planner_score, scored.score),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (block !=
                            null
                        ) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            TextButton(onClick = { expanded = !expanded }) { Text(stringResource(Res.string.planner_why)) }
            TextButton(onClick = onExclude) { Text(stringResource(Res.string.planner_exclude)) }
        }
        if (expanded) {
            scored.factors.forEach { factor ->
                val sign = if (factor.points > 0) "+" else ""
                val label = stringResource(factor.reason.label())
                Text(
                    "${factor.detail?.let { "$label ($it)" } ?: label}: $sign${factor.points}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

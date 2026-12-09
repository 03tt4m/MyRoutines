package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_delete
import it.matteopinna.myroutines.feature.tasks.resources.batch_complete
import it.matteopinna.myroutines.feature.tasks.resources.batch_due
import it.matteopinna.myroutines.feature.tasks.resources.batch_due_clear
import it.matteopinna.myroutines.feature.tasks.resources.batch_due_today
import it.matteopinna.myroutines.feature.tasks.resources.batch_due_tomorrow
import it.matteopinna.myroutines.feature.tasks.resources.batch_more
import it.matteopinna.myroutines.feature.tasks.resources.batch_no_project
import it.matteopinna.myroutines.feature.tasks.resources.batch_priority
import it.matteopinna.myroutines.feature.tasks.resources.batch_project
import it.matteopinna.myroutines.feature.tasks.resources.batch_reopen
import it.matteopinna.myroutines.feature.tasks.resources.batch_tier
import it.matteopinna.myroutines.feature.tasks.resources.selected_count
import it.matteopinna.myroutines.feature.tasks.resources.selection_all
import it.matteopinna.myroutines.feature.tasks.resources.selection_done
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/** Bar shown while tasks are selected: count, select all, and the batch actions. Each action asks for a preview. */
@Composable
internal fun TaskSelectionBar(
    count: Int,
    today: LocalDate,
    projects: List<Project>,
    onAction: (BatchAction) -> Unit,
    onSelectAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.selection_done))
            }
            Text(
                stringResource(Res.string.selected_count, count),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            TextButton(onClick = onSelectAll) { Text(stringResource(Res.string.selection_all)) }
            IconButton(onClick = { onAction(BatchAction.Complete) }) {
                Icon(Icons.Rounded.Done, contentDescription = stringResource(Res.string.batch_complete))
            }
            DateMenu(today, onAction)
            PriorityMenu(onAction)
            IconButton(onClick = { onAction(BatchAction.Delete) }) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.action_delete))
            }
            MoreMenu(projects, onAction)
        }
    }
}

@Composable
private fun DateMenu(today: LocalDate, onAction: (BatchAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Rounded.DateRange, contentDescription = stringResource(Res.string.batch_due))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuItem(stringResource(Res.string.batch_due_today)) {
                open = false
                onAction(BatchAction.SetDueDate(today))
            }
            MenuItem(stringResource(Res.string.batch_due_tomorrow)) {
                open = false
                onAction(BatchAction.SetDueDate(today.plus(1, DateTimeUnit.DAY)))
            }
            MenuItem(stringResource(Res.string.batch_due_clear)) {
                open = false
                onAction(BatchAction.SetDueDate(null))
            }
        }
    }
}

@Composable
private fun PriorityMenu(onAction: (BatchAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Rounded.Star, contentDescription = stringResource(Res.string.batch_priority))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Priority.entries.reversed().forEach { priority ->
                MenuItem(stringResource(priority.label())) {
                    open = false
                    onAction(BatchAction.SetPriority(priority))
                }
            }
        }
    }
}

@Composable
private fun MoreMenu(projects: List<Project>, onAction: (BatchAction) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.batch_more))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuItem(stringResource(Res.string.batch_reopen)) {
                open = false
                onAction(BatchAction.Reopen)
            }
            HorizontalDivider()
            Text(
                stringResource(Res.string.batch_tier),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Tier.entries.forEach { tier ->
                MenuItem(stringResource(tier.label())) {
                    open = false
                    onAction(BatchAction.SetTier(tier))
                }
            }
            HorizontalDivider()
            Text(
                stringResource(Res.string.batch_project),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
            MenuItem(stringResource(Res.string.batch_no_project)) {
                open = false
                onAction(BatchAction.MoveToProject(null))
            }
            projects.forEach { project ->
                MenuItem(project.name) {
                    open = false
                    onAction(BatchAction.MoveToProject(project.id))
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, onClick = onClick)
}

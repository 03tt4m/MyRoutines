package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.board_move
import it.matteopinna.myroutines.feature.tasks.resources.board_move_task
import org.jetbrains.compose.resources.stringResource

/** The card menu: what can also be done by long press or drag, for those who do not use them. */
@Composable
internal fun MoveMenu(
    task: Task,
    targets: List<GroupKey>,
    projects: Map<String, Project>,
    onSelect: () -> Unit,
    onMove: (GroupKey) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.board_move_task, task.title))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.board_move),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_select)) },
                onClick = {
                    open = false
                    onSelect()
                },
            )
            targets.forEach { target ->
                DropdownMenuItem(
                    text = { Text(groupTitle(target, projects)) },
                    onClick = {
                        open = false
                        onMove(target)
                    },
                )
            }
        }
    }
}

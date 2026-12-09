package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_add
import it.matteopinna.myroutines.feature.tasks.resources.deps_title
import org.jetbrains.compose.resources.stringResource

/** What this task waits for (editable) and what waits for it (read only, tap to open). */
@Composable
internal fun DependenciesSection(
    links: TaskDependencies,
    candidates: List<Task>,
    tree: DependencyNode?,
    fieldNames: Map<String, String>,
    onAdd: (Task) -> Unit,
    onKindChange: (DependencyLink, DependencyKind) -> Unit,
    onOperatorChange: (DependencyOperator) -> Unit,
    onRemove: (DependencyLink) -> Unit,
    onTreeChange: (DependencyNode?) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.deps_title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { picking = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.deps_add))
            }
        }
        if (tree != null) {
            TreeEditor(
                node = tree,
                candidates = candidates,
                fieldNames = fieldNames,
                onChange = onTreeChange,
                onClear = { onTreeChange(null) },
                onOpenTask = onOpenTask,
            )
        } else {
            FlatDependencies(links, onKindChange, onOperatorChange, onRemove, onTreeChange, onOpenTask)
        }
    }
    if (picking) {
        TaskPickerDialog(
            candidates = candidates,
            onDismiss = { picking = false },
            onPick = {
                picking = false
                onAdd(it)
            },
        )
    }
}

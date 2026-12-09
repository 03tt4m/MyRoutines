package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_project
import it.matteopinna.myroutines.feature.tasks.resources.editor_project
import it.matteopinna.myroutines.feature.tasks.resources.label_new_category
import it.matteopinna.myroutines.feature.tasks.resources.label_new_category_action
import it.matteopinna.myroutines.feature.tasks.resources.link_new_project
import it.matteopinna.myroutines.feature.tasks.resources.link_new_project_action
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Picks one item or none from a short list, shown as a text button with a menu. */
@Composable
fun <T> LinkPicker(
    label: String,
    items: List<T>,
    selected: T?,
    noneLabel: String,
    name: (T) -> String,
    /** Null: the items have no colour and no dot is shown. */
    color: ((T) -> Int)?,
    onSelected: (T?) -> Unit,
    /** When provided, tapping "New…" opens a dialog and calls it with the typed name. */
    onAdd: ((String) -> Unit)? = null,
    /** Menu entry and dialog title of "New…". */
    newAction: StringResource = Res.string.label_new_category_action,
    newTitle: StringResource = Res.string.label_new_category,
) {
    var open by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { open = true }) {
                val dot = selected?.let { item -> color?.invoke(item) }
                if (dot != null) ColorDot(labelColor(dot))
                Text(
                    selected?.let(name) ?: noneLabel,
                    modifier = Modifier.padding(start = if (dot != null) 8.dp else 0.dp),
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            LinkMenu(
                expanded = open,
                items = items,
                noneLabel = noneLabel,
                name = name,
                color = color,
                onDismiss = { open = false },
                onSelected = onSelected,
                onNew = { adding = true }.takeIf { onAdd != null },
                newAction = newAction,
            )
        }
    }
    if (adding && onAdd != null) {
        val dismiss = {
            adding = false
            newName = ""
        }
        NewLinkDialog(newTitle, newName, onName = { newName = it }, onDismiss = dismiss) {
            if (newName.isNotBlank()) {
                onAdd(newName)
                dismiss()
            }
        }
    }
}

@Composable
internal fun ProjectAndCategory(
    projects: List<Project>,
    categories: List<Label>,
    projectId: String?,
    categoryId: String?,
    onProject: (String?) -> Unit,
    onCategory: (String?) -> Unit,
    onNewProject: (String) -> Unit,
    onNewCategory: (String) -> Unit,
) {
    LinkPicker(
        label = stringResource(Res.string.editor_project),
        items = projects,
        selected = projects.firstOrNull { it.id == projectId },
        noneLabel = stringResource(Res.string.editor_no_project),
        name = { it.name },
        color = { it.color },
        onSelected = { onProject(it?.id) },
        onAdd = onNewProject,
        newAction = Res.string.link_new_project_action,
        newTitle = Res.string.link_new_project,
    )
    LinkPicker(
        label = stringResource(Res.string.editor_category),
        items = categories,
        selected = categories.firstOrNull { it.id == categoryId },
        noneLabel = stringResource(Res.string.editor_no_category),
        name = { it.name },
        color = { it.color },
        onSelected = { onCategory(it?.id) },
        onAdd = onNewCategory,
    )
}

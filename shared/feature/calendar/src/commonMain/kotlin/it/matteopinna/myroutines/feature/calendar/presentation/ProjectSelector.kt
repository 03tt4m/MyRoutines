package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.event_project
import it.matteopinna.myroutines.feature.calendar.resources.event_project_new
import it.matteopinna.myroutines.feature.calendar.resources.event_project_new_action
import it.matteopinna.myroutines.feature.calendar.resources.event_project_none
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ProjectSelector(
    projects: List<ProjectCalendarProject>,
    selectedProjectId: String?,
    onSelect: (String?) -> Unit,
) {
    val creator = koinViewModel<NewProjectViewModel>()
    ShowMessages(creator.messages)
    var expanded by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val selectedName = projects.firstOrNull { it.id == selectedProjectId }?.title
    EditorCard {
        Text(stringResource(Res.string.event_project))
        OutlinedButton(onClick = { expanded = true }) {
            Text(selectedName ?: stringResource(Res.string.event_project_none))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.event_project_none)) },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            projects.forEach { project ->
                DropdownMenuItem(
                    text = { Text(project.title) },
                    onClick = {
                        expanded = false
                        onSelect(project.id)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.event_project_new_action)) },
                onClick = {
                    expanded = false
                    adding = true
                },
            )
        }
    }
    if (adding) {
        NewProjectDialog(onDismiss = { adding = false }) {
            adding = false
            creator.create(it, onSelect)
        }
    }
}

@Composable
private fun NewProjectDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.event_project_new)) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

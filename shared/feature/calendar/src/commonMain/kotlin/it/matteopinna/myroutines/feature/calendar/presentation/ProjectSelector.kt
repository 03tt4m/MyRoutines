package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_project
import it.matteopinna.myroutines.feature.calendar.resources.event_project_none
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProjectSelector(
    projects: List<ProjectCalendarProject>,
    selectedProjectId: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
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
        }
    }
}

package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.projects.domain.readyToClose
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.close_project_later
import it.matteopinna.myroutines.feature.projects.resources.close_project_text
import it.matteopinna.myroutines.feature.projects.resources.close_project_title
import it.matteopinna.myroutines.feature.projects.resources.close_project_yes
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import org.jetbrains.compose.resources.stringResource

/** Asks whether to close a project that has nothing left to do. */
@Composable
internal fun CloseProjectDialog(viewModel: ProjectEditorViewModel) {
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val subprojects by viewModel.subprojects.collectAsStateWithLifecycle()
    val project = stored ?: return
    val current = overview ?: return
    if (viewModel.closingDismissed || !readyToClose(project, current, subprojects)) return
    AlertDialog(
        onDismissRequest = { viewModel.closingDismissed = true },
        title = { Text(stringResource(Res.string.close_project_title)) },
        text = { Text(stringResource(Res.string.close_project_text, project.name)) },
        confirmButton = {
            TextButton(onClick = {
                viewModel.closingDismissed = true
                viewModel.setState(ProjectState.COMPLETED)
            }) { Text(stringResource(Res.string.close_project_yes)) }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.closingDismissed = true }) {
                Text(stringResource(Res.string.close_project_later))
            }
        },
    )
}

package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.projects.resources.project_name
import it.matteopinna.myroutines.feature.projects.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ProjectParentCompletion
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Editor of a project: fields, links, next milestone, colour.

@Composable
internal fun ProjectEditor(
    projectId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
    links: ProjectLinks,
    prefill: InboxDraft? = null,
) {
    val viewModel =
        koinViewModel<ProjectEditorViewModel>(key = "project-$projectId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(projectId, prefill).toTypedArray())
        }
    val loaded by viewModel.draft.collectAsStateWithLifecycle()
    var section by rememberSaveable(projectId) { mutableStateOf(ProjectSection.OVERVIEW) }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    var confirmDelete by remember { mutableStateOf(false) }
    var savingTemplate by rememberSaveable { mutableStateOf(false) }
    var duplicating by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(viewModel) { onDispose { viewModel.customValues.flush() } }
    val project = loaded ?: return
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        ProjectEditorBar(
            isNew = viewModel.isNew,
            onClose = onClose,
            onDelete = { confirmDelete = true },
            onSave = { viewModel.save(onSaved) },
            onSaveTemplate = { savingTemplate = true },
            onDuplicate = { duplicating = true },
        )
        OutlinedTextField(
            value = project.name,
            onValueChange = { name -> viewModel.update { it.copy(name = name) } },
            label = { Text(stringResource(Res.string.project_name)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (viewModel.isNew) {
            Text(
                stringResource(Res.string.project_sections_after_save),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ProjectSectionTabs(section) { section = it }
        }
        if (!viewModel.isNew && section == ProjectSection.OVERVIEW) ProjectParentCompletion(project.id)
        ProjectSectionContent(
            section = if (viewModel.isNew) ProjectSection.OVERVIEW else section,
            project = project,
            viewModel = viewModel,
            links = links,
            onSection = { section = it },
            onOpenProject = onOpenProject,
            onOpenTask = onOpenTask,
        )
        Spacer(Modifier.height(48.dp))
    }

    DuplicateProjectDialog(duplicating, project.id, project.name) { duplicating = false }
    if (savingTemplate) {
        SaveProjectTemplateDialog(project.name, onDismiss = { savingTemplate = false }) { name, description ->
            savingTemplate = false
            viewModel.saveAsTemplate(name, description)
        }
    }
    if (confirmDelete) {
        DeleteProjectDialog(onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            viewModel.delete(onClose)
        }
    }
}

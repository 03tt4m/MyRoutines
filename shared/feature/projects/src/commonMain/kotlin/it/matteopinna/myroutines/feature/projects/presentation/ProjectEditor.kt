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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import it.matteopinna.myroutines.designsystem.component.editorMode
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ProjectParentCompletion
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// A project: its page with the sections, and the form of its fields.

@Composable
internal fun ProjectEditor(
    projectId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
    links: ProjectLinks,
    prefill: InboxDraft? = null,
    onEditingChange: (Boolean) -> Unit = {},
) {
    val viewModel =
        koinViewModel<ProjectEditorViewModel>(key = "project-$projectId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(projectId, prefill).toTypedArray())
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val mode = editorMode(projectId, viewModel.isNew, dirty, viewModel::discard, onClose)
    LaunchedEffect(mode.editing) { onEditingChange(mode.editing) }
    var section by rememberSaveable(projectId) { mutableStateOf(ProjectSection.OVERVIEW) }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    var confirmDelete by remember { mutableStateOf(false) }
    var savingTemplate by rememberSaveable { mutableStateOf(false) }
    var duplicating by rememberSaveable { mutableStateOf(false) }
    var showingHistory by rememberSaveable { mutableStateOf(false) }
    val project = (if (mode.editing) draft else stored) ?: return
    val spacing = AppTheme.spacing

    if (mode.editing) {
        ProjectEditPage(project, viewModel, links, onOpenTask, mode.leave) {
            viewModel.save {
                mode.done()
                onSaved(it)
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            ProjectEditorBar(
                onClose = mode.leave,
                onDelete = { confirmDelete = true },
                onEdit = {
                    viewModel.startEdit()
                    mode.edit()
                },
                onSaveTemplate = { savingTemplate = true },
                onDuplicate = { duplicating = true },
                onHistory = { showingHistory = true },
            )
            ProjectPageBody(project, section, { section = it }, viewModel, links, onOpenProject, onOpenTask)
            Spacer(Modifier.height(48.dp))
        }
    }

    if (!mode.editing && !viewModel.isNew) CloseProjectDialog(viewModel)
    if (showingHistory) {
        val history by viewModel.history.collectAsStateWithLifecycle()
        ProjectHistoryDialog(history, viewModel.today) { showingHistory = false }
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

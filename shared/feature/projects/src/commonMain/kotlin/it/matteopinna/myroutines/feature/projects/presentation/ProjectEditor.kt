package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.projects.resources.project_delete_text
import it.matteopinna.myroutines.feature.projects.resources.project_delete_title
import it.matteopinna.myroutines.feature.projects.resources.project_name
import it.matteopinna.myroutines.feature.projects.resources.project_save
import it.matteopinna.myroutines.feature.projects.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.projects.resources.template_save
import it.matteopinna.myroutines.feature.projects.resources.template_save_project_hint
import it.matteopinna.myroutines.feature.tasks.presentation.editor.MoreMenu
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Editor of a project: fields, links, next milestone, colour.

@OptIn(ExperimentalLayoutApi::class)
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
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val tasks by viewModel.projectTasks.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    var section by rememberSaveable(projectId) { mutableStateOf(ProjectSection.OVERVIEW) }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    var confirmDelete by remember { mutableStateOf(false) }
    var savingTemplate by rememberSaveable { mutableStateOf(false) }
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Spacer(Modifier.weight(1f))
            if (!viewModel.isNew) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.project_save)) }
            if (!viewModel.isNew) {
                MoreMenu(stringResource(Res.string.template_save), onSelect = { savingTemplate = true })
            }
        }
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
        when (if (viewModel.isNew) ProjectSection.OVERVIEW else section) {
            ProjectSection.OVERVIEW -> {
                ProjectFields(project, categories, viewModel)
                if (!viewModel.isNew) {
                    val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
                    CustomFieldsCard(fields, viewModel.today, viewModel.customValues::set)
                }
                overview?.takeIf { !viewModel.isNew }?.let {
                    ProjectOverviewCard(it, time, viewModel.today, onOpenTask)
                }
                NextMilestone(milestones, viewModel.today) { section = ProjectSection.MILESTONES }
                val subprojects by viewModel.subprojects.collectAsStateWithLifecycle()
                SubprojectsList(subprojects) { onOpenProject(it.id) }
            }

            ProjectSection.TASKS -> {
                ProjectTasksPanel(
                    tasks = tasks,
                    milestones = milestones,
                    progress = stored?.progress,
                    today = viewModel.today,
                    onAdd = viewModel::addTaskTo,
                    onToggle = viewModel::toggleTask,
                    onOpenTask = onOpenTask,
                    onOpenInTasks = { links.onOpenInTasks(projectId) },
                )
            }

            ProjectSection.MILESTONES -> {
                ProjectMilestonesPanel(
                    milestones,
                    viewModel.today,
                    MilestoneActions(
                        onAdd = viewModel::addMilestone,
                        onSave = viewModel::saveMilestone,
                        onReached = viewModel::setReached,
                        onDelete = viewModel::deleteMilestone,
                    ),
                )
            }

            ProjectSection.CALENDAR -> {
                val calendarEventLinks by viewModel.calendarEventLinks.collectAsStateWithLifecycle()
                ProjectCalendarPanel(
                    tasks = tasks,
                    milestones = milestones,
                    eventLinks = calendarEventLinks,
                    today = viewModel.today,
                    onToggle = viewModel::toggleTask,
                    onOpenTask = onOpenTask,
                    onLinkEvent = viewModel::linkCalendarEvent,
                    onUnlinkEvent = viewModel::unlinkCalendarEvent,
                )
            }

            ProjectSection.LOG -> {
                val entries by viewModel.entries.collectAsStateWithLifecycle()
                ProjectLogPanel(entries, viewModel.today, LOG_LIMIT)
            }

            ProjectSection.DOCS -> {
                val projectLinks by viewModel.links.collectAsStateWithLifecycle()
                val routines by viewModel.routines.collectAsStateWithLifecycle()
                val goals by viewModel.goals.collectAsStateWithLifecycle()
                ProjectDocsPanel(
                    projectLinks,
                    routines,
                    goals,
                    DocsActions(
                        onAddLink = viewModel::addLink,
                        onUpdateLink = viewModel::updateLink,
                        onLinkRoutine = viewModel::linkRoutine,
                        onRemove = viewModel::removeLink,
                        onOpenFailed = viewModel::reportOpenFailure,
                        onOpenRoutines = links.onOpenRoutines,
                        onOpenGoals = links.onOpenGoals,
                    ),
                )
            }

            ProjectSection.ANALYSIS -> {
                val weeks by viewModel.weeks.collectAsStateWithLifecycle()
                ProjectAnalysisPanel(weeks, tasks, time, viewModel.today)
            }

            ProjectSection.HISTORY -> {
                val history by viewModel.history.collectAsStateWithLifecycle()
                ProjectHistoryPanel(history, viewModel.today)
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    if (savingTemplate) {
        TemplateNameDialog(
            title = stringResource(Res.string.template_save),
            hint = stringResource(Res.string.template_save_project_hint),
            initialName = project.name,
            onDismiss = { savingTemplate = false },
            onConfirm = { name, description ->
                savingTemplate = false
                viewModel.saveAsTemplate(name, description)
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.project_delete_title)) },
            text = { Text(stringResource(Res.string.project_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onClose)
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                ) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

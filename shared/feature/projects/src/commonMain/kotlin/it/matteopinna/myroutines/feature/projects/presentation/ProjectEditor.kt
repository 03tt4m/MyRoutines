package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.close
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.projects.resources.editor_category
import it.matteopinna.myroutines.feature.projects.resources.editor_no_category
import it.matteopinna.myroutines.feature.projects.resources.editor_notes
import it.matteopinna.myroutines.feature.projects.resources.milestone_next
import it.matteopinna.myroutines.feature.projects.resources.milestone_next_due
import it.matteopinna.myroutines.feature.projects.resources.project_color
import it.matteopinna.myroutines.feature.projects.resources.project_delete_text
import it.matteopinna.myroutines.feature.projects.resources.project_delete_title
import it.matteopinna.myroutines.feature.projects.resources.project_due
import it.matteopinna.myroutines.feature.projects.resources.project_name
import it.matteopinna.myroutines.feature.projects.resources.project_no_parent
import it.matteopinna.myroutines.feature.projects.resources.project_objective
import it.matteopinna.myroutines.feature.projects.resources.project_parent
import it.matteopinna.myroutines.feature.projects.resources.project_save
import it.matteopinna.myroutines.feature.projects.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.projects.resources.project_start
import it.matteopinna.myroutines.feature.projects.resources.template_save
import it.matteopinna.myroutines.feature.projects.resources.template_save_project_hint
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.nextOpen
import it.matteopinna.myroutines.feature.tasks.presentation.common.ColorPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.MoreMenu
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TagsEditor
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import kotlinx.datetime.LocalDate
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

/** Where the project page leads outside the project area: the shell opens those screens. */
internal class ProjectLinks(
    val onOpenInTasks: (String) -> Unit,
    val onOpenRoutines: () -> Unit,
    val onOpenGoals: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectFields(project: Project, categories: List<Label>, viewModel: ProjectEditorViewModel) {
    OutlinedTextField(
        value = project.objective,
        onValueChange = { objective -> viewModel.update { it.copy(objective = objective) } },
        label = { Text(stringResource(Res.string.project_objective)) },
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        ProjectState.entries.forEach { state ->
            FilterChip(
                selected = project.state == state,
                onClick = { viewModel.setState(state) },
                label = { Text(stringResource(state.label())) },
            )
        }
    }
    EditorCard {
        PrioritySelector(project.priority) { priority -> viewModel.update { it.copy(priority = priority) } }
        DateRow(stringResource(Res.string.project_start), project.startDate, viewModel.today) { date ->
            viewModel.update { it.copy(startDate = date) }
        }
        DateRow(stringResource(Res.string.project_due), project.dueDate, viewModel.today) { date ->
            viewModel.update { it.copy(dueDate = date) }
        }
        LinkPicker(
            label = stringResource(Res.string.editor_category),
            items = categories,
            selected = categories.firstOrNull { it.id == project.categoryId },
            noneLabel = stringResource(Res.string.editor_no_category),
            name = { it.name },
            color = { it.color },
            onSelected = { category -> viewModel.update { it.copy(categoryId = category?.id) } },
            onAdd = { viewModel.addCategory(it) },
        )
        ColorPicker(project.color) { color -> viewModel.update { it.copy(color = color) } }
        val parents by viewModel.parents.collectAsStateWithLifecycle()
        LinkPicker(
            label = stringResource(Res.string.project_parent),
            items = parents,
            selected = parents.firstOrNull { it.id == project.parentId },
            noneLabel = stringResource(Res.string.project_no_parent),
            name = { it.name },
            color = { it.color },
            onSelected = { parent -> viewModel.update { it.copy(parentId = parent?.id) } },
        )
        if (!viewModel.isNew) {
            val stored by viewModel.stored.collectAsStateWithLifecycle()
            val tags by viewModel.tags.collectAsStateWithLifecycle()
            TagsEditor(
                linked = stored?.tags.orEmpty(),
                all = tags,
                onToggle = viewModel::toggleTag,
                onAdd = viewModel::addTag,
            )
        }
    }
    OutlinedTextField(
        value = project.notes,
        onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
        label = { Text(stringResource(Res.string.editor_notes)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The milestone to reach next; tapping it opens the milestones. */
@Composable
private fun NextMilestone(milestones: List<ProjectMilestone>, today: LocalDate, onOpen: () -> Unit) {
    val next = milestones.nextOpen() ?: return
    val due = next.dueDate
    val text =
        if (due != null) {
            stringResource(Res.string.milestone_next_due, next.title, shortDateLabel(due, today))
        } else {
            stringResource(Res.string.milestone_next, next.title)
        }
    TextButton(onClick = onOpen) {
        Icon(ProjectIcons.Flag, contentDescription = null, tint = next.status(today).color())
        Text(text, Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.LABEL_COLOR_COUNT
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.nested
import it.matteopinna.myroutines.feature.tasks.domain.nextOpen
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.MoreMenu
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TagsEditor
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.presentation.templates.ProjectFromTemplateDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.editor_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.milestone_next
import it.matteopinna.myroutines.feature.tasks.resources.milestone_next_due
import it.matteopinna.myroutines.feature.tasks.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.resources.project_color
import it.matteopinna.myroutines.feature.tasks.resources.project_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.project_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.project_due
import it.matteopinna.myroutines.feature.tasks.resources.project_name
import it.matteopinna.myroutines.feature.tasks.resources.project_new
import it.matteopinna.myroutines.feature.tasks.resources.project_no_parent
import it.matteopinna.myroutines.feature.tasks.resources.project_objective
import it.matteopinna.myroutines.feature.tasks.resources.project_parent
import it.matteopinna.myroutines.feature.tasks.resources.project_save
import it.matteopinna.myroutines.feature.tasks.resources.project_sections_after_save
import it.matteopinna.myroutines.feature.tasks.resources.project_select_hint
import it.matteopinna.myroutines.feature.tasks.resources.project_start
import it.matteopinna.myroutines.feature.tasks.resources.project_tasks
import it.matteopinna.myroutines.feature.tasks.resources.project_tasks_closed
import it.matteopinna.myroutines.feature.tasks.resources.projects_closed
import it.matteopinna.myroutines.feature.tasks.resources.projects_empty
import it.matteopinna.myroutines.feature.tasks.resources.state_project_active
import it.matteopinna.myroutines.feature.tasks.resources.state_project_archived
import it.matteopinna.myroutines.feature.tasks.resources.state_project_cancelled
import it.matteopinna.myroutines.feature.tasks.resources.state_project_completed
import it.matteopinna.myroutines.feature.tasks.resources.state_project_on_hold
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.template_from
import it.matteopinna.myroutines.feature.tasks.resources.template_save
import it.matteopinna.myroutines.feature.tasks.resources.template_save_project_hint
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val NEST_INDENT = 20.dp
private const val MAX_INDENT_LEVELS = 4

/** New project: the detail pane is open on an empty draft. */
private const val NEW = ""

internal fun ProjectState.label(): StringResource =
    when (this) {
        ProjectState.ACTIVE -> Res.string.state_project_active
        ProjectState.ON_HOLD -> Res.string.state_project_on_hold
        ProjectState.COMPLETED -> Res.string.state_project_completed
        ProjectState.CANCELLED -> Res.string.state_project_cancelled
        ProjectState.ARCHIVED -> Res.string.state_project_archived
    }

/** Projects: list and detail side by side on wide windows, one at a time on phones. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ProjectsScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInTasks: (projectId: String) -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
) {
    val viewModel = koinViewModel<ProjectsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by viewModel.projectTemplates.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var fromTemplate by rememberSaveable { mutableStateOf(false) }
    ShowMessages(viewModel.messages)
    if (fromTemplate && templates.isNotEmpty()) {
        ProjectFromTemplateDialog(
            templates = templates,
            today = viewModel.today,
            onDismiss = { fromTemplate = false },
            onCreate = { template, name, start ->
                fromTemplate = false
                viewModel.createFromTemplate(template, name, start) { selected = it }
            },
        )
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            ProjectList(
                title = title,
                state = state,
                selectedId = selected.takeIf { wide },
                onNew = { selected = NEW },
                onFromTemplate = if (templates.isEmpty()) null else ({ fromTemplate = true }),
                onOpen = { selected = it.id },
                modifier = listModifier,
            )
        }
        val listWidth = minOf(maxWidth * 0.46f, LayoutWidths.listMax)
        val current = selected
        val detail: @Composable (String) -> Unit = { id ->
            ProjectEditor(
                projectId = id,
                onClose = { selected = null },
                onSaved = { selected = it },
                onOpenProject = { selected = it },
                onOpenTask = onOpenTask,
                links = ProjectLinks(onOpenInTasks, onOpenRoutines, onOpenGoals),
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.width(listWidth).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    if (current == null) {
                        EmptyState(stringResource(Res.string.project_select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        detail(current)
                    }
                }
            }
        } else if (current == null) {
            list(Modifier.fillMaxSize())
        } else {
            BackHandler { selected = null }
            detail(current)
        }
    }
}

@Composable
private fun ProjectList(
    title: String,
    state: ProjectsUiState?,
    selectedId: String?,
    onNew: () -> Unit,
    onFromTemplate: (() -> Unit)?,
    onOpen: (Project) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item {
            PageHeader(title = title) {
                if (onFromTemplate != null) {
                    TextButton(onClick = onFromTemplate) { Text(stringResource(Res.string.template_from)) }
                }
                FilledTonalButton(onClick = onNew) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(stringResource(Res.string.project_new), Modifier.padding(start = ButtonDefaults.IconSpacing))
                }
            }
        }
        if (state == null) return@LazyColumn
        if (state.open.isEmpty() && state.closed.isEmpty()) {
            item { EmptyState(stringResource(Res.string.projects_empty), Modifier.padding(top = 48.dp)) }
        }
        // Open projects as a tree: a project inside another one comes right after it, indented.
        items(nested(state.open), key = { it.project.id }) { (project, depth) ->
            ProjectRow(
                project,
                project.id == selectedId,
                state.categories.firstOrNull { it.id == project.categoryId }?.name,
                depth,
            ) {
                onOpen(project)
            }
        }
        if (state.closed.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.projects_closed)) }
            items(state.closed, key = { it.id }) { project ->
                ProjectRow(project, project.id == selectedId, null) { onOpen(project) }
            }
        }
    }
}

@Composable
private fun ProjectRow(project: Project, selected: Boolean, category: String?, depth: Int = 0, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .padding(start = NEST_INDENT * minOf(depth, MAX_INDENT_LEVELS))
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ColorDot(labelColor(project.color))
            Text(
                project.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        val meta =
            buildList {
                if (project.state != ProjectState.ACTIVE) add(stringResource(project.state.label()))
                category?.let(::add)
                project.tags.forEach { add("#" + it.name) }
                if (project.progress.total > 0) {
                    add(stringResource(Res.string.progress_of, project.progress.done, project.progress.total))
                }
            }
        if (meta.isNotEmpty()) {
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (project.progress.total > 0 && project.state.isOpen) {
            LinearProgressIndicator(progress = { project.progress.fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectEditor(
    projectId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
    links: ProjectLinks,
) {
    val viewModel = koinViewModel<ProjectEditorViewModel>(key = "project-$projectId") { parametersOf(projectId) }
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
            if (!viewModel.isNew) MoreMenu(stringResource(Res.string.template_save)) { savingTemplate = true }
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

@Composable
internal fun ColorPicker(selected: Int, onSelected: (Int) -> Unit) {
    LabelColorPicker(stringResource(Res.string.project_color), selected, onSelected)
}

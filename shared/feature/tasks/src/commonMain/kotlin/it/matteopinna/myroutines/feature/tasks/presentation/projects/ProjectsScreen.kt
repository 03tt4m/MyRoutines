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
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.LABEL_COLOR_COUNT
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.ColorDot
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.editor_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_category
import it.matteopinna.myroutines.feature.tasks.resources.editor_notes
import it.matteopinna.myroutines.feature.tasks.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.resources.project_color
import it.matteopinna.myroutines.feature.tasks.resources.project_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.project_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.project_due
import it.matteopinna.myroutines.feature.tasks.resources.project_name
import it.matteopinna.myroutines.feature.tasks.resources.project_new
import it.matteopinna.myroutines.feature.tasks.resources.project_objective
import it.matteopinna.myroutines.feature.tasks.resources.project_save
import it.matteopinna.myroutines.feature.tasks.resources.project_select_hint
import it.matteopinna.myroutines.feature.tasks.resources.project_start
import it.matteopinna.myroutines.feature.tasks.resources.project_tasks
import it.matteopinna.myroutines.feature.tasks.resources.project_tasks_after_save
import it.matteopinna.myroutines.feature.tasks.resources.projects_closed
import it.matteopinna.myroutines.feature.tasks.resources.projects_empty
import it.matteopinna.myroutines.feature.tasks.resources.state_project_active
import it.matteopinna.myroutines.feature.tasks.resources.state_project_archived
import it.matteopinna.myroutines.feature.tasks.resources.state_project_cancelled
import it.matteopinna.myroutines.feature.tasks.resources.state_project_completed
import it.matteopinna.myroutines.feature.tasks.resources.state_project_on_hold
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val LIST_DETAIL_FROM = 1000.dp
private val LIST_MAX_WIDTH = 580.dp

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
) {
    val viewModel = koinViewModel<ProjectsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LIST_DETAIL_FROM
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            ProjectList(
                title = title,
                state = state,
                selectedId = selected.takeIf { wide },
                onNew = { selected = NEW },
                onOpen = { selected = it.id },
                modifier = listModifier,
            )
        }
        val listWidth = minOf(maxWidth * 0.46f, LIST_MAX_WIDTH)
        val current = selected
        val detail: @Composable (String) -> Unit = { id ->
            ProjectEditor(
                projectId = id,
                onClose = { selected = null },
                onSaved = { selected = it },
                onOpenTask = onOpenTask,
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
        items(state.open, key = { it.id }) { project ->
            ProjectRow(
                project,
                project.id == selectedId,
                state.categories.firstOrNull { it.id == project.categoryId }?.name,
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
private fun ProjectRow(project: Project, selected: Boolean, category: String?, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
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
    onOpenTask: (String) -> Unit,
) {
    val viewModel = koinViewModel<ProjectEditorViewModel>(key = "project-$projectId") { parametersOf(projectId) }
    val loaded by viewModel.draft.collectAsStateWithLifecycle()
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val tasks by viewModel.projectTasks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var confirmDelete by remember { mutableStateOf(false) }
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
        }
        OutlinedTextField(
            value = project.name,
            onValueChange = { name -> viewModel.update { it.copy(name = name) } },
            label = { Text(stringResource(Res.string.project_name)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = project.objective,
            onValueChange = { objective -> viewModel.update { it.copy(objective = objective) } },
            label = { Text(stringResource(Res.string.project_objective)) },
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }
        OutlinedTextField(
            value = project.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionHeader(stringResource(Res.string.project_tasks))
        if (viewModel.isNew) {
            Text(
                stringResource(Res.string.project_tasks_after_save),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val progress = stored?.progress
            if (progress != null && progress.total > 0) {
                Text(
                    stringResource(Res.string.progress_of, progress.done, progress.total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
            }
            CaptureField(
                placeholder = stringResource(Res.string.tasks_new_placeholder),
                actionLabel = stringResource(Res.string.tasks_new),
                onSubmit = viewModel::addTask,
                modifier = Modifier.fillMaxWidth(),
            )
            tasks.forEach { task ->
                TaskRow(
                    task = task,
                    today = viewModel.today,
                    onToggle = { viewModel.toggleTask(task) },
                    onOpen = { onOpenTask(task.id) },
                )
            }
        }
        Spacer(Modifier.height(48.dp))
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

/** The palette shared with categories, tags and charts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorPicker(selected: Int, onSelected: (Int) -> Unit) {
    Text(stringResource(Res.string.project_color), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(LABEL_COLOR_COUNT) { index ->
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(labelColor(index))
                    .then(
                        if (index ==
                            selected
                        ) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier
                        },
                    ).clickable { onSelected(index) },
                contentAlignment = Alignment.Center,
            ) {
                if (index ==
                    selected
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
                }
            }
        }
    }
}

package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.projects.domain.nested
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.projects.resources.project_new
import it.matteopinna.myroutines.feature.projects.resources.project_select_hint
import it.matteopinna.myroutines.feature.projects.resources.projects_closed
import it.matteopinna.myroutines.feature.projects.resources.projects_empty
import it.matteopinna.myroutines.feature.projects.resources.state_project_active
import it.matteopinna.myroutines.feature.projects.resources.state_project_archived
import it.matteopinna.myroutines.feature.projects.resources.state_project_cancelled
import it.matteopinna.myroutines.feature.projects.resources.state_project_completed
import it.matteopinna.myroutines.feature.projects.resources.state_project_on_hold
import it.matteopinna.myroutines.feature.projects.resources.template_from
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.presentation.templates.ProjectFromTemplateDialog
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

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
    conversion: InboxConversion = InboxConversion(),
) {
    val viewModel = koinViewModel<ProjectsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by viewModel.projectTemplates.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var fromTemplate by rememberSaveable { mutableStateOf(false) }
    ShowMessages(viewModel.messages)
    var inboxDraft by rememberInboxDraft(conversion) { selected = NEW }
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
                onNew = {
                    inboxDraft = null
                    selected = NEW
                },
                onFromTemplate = if (templates.isEmpty()) null else ({ fromTemplate = true }),
                onOpen = { selected = it.id },
                modifier = listModifier,
            )
        }
        val listWidth = minOf(maxWidth * 0.46f, LayoutWidths.listMax)
        val current = selected
        val detail: @Composable (String) -> Unit = { id ->
            val prefill = inboxDraft.takeIf { id == NEW }
            ProjectEditor(
                projectId = id,
                prefill = prefill,
                onClose = { selected = null },
                onSaved = {
                    if (prefill != null) {
                        inboxDraft = null
                        conversion.onSaved(prefill, it)
                    }
                    selected = it
                },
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

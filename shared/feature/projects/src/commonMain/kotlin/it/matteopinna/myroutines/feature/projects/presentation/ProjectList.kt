package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.projects.domain.nested
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.projects.resources.project_new
import it.matteopinna.myroutines.feature.projects.resources.projects_empty
import it.matteopinna.myroutines.feature.projects.resources.projects_group_archived
import it.matteopinna.myroutines.feature.projects.resources.projects_group_cancelled
import it.matteopinna.myroutines.feature.projects.resources.projects_group_completed
import it.matteopinna.myroutines.feature.projects.resources.projects_group_on_hold
import it.matteopinna.myroutines.feature.projects.resources.template_from
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import org.jetbrains.compose.resources.stringResource

private val NEST_INDENT = 20.dp

private const val MAX_INDENT_LEVELS = 4

@Composable
internal fun ProjectList(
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
                Button(onClick = onNew) {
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
        // Active projects as a tree: a project inside another one comes right after it, indented.
        val (active, onHold) = state.open.partition { it.realState() == ProjectState.ACTIVE }
        items(nested(active), key = { it.project.id }) { (project, depth) ->
            ProjectRow(
                project,
                project.id == selectedId,
                state.categories.firstOrNull { it.id == project.categoryId }?.name,
                depth,
            ) {
                onOpen(project)
            }
        }
        // Paused, completed, cancelled and archived projects each have their own group.
        val groups =
            listOf(
                Res.string.projects_group_on_hold to onHold,
                Res.string.projects_group_completed to state.closed.filter { it.realState() == ProjectState.COMPLETED },
                Res.string.projects_group_cancelled to state.closed.filter { it.realState() == ProjectState.CANCELLED },
                Res.string.projects_group_archived to state.closed.filter { it.realState() == ProjectState.ARCHIVED },
            )
        groups.filter { it.second.isNotEmpty() }.forEach { (title, projects) ->
            item(key = "group-$title") { SectionHeader(stringResource(title)) }
            items(projects, key = { it.id }) { project ->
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
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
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
                if (project.realState() != ProjectState.ACTIVE) add(stringResource(project.realState().label()))
                category?.let(::add)
                project.tags.forEach { add("#" + it.name) }
                if (project.progress.total > 0) {
                    add(stringResource(Res.string.progress_of, project.progress.done, project.progress.total))
                }
            }
        if (meta.isNotEmpty()) {
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (project.progress.total > 0 && project.realState().isOpen) {
            LinearProgressIndicator(progress = { project.progress.fraction }, modifier = Modifier.fillMaxWidth())
        }
    }
}

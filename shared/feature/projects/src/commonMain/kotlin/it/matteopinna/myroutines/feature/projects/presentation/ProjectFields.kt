package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.editor_category
import it.matteopinna.myroutines.feature.projects.resources.editor_no_category
import it.matteopinna.myroutines.feature.projects.resources.editor_notes
import it.matteopinna.myroutines.feature.projects.resources.milestone_next
import it.matteopinna.myroutines.feature.projects.resources.milestone_next_due
import it.matteopinna.myroutines.feature.projects.resources.project_due
import it.matteopinna.myroutines.feature.projects.resources.project_no_parent
import it.matteopinna.myroutines.feature.projects.resources.project_objective
import it.matteopinna.myroutines.feature.projects.resources.project_parent
import it.matteopinna.myroutines.feature.projects.resources.project_start
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.nextOpen
import it.matteopinna.myroutines.feature.tasks.presentation.common.ColorPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import it.matteopinna.myroutines.feature.tasks.presentation.editor.LinkPicker
import it.matteopinna.myroutines.feature.tasks.presentation.editor.PrioritySelector
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TagsEditor
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProjectFields(project: Project, categories: List<Label>, viewModel: ProjectEditorViewModel) {
    OutlinedTextField(
        value = project.objective,
        onValueChange = { objective -> viewModel.update { it.copy(objective = objective) } },
        label = { Text(stringResource(Res.string.project_objective)) },
        modifier = Modifier.fillMaxWidth(),
    )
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
        val tags by viewModel.tags.collectAsStateWithLifecycle()
        TagsEditor(
            linked = tags.filter { tag -> project.tags.any { it.id == tag.id } },
            all = tags,
            onToggle = viewModel::toggleTag,
            onAdd = viewModel::addTag,
        )
    }
    OutlinedTextField(
        value = project.notes,
        onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
        label = { Text(stringResource(Res.string.editor_notes)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Where the project stands, changed with one tap on its page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProjectStateChips(current: ProjectState, onState: (ProjectState) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        // Completed follows from the tasks, so it is not offered.
        ProjectState.entries.filter { it != ProjectState.COMPLETED }.forEach { state ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = current == state,
                onClick = { onState(state) },
                label = { Text(stringResource(state.label())) },
            )
        }
    }
}

/** The milestone to reach next; tapping it opens the milestones. */
@Composable
internal fun NextMilestone(milestones: List<ProjectMilestone>, today: LocalDate, onOpen: () -> Unit) {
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

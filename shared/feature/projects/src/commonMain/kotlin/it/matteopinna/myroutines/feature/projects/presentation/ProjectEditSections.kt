package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_section_calendar
import it.matteopinna.myroutines.feature.projects.resources.project_section_docs
import it.matteopinna.myroutines.feature.projects.resources.project_section_milestones
import it.matteopinna.myroutines.feature.projects.resources.project_section_tasks
import it.matteopinna.myroutines.feature.tasks.domain.Project
import org.jetbrains.compose.resources.stringResource

/**
 * What is added to or removed from a saved project, besides its fields: tasks and milestones. The page of the
 * project only shows them; adding and removing belong to "Modifica".
 */
@Composable
internal fun ProjectEditSections(
    project: Project,
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
    onOpenTask: (String) -> Unit,
) {
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val tasks by viewModel.projectTasks.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    SectionHeader(stringResource(Res.string.project_section_milestones))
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
    SectionHeader(stringResource(Res.string.project_section_docs))
    ProjectDocsSection(project, viewModel, links, canEdit = true)
    SectionHeader(stringResource(Res.string.project_section_calendar))
    ProjectCalendarSection(viewModel, tasks, milestones, onOpenTask, canEdit = true)
    SectionHeader(stringResource(Res.string.project_section_tasks))
    ProjectTasksPanel(
        tasks = tasks,
        milestones = milestones,
        progress = stored?.progress,
        today = viewModel.today,
        onAdd = viewModel::addTaskTo,
        onToggle = viewModel::toggleTask,
        onOpenTask = onOpenTask,
        onOpenInTasks = { links.onOpenInTasks(project.id) },
    )
}

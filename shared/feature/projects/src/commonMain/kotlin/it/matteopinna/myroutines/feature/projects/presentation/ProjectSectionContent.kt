package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.tasks.domain.Project

/** What the chosen section of the project page shows. */
@Composable
internal fun ProjectSectionContent(
    section: ProjectSection,
    project: Project,
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
    onSection: (ProjectSection) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val tasks by viewModel.projectTasks.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    when (section) {
        ProjectSection.OVERVIEW -> {
            ProjectOverviewSection(project, viewModel, onSection, onOpenProject, onOpenTask)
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
                onOpenInTasks = { links.onOpenInTasks(project.id) },
                canEdit = false,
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
                canEdit = false,
            )
        }

        ProjectSection.CALENDAR -> {
            ProjectCalendarSection(viewModel, tasks, milestones, onOpenTask)
        }

        ProjectSection.LOG -> {
            val entries by viewModel.entries.collectAsStateWithLifecycle()
            ProjectLogPanel(entries, viewModel.today, LOG_LIMIT)
        }

        ProjectSection.DOCS -> {
            ProjectDocsSection(project, viewModel, links)
        }

        ProjectSection.GOALS -> {
            val goals by viewModel.goals.collectAsStateWithLifecycle()
            ProjectGoals(goals, links.onOpenGoals)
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
}

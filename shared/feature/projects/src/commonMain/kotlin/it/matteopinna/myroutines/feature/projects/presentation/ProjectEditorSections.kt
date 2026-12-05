package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard

@Composable
internal fun ProjectOverviewSection(
    project: Project,
    viewModel: ProjectEditorViewModel,
    onSection: (ProjectSection) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val time by viewModel.time.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    ProjectFields(project, categories, viewModel)
    if (!viewModel.isNew) {
        val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
        CustomFieldsCard(fields, viewModel.today, viewModel.customValues::set)
    }
    overview?.takeIf { !viewModel.isNew }?.let {
        ProjectOverviewCard(it, time, viewModel.today, onOpenTask)
    }
    NextMilestone(milestones, viewModel.today) { onSection(ProjectSection.MILESTONES) }
    val subprojects by viewModel.subprojects.collectAsStateWithLifecycle()
    SubprojectsList(subprojects) { onOpenProject(it.id) }
}

@Composable
internal fun ProjectDocsSection(
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
) {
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

@Composable
internal fun ProjectCalendarSection(
    viewModel: ProjectEditorViewModel,
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    onOpenTask: (String) -> Unit,
) {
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

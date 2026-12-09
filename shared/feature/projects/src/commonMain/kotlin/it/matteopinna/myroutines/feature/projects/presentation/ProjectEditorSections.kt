package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import org.jetbrains.compose.resources.stringResource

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
    Text(stringResource(project.realState().label()), style = MaterialTheme.typography.titleMedium)
    ProjectSummary(project, categories, viewModel)
    overview?.takeIf { !viewModel.isNew }?.let {
        ProjectOverviewCard(it, time, viewModel.today, onOpenTask)
    }
    NextMilestone(milestones, viewModel.today) { onSection(ProjectSection.MILESTONES) }
    val subprojects by viewModel.subprojects.collectAsStateWithLifecycle()
    SubprojectsList(subprojects) { onOpenProject(it.id) }
    val family by viewModel.family.collectAsStateWithLifecycle()
    family?.let { ProjectFamilyCard(it, onOpenTask) }
}

@Composable
internal fun ProjectDocsSection(
    project: Project,
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
    canEdit: Boolean = false,
) {
    val projectLinks by viewModel.links.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val checklists by viewModel.checklists.collectAsStateWithLifecycle()
    val uploading by viewModel.linkActions.uploading.collectAsStateWithLifecycle()
    ProjectDocsPanel(
        projectLinks,
        routines,
        checklists,
        DocsActions(
            onAddLink = viewModel::addLink,
            onUpdateLink = viewModel::updateLink,
            onLinkRoutine = viewModel::linkRoutine,
            onLinkChecklist = viewModel::linkChecklist,
            onOpenChecklist = links.onOpenChecklist,
            onRemove = viewModel::removeLink,
            onOpenFailed = viewModel::reportOpenFailure,
            onOpenRoutines = links.onOpenRoutines,
            uploading = uploading,
            onAttachFile = { viewModel.linkActions.attach { links.onAttachFile(project.id, project.name) } },
        ),
        canEdit = canEdit,
    )
}

@Composable
internal fun ProjectCalendarSection(
    viewModel: ProjectEditorViewModel,
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    onOpenTask: (String) -> Unit,
    canEdit: Boolean = false,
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
        canEdit = canEdit,
    )
}

package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ProjectParentCompletion

/** The saved project: its name and sections. */
@Composable
internal fun ProjectPageBody(
    project: Project,
    section: ProjectSection,
    onSection: (ProjectSection) -> Unit,
    viewModel: ProjectEditorViewModel,
    links: ProjectLinks,
    onOpenProject: (String) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    Text(project.name, style = MaterialTheme.typography.titleLarge)
    ProjectSectionTabs(section, onSection)
    if (section == ProjectSection.OVERVIEW) ProjectParentCompletion(project.id)
    ProjectSectionContent(section, project, viewModel, links, onSection, onOpenProject, onOpenTask)
}

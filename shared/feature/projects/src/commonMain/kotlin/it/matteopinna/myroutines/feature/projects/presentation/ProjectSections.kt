package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_section_analysis
import it.matteopinna.myroutines.feature.projects.resources.project_section_calendar
import it.matteopinna.myroutines.feature.projects.resources.project_section_docs
import it.matteopinna.myroutines.feature.projects.resources.project_section_history
import it.matteopinna.myroutines.feature.projects.resources.project_section_log
import it.matteopinna.myroutines.feature.projects.resources.project_section_milestones
import it.matteopinna.myroutines.feature.projects.resources.project_section_overview
import it.matteopinna.myroutines.feature.projects.resources.project_section_tasks
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The views of a project (spec §3 Projects: overview, tasks, milestones, calendar, activity, docs, analytics,
 * history).
 */
internal enum class ProjectSection(
    val label: StringResource,
) {
    OVERVIEW(Res.string.project_section_overview),
    TASKS(Res.string.project_section_tasks),
    MILESTONES(Res.string.project_section_milestones),
    CALENDAR(Res.string.project_section_calendar),
    LOG(Res.string.project_section_log),
    DOCS(Res.string.project_section_docs),
    ANALYSIS(Res.string.project_section_analysis),
    HISTORY(Res.string.project_section_history),
}

/** One chip per view, scrolled sideways on narrow windows. */
@Composable
internal fun ProjectSectionTabs(selected: ProjectSection, onSelect: (ProjectSection) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        ProjectSection.entries.forEach { section ->
            FilterChip(
                selected = section == selected,
                onClick = { onSelect(section) },
                label = { Text(stringResource(section.label)) },
            )
        }
    }
}

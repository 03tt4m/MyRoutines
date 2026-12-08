package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_section_analysis
import it.matteopinna.myroutines.feature.projects.resources.project_section_calendar
import it.matteopinna.myroutines.feature.projects.resources.project_section_docs
import it.matteopinna.myroutines.feature.projects.resources.project_section_goals
import it.matteopinna.myroutines.feature.projects.resources.project_section_history
import it.matteopinna.myroutines.feature.projects.resources.project_section_log
import it.matteopinna.myroutines.feature.projects.resources.project_section_milestones
import it.matteopinna.myroutines.feature.projects.resources.project_section_overview
import it.matteopinna.myroutines.feature.projects.resources.project_section_tasks
import org.jetbrains.compose.resources.StringResource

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
    GOALS(Res.string.project_section_goals),
    ANALYSIS(Res.string.project_section_analysis),
    HISTORY(Res.string.project_section_history),
}

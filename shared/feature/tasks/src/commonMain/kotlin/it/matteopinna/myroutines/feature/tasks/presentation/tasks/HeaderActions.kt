package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateMenu

/** Callbacks of the header controls: view, filters, display and selection. */
internal class HeaderActions(
    val onView: (TaskView) -> Unit,
    val onFilter: (TaskFilter?) -> Unit,
    val onFit: (FitFilter) -> Unit,
    val onSchedule: (ScheduleFilter) -> Unit,
    val onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    val onGrouping: (TaskGrouping) -> Unit,
    val onCustomFieldGrouping: (String) -> Unit,
    val onLayout: (TaskLayout) -> Unit,
    val onStartSelecting: () -> Unit,
    val onNew: () -> Unit,
    val templateMenu: TemplateMenu,
)

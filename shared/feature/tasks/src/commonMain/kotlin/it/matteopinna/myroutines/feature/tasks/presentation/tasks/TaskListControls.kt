package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the user picked for the list: view, filters, grouping, layout and the position of the timeline. */
internal class TaskListControls(
    private val listSettings: TaskListSettings,
    private val scope: CoroutineScope,
) {
    private val filter = MutableStateFlow<TaskFilter?>(null)
    private val view = MutableStateFlow(TaskView.ALL)
    private val fit = MutableStateFlow(FitFilter())
    private val customFieldFilters = MutableStateFlow(CustomFieldFilters())
    private val schedule = MutableStateFlow(ScheduleFilter())

    val picked: Flow<PickedControls> = combine(filter, view, fit, customFieldFilters, schedule, ::PickedControls)
    val timeline = MutableStateFlow(TimelinePosition())

    fun setFilter(value: TaskFilter?) {
        filter.value = value
    }

    fun setView(value: TaskView) {
        view.value = value
    }

    fun setFit(value: FitFilter) {
        fit.value = value
    }

    fun setCustomFieldFilters(value: CustomFieldFilters) {
        customFieldFilters.value = value
    }

    fun setSchedule(value: ScheduleFilter) {
        schedule.value = value
    }

    fun setGrouping(value: TaskGrouping) {
        scope.launch { listSettings.setGrouping(value) }
    }

    fun setCustomFieldGrouping(fieldId: String) {
        scope.launch {
            listSettings.setCustomFieldGroupingId(fieldId)
            listSettings.setGrouping(TaskGrouping.CUSTOM_FIELD)
        }
    }

    fun setLayout(value: TaskLayout) {
        scope.launch { listSettings.setLayout(value) }
    }

    /** Moves the timeline by whole windows from [shown]: -1 back, +1 forward. */
    fun shiftTimeline(shown: TimelineWindow, windows: Int) {
        timeline.value = timeline.value.copy(start = shown.shifted(windows).start)
    }

    fun timelineToday() {
        timeline.value = timeline.value.copy(start = null)
    }

    /** How many days fit the screen; changes only the length, the first day stays. */
    fun setTimelineDays(days: Int) {
        if (days > 0 && days != timeline.value.days) timeline.value = timeline.value.copy(days = days)
    }

    /** Puts a saved setup on screen: its view and filters here, grouping and layout in the device settings. */
    fun apply(setup: ListSetup) {
        filter.value =
            setup.projectId?.let { TaskFilter.ByProject(it) } ?: setup.tagId?.let { TaskFilter.ByTag(it) }
        view.value = setup.view
        fit.value = setup.fit
        customFieldFilters.value = setup.customFieldFilters
        schedule.value = setup.schedule
        scope.launch {
            listSettings.setCustomFieldGroupingId(setup.customFieldGroupingId)
            listSettings.setGrouping(setup.grouping)
            listSettings.setLayout(setup.layout)
        }
    }
}

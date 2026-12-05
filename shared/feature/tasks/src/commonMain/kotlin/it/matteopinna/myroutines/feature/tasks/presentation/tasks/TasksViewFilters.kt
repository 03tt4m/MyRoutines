package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView

// How the list is filtered, grouped and laid out.

fun TasksViewModel.setFilter(value: TaskFilter?) = controls.setFilter(value)

fun TasksViewModel.setView(value: TaskView) = controls.setView(value)

fun TasksViewModel.setFit(value: FitFilter) = controls.setFit(value)

fun TasksViewModel.setCustomFieldFilters(value: CustomFieldFilters) = controls.setCustomFieldFilters(value)

fun TasksViewModel.setSchedule(value: ScheduleFilter) = controls.setSchedule(value)

fun TasksViewModel.setGrouping(value: TaskGrouping) = controls.setGrouping(value)

fun TasksViewModel.setCustomFieldGrouping(fieldId: String) = controls.setCustomFieldGrouping(fieldId)

fun TasksViewModel.setLayout(value: TaskLayout) = controls.setLayout(value)

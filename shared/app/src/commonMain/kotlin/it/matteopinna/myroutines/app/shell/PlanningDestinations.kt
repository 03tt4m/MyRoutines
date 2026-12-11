package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.feature.calendar.presentation.planner.PlannerScreen
import it.matteopinna.myroutines.feature.calendar.presentation.review.DayReviewScreen
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor

@Composable
internal fun PlannerDestination(
    title: String,
    shell: ShellState,
    modifier: Modifier,
) {
    PlannerScreen(
        title = title,
        taskPage = { taskId, onClose, pageModifier ->
            var shown by remember(taskId) { mutableStateOf(taskId) }
            TaskEditor(
                taskId = shown,
                onClose = onClose,
                onOpenSubtask = { shown = it },
                modifier = pageModifier,
                onStartTimer = shell::startTimer,
            )
        },
        onOpenCalendar = { shell.navigate(Destination.CALENDAR) },
        onOpenRun = shell::openRun,
        onOpenRoutines = { shell.navigate(Destination.ROUTINES) },
        modifier = modifier,
        openDay = shell.pendingPlannerDay,
        onDayOpened = { shell.pendingPlannerDay = null },
    )
}

@Composable
internal fun ReviewDestination(
    title: String,
    shell: ShellState,
    modifier: Modifier,
) {
    DayReviewScreen(
        title = title,
        onOpenTask = shell::openTask,
        onOpenPlanner = { shell.navigate(Destination.PLANNER) },
        modifier = modifier,
    )
}

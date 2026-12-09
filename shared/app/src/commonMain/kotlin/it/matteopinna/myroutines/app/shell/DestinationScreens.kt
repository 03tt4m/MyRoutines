package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.empty_inbox
import it.matteopinna.myroutines.app.settings.AppSettings
import it.matteopinna.myroutines.app.settings.TodayView
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarScreen
import it.matteopinna.myroutines.feature.calendar.presentation.TodayEvents
import it.matteopinna.myroutines.feature.calendar.presentation.planner.PlannerScreen
import it.matteopinna.myroutines.feature.calendar.presentation.review.DayReviewScreen
import it.matteopinna.myroutines.feature.calendar.presentation.todayEventSlots
import it.matteopinna.myroutines.feature.goals.presentation.TodayGoals
import it.matteopinna.myroutines.feature.projects.presentation.ProjectsScreen
import it.matteopinna.myroutines.feature.routines.presentation.RoutinesScreen
import it.matteopinna.myroutines.feature.routines.presentation.TodayRoutineNow
import it.matteopinna.myroutines.feature.routines.presentation.TodayRoutines
import it.matteopinna.myroutines.feature.routines.presentation.todayRoutineSlots
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskChecklist
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxScreen
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksScreen
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayScreen
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayTimelineScreen
import it.matteopinna.myroutines.feature.timer.presentation.TimerScreen
import it.matteopinna.myroutines.sync.drive.DriveUploads
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun TodayDestination(
    title: String,
    settings: AppSettings,
    shell: ShellState,
    modifier: Modifier,
) {
    val onNavigate = shell.navigate
    if (settings.home.todayView == TodayView.TIMELINE) {
        TodayTimelineScreen(
            title = title,
            onOpenTask = shell::openTask,
            onOpenInbox = { onNavigate(Destination.INBOX) },
            extraSlots =
                todayEventSlots(onOpen = shell::openEvent) +
                    todayRoutineSlots(
                        onOpenRun = shell::openRun,
                        onOpenRoutines = { onNavigate(Destination.ROUTINES) },
                    ),
            modifier = modifier,
            now = { TodayRoutineNow(onOpenRun = shell::openRun) },
            goals = { TodayGoals(onOpenGoals = { onNavigate(Destination.GOALS) }) },
        )
        return
    }
    TodayScreen(
        title = title,
        onOpenTask = shell::openTask,
        onOpenInbox = { onNavigate(Destination.INBOX) },
        modifier = modifier,
        routines = {
            TodayRoutines(onOpenRun = shell::openRun, onOpenRoutines = { onNavigate(Destination.ROUTINES) })
        },
        goals = { TodayGoals(onOpenGoals = { onNavigate(Destination.GOALS) }) },
        events = { TodayEvents(onOpenCalendar = { onNavigate(Destination.CALENDAR) }) },
        sections = settings.home.today.visible,
    )
}

@Composable
internal fun InboxDestination(
    title: String,
    shell: ShellState,
    modifier: Modifier,
) {
    InboxScreen(
        title = title,
        emptyText = stringResource(Res.string.empty_inbox),
        onOpenTask = shell::openTask,
        onConvert = shell::convert,
        modifier = modifier,
    )
}

@Composable
internal fun TasksDestination(
    title: String,
    shell: ShellState,
    modifier: Modifier,
) {
    TasksScreen(
        title = title,
        openTaskId = shell.pendingTaskId,
        onOpenTaskHandled = { shell.pendingTaskId = null },
        filterProjectId = shell.pendingProjectFilter,
        onFilterHandled = { shell.pendingProjectFilter = null },
        onStartTimer = shell::startTimer,
        modifier = modifier,
    )
}

@Composable
internal fun ProjectsDestination(
    title: String,
    shell: ShellState,
    conversion: InboxConversion,
    modifier: Modifier,
) {
    val transfer = LocalFileTransfer.current
    val drive = koinInject<DriveUploads>()
    ProjectsScreen(
        onAttachFile = { id, name -> attachProjectFile(transfer, drive, id, name) },
        title = title,
        onOpenTask = shell::openTask,
        modifier = modifier,
        onOpenInTasks = shell::openProjectTasks,
        onOpenRoutines = { shell.navigate(Destination.ROUTINES) },
        onOpenChecklist = shell::openChecklist,
        onOpenGoals = { shell.navigate(Destination.GOALS) },
        conversion = conversion.only(ConversionType.PROJECT),
    )
}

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

@Composable
internal fun CalendarDestination(
    title: String,
    shell: ShellState,
    conversion: InboxConversion,
    modifier: Modifier,
) {
    CalendarScreen(
        title = title,
        onOpenTask = shell::openTask,
        onOpenRoutines = { shell.navigate(Destination.ROUTINES) },
        onOpenActivity = { shell.navigate(Destination.TIMER) },
        conversion = conversion.only(ConversionType.EVENT),
        openRef = shell.pendingEvent,
        onOpened = { shell.pendingEvent = null },
        modifier = modifier,
    )
}

@Composable
internal fun TimerDestination(
    title: String,
    shell: ShellState,
    modifier: Modifier,
) {
    TimerScreen(
        title = title,
        startForTaskId = shell.pendingTimerTaskId,
        onStartForTaskHandled = { shell.pendingTimerTaskId = null },
        onFocusModeChange = { shell.focusing = it },
        focusRequest = shell.focusRequested,
        onFocusRequestHandled = { shell.focusRequested = false },
        taskChecklist = { taskId -> TaskChecklist(taskId) },
        modifier = modifier,
    )
}

@Composable
internal fun RoutinesDestination(
    title: String,
    shell: ShellState,
    conversion: InboxConversion,
    modifier: Modifier,
) {
    RoutinesScreen(
        title = title,
        openRunId = shell.pendingRunId,
        onOpenRunHandled = { shell.pendingRunId = null },
        conversion = conversion.only(ConversionType.ROUTINE),
        modifier = modifier,
    )
}

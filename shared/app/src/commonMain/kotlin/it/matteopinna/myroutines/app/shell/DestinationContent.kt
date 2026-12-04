package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.empty_inbox
import it.matteopinna.myroutines.app.settings.AppSettings
import it.matteopinna.myroutines.app.settings.PlaceViewModel
import it.matteopinna.myroutines.app.settings.PlacesScreen
import it.matteopinna.myroutines.app.settings.SettingsActions
import it.matteopinna.myroutines.app.settings.SettingsHub
import it.matteopinna.myroutines.app.settings.StandaloneChecklistScreen
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.presentation.StatisticsScreen
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarScreen
import it.matteopinna.myroutines.feature.calendar.presentation.TodayEvents
import it.matteopinna.myroutines.feature.calendar.presentation.planner.PlannerScreen
import it.matteopinna.myroutines.feature.calendar.presentation.review.DayReviewScreen
import it.matteopinna.myroutines.feature.calendar.presentation.review.WeekPlanScreen
import it.matteopinna.myroutines.feature.goals.presentation.GoalsScreen
import it.matteopinna.myroutines.feature.goals.presentation.TodayGoals
import it.matteopinna.myroutines.feature.projects.presentation.ProjectsScreen
import it.matteopinna.myroutines.feature.routines.presentation.RoutinesScreen
import it.matteopinna.myroutines.feature.routines.presentation.TodayRoutines
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskChecklist
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxScreen
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksScreen
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayScreen
import it.matteopinna.myroutines.feature.timer.presentation.TimerScreen
import it.matteopinna.myroutines.notifications.presentation.NotificationCenterScreen
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DestinationContent(
    destination: Destination,
    appInfo: AppInfo,
    settings: AppSettings,
    actions: SettingsActions,
    onNavigate: (Destination) -> Unit,
    pendingTaskId: String?,
    onOpenTask: (String) -> Unit,
    onPendingTaskHandled: () -> Unit,
    pendingTimerTaskId: String?,
    onStartTimer: (String) -> Unit,
    onPendingTimerTaskHandled: () -> Unit,
    onFocusModeChange: (Boolean) -> Unit,
    focusRequested: Boolean,
    onFocusRequestHandled: () -> Unit,
    pendingRunId: String?,
    onOpenRun: (String) -> Unit,
    onPendingRunHandled: () -> Unit,
    pendingProjectFilter: String?,
    onOpenProjectTasks: (String) -> Unit,
    onPendingProjectHandled: () -> Unit,
    onConvert: (InboxDraft) -> Unit = {},
    conversion: InboxConversion = InboxConversion(),
    modifier: Modifier = Modifier,
) {
    val title = stringResource(destination.label)
    // Feature screens own their scrolling (lazy lists); the simple pages share one scrolling column.
    when (destination) {
        Destination.TODAY -> {
            TodayScreen(
                title = title,
                onOpenTask = onOpenTask,
                onOpenInbox = { onNavigate(Destination.INBOX) },
                modifier = modifier,
                routines = {
                    TodayRoutines(onOpenRun = onOpenRun, onOpenRoutines = { onNavigate(Destination.ROUTINES) })
                },
                goals = { TodayGoals(onOpenGoals = { onNavigate(Destination.GOALS) }) },
                events = { TodayEvents(onOpenCalendar = { onNavigate(Destination.CALENDAR) }) },
                sections = settings.home.today.visible,
            )
        }

        Destination.INBOX -> {
            InboxScreen(
                title = title,
                emptyText = stringResource(Res.string.empty_inbox),
                onOpenTask = onOpenTask,
                onConvert = onConvert,
                modifier = modifier,
            )
        }

        Destination.TASKS -> {
            TasksScreen(
                title = title,
                openTaskId = pendingTaskId,
                onOpenTaskHandled = onPendingTaskHandled,
                filterProjectId = pendingProjectFilter,
                onFilterHandled = onPendingProjectHandled,
                onStartTimer = onStartTimer,
                modifier = modifier,
            )
        }

        Destination.PROJECTS -> {
            ProjectsScreen(
                title = title,
                onOpenTask = onOpenTask,
                modifier = modifier,
                onOpenInTasks = onOpenProjectTasks,
                onOpenRoutines = { onNavigate(Destination.ROUTINES) },
                onOpenGoals = { onNavigate(Destination.GOALS) },
                conversion = conversion.only(ConversionType.PROJECT),
            )
        }

        Destination.GOALS -> {
            GoalsScreen(title = title, modifier = modifier, conversion = conversion.only(ConversionType.GOAL))
        }

        Destination.STATISTICS -> {
            StatisticsScreen(title = title, modifier = modifier)
        }

        Destination.PLANNER -> {
            PlannerScreen(
                title = title,
                onOpenTask = onOpenTask,
                onOpenCalendar = { onNavigate(Destination.CALENDAR) },
                onOpenRun = onOpenRun,
                onOpenRoutines = { onNavigate(Destination.ROUTINES) },
                modifier = modifier,
            )
        }

        Destination.WEEK -> {
            WeekPlanScreen(title = title, onOpenTask = onOpenTask, modifier = modifier)
        }

        Destination.REVIEW -> {
            DayReviewScreen(
                title = title,
                onOpenTask = onOpenTask,
                onOpenPlanner = { onNavigate(Destination.PLANNER) },
                modifier = modifier,
            )
        }

        Destination.CALENDAR -> {
            CalendarScreen(
                title = title,
                onOpenTask = onOpenTask,
                onOpenRoutines = { onNavigate(Destination.ROUTINES) },
                onOpenActivity = { onNavigate(Destination.TIMER) },
                conversion = conversion.only(ConversionType.EVENT),
                modifier = modifier,
            )
        }

        Destination.TIMER -> {
            TimerScreen(
                title = title,
                startForTaskId = pendingTimerTaskId,
                onStartForTaskHandled = onPendingTimerTaskHandled,
                onFocusModeChange = onFocusModeChange,
                focusRequest = focusRequested,
                onFocusRequestHandled = onFocusRequestHandled,
                taskChecklist = { taskId -> TaskChecklist(taskId) },
                modifier = modifier,
            )
        }

        Destination.NOTIFICATIONS -> {
            NotificationCenterScreen(title = title, modifier = modifier)
        }

        Destination.ROUTINES -> {
            RoutinesScreen(
                title = title,
                openRunId = pendingRunId,
                onOpenRunHandled = onPendingRunHandled,
                conversion = conversion.only(ConversionType.ROUTINE),
                modifier = modifier,
            )
        }

        Destination.SETTINGS -> {
            SimplePage(title, modifier) { SettingsHub(appInfo, settings, actions) }
        }

        Destination.CHECKLIST -> {
            StandaloneChecklistScreen(onBack = { onNavigate(Destination.TODAY) })
        }

        Destination.PLACES -> {
            PlacesScreen(onBack = { onNavigate(Destination.TODAY) })
        }

        else -> {
            SimplePage(title, modifier) { MenuScreen(onNavigate) }
        }
    }
}

@Composable
private fun SimplePage(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.pageHorizontal),
    ) {
        PageHeader(title = title)
        content()
    }
}

package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.settings.AppSettings
import it.matteopinna.myroutines.app.settings.SettingsActions
import it.matteopinna.myroutines.app.settings.SettingsHub
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.feature.analytics.presentation.StatisticsScreen
import it.matteopinna.myroutines.feature.calendar.presentation.review.WeekPlanScreen
import it.matteopinna.myroutines.feature.goals.presentation.GoalsScreen
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.StandaloneChecklistScreen
import it.matteopinna.myroutines.feature.tasks.presentation.places.PlacesScreen
import it.matteopinna.myroutines.notifications.presentation.NotificationCenterScreen
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DestinationContent(
    destination: Destination,
    appInfo: AppInfo,
    settings: AppSettings,
    actions: SettingsActions,
    shell: ShellState,
    conversion: InboxConversion,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(destination.label)
    // Feature screens own their scrolling (lazy lists); the simple pages share one scrolling column.
    when (destination) {
        Destination.TODAY -> TodayDestination(title, settings, shell, modifier)
        Destination.INBOX -> InboxDestination(title, shell, modifier)
        Destination.TASKS -> TasksDestination(title, shell, modifier)
        Destination.PROJECTS -> ProjectsDestination(title, shell, conversion, modifier)
        Destination.GOALS -> GoalsScreen(title, modifier = modifier, conversion = conversion.only(ConversionType.GOAL))
        Destination.STATISTICS -> StatisticsScreen(title = title, modifier = modifier)
        Destination.PLANNER -> PlannerDestination(title, shell, modifier)
        Destination.WEEK -> WeekPlanScreen(title = title, onOpenTask = shell::openTask, modifier = modifier)
        Destination.REVIEW -> ReviewDestination(title, shell, modifier)
        Destination.CALENDAR -> CalendarDestination(title, shell, conversion, modifier)
        Destination.TIMER -> TimerDestination(title, shell, modifier)
        Destination.NOTIFICATIONS -> NotificationCenterScreen(title = title, modifier = modifier)
        Destination.ROUTINES -> RoutinesDestination(title, shell, conversion, modifier)
        Destination.SETTINGS -> SimplePage(title, modifier) { SettingsHub(appInfo, settings, actions) }
        Destination.CHECKLIST -> StandaloneChecklistScreen(onBack = { shell.navigate(Destination.TODAY) })
        Destination.PLACES -> PlacesScreen(onBack = { shell.navigate(Destination.TODAY) })
        else -> SimplePage(title, modifier) { MenuScreen(shell.navigate) }
    }
}

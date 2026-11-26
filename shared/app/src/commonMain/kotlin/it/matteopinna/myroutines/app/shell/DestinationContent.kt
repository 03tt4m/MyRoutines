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
import it.matteopinna.myroutines.app.resources.empty_timer
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.app.settings.SettingsScreen
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxScreen
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksScreen
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayScreen
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DestinationContent(
    destination: Destination,
    appInfo: AppInfo,
    appearance: AppearanceSettings,
    onNavigate: (Destination) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAmoledChanged: (Boolean) -> Unit,
    pendingTaskId: String?,
    onOpenTask: (String) -> Unit,
    onPendingTaskHandled: () -> Unit,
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
            )
        }

        Destination.INBOX -> {
            InboxScreen(title = title, emptyText = stringResource(Res.string.empty_inbox), modifier = modifier)
        }

        Destination.TASKS -> {
            TasksScreen(
                title = title,
                openTaskId = pendingTaskId,
                onOpenTaskHandled = onPendingTaskHandled,
                modifier = modifier,
            )
        }

        else -> {
            SimplePage(title, modifier) {
                when (destination) {
                    Destination.TIMER -> EmptyState(stringResource(Res.string.empty_timer))
                    Destination.SETTINGS -> SettingsScreen(appInfo, appearance, onThemeModeSelected, onAmoledChanged)
                    else -> MenuScreen(onNavigate)
                }
            }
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

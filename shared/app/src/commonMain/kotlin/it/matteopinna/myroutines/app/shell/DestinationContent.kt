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
import it.matteopinna.myroutines.app.resources.empty_tasks
import it.matteopinna.myroutines.app.resources.empty_timer
import it.matteopinna.myroutines.app.resources.empty_today
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.app.settings.SettingsScreen
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DestinationContent(
    destination: Destination,
    appInfo: AppInfo,
    appearance: AppearanceSettings,
    onNavigate: (Destination) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAmoledChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.pageHorizontal),
    ) {
        PageHeader(title = stringResource(destination.label))
        when (destination) {
            Destination.TODAY -> EmptyState(stringResource(Res.string.empty_today))
            Destination.INBOX -> EmptyState(stringResource(Res.string.empty_inbox))
            Destination.TASKS -> EmptyState(stringResource(Res.string.empty_tasks))
            Destination.TIMER -> EmptyState(stringResource(Res.string.empty_timer))
            Destination.SETTINGS -> SettingsScreen(appInfo, appearance, onThemeModeSelected, onAmoledChanged)
            Destination.MENU -> MenuScreen(onNavigate)
        }
    }
}

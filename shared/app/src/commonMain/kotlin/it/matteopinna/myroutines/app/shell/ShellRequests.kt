package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.app.windows.ShortcutAction
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.engine.NotificationLinks
import org.koin.compose.koinInject

/** Global shortcuts and tray entries of the Windows host (null on Android). */
@Composable
internal fun WindowsCommandsHandler(
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    onFocusRequested: () -> Unit,
    navigate: (Destination) -> Unit,
) {
    val windows = LocalWindowsIntegration.current
    LaunchedEffect(windows) {
        windows?.commands?.collect { action ->
            when (action) {
                ShortcutAction.CAPTURE -> {
                    onCapture()
                }

                ShortcutAction.PALETTE -> {
                    onSearch()
                }

                ShortcutAction.TODAY -> {
                    navigate(Destination.TODAY)
                }

                ShortcutAction.PLANNER -> {
                    navigate(Destination.PLANNER)
                }

                ShortcutAction.TIMER -> {
                    navigate(Destination.TIMER)
                }

                ShortcutAction.FOCUS -> {
                    onFocusRequested()
                    navigate(Destination.TIMER)
                }
            }
        }
    }
}

/** A tap on a notification (system or center) opens what it is about. */
@Composable
internal fun NotificationLinksHandler(onOpenTask: (String) -> Unit, onNavigate: (Destination) -> Unit) {
    val links = koinInject<NotificationLinks>()
    val request by links.requests.collectAsState()
    LaunchedEffect(request) {
        val current = request ?: return@LaunchedEffect
        val id = current.id
        when (current.target) {
            LinkTarget.TASK -> if (id != null) onOpenTask(id) else onNavigate(Destination.TASKS)
            LinkTarget.EVENT -> onNavigate(Destination.CALENDAR)
            LinkTarget.ROUTINE -> onNavigate(Destination.ROUTINES)
            LinkTarget.TIMER -> onNavigate(Destination.TIMER)
            null -> onNavigate(Destination.NOTIFICATIONS)
        }
        links.handled()
    }
}

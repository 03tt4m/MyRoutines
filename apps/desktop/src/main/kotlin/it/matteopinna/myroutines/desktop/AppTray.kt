package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.TrayState
import it.matteopinna.myroutines.feature.timer.platform.DesktopTimerSurface
import it.matteopinna.myroutines.feature.timer.platform.TimerTray
import it.matteopinna.myroutines.notifications.platform.DesktopNotificationPoster
import org.koin.core.Koin

/** The tray icon, with the running timer and the notifications. */
@Composable
internal fun ApplicationScope.AppTray(
    koin: Koin,
    trayState: TrayState,
    onOpen: () -> Unit,
    onExit: () -> Unit,
    onCapture: () -> Unit,
) {
    val poster = koin.get<DesktopNotificationPoster>()
    LaunchedEffect(poster) {
        poster.toasts.collect { toast -> trayState.sendNotification(Notification(toast.title, toast.text)) }
    }
    TimerTray(
        state = trayState,
        surface = koin.get<DesktopTimerSurface>(),
        timer = koin.get(),
        clock = koin.get(),
        zones = koin.get(),
        onOpen = onOpen,
        onExit = onExit,
        onCapture = onCapture,
    )
}

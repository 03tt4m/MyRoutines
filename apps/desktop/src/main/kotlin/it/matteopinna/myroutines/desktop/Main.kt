package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.timer.platform.DesktopTimerSurface
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.TimerTray
import it.matteopinna.myroutines.feature.timer.platform.desktopTimerModule
import it.matteopinna.myroutines.feature.timer.platform.sendStillRunningHint
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.DesktopNotificationPoster
import it.matteopinna.myroutines.notifications.platform.desktopNotificationsModule
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import java.awt.Dimension

fun main() {
    val dataDirectory = DesktopPaths.dataDirectory()
    val koin =
        startKoin {
            modules(
                sharedModules + desktopDatabaseModule(dataDirectory) + desktopTimerModule() +
                    desktopNotificationsModule(),
            )
        }.koin
    koin.get<TimerSupervisor>().start()
    koin.get<ReminderSupervisor>().start()
    val fileTransfer = DesktopFileTransfer()
    val appInfo = AppInfo(versionName = System.getProperty("myroutines.version") ?: "dev")

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        val trayState = rememberTrayState()
        val scope = rememberCoroutineScope()
        var visible by remember { mutableStateOf(true) }
        var hintShown by remember { mutableStateOf(false) }

        if (isTraySupported) {
            val poster = koin.get<DesktopNotificationPoster>()
            LaunchedEffect(poster) {
                poster.toasts.collect { toast -> trayState.sendNotification(Notification(toast.title, toast.text)) }
            }
            TimerTray(
                state = trayState,
                surface = koin.get<DesktopTimerSurface>(),
                timer = koin.get(),
                clock = koin.get(),
                onOpen = { visible = true },
                onExit = ::exitApplication,
            )
        }

        // Closing the window keeps the app in the tray, so a running timer is never lost (spec §6).
        // Without a tray, closing really exits; the timer state is in the database either way.
        Window(
            onCloseRequest = {
                if (isTraySupported) {
                    visible = false
                    if (!hintShown) {
                        hintShown = true
                        scope.launch { sendStillRunningHint(trayState) }
                    }
                } else {
                    exitApplication()
                }
            },
            visible = visible,
            title = "MyRoutines",
            state = windowState,
        ) {
            window.minimumSize = Dimension(MIN_WIDTH_PX, MIN_HEIGHT_PX)
            App(style = PlatformStyle.DESKTOP, appInfo = appInfo, fileTransfer = fileTransfer)
        }
    }
}

private const val MIN_WIDTH_PX = 480
private const val MIN_HEIGHT_PX = 560

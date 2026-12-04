package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.sun.jna.Native
import com.sun.jna.Pointer
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.app.windows.CloseBehavior
import it.matteopinna.myroutines.app.windows.HotkeyManager
import it.matteopinna.myroutines.app.windows.LaunchOptions
import it.matteopinna.myroutines.app.windows.MiniMode
import it.matteopinna.myroutines.app.windows.MiniWindowContent
import it.matteopinna.myroutines.app.windows.QuickSyncAction
import it.matteopinna.myroutines.app.windows.ShortcutAction
import it.matteopinna.myroutines.app.windows.ShortcutState
import it.matteopinna.myroutines.app.windows.SyncQuickAction
import it.matteopinna.myroutines.app.windows.UnsupportedHotkeyBackend
import it.matteopinna.myroutines.app.windows.WindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsSettings
import it.matteopinna.myroutines.app.windows.WindowsSettingsRepository
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.database.logging.CrashLogging
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.timer.platform.DesktopTimerSurface
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.TimerTray
import it.matteopinna.myroutines.feature.timer.platform.desktopTimerModule
import it.matteopinna.myroutines.feature.timer.platform.sendStillRunningHint
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.DesktopNotificationPoster
import it.matteopinna.myroutines.notifications.platform.desktopNotificationsModule
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.di.desktopSyncModule
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.startKoin
import java.awt.Dimension
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

fun main(args: Array<String>) {
    // One instance only: a second start forwards its command line to the running window and exits. The window is
    // restored (also from the tray or from a minimised state) instead of opening a duplicate.
    if (!SingleInstance.acquire()) return
    val dataDirectory = DesktopPaths.dataDirectory()
    val koin =
        startKoin {
            modules(
                sharedModules + desktopDatabaseModule(dataDirectory) + desktopTimerModule() +
                    desktopNotificationsModule() + desktopSyncModule(dataDirectory),
            )
        }.koin
    CrashLogging.install(koin.get<Logger>())
    koin.get<TimerSupervisor>().start()
    koin.get<ReminderSupervisor>().start()
    koin.get<SyncCoordinator>().start()
    koin.get<CalendarCoordinator>().start()
    val fileTransfer = DesktopFileTransfer()
    val appInfo = AppInfo(versionName = System.getProperty("myroutines.version") ?: "dev")
    val windowsSettings = koin.get<WindowsSettingsRepository>()

    // Global shortcuts: the manager keeps Windows registrations equal to the settings. Without the native
    // layer (or off Windows) the app works the same, minus the shortcuts.
    val hotkeys =
        HotkeyManager(
            backend = Win32HotkeyBackend.createOrNull() ?: UnsupportedHotkeyBackend,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    hotkeys.start(windowsSettings.observe().map { it.shortcuts })
    val commands = MutableSharedFlow<ShortcutAction>(extraBufferCapacity = COMMAND_BUFFER)
    // Toolbar "sync now": the button in the sidebar asks for a pass and shows how it ended.
    val quickSync =
        QuickSyncAction(
            coordinator = koin.get<SyncCoordinator>(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    quickSync.start()
    val integration =
        object : WindowsIntegration {
            override val commands: Flow<ShortcutAction> = commands
            override val shortcutStates: StateFlow<Map<ShortcutAction, ShortcutState>> = hotkeys.states
            override val sync: SyncQuickAction = quickSync
        }
    val startInTray = LaunchOptions.startsInTray(args)

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        val trayState = rememberTrayState()
        val scope = rememberCoroutineScope()
        var visible by remember { mutableStateOf(!(startInTray && isTraySupported)) }
        var raiseTick by remember { mutableStateOf(0) }
        var mini by remember { mutableStateOf<MiniMode?>(null) }
        var hintShown by remember { mutableStateOf(false) }
        val settings by windowsSettings.observe().collectAsState(WindowsSettings())
        val currentSettings by rememberUpdatedState(settings)

        // Capture and timer go to the mini window when it is on; everything else brings the main window up.
        val dispatch: (ShortcutAction) -> Unit = { action ->
            val useMini = currentSettings.miniWindow
            when {
                useMini && action == ShortcutAction.CAPTURE -> {
                    mini = MiniMode.CAPTURE
                }

                useMini && action == ShortcutAction.TIMER -> {
                    mini = MiniMode.TIMER
                }

                else -> {
                    visible = true
                    raiseTick++
                    commands.tryEmit(action)
                }
            }
        }

        LaunchedEffect(Unit) { hotkeys.triggers.collect { dispatch(it) } }
        LaunchedEffect(settings.startup) { withContext(Dispatchers.IO) { WindowsStartup.apply(settings.startup) } }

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
                zones = koin.get(),
                onOpen = {
                    visible = true
                    raiseTick++
                },
                onExit = ::exitApplication,
                onCapture = { dispatch(ShortcutAction.CAPTURE) },
            )
        }

        // Closing the window keeps the app in the tray by default, so a running timer is never lost (spec §6).
        // Without a tray, or when the user chose it, closing really exits; the timer state is in the database.
        Window(
            onCloseRequest = {
                if (isTraySupported && settings.closeBehavior == CloseBehavior.TRAY) {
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
            LaunchedEffect(raiseTick) { if (raiseTick > 0) window.bringToFront() }
            App(
                style = PlatformStyle.DESKTOP,
                appInfo = appInfo,
                fileTransfer = fileTransfer,
                windows = integration,
            )
        }

        mini?.let { mode ->
            key(mode) {
                val miniState =
                    rememberWindowState(
                        size =
                            DpSize(
                                MINI_WIDTH_DP.dp,
                                (
                                    if (mode ==
                                        MiniMode.CAPTURE
                                    ) {
                                        MINI_CAPTURE_HEIGHT_DP
                                    } else {
                                        MINI_TIMER_HEIGHT_DP
                                    }
                                ).dp,
                            ),
                        position = WindowPosition(Alignment.Center),
                    )
                Window(
                    onCloseRequest = { mini = null },
                    title = "MyRoutines",
                    state = miniState,
                    undecorated = true,
                    resizable = false,
                    alwaysOnTop = true,
                ) {
                    // Like a spotlight box: clicking elsewhere dismisses it.
                    DisposableEffect(window) {
                        val listener =
                            object : WindowAdapter() {
                                override fun windowDeactivated(event: WindowEvent) {
                                    mini = null
                                }
                            }
                        window.addWindowListener(listener)
                        onDispose { window.removeWindowListener(listener) }
                    }
                    LaunchedEffect(Unit) { window.bringToFront() }
                    MiniWindowContent(mode = mode, onClose = { mini = null })
                }
            }
        }
    }
}

private const val COMMAND_BUFFER = 8
private const val MIN_WIDTH_PX = 480
private const val MIN_HEIGHT_PX = 560
private const val MINI_WIDTH_DP = 380
private const val MINI_CAPTURE_HEIGHT_DP = 150
private const val MINI_TIMER_HEIGHT_DP = 230

/**
 * Brings the window to the front even from the tray: Windows refuses to steal focus for a plain toFront,
 * so the window is briefly made always-on-top and then activated from the native side.
 */
internal fun java.awt.Window.bringToFront() {
    if (this is java.awt.Frame && extendedState and java.awt.Frame.ICONIFIED != 0) extendedState = java.awt.Frame.NORMAL
    val wasOnTop = isAlwaysOnTop
    isAlwaysOnTop = true
    toFront()
    requestFocus()
    isAlwaysOnTop = wasOnTop
    focusNativeWindow(this)
}

/**
 * Native activation: `SetForegroundWindow` is what really moves focus on Windows, where `requestFocus` alone
 * is ignored when the app comes from the tray or from a second start.
 *
 * The handle comes from the native toolkit (the AWT peers are not public API); when it cannot be read the
 * always-on-top trick above has already done most of the work.
 */
private fun focusNativeWindow(window: java.awt.Window) {
    val handle = window.nativeHandle() ?: return
    runCatching { Native.load("user32", InstanceUser32::class.java).SetForegroundWindow(handle) }
}

internal fun java.awt.Window.nativeHandle(): Long? =
    runCatching {
        val toolkit = java.awt.Toolkit.getDefaultToolkit()
        val method = toolkit.javaClass.getMethod("getWindowHandle", java.awt.Window::class.java)
        method.invoke(toolkit, this) as Long
    }.getOrNull()

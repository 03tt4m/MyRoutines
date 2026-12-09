package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.windows.CloseBehavior
import it.matteopinna.myroutines.app.windows.LaunchOptions
import it.matteopinna.myroutines.app.windows.MiniMode
import it.matteopinna.myroutines.app.windows.ShortcutAction
import it.matteopinna.myroutines.app.windows.TrayCommands
import it.matteopinna.myroutines.app.windows.WindowsSettings
import it.matteopinna.myroutines.app.windows.WindowsSettingsRepository
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.timer.platform.sendStillRunningHint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Dimension

fun main(args: Array<String>) {
    // One instance only: a second start forwards its command line to the running window and exits. The window is
    // restored (also from the tray or from a minimised state) instead of opening a duplicate.
    if (!SingleInstance.acquire()) return
    val koin = startServices()
    val fileTransfer = DesktopFileTransfer()
    val appInfo = AppInfo(versionName = System.getProperty("myroutines.version") ?: "dev")
    val windowsSettings = koin.get<WindowsSettingsRepository>()
    val shortcuts = startShortcuts(koin, windowsSettings)
    val authenticator = WindowsHelloAuthenticator()
    val language = DesktopLanguage(koin.get())

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        val trayState = rememberTrayState()
        val scope = rememberCoroutineScope()
        var visible by remember { mutableStateOf(!(LaunchOptions.startsInTray(args) && isTraySupported)) }
        var raiseTick by remember { mutableStateOf(0) }
        var mini by remember { mutableStateOf<MiniMode?>(null) }
        var hintShown by remember { mutableStateOf(false) }
        val settings by windowsSettings.observe().collectAsState(WindowsSettings())
        val currentSettings by rememberUpdatedState(settings)

        val raise = {
            visible = true
            windowState.isMinimized = false
            raiseTick++
        }
        val openMini: (MiniMode) -> Unit = { mode ->
            scope.launch { if (miniAllowed(koin, mode)) mini = mode else raise() }
        }
        val dispatch: (ShortcutAction) -> Unit = { action ->
            val mode = miniModeFor(action, currentSettings.miniWindow)
            if (mode != null) {
                openMini(mode)
            } else {
                raise()
                shortcuts.commands.tryEmit(action)
            }
        }
        FollowAbsence(koin.get(), windowHidden = !visible || windowState.isMinimized)
        LaunchedEffect(Unit) { shortcuts.hotkeys.triggers.collect { dispatch(it) } }
        LaunchedEffect(settings.startup) { withContext(Dispatchers.IO) { WindowsStartup.apply(settings.startup) } }

        if (isTraySupported) {
            AppTray(
                koin = koin,
                trayState = trayState,
                onOpen = { raise() },
                onExit = ::exitApplication,
                shown = settings.trayItems,
                commands = TrayCommands(shortcut = dispatch, openMini = openMini),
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
            onPreviewKeyEvent = shortcuts.integration.keys::handle,
            onKeyEvent = shortcuts.integration.keys::handleUnused,
        ) {
            MainWindowSetup(raiseTick)
            App(
                style = platformStyle(),
                appInfo = appInfo,
                fileTransfer = fileTransfer,
                windows = shortcuts.integration,
                authenticator = authenticator,
                language = language,
            )
        }

        mini?.let { mode -> MiniWindow(mode, onClose = { mini = null }) }
    }
}

/** Minimum size of the window, and bringing it forward when asked. */
@Composable
private fun FrameWindowScope.MainWindowSetup(raiseTick: Int) {
    window.minimumSize = Dimension(MIN_WIDTH_PX, MIN_HEIGHT_PX)
    LaunchedEffect(raiseTick) { if (raiseTick > 0) window.bringToFront() }
}

/** Capture and timer go to the mini window when it is on; everything else brings the main window up. */
private fun miniModeFor(action: ShortcutAction, useMini: Boolean): MiniMode? =
    when {
        !useMini -> null
        action == ShortcutAction.CAPTURE -> MiniMode.CAPTURE
        action == ShortcutAction.TIMER -> MiniMode.TIMER
        else -> null
    }

private const val MIN_WIDTH_PX = 480

private const val MIN_HEIGHT_PX = 560

/** `-Dmyroutines.style=mobile` shows the phone and tablet look on a resized window (visual checks). */
private fun platformStyle(): PlatformStyle =
    if (System.getProperty("myroutines.style") == "mobile") PlatformStyle.MOBILE else PlatformStyle.DESKTOP

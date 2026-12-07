package it.matteopinna.myroutines.app.windows

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.MenuScope
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.tray_stopwatch
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.platform.TimerControls
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The entries the user kept in the tray menu, in a fixed order. */
@Composable
fun MenuScope.TrayMenu(
    shown: Set<TrayMenuItem>,
    session: TimerSession?,
    timer: TimerRepository,
    commands: TrayCommands,
) {
    TrayMenuItem.entries.filter { it in shown }.forEach { item ->
        when (item) {
            TrayMenuItem.CAPTURE -> Entry(item) { commands.shortcut(ShortcutAction.CAPTURE) }
            TrayMenuItem.TIMER -> TimerEntries(session, timer)
            TrayMenuItem.FOCUS -> Entry(item) { commands.shortcut(ShortcutAction.FOCUS) }
            TrayMenuItem.TODAY -> Entry(item) { commands.shortcut(ShortcutAction.TODAY) }
            TrayMenuItem.PLANNER -> Entry(item) { commands.shortcut(ShortcutAction.PLANNER) }
            TrayMenuItem.MINI_TODAY -> Entry(item) { commands.openMini(MiniMode.TODAY) }
            TrayMenuItem.MINI_FULL -> Entry(item) { commands.openMini(MiniMode.FULL) }
        }
    }
}

@Composable
private fun MenuScope.Entry(item: TrayMenuItem, onClick: () -> Unit) {
    Item(stringResource(item.label), onClick = onClick)
}

@Composable
private fun MenuScope.TimerEntries(session: TimerSession?, timer: TimerRepository) {
    if (session != null) {
        Separator()
        TimerControls(session, timer)
        Separator()
        return
    }
    val scope = rememberCoroutineScope()
    Item(
        stringResource(Res.string.tray_stopwatch),
        onClick = { scope.launch { timer.start(TimerRequest(TimerKind.STOPWATCH, "", null, null)) } },
    )
}

package it.matteopinna.myroutines.feature.timer.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.MenuScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.TrayState
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.pause
import it.matteopinna.myroutines.feature.timer.resources.resume
import it.matteopinna.myroutines.feature.timer.resources.start_break
import it.matteopinna.myroutines.feature.timer.resources.stop
import it.matteopinna.myroutines.feature.timer.resources.tray_exit
import it.matteopinna.myroutines.feature.timer.resources.tray_idle
import it.matteopinna.myroutines.feature.timer.resources.tray_open
import it.matteopinna.myroutines.feature.timer.resources.tray_still_running
import it.matteopinna.myroutines.feature.timer.resources.tray_still_running_text
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** The desktop default accent while a timer runs; idle is a neutral grey. */
private val ACTIVE_COLOR = Accent.MINT.color
private val IDLE_COLOR = Color(0xFF9AA3AE)

/** Tray icon and alerts. Between "open" and "exit" the menu is [menu], told the running timer. */
@Composable
fun ApplicationScope.TimerTray(
    state: TrayState,
    surface: DesktopTimerSurface,
    timer: TimerRepository,
    clock: Clock,
    zones: ZoneProvider,
    onOpen: () -> Unit,
    onExit: () -> Unit,
    menu: @Composable MenuScope.(TimerSession?) -> Unit,
) {
    val session by surface.active.collectAsState()
    val idle = stringResource(Res.string.tray_idle)
    val tooltip by produceState(idle, session, idle) {
        val current = session
        value =
            if (current == null) {
                idle
            } else {
                "${TimerTexts.headline(
                    current,
                    clock.now(),
                )} · ${TimerTexts.status(current, clock.now(), zones.current())}"
            }
    }

    LaunchedEffect(surface) {
        surface.alerts.collect { alert -> state.sendNotification(Notification(alert.title, alert.text)) }
    }

    Tray(
        icon = TrayIcon(if (session != null) ACTIVE_COLOR else IDLE_COLOR, paused = session?.isPaused == true),
        state = state,
        tooltip = "MyRoutines · $tooltip",
        onAction = onOpen,
    ) {
        Item(stringResource(Res.string.tray_open), onClick = onOpen)
        menu(session)
        Separator()
        Item(stringResource(Res.string.tray_exit), onClick = onExit)
    }
}

/** Pause, resume, break and stop of the running timer, as tray menu entries. */
@Composable
fun MenuScope.TimerControls(current: TimerSession, timer: TimerRepository) {
    val scope = rememberCoroutineScope()
    if (current.isPaused) {
        Item(stringResource(Res.string.resume), onClick = { scope.launch { timer.resume(current.id) } })
    } else {
        Item(stringResource(Res.string.pause), onClick = { scope.launch { timer.pause(current.id) } })
    }
    if (current.kind == TimerKind.POMODORO_WORK) {
        Item(stringResource(Res.string.start_break), onClick = { scope.launch { timer.startBreak(current.id) } })
    }
    Item(stringResource(Res.string.stop), onClick = { scope.launch { timer.finish(current.id) } })
}

/** Drawn in code: a ring with a dot, filled while a timer runs, hollow when paused. */
private class TrayIcon(
    private val color: Color,
    private val paused: Boolean,
) : Painter() {
    override val intrinsicSize: Size = Size(32f, 32f)

    override fun DrawScope.onDraw() {
        val stroke = size.minDimension * 0.12f
        val radius = size.minDimension / 2 - stroke
        drawCircle(color, radius = radius, style = Stroke(width = stroke))
        val handTop = Offset(center.x, center.y - radius * 0.55f)
        drawLine(color, start = center, end = handTop, strokeWidth = stroke)
        if (!paused) drawCircle(color, radius = stroke)
    }

    override fun equals(other: Any?): Boolean = other is TrayIcon && other.color == color && other.paused == paused

    override fun hashCode(): Int = color.hashCode() * 31 + paused.hashCode()
}

/** Told once, the first time the window hides: closing it does not stop the timer. */
suspend fun sendStillRunningHint(state: TrayState) {
    state.sendNotification(
        Notification(getString(Res.string.tray_still_running), getString(Res.string.tray_still_running_text)),
    )
}

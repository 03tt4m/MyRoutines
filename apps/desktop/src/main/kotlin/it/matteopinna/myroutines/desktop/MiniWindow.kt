package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import it.matteopinna.myroutines.app.windows.MiniMode
import it.matteopinna.myroutines.app.windows.MiniWindowContent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

private const val MINI_WIDTH_DP = 380

private const val MINI_CAPTURE_HEIGHT_DP = 150

private const val MINI_TIMER_HEIGHT_DP = 230

private const val MINI_TODAY_HEIGHT_DP = 360

private const val MINI_FULL_HEIGHT_DP = 640

/** The small floating window for quick capture, the timer and today's tasks. */
@Composable
internal fun ApplicationScope.MiniWindow(
    mode: MiniMode,
    onClose: () -> Unit,
) {
    key(mode) {
        val miniState =
            rememberWindowState(
                size = DpSize(MINI_WIDTH_DP.dp, mode.height.dp),
                position = WindowPosition(Alignment.Center),
            )
        Window(
            onCloseRequest = onClose,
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
                            onClose()
                        }
                    }
                window.addWindowListener(listener)
                onDispose { window.removeWindowListener(listener) }
            }
            LaunchedEffect(Unit) { window.bringToFront() }
            MiniWindowContent(mode = mode, onClose = onClose)
        }
    }
}

private val MiniMode.height: Int
    get() =
        when (this) {
            MiniMode.CAPTURE -> MINI_CAPTURE_HEIGHT_DP
            MiniMode.TIMER -> MINI_TIMER_HEIGHT_DP
            MiniMode.TODAY -> MINI_TODAY_HEIGHT_DP
            MiniMode.FULL -> MINI_FULL_HEIGHT_DP
        }

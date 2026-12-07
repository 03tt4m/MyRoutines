package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.app.settings.rememberScheduledDark
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCapturePanel
import it.matteopinna.myroutines.feature.timer.presentation.MiniTimer
import org.koin.compose.viewmodel.koinViewModel

/** Capture, timer and today in one window; saving a note keeps the window open. */
@Composable
private fun MiniFull() {
    QuickCapturePanel(onDone = {})
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    MiniTimer()
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    MiniToday()
}

/** Content of the small floating window: quick capture, the timer, today's tasks or all three. Esc closes it. */
@Composable
fun MiniWindowContent(mode: MiniMode, onClose: () -> Unit) {
    val settings by koinViewModel<AppViewModel>().settings.collectAsStateWithLifecycle()
    val appearance = settings?.appearance ?: AppearanceSettings()
    val scheduledDark = rememberScheduledDark(appearance.lightFrom, appearance.lightTo)
    MyRoutinesTheme(
        style = PlatformStyle.DESKTOP,
        themeMode = appearance.themeMode,
        amoled = appearance.amoled,
        density = appearance.density,
        accent = appearance.accent?.color,
        scheduledDark = scheduledDark,
        textSize = appearance.textSize,
    ) {
        Surface(
            modifier =
                Modifier.fillMaxSize().onPreviewKeyEvent { event ->
                    val escape = event.type == KeyEventType.KeyDown && event.key == Key.Escape
                    if (escape) onClose()
                    escape
                },
            color = MaterialTheme.colorScheme.surface,
        ) {
            // The window has a fixed size: with a larger text what does not fit scrolls (Today has its own list).
            val scroll = rememberScrollState()
            Column(
                Modifier.padding(16.dp).then(
                    // The task list scrolls by itself, so the column around it must not.
                    if (mode == MiniMode.TODAY || mode == MiniMode.FULL) Modifier else Modifier.verticalScroll(scroll),
                ),
            ) {
                when (mode) {
                    MiniMode.CAPTURE -> QuickCapturePanel(onDone = onClose)
                    MiniMode.TIMER -> MiniTimer()
                    MiniMode.TODAY -> MiniToday()
                    MiniMode.FULL -> MiniFull()
                }
            }
        }
    }
}

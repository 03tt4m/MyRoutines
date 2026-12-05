package it.matteopinna.myroutines.app.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureDialog

/** Banner mostrato in tutte le schermate quando la sessione Google è scaduta all'apertura. */
@Composable
internal fun SessionExpiredBanner() {
    Text(
        text = "La sessione Google è scaduta. Accedi di nuovo per sincronizzare.",
        color = Color.Red,
    )
}

/** Quick capture, shortcuts help and command palette, whichever is open. */
@Composable
internal fun ShellOverlays(state: ShellState) {
    if (state.capturing) QuickCaptureDialog(onDismiss = { state.capturing = false })
    if (state.showingShortcuts) ShortcutsDialog(onDismiss = { state.showingShortcuts = false })
    if (state.searching) {
        ShellPalette(
            onCapture = { state.capturing = true },
            onTaskFound = { state.pendingTaskId = it },
            navigate = state.navigate,
            onDismiss = { state.searching = false },
        )
    }
}

/** Desktop: sidebar on the left. Mobile: bottom bar, with every other section reachable from Menu. */
@Composable
internal fun ShellFrame(
    current: Destination,
    state: ShellState,
    snackbarHostState: SnackbarHostState,
    content: @Composable (Modifier) -> Unit,
) {
    when (AppTheme.platformStyle) {
        PlatformStyle.DESKTOP -> {
            DesktopShell(
                current = current,
                focusing = state.focusing,
                snackbarHostState = snackbarHostState,
                navigate = state.navigate,
                onCapture = { state.capturing = true },
                onSearch = { state.searching = true },
                onShortcuts = { state.showingShortcuts = true },
                content = content,
            )
        }

        PlatformStyle.MOBILE -> {
            MobileShell(
                current = current,
                focusing = state.focusing,
                snackbarHostState = snackbarHostState,
                navigate = state.navigate,
                onCapture = { state.capturing = true },
                onSearch = { state.searching = true },
                content = content,
            )
        }
    }
}

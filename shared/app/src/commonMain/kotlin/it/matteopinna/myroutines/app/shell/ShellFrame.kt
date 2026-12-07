package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.sync_session_expired
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureDialog
import org.jetbrains.compose.resources.stringResource

/** Shown above every page while the Google session is expired; a tap leads to Settings. */
@Composable
internal fun SessionExpiredBanner(onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.sync_session_expired),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.statusBarsPadding().padding(AppTheme.spacing.item),
        )
    }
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

package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.BackStack
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.settings.AppSettings
import it.matteopinna.myroutines.app.settings.SettingsActions
import it.matteopinna.myroutines.designsystem.component.LeaveGuard
import it.matteopinna.myroutines.designsystem.component.LocalLeaveGuard
import it.matteopinna.myroutines.designsystem.component.LocalSnackbarHostState
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureMessages
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Desktop: sidebar on the left. Mobile: bottom bar, with every other section reachable from Menu. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun AppShell(
    appInfo: AppInfo,
    settings: AppSettings,
    actions: SettingsActions,
) {
    val backStack = rememberSaveable(saver = BackStack.Saver) { BackStack(settings.home.startPage.destination) }
    val current = backStack.current
    val leaveGuard = remember { LeaveGuard() }
    // Every way to another section asks the open form first (sidebar, shortcuts, search, notifications).
    val navigate: (Destination) -> Unit = { destination ->
        if (destination != backStack.current) leaveGuard.leave { backStack.navigate(destination) }
    }
    val shell = rememberShellState(navigate)
    val snackbarHostState = remember { SnackbarHostState() }
    val syncViewModel = koinViewModel<SyncViewModel>()
    val syncStatus by syncViewModel.status.collectAsStateWithLifecycle()
    val conversions = koinViewModel<InboxConversionViewModel>()
    LaunchedEffect(conversions) { conversions.undone.collect { navigate(Destination.INBOX) } }

    NotificationLinksHandler(onOpenTask = shell::openTask, onNavigate = navigate)

    // System back (button, gesture, Esc on desktop) returns to the previous section instead of closing the app.
    BackHandler(enabled = backStack.canGoBack) { backStack.goBack() }

    val content: @Composable (Modifier) -> Unit = { modifier ->
        DestinationContent(
            destination = current,
            appInfo = appInfo,
            settings = settings,
            actions = actions,
            shell = shell,
            conversion = shell.conversion(conversions::saved),
            modifier = modifier,
        )
    }

    WindowsCommandsHandler(
        onCapture = { shell.capturing = true },
        onSearch = { shell.searching = true },
        onFocusRequested = { shell.focusRequested = true },
        navigate = navigate,
    )

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbarHostState,
        LocalLeaveGuard provides leaveGuard,
    ) {
        QuickCaptureMessages()
        ShowMessages(conversions.messages)
        ShellOverlays(shell)
        val expired = syncStatus.problem == SyncProblem.SIGNED_OUT
        val pending by syncViewModel.pending.collectAsStateWithLifecycle()
        val unsynced = unsynced(syncStatus, pending).takeUnless { expired }
        // A column, not two siblings: the shell fills the window and would paint over the banner.
        Column {
            if (expired) SessionExpiredBanner { navigate(Destination.SETTINGS) }
            if (unsynced != null) UnsyncedBanner(unsynced) { navigate(Destination.SETTINGS) }
            val insets =
                if (expired || unsynced != null) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier
            Box(Modifier.weight(1f).then(insets)) {
                ShellFrame(current, shell, snackbarHostState, content)
            }
        }
    }
}

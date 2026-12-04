package it.matteopinna.myroutines.app.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.InboxDraftSaver
import it.matteopinna.myroutines.designsystem.component.LocalSnackbarHostState
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureDialog
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureMessages
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Banner mostrato in tutte le schermate quando la sessione Google è scaduta all'apertura. */
@Composable
private fun SessionExpiredBanner() {
    Text(
        text = "La sessione Google è scaduta. Accedi di nuovo per sincronizzare.",
        color = androidx.compose.ui.graphics.Color.Red,
    )
}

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
    val navigate: (Destination) -> Unit = backStack::navigate
    var capturing by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showingShortcuts by rememberSaveable { mutableStateOf(false) }
    var pendingTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTimerTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRunId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingProjectFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDraft by rememberSaveable(stateSaver = InboxDraftSaver) { mutableStateOf<InboxDraft?>(null) }
    var focusRequested by remember { mutableStateOf(false) }
    // Focus hides navigation so only the running session is on screen (spec §6 Focus mode).
    var focusing by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val syncViewModel = koinViewModel<SyncViewModel>()
    val syncStatus by syncViewModel.status.collectAsStateWithLifecycle()
    val conversions = koinViewModel<InboxConversionViewModel>()
    LaunchedEffect(conversions) { conversions.undone.collect { navigate(Destination.INBOX) } }

    NotificationLinksHandler(
        onOpenTask = { id ->
            pendingTaskId = id
            navigate(Destination.TASKS)
        },
        onNavigate = navigate,
    )

    // System back (button, gesture, Esc on desktop) returns to the previous section instead of closing the app.
    BackHandler(enabled = backStack.canGoBack) { backStack.goBack() }

    val content: @Composable (Modifier) -> Unit = { modifier ->
        DestinationContent(
            destination = current,
            appInfo = appInfo,
            settings = settings,
            actions = actions,
            onNavigate = navigate,
            pendingTaskId = pendingTaskId,
            onOpenTask = { id ->
                pendingTaskId = id
                navigate(Destination.TASKS)
            },
            onPendingTaskHandled = { pendingTaskId = null },
            pendingTimerTaskId = pendingTimerTaskId,
            onStartTimer = { id ->
                pendingTimerTaskId = id
                navigate(Destination.TIMER)
            },
            onPendingTimerTaskHandled = { pendingTimerTaskId = null },
            onFocusModeChange = { focusing = it },
            focusRequested = focusRequested,
            onFocusRequestHandled = { focusRequested = false },
            pendingRunId = pendingRunId,
            onOpenRun = { id ->
                pendingRunId = id
                navigate(Destination.ROUTINES)
            },
            onPendingRunHandled = { pendingRunId = null },
            pendingProjectFilter = pendingProjectFilter,
            onOpenProjectTasks = { id ->
                pendingProjectFilter = id
                navigate(Destination.TASKS)
            },
            onPendingProjectHandled = { pendingProjectFilter = null },
            onConvert = { draft ->
                pendingDraft = draft
                when (draft.type) {
                    ConversionType.PROJECT -> navigate(Destination.PROJECTS)
                    ConversionType.EVENT -> navigate(Destination.CALENDAR)
                    ConversionType.ROUTINE -> navigate(Destination.ROUTINES)
                    ConversionType.GOAL -> navigate(Destination.GOALS)
                }
            },
            conversion =
                InboxConversion(
                    pending = pendingDraft,
                    onTaken = { pendingDraft = null },
                    onSaved = conversions::saved,
                ),
            modifier = modifier,
        )
    }

    WindowsCommandsHandler(
        onCapture = { capturing = true },
        onSearch = { searching = true },
        onFocusRequested = { focusRequested = true },
        navigate = navigate,
    )

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        if (syncStatus.problem == SyncProblem.SIGNED_OUT) {
            SessionExpiredBanner()
        }
        QuickCaptureMessages()
        ShowMessages(conversions.messages)
        if (capturing) QuickCaptureDialog(onDismiss = { capturing = false })
        if (showingShortcuts) ShortcutsDialog(onDismiss = { showingShortcuts = false })
        if (searching) {
            ShellPalette(
                onCapture = { capturing = true },
                onTaskFound = { pendingTaskId = it },
                navigate = navigate,
                onDismiss = { searching = false },
            )
        }

        when (AppTheme.platformStyle) {
            PlatformStyle.DESKTOP -> {
                DesktopShell(
                    current = current,
                    focusing = focusing,
                    snackbarHostState = snackbarHostState,
                    navigate = navigate,
                    onCapture = { capturing = true },
                    onSearch = { searching = true },
                    onShortcuts = { showingShortcuts = true },
                    content = content,
                )
            }

            PlatformStyle.MOBILE -> {
                MobileShell(
                    current = current,
                    focusing = focusing,
                    snackbarHostState = snackbarHostState,
                    navigate = navigate,
                    onCapture = { capturing = true },
                    onSearch = { searching = true },
                    content = content,
                )
            }
        }
    }
}

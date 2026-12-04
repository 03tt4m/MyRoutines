package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.BackStack
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.navigation.destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.capture
import it.matteopinna.myroutines.app.resources.command_capture
import it.matteopinna.myroutines.app.resources.command_capture_keywords
import it.matteopinna.myroutines.app.resources.search
import it.matteopinna.myroutines.app.settings.AppSettings
import it.matteopinna.myroutines.app.settings.SettingsActions
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.app.windows.ShortcutAction
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.InboxDraftSaver
import it.matteopinna.myroutines.designsystem.component.LocalSnackbarHostState
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.presentation.Command
import it.matteopinna.myroutines.feature.search.presentation.CommandPalette
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureDialog
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureMessages
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.engine.NotificationLinks
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val SIDEBAR_COMPACT_BELOW = 1200.dp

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
    val desktopDestinations = remember { Destination.entries.filter { it.onDesktop } }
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

    // Global shortcuts and tray entries of the Windows host (null on Android).
    val windows = LocalWindowsIntegration.current
    LaunchedEffect(windows) {
        windows?.commands?.collect { action ->
            when (action) {
                ShortcutAction.CAPTURE -> {
                    capturing = true
                }

                ShortcutAction.PALETTE -> {
                    searching = true
                }

                ShortcutAction.TODAY -> {
                    navigate(Destination.TODAY)
                }

                ShortcutAction.PLANNER -> {
                    navigate(Destination.PLANNER)
                }

                ShortcutAction.TIMER -> {
                    navigate(Destination.TIMER)
                }

                ShortcutAction.FOCUS -> {
                    focusRequested = true
                    navigate(Destination.TIMER)
                }
            }
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        if (syncStatus.problem == SyncProblem.SIGNED_OUT) {
            SessionExpiredBanner()
        }
        QuickCaptureMessages()
        ShowMessages(conversions.messages)
        if (capturing) QuickCaptureDialog(onDismiss = { capturing = false })
        if (showingShortcuts) ShortcutsDialog(onDismiss = { showingShortcuts = false })
        if (searching) {
            val captureTitle = stringResource(Res.string.command_capture)
            val captureKeywords = stringResource(Res.string.command_capture_keywords)
            val destinations = Destination.entries.filter { it.onDesktop }
            val labels = destinations.map { stringResource(it.label) }
            val commands =
                remember(labels, captureTitle, captureKeywords) {
                    listOf(
                        Command(
                            id = "capture",
                            title = captureTitle,
                            icon = Icons.Rounded.Add,
                            keywords = captureKeywords.split(' '),
                            run = { capturing = true },
                        ),
                    ) +
                        destinations.mapIndexed { index, destination ->
                            Command(
                                id = "go:${destination.name}",
                                title = labels[index],
                                icon = destination.icon,
                                run = { navigate(destination) },
                            )
                        }
                }
            CommandPalette(
                commands = commands,
                onOpenResult = { result ->
                    if (result.kind == SearchKind.TASK) pendingTaskId = result.id
                    navigate(result.kind.destination())
                },
                onDismiss = { searching = false },
            )
        }

        when (AppTheme.platformStyle) {
            PlatformStyle.DESKTOP -> {
                // The key handler is on the whole window: a Box without focus (the old version) never saw the keys,
                // so Ctrl+K, Ctrl+Z and the others did nothing unless a text field happened to be focused.
                Box(
                    Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            desktopShortcut(
                                event = event,
                                destinations = desktopDestinations,
                                onCapture = { capturing = true },
                                onSearch = { searching = true },
                                onShortcuts = { showingShortcuts = true },
                                onNavigate = navigate,
                                onUndo = { snackbarHostState.currentSnackbarData?.performAction() != null },
                            )
                        },
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val compact = maxWidth < SIDEBAR_COMPACT_BELOW
                        Row(Modifier.fillMaxSize()) {
                            if (!focusing) {
                                Sidebar(
                                    current = current,
                                    compact = compact,
                                    onSelect = navigate,
                                    onCapture = { capturing = true },
                                    onSearch = { searching = true },
                                    sync = windows?.sync,
                                )
                            }
                            content(Modifier.weight(1f).fillMaxSize())
                        }
                        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(24.dp))
                    }
                }
            }

            PlatformStyle.MOBILE -> {
                Scaffold(
                    bottomBar = { if (!focusing) MobileBottomBar(current = current, onSelect = navigate) },
                    floatingActionButton = {
                        if (!focusing) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
                            ) {
                                SmallFloatingActionButton(onClick = { searching = true }) {
                                    Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.search))
                                }
                                FloatingActionButton(onClick = { capturing = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.capture))
                                }
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { padding ->
                    Box(Modifier.padding(padding)) { content(Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

@Composable
private fun MobileBottomBar(current: Destination, onSelect: (Destination) -> Unit) {
    // Sections outside the bar keep "Menu" highlighted, so the user always sees where they are.
    val selected = if (current.inMobileBar) current else Destination.MENU
    NavigationBar {
        Destination.entries.filter { it.inMobileBar }.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

private val DIGIT_KEYS =
    listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)

private fun Key.sectionIndex(): Int? = DIGIT_KEYS.indexOf(this).takeIf { it >= 0 }

/**
 * The keyboard shortcuts of the Windows window (style guide): Ctrl+N capture, Ctrl+K search, Ctrl+Z undo of the
 * action offered by the snackbar, Ctrl+/ list, Ctrl+1..9 sections. Returns true when the key was used.
 */
private fun desktopShortcut(
    event: KeyEvent,
    destinations: List<Destination>,
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    onShortcuts: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onUndo: () -> Boolean,
): Boolean {
    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return false
    return when {
        event.key == Key.N -> {
            onCapture()
            true
        }

        event.key == Key.K -> {
            onSearch()
            true
        }

        event.key == Key.Z -> {
            onUndo()
        }

        event.key == Key.Slash -> {
            onShortcuts()
            true
        }

        event.key.sectionIndex() != null -> {
            val target = destinations.getOrNull(event.key.sectionIndex() ?: -1)
            if (target != null) {
                onNavigate(target)
                true
            } else {
                false
            }
        }

        else -> {
            false
        }
    }
}

/** A tap on a notification (system or center) opens what it is about. */
@Composable
private fun NotificationLinksHandler(onOpenTask: (String) -> Unit, onNavigate: (Destination) -> Unit) {
    val links = koinInject<NotificationLinks>()
    val request by links.requests.collectAsState()
    LaunchedEffect(request) {
        val current = request ?: return@LaunchedEffect
        val id = current.id
        when (current.target) {
            LinkTarget.TASK -> if (id != null) onOpenTask(id) else onNavigate(Destination.TASKS)
            LinkTarget.EVENT -> onNavigate(Destination.CALENDAR)
            LinkTarget.ROUTINE -> onNavigate(Destination.ROUTINES)
            LinkTarget.TIMER -> onNavigate(Destination.TIMER)
            null -> onNavigate(Destination.NOTIFICATIONS)
        }
        links.handled()
    }
}

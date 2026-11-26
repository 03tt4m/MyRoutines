package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.BackStack
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.capture
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.designsystem.component.LocalSnackbarHostState
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureDialog
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureMessages
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.engine.NotificationLinks
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private val SIDEBAR_COMPACT_BELOW = 1200.dp

/** Desktop: sidebar on the left. Mobile: bottom bar, with every other section reachable from Menu. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun AppShell(
    appInfo: AppInfo,
    appearance: AppearanceSettings,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAmoledChanged: (Boolean) -> Unit,
) {
    val backStack = rememberSaveable(saver = BackStack.Saver) { BackStack() }
    val current = backStack.current
    val navigate: (Destination) -> Unit = backStack::navigate
    var capturing by rememberSaveable { mutableStateOf(false) }
    var pendingTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTimerTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRunId by rememberSaveable { mutableStateOf<String?>(null) }
    // Focus hides navigation so only the running session is on screen (spec §6 Focus mode).
    var focusing by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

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
            appearance = appearance,
            onNavigate = navigate,
            onThemeModeSelected = onThemeModeSelected,
            onAmoledChanged = onAmoledChanged,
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
            pendingRunId = pendingRunId,
            onOpenRun = { id ->
                pendingRunId = id
                navigate(Destination.ROUTINES)
            },
            onPendingRunHandled = { pendingRunId = null },
            modifier = modifier,
        )
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        QuickCaptureMessages()
        if (capturing) QuickCaptureDialog(onDismiss = { capturing = false })

        when (AppTheme.platformStyle) {
            PlatformStyle.DESKTOP -> {
                BoxWithConstraints(
                    Modifier.fillMaxSize().onPreviewKeyEvent { event ->
                        // Ctrl+N: quick capture from anywhere (style guide keyboard shortcuts).
                        val isCapture = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.N
                        if (isCapture) capturing = true
                        isCapture
                    },
                ) {
                    val compact = maxWidth < SIDEBAR_COMPACT_BELOW
                    Row(Modifier.fillMaxSize()) {
                        if (!focusing) {
                            Sidebar(current = current, compact = compact, onSelect = navigate, onCapture = {
                                capturing = true
                            })
                        }
                        content(Modifier.weight(1f).fillMaxSize())
                    }
                    SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(24.dp))
                }
            }

            PlatformStyle.MOBILE -> {
                Scaffold(
                    bottomBar = { if (!focusing) MobileBottomBar(current = current, onSelect = navigate) },
                    floatingActionButton = {
                        if (!focusing) {
                            FloatingActionButton(onClick = { capturing = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.capture))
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

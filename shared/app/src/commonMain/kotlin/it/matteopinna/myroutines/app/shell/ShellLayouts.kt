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
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.features.menuGroups
import it.matteopinna.myroutines.app.features.visibleDestinations
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.capture
import it.matteopinna.myroutines.app.resources.search
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.designsystem.component.LocalSelectAll
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

private val SIDEBAR_COMPACT_BELOW = 1200.dp

/** Windows window: sidebar on the left, keyboard shortcuts on the whole window. */
@Composable
internal fun DesktopShell(
    current: Destination,
    focusing: Boolean,
    snackbarHostState: SnackbarHostState,
    navigate: (Destination) -> Unit,
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    onShortcuts: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val destinations = menuGroups().flatMap { it.items }
    val integration = LocalWindowsIntegration.current
    val sync = integration?.sync
    val onKey by rememberUpdatedState { event: KeyEvent ->
        desktopShortcut(
            event = event,
            destinations = destinations,
            onCapture = onCapture,
            onSearch = onSearch,
            onShortcuts = onShortcuts,
            onNavigate = navigate,
            onUndo = { snackbarHostState.currentSnackbarData?.performAction() != null },
        )
    }
    val selectAll = LocalSelectAll.current
    DisposableEffect(integration, selectAll) {
        integration?.keys?.handler = { onKey(it) }
        integration?.keys?.unusedHandler = { isSelectAll(it) && selectAll.selectAll() }
        onDispose {
            integration?.keys?.handler = null
            integration?.keys?.unusedHandler = null
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < SIDEBAR_COMPACT_BELOW
        Row(Modifier.fillMaxSize()) {
            if (!focusing) {
                Sidebar(
                    current = current,
                    compact = compact,
                    onSelect = navigate,
                    onCapture = onCapture,
                    onSearch = onSearch,
                    sync = sync,
                )
            }
            content(Modifier.weight(1f).fillMaxSize())
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

/** Android: bottom bar, floating search and capture buttons. */
@Composable
internal fun MobileShell(
    current: Destination,
    focusing: Boolean,
    snackbarHostState: SnackbarHostState,
    navigate: (Destination) -> Unit,
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        bottomBar = { if (!focusing) MobileBottomBar(current = current, onSelect = navigate) },
        floatingActionButton = {
            if (!focusing) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
                ) {
                    SmallFloatingActionButton(onClick = onSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.search))
                    }
                    FloatingActionButton(onClick = onCapture) {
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

@Composable
private fun MobileBottomBar(current: Destination, onSelect: (Destination) -> Unit) {
    // Sections outside the bar keep "Menu" highlighted, so the user always sees where they are.
    val selected = if (current.inMobileBar) current else Destination.MENU
    NavigationBar {
        visibleDestinations().filter { it.inMobileBar }.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = {
                    // Notifications live in the Menu on a phone, so the Menu carries their count.
                    BadgedBox(
                        badge = {
                            when (destination) {
                                Destination.MENU -> UnreadBadge(unreadNotifications())
                                Destination.INBOX -> UnreadBadge(inboxToSort())
                                else -> Unit
                            }
                        },
                    ) {
                        Icon(destination.icon, contentDescription = null)
                    }
                },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

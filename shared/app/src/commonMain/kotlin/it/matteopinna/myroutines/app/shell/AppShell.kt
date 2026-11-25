package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

private val SIDEBAR_COMPACT_BELOW = 1200.dp

/** Desktop: sidebar on the left. Mobile: bottom bar, with every other section reachable from Menu. */
@Composable
internal fun AppShell(
    appInfo: AppInfo,
    appearance: AppearanceSettings,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAmoledChanged: (Boolean) -> Unit,
) {
    var current by rememberSaveable { mutableStateOf(Destination.TODAY) }
    val content: @Composable (Modifier) -> Unit = { modifier ->
        DestinationContent(
            destination = current,
            appInfo = appInfo,
            appearance = appearance,
            onNavigate = { current = it },
            onThemeModeSelected = onThemeModeSelected,
            onAmoledChanged = onAmoledChanged,
            modifier = modifier,
        )
    }

    when (AppTheme.platformStyle) {
        PlatformStyle.DESKTOP -> {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxWidth < SIDEBAR_COMPACT_BELOW
                Row(Modifier.fillMaxSize()) {
                    Sidebar(current = current, compact = compact, onSelect = { current = it })
                    content(Modifier.weight(1f).fillMaxSize())
                }
            }
        }

        PlatformStyle.MOBILE -> {
            Scaffold(
                bottomBar = { MobileBottomBar(current = current, onSelect = { current = it }) },
            ) { padding ->
                Box(Modifier.padding(padding)) { content(Modifier.fillMaxSize()) }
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

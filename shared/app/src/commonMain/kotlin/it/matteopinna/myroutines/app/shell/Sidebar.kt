package it.matteopinna.myroutines.app.shell

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.features.visibleDestinations
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.app_name
import it.matteopinna.myroutines.app.resources.capture
import it.matteopinna.myroutines.app.resources.search
import it.matteopinna.myroutines.app.resources.search_shortcut
import it.matteopinna.myroutines.app.windows.SyncQuickAction
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import org.jetbrains.compose.resources.stringResource

private val SIDEBAR_WIDTH = 232.dp

private val SIDEBAR_COMPACT_WIDTH = 72.dp

@Composable
internal fun Sidebar(
    current: Destination,
    compact: Boolean,
    onSelect: (Destination) -> Unit,
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    sync: SyncQuickAction? = null,
) {
    val colors = MaterialTheme.colorScheme
    val edge = colors.outlineVariant
    val inset = Modifier.padding(horizontal = if (compact) 12.dp else 16.dp)
    // Anima la larghezza quando la finestra passa sopra/sotto i 1200px (sidebar larga ↔ compatta).
    val sidebarWidth by animateFloatAsState(
        targetValue = if (compact) SIDEBAR_COMPACT_WIDTH.value else SIDEBAR_WIDTH.value,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    )
    Column(
        modifier =
            Modifier
                .width(sidebarWidth.dp)
                .fillMaxHeight()
                .background(colors.surfaceContainer)
                .drawBehind {
                    drawLine(edge, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                }.verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!compact) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                modifier = inset,
            )
            Spacer(Modifier.height(20.dp))
        }
        SidebarActions(compact, onCapture, onSearch, inset)
        visibleDestinations().filter { it.onDesktop }.groupBy { it.group }.forEach { (group, destinations) ->
            if (!compact) {
                Text(
                    text = stringResource(group.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }
            destinations.forEach { destination ->
                SidebarItem(
                    destination,
                    selected = destination == current,
                    compact = compact,
                    onClick = { onSelect(destination) },
                )
            }
        }
        // Quick sync (Windows only): one tap, and the label says how it ended.
        sync?.let { action -> SyncQuickRow(action, compact) }
    }
}

/** Toolbar "sync now": the icon spins while a pass runs, then the outcome stays visible for a few seconds. */
@Composable
private fun SyncQuickRow(action: SyncQuickAction, compact: Boolean) {
    val status by action.status.collectAsState()
    val colors = MaterialTheme.colorScheme
    val (icon, label, tint) = syncPresentation(status)
    val description = stringResource(label)
    val iconTint = tint ?: colors.onSurface
    if (compact) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconButton(onClick = action::request) {
                Icon(icon, contentDescription = description, tint = iconTint)
            }
        }
    } else {
        OutlinedButton(onClick = action::request, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = iconTint)
            Spacer(Modifier.width(8.dp))
            Text(
                description,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                color = iconTint,
            )
        }
    }
}

/** The main action and the search, at the top of the sidebar (style guide). */
@Composable
private fun ColumnScope.SidebarActions(compact: Boolean, onCapture: () -> Unit, onSearch: () -> Unit, inset: Modifier) {
    val colors = MaterialTheme.colorScheme
    val edge = colors.outlineVariant
    // Main action, always visible at the top (style guide).
    if (compact) {
        FilledIconButton(onClick = onCapture, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.capture))
        }
    } else {
        Button(
            onClick = onCapture,
            shape = MaterialTheme.shapes.small,
            modifier = inset.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.capture))
        }
    }
    if (compact) {
        IconButton(onClick = onSearch, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.search))
        }
    } else {
        OutlinedButton(
            onClick = onSearch,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, edge),
            modifier = inset.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.search), modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.search_shortcut), color = colors.onSurfaceVariant)
        }
    }
}

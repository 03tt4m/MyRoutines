package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.app_name
import it.matteopinna.myroutines.app.resources.capture
import it.matteopinna.myroutines.app.resources.search
import it.matteopinna.myroutines.app.resources.search_shortcut
import it.matteopinna.myroutines.designsystem.theme.AppTheme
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
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            Modifier
                .width(if (compact) SIDEBAR_COMPACT_WIDTH else SIDEBAR_WIDTH)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!compact) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(20.dp))
        }
        // Main action, always visible at the top (style guide).
        if (compact) {
            FilledIconButton(onClick = onCapture, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.capture))
            }
        } else {
            Button(onClick = onCapture, modifier = Modifier.fillMaxWidth()) {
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
            OutlinedButton(onClick = onSearch, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.search), modifier = Modifier.weight(1f))
                Text(stringResource(Res.string.search_shortcut), color = colors.onSurfaceVariant)
            }
        }
        Destination.entries.filter { it.onDesktop }.groupBy { it.group }.forEach { (group, destinations) ->
            if (!compact) {
                Text(
                    text = stringResource(group.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp),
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
    }
}

@Composable
private fun SidebarItem(destination: Destination, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.primary else colors.onSurfaceVariant
    val label = stringResource(destination.label)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(if (selected) colors.secondaryContainer else colors.background)
                .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick)
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Icon(
            destination.icon,
            contentDescription = if (compact) label else null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        if (!compact) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            )
        }
    }
}

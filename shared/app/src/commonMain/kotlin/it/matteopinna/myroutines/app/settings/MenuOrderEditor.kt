package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.navigation.MenuLayout
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_menu_order
import it.matteopinna.myroutines.app.resources.settings_menu_order_hint
import it.matteopinna.myroutines.app.resources.settings_menu_reset
import it.matteopinna.myroutines.app.resources.settings_move_down
import it.matteopinna.myroutines.app.resources.settings_move_up
import it.matteopinna.myroutines.designsystem.component.TextButton
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Arrows to move the headings of the menu and the pages under them. */
@Composable
internal fun MenuOrderEditor() {
    val repository = koinInject<MenuLayoutRepository>()
    val scope = rememberCoroutineScope()
    val layout by remember(repository) { repository.observe() }.collectAsStateWithLifecycle(MenuLayout())
    val save: (MenuLayout) -> Unit = { scope.launch { repository.set(it) } }
    val all = layout.destinations
    Column {
        Text(stringResource(Res.string.settings_menu_order), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.settings_menu_order_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        layout.groups.forEachIndexed { index, group ->
            MoveRow(
                text = stringResource(group.group.label),
                heading = true,
                canUp = index > 0,
                canDown = index < layout.groups.lastIndex,
            ) { save(layout.moved(group.group, it)) }
            group.items.forEach { destination ->
                MoveRow(
                    text = stringResource(destination.label),
                    heading = false,
                    canUp = index > 0 || destination != all.firstOrNull(),
                    canDown = index < layout.groups.lastIndex || destination != all.lastOrNull(),
                ) { save(layout.moved(destination, it)) }
            }
        }
        TextButton(onClick = { scope.launch { repository.reset() } }) {
            Text(stringResource(Res.string.settings_menu_reset))
        }
    }
}

@Composable
private fun MoveRow(text: String, heading: Boolean, canUp: Boolean, canDown: Boolean, onMove: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = if (heading) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(start = if (heading) 0.dp else 16.dp),
        )
        IconButton(onClick = { onMove(-1) }, enabled = canUp) {
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(Res.string.settings_move_up) + ": " + text,
            )
        }
        IconButton(onClick = { onMove(1) }, enabled = canDown) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.settings_move_down) + ": " + text,
            )
        }
    }
}

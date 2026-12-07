package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.tray_capture
import it.matteopinna.myroutines.app.resources.tray_focus
import it.matteopinna.myroutines.app.resources.tray_menu
import it.matteopinna.myroutines.app.resources.tray_menu_hint
import it.matteopinna.myroutines.app.resources.tray_mini_full
import it.matteopinna.myroutines.app.resources.tray_mini_today
import it.matteopinna.myroutines.app.resources.tray_planner
import it.matteopinna.myroutines.app.resources.tray_timer
import it.matteopinna.myroutines.app.resources.tray_today
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val TrayMenuItem.label: StringResource
    get() =
        when (this) {
            TrayMenuItem.CAPTURE -> Res.string.tray_capture
            TrayMenuItem.TIMER -> Res.string.tray_timer
            TrayMenuItem.FOCUS -> Res.string.tray_focus
            TrayMenuItem.TODAY -> Res.string.tray_today
            TrayMenuItem.PLANNER -> Res.string.tray_planner
            TrayMenuItem.MINI_TODAY -> Res.string.tray_mini_today
            TrayMenuItem.MINI_FULL -> Res.string.tray_mini_full
        }

/** Which entries the tray menu has. */
@Composable
internal fun TrayMenuChoices(shown: Set<TrayMenuItem>, onChange: (TrayMenuItem, Boolean) -> Unit) {
    Column {
        Text(stringResource(Res.string.tray_menu), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.tray_menu_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TrayMenuItem.entries.forEach { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = item in shown, role = Role.Checkbox) { onChange(item, it) }
                    .padding(vertical = AppTheme.spacing.item),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = item in shown, onCheckedChange = null)
                Text(stringResource(item.label), Modifier.padding(start = AppTheme.spacing.item))
            }
        }
    }
}

package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.layout.SectionLayout
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.dialog_close
import it.matteopinna.myroutines.designsystem.resources.layout_move_down
import it.matteopinna.myroutines.designsystem.resources.layout_move_up
import org.jetbrains.compose.resources.stringResource

/** A ready-made layout the user can pick with one tap. */
class LayoutPreset<T : Enum<T>>(
    val label: String,
    val layout: SectionLayout<T>,
)

/**
 * Shows, hides and orders the blocks of a page: arrows to move, a switch to show. Each change is passed to
 * [onChange] at once, so the page behind updates while the dialog is open. [note] adds a line under a block.
 */
@Composable
fun <T : Enum<T>> SectionLayoutDialog(
    title: String,
    hint: String,
    layout: SectionLayout<T>,
    presets: List<LayoutPreset<T>>,
    label: @Composable (T) -> String,
    onChange: (SectionLayout<T>) -> Unit,
    onDismiss: () -> Unit,
    note: @Composable (T) -> String? = { null },
    footer: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = layout == preset.layout,
                            onClick = { onChange(preset.layout) },
                            label = { Text(preset.label) },
                        )
                    }
                }
                layout.order.forEachIndexed { index, section ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(label(section), style = MaterialTheme.typography.bodyMedium)
                            note(section)?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onChange(layout.moved(section, -1)) }, enabled = index > 0) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                contentDescription = stringResource(Res.string.layout_move_up),
                            )
                        }
                        IconButton(
                            onClick = { onChange(layout.moved(section, 1)) },
                            enabled = index < layout.order.lastIndex,
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(Res.string.layout_move_down),
                            )
                        }
                        Switch(
                            checked = section !in layout.hidden,
                            onCheckedChange = { onChange(layout.toggled(section)) },
                        )
                    }
                }
                footer?.invoke()
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dialog_close)) } },
    )
}

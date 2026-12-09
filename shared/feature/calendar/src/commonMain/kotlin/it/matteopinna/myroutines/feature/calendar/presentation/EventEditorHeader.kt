package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditButton
import it.matteopinna.myroutines.designsystem.component.EditorMode
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.stringResource

/** Back, "Modifica" and delete on the page; "Annulla" and "Salva" on the form. */
@Composable
internal fun EventEditorHeader(
    mode: EditorMode,
    canDelete: Boolean,
    loaded: Boolean,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = mode.leave) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Row(Modifier.weight(1f)) {}
        if (!mode.editing && loaded) EditButton(mode.edit)
        if (canDelete) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (mode.editing) {
            CancelButton(mode.leave)
            Button(onClick = onSave, enabled = loaded) { Text(stringResource(Res.string.save)) }
        }
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.label_new_category
import it.matteopinna.myroutines.feature.tasks.resources.label_new_category_action
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource

/** The menu of [LinkPicker]; [onNew] is null when new items cannot be created from here. */
@Composable
internal fun <T> LinkMenu(
    expanded: Boolean,
    items: List<T>,
    noneLabel: String,
    name: (T) -> String,
    color: ((T) -> Int)?,
    onDismiss: () -> Unit,
    onSelected: (T?) -> Unit,
    onNew: (() -> Unit)?,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text(noneLabel) }, onClick = {
            onDismiss()
            onSelected(null)
        })
        items.forEach { item ->
            DropdownMenuItem(
                text = { Text(name(item)) },
                leadingIcon = color?.let { pick -> { ColorDot(labelColor(pick(item))) } },
                onClick = {
                    onDismiss()
                    onSelected(item)
                },
            )
        }
        if (onNew != null) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.label_new_category_action)) },
                onClick = {
                    onDismiss()
                    onNew()
                },
            )
        }
    }
}

@Composable
internal fun NewLinkDialog(
    name: String,
    onName: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.label_new_category)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onName,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = name.isNotBlank()) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

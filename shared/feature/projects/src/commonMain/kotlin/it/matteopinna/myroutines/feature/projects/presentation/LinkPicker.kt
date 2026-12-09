package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import it.matteopinna.myroutines.designsystem.component.OutlinedButton

/** A button that opens the list of things not linked yet. */
@Composable
internal fun <T> LinkPicker(
    label: String,
    icon: ImageVector,
    empty: String,
    choices: List<T>,
    title: (T) -> String,
    onPick: (T) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { picking = true }) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Text(label, Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
        DropdownMenu(expanded = picking, onDismissRequest = { picking = false }) {
            if (choices.isEmpty()) {
                DropdownMenuItem(text = { Text(empty) }, enabled = false, onClick = {})
            }
            choices.forEach { choice ->
                DropdownMenuItem(text = { Text(title(choice)) }, onClick = {
                    picking = false
                    onPick(choice)
                })
            }
        }
    }
}

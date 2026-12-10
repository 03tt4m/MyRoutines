package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_new
import it.matteopinna.myroutines.feature.tasks.resources.checklist_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChecklistHeader(onNew: () -> Unit) {
    PageHeader(stringResource(Res.string.checklist_title)) {
        Button(onClick = onNew) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(stringResource(Res.string.checklist_new), Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}

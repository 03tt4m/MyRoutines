package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_attach_file
import it.matteopinna.myroutines.feature.projects.resources.docs_attaching
import org.jetbrains.compose.resources.stringResource

/** What happened when the user asked to put a file in the project's Drive folder. */
sealed interface ProjectAttachment {
    data class Uploaded(
        val name: String,
        val url: String,
    ) : ProjectAttachment

    data object Cancelled : ProjectAttachment

    data object NotConnected : ProjectAttachment

    data object TooLarge : ProjectAttachment

    data object Failed : ProjectAttachment
}

@Composable
internal fun AttachFileButton(uploading: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = !uploading) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(
            stringResource(if (uploading) Res.string.docs_attaching else Res.string.docs_attach_file),
            Modifier.padding(start = ButtonDefaults.IconSpacing),
        )
    }
}

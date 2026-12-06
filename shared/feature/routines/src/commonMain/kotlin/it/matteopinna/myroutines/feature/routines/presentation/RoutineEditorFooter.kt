package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import org.jetbrains.compose.resources.stringResource

/** The link between routines, for a saved one, and the notes: siblings of the editor column. */
@Composable
internal fun RoutineEditorFooter(
    routine: Routine,
    others: List<Routine>,
    viewModel: RoutineEditorViewModel,
    onCopied: (String) -> Unit,
) {
    if (!viewModel.isNew) {
        RoutineLinkCard(
            routine = routine,
            source = others.firstOrNull { it.id == routine.link?.sourceId },
            onUpdate = viewModel::update,
            onCreateCopy = { viewModel.createLinkedCopy(onCopied) },
        )
    }
    OutlinedTextField(
        value = routine.notes,
        onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
        label = { Text(stringResource(Res.string.editor_notes)) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

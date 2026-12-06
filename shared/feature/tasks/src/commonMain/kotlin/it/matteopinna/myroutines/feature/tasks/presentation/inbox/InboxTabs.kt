package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_tab_inbox
import it.matteopinna.myroutines.feature.tasks.resources.inbox_tab_notes
import org.jetbrains.compose.resources.stringResource

/** What is still to sort, and what was kept as ideas, notes, links and references. */
@Composable
internal fun InboxTabs(selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = selected == 0,
            onClick = { onSelect(0) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            label = { Text(stringResource(Res.string.inbox_tab_inbox)) },
        )
        SegmentedButton(
            selected = selected == 1,
            onClick = { onSelect(1) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            label = { Text(stringResource(Res.string.inbox_tab_notes)) },
        )
    }
}

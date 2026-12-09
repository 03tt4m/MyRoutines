package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_tab_inbox
import it.matteopinna.myroutines.feature.tasks.resources.inbox_tab_notes
import org.jetbrains.compose.resources.stringResource

/** What is still to sort, and what was kept as ideas, notes, links and references. */
@Composable
internal fun InboxTabs(selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    SegmentedPills(
        options = listOf(stringResource(Res.string.inbox_tab_inbox), stringResource(Res.string.inbox_tab_notes)),
        selected = selected,
        onSelected = onSelect,
        modifier = modifier.widthIn(max = 384.dp),
    )
}

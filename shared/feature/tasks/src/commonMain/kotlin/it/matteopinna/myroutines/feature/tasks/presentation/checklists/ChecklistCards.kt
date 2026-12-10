package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.ChecklistProgress
import it.matteopinna.myroutines.database.StandaloneChecklist
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_empty
import org.jetbrains.compose.resources.stringResource

/** One card with a row per checklist: name, its context and how many items are ticked ("2/4"). */
@Composable
internal fun ChecklistCards(
    lists: List<StandaloneChecklist>,
    progress: Map<String, ChecklistProgress>,
    selectedId: String?,
    onOpen: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(Modifier.clip(MaterialTheme.shapes.medium).background(colors.surfaceContainerLow)) {
        itemsIndexed(lists, key = { _, list -> list.id }) { index, list ->
            val done = progress[list.id]
            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (list.id == selectedId) colors.secondaryContainer else colors.surfaceContainerLow)
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { onOpen(list.id) }
                    .padding(AppTheme.spacing.cardPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(list.title, style = MaterialTheme.typography.titleMedium)
                    ChecklistContext.fromStored(list.context)?.let {
                        Text(
                            stringResource(it.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "${done?.done ?: 0}/${done?.total ?: 0}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun ChecklistList(
    lists: List<StandaloneChecklist>,
    progress: Map<String, ChecklistProgress>,
    selectedId: String?,
    onOpen: (String) -> Unit,
) {
    if (lists.isEmpty()) {
        EmptyState(stringResource(Res.string.checklist_empty))
    } else {
        ChecklistCards(lists, progress, selectedId, onOpen)
    }
}

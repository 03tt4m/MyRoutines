package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.today_completed
import org.jetbrains.compose.resources.stringResource

/** "Attività completate": the tasks finished today, closed until asked for. */
internal fun LazyListScope.completedItems(
    completed: List<Task>,
    open: Boolean,
    onToggleOpen: () -> Unit,
    row: @Composable (Task) -> Unit,
) {
    if (completed.isEmpty()) return
    item(key = "completed-header") {
        TextButton(onClick = onToggleOpen) {
            Text(stringResource(Res.string.today_completed, completed.size) + if (open) "  ▲" else "  ▼")
        }
    }
    if (open) items(completed, key = { "completed-${it.id}" }) { row(it) }
}

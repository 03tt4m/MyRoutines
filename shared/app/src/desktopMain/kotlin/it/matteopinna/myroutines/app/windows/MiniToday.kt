package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.mini_today_empty
import it.matteopinna.myroutines.app.resources.mini_today_failed
import it.matteopinna.myroutines.app.resources.mini_today_title
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Today's tasks, completed with a tick. */
@Composable
internal fun MiniToday() {
    val viewModel = koinViewModel<MiniTodayViewModel>()
    val agenda by viewModel.agenda.collectAsStateWithLifecycle()
    val failed by viewModel.failed.collectAsStateWithLifecycle()
    val tasks = agenda ?: return
    Text(stringResource(Res.string.mini_today_title), style = MaterialTheme.typography.titleMedium)
    if (failed) {
        Text(stringResource(Res.string.mini_today_failed), color = MaterialTheme.colorScheme.error)
    }
    if (tasks.isEmpty()) Text(stringResource(Res.string.mini_today_empty))
    LazyColumn {
        items(tasks, key = { it.id }) { task ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = false, role = Role.Checkbox) { viewModel.complete(task.id) }
                    .padding(vertical = AppTheme.spacing.item),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = false, onCheckedChange = null)
                Text(
                    task.title,
                    Modifier.padding(start = AppTheme.spacing.item),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

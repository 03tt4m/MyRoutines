package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_ASK
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_COMPLETE
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_LEAVE
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_general
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_project
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** In a project: follow the general choice about subtasks, or have its own. */
@Composable
fun ProjectParentCompletion(projectId: String) {
    val settings = koinInject<ParentCompletionSettings>()
    val scope = rememberCoroutineScope()
    val chosen by
        remember(projectId) { settings.observeProject(projectId) }.collectAsStateWithLifecycle(null)
    Hint(stringResource(Res.string.parent_completion_project))
    CompletionChips(chosen) { scope.launch { settings.setProject(projectId, it) } }
}

/** Null stands for "follow the more general choice". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletionChips(chosen: ParentCompletion?, onChoose: (ParentCompletion?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        (listOf<ParentCompletion?>(null) + ParentCompletion.entries).forEach { value ->
            val label =
                when (value) {
                    null -> Res.string.parent_completion_general
                    ParentCompletion.ASK -> Res.string.parent_completion_ASK
                    ParentCompletion.COMPLETE -> Res.string.parent_completion_COMPLETE
                    ParentCompletion.LEAVE -> Res.string.parent_completion_LEAVE
                }
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = chosen == value,
                onClick = { onChoose(value) },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

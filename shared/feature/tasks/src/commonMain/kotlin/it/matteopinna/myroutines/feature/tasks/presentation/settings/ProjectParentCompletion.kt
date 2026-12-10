package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.Hint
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
    CompletionChoice("", chosen) { scope.launch { settings.setProject(projectId, it) } }
}

/** Null stands for "follow the more general choice". */
@Composable
internal fun CompletionChoice(label: String, chosen: ParentCompletion?, onChoose: (ParentCompletion?) -> Unit) {
    ChoiceField(
        label = label,
        options = listOf<ParentCompletion?>(null) + ParentCompletion.entries,
        selected = chosen,
        optionLabel = { stringResource(it.label()) },
        onSelected = onChoose,
    )
}

private fun ParentCompletion?.label() =
    when (this) {
        null -> Res.string.parent_completion_general
        ParentCompletion.ASK -> Res.string.parent_completion_ASK
        ParentCompletion.COMPLETE -> Res.string.parent_completion_COMPLETE
        ParentCompletion.LEAVE -> Res.string.parent_completion_LEAVE
    }

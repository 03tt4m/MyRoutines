package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskCompletionRule
import it.matteopinna.myroutines.feature.tasks.domain.TaskCriterion
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.criteria_all
import it.matteopinna.myroutines.feature.tasks.resources.criteria_any
import it.matteopinna.myroutines.feature.tasks.resources.criteria_checklist
import it.matteopinna.myroutines.feature.tasks.resources.criteria_subtasks
import it.matteopinna.myroutines.feature.tasks.resources.criteria_time
import it.matteopinna.myroutines.feature.tasks.resources.criteria_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

internal fun TaskCriterion.label() =
    when (this) {
        TaskCriterion.CHECKLIST -> Res.string.criteria_checklist
        TaskCriterion.SUBTASKS -> Res.string.criteria_subtasks
        TaskCriterion.TIME -> Res.string.criteria_time
    }

/** What has to be true before completing without being asked; saved as soon as it is chosen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletionCriteriaSection(taskId: String) {
    val repository = koinInject<TaskRepository>()
    val scope = rememberCoroutineScope()
    val rule by
        remember(taskId) { repository.observeCompletionRule(taskId) }
            .collectAsStateWithLifecycle(TaskCompletionRule())

    fun save(next: TaskCompletionRule) {
        scope.launch { repository.setCompletionRule(taskId, next) }
    }
    Hint(stringResource(Res.string.criteria_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TaskCriterion.entries.forEach { criterion ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = criterion in rule.criteria,
                onClick = { save(rule.toggle(criterion)) },
                label = { Text(stringResource(criterion.label())) },
            )
        }
    }
    if (rule.criteria.size > 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            listOf(false to Res.string.criteria_all, true to Res.string.criteria_any).forEach { (anyOf, text) ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = rule.anyOf == anyOf,
                    onClick = { save(rule.copy(anyOf = anyOf)) },
                    label = { Text(stringResource(text)) },
                )
            }
        }
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_ASK
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_ASK_hint
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_COMPLETE
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_COMPLETE_hint
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_LEAVE
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_LEAVE_hint
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_settings_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class ParentCompletionSettingsViewModel(
    private val settings: ParentCompletionSettings,
) : ViewModel() {
    val value: StateFlow<ParentCompletion> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ParentCompletion.DEFAULT,
        )

    fun select(value: ParentCompletion) {
        viewModelScope.launch { settings.set(value) }
    }
}

/** Settings, "Completamento del padre": what happens when a task with open subtasks is completed. */
@Composable
fun ParentCompletionSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ParentCompletionSettingsViewModel>()
    val selected by viewModel.value.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing
    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.parent_completion_settings_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 8.dp)
                    .selectableGroup(),
        ) {
            ParentCompletion.entries.forEach { value ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = value == selected,
                                role = Role.RadioButton,
                                onClick = { viewModel.select(value) },
                            ).padding(horizontal = spacing.cardPadding, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = value == selected, onClick = null)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(stringResource(labelOf(value)), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(hintOf(value)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun labelOf(value: ParentCompletion) =
    when (value) {
        ParentCompletion.ASK -> Res.string.parent_completion_ASK
        ParentCompletion.COMPLETE -> Res.string.parent_completion_COMPLETE
        ParentCompletion.LEAVE -> Res.string.parent_completion_LEAVE
    }

private fun hintOf(value: ParentCompletion) =
    when (value) {
        ParentCompletion.ASK -> Res.string.parent_completion_ASK_hint
        ParentCompletion.COMPLETE -> Res.string.parent_completion_COMPLETE_hint
        ParentCompletion.LEAVE -> Res.string.parent_completion_LEAVE_hint
    }

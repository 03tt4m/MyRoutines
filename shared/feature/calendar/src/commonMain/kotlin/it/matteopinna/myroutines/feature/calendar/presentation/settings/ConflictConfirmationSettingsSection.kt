package it.matteopinna.myroutines.feature.calendar.presentation.settings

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.domain.ConflictConfirmationPolicy
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_all
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_all_hint
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_none
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_none_hint
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_serious
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_serious_hint
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_shared
import it.matteopinna.myroutines.feature.calendar.resources.conflict_confirmation_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class ConflictConfirmationSettingsViewModel(
    private val settings: ConflictConfirmationSettings,
) : ViewModel() {
    val policy: StateFlow<ConflictConfirmationPolicy> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ConflictConfirmationPolicy.DEFAULT,
        )

    fun select(policy: ConflictConfirmationPolicy) {
        viewModelScope.launch { settings.set(policy) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** Shared editor behavior for serious overlaps, all overlaps, or no confirmation. */
@Composable
fun ConflictConfirmationSettingsSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ConflictConfirmationSettingsViewModel>()
    val selected by viewModel.policy.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.conflict_confirmation_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            ConflictConfirmationPolicy.entries.forEach { policy ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = policy == selected,
                                role = Role.RadioButton,
                                onClick = { viewModel.select(policy) },
                            ).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = policy == selected, onClick = null)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(stringResource(labelOf(policy)), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(hintOf(policy)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(Res.string.conflict_confirmation_shared),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun labelOf(policy: ConflictConfirmationPolicy): StringResource =
    when (policy) {
        ConflictConfirmationPolicy.SERIOUS -> Res.string.conflict_confirmation_serious
        ConflictConfirmationPolicy.ALL -> Res.string.conflict_confirmation_all
        ConflictConfirmationPolicy.NONE -> Res.string.conflict_confirmation_none
    }

private fun hintOf(policy: ConflictConfirmationPolicy): StringResource =
    when (policy) {
        ConflictConfirmationPolicy.SERIOUS -> Res.string.conflict_confirmation_serious_hint
        ConflictConfirmationPolicy.ALL -> Res.string.conflict_confirmation_all_hint
        ConflictConfirmationPolicy.NONE -> Res.string.conflict_confirmation_none_hint
    }

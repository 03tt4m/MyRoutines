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
import it.matteopinna.myroutines.feature.tasks.data.OverdueSettings
import it.matteopinna.myroutines.feature.tasks.domain.OverduePolicy
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_AUTO
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_MARK
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_PROPOSE
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_hint_AUTO
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_hint_MARK
import it.matteopinna.myroutines.feature.tasks.resources.overdue_policy_hint_PROPOSE
import it.matteopinna.myroutines.feature.tasks.resources.overdue_settings_title
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class OverdueSettingsViewModel(
    private val settings: OverdueSettings,
) : ViewModel() {
    val policy: StateFlow<OverduePolicy> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            OverduePolicy.DEFAULT,
        )

    fun select(policy: OverduePolicy) {
        viewModelScope.launch { settings.set(policy) }
    }
}

/** Settings, "Attività in ritardo": what the app does when a deadline passes. The original deadline always stays. */
@Composable
fun OverdueSettingsSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<OverdueSettingsViewModel>()
    val selected by viewModel.policy.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing
    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.overdue_settings_title),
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
            OverduePolicy.entries.forEach { policy ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = policy == selected,
                                role = Role.RadioButton,
                                onClick = { viewModel.select(policy) },
                            ).padding(horizontal = spacing.cardPadding, vertical = 8.dp),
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
    }
}

private fun labelOf(policy: OverduePolicy) =
    when (policy) {
        OverduePolicy.MARK -> Res.string.overdue_policy_MARK
        OverduePolicy.PROPOSE -> Res.string.overdue_policy_PROPOSE
        OverduePolicy.AUTO -> Res.string.overdue_policy_AUTO
    }

private fun hintOf(policy: OverduePolicy) =
    when (policy) {
        OverduePolicy.MARK -> Res.string.overdue_policy_hint_MARK
        OverduePolicy.PROPOSE -> Res.string.overdue_policy_hint_PROPOSE
        OverduePolicy.AUTO -> Res.string.overdue_policy_hint_AUTO
    }

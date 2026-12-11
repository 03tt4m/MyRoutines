package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.data.LeaveReminder
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerStyle
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.leave_setting
import it.matteopinna.myroutines.feature.calendar.resources.leave_setting_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_advanced_hide
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_advanced_show
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_deadlines
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_fit
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_goals
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_priority
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The four groups of factors the user can weight in the Planner score. */
enum class WeightGroup {
    DEADLINES,
    PRIORITY,
    GOALS,
    FIT,
}

class PlannerSettingsViewModel(
    private val source: PlannerSource,
    private val settings: KeyValueStore,
) : ViewModel() {
    val leaveReminder: StateFlow<Boolean> =
        settings
            .observe(LeaveReminder.KEY)
            .map(LeaveReminder::isEnabled)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    fun setLeaveReminder(enabled: Boolean) {
        viewModelScope.launch { settings.put(LeaveReminder.KEY, enabled.toString()) }
    }

    val weights: StateFlow<ScoreWeights> =
        source.observeWeights().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ScoreWeights(),
        )

    val automation: StateFlow<PlannerAutomation> =
        source.observeAutomation().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            PlannerAutomation.MANUAL,
        )

    fun setAutomation(level: PlannerAutomation) {
        viewModelScope.launch { source.setAutomation(level) }
    }

    fun selectStyle(style: PlannerStyle) {
        if (style == PlannerStyle.CUSTOM) return
        viewModelScope.launch { source.setWeights(style.weights) }
    }

    fun setWeight(group: WeightGroup, value: Int) {
        val current = weights.value
        val updated =
            when (group) {
                WeightGroup.DEADLINES -> current.copy(deadlines = value)
                WeightGroup.PRIORITY -> current.copy(priority = value)
                WeightGroup.GOALS -> current.copy(goals = value)
                WeightGroup.FIT -> current.copy(fit = value)
            }
        viewModelScope.launch { source.setWeights(updated) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/**
 * Choice of the Planner scoring style (Bilanciato, Prima le scadenze, Prima gli obiettivi) and, under
 * "Avanzate", a slider for each group of factors (0-200%, step 10%). Picking a style sets the sliders;
 * moving a slider switches the style to "Personalizzato".
 */
@Composable
fun PlannerSettingsSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<PlannerSettingsViewModel>()
    val weights by viewModel.weights.collectAsStateWithLifecycle()
    val style = PlannerStyle.fromWeights(weights)
    val spacing = AppTheme.spacing
    var showAdvanced by remember { mutableStateOf(false) }

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        val automation by viewModel.automation.collectAsStateWithLifecycle()
        AutomationLevelRow(selected = automation, onSelected = viewModel::setAutomation)
        val leave by viewModel.leaveReminder.collectAsStateWithLifecycle()
        LeaveReminderRow(leave, viewModel::setLeaveReminder)
        SettingsHeading(stringResource(Res.string.planner_style_title))
        Text(
            stringResource(Res.string.planner_style_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StyleRow(selected = style, onSelected = viewModel::selectStyle)
        TextButton(onClick = { showAdvanced = !showAdvanced }) {
            Text(
                stringResource(
                    if (showAdvanced) {
                        Res.string.planner_style_advanced_hide
                    } else {
                        Res.string.planner_style_advanced_show
                    },
                ),
            )
        }
        if (showAdvanced) {
            WeightSlider(
                label = stringResource(Res.string.planner_weight_deadlines),
                value = weights.deadlines,
                onValueChange = { viewModel.setWeight(WeightGroup.DEADLINES, it) },
            )
            WeightSlider(
                label = stringResource(Res.string.planner_weight_priority),
                value = weights.priority,
                onValueChange = { viewModel.setWeight(WeightGroup.PRIORITY, it) },
            )
            WeightSlider(
                label = stringResource(Res.string.planner_weight_goals),
                value = weights.goals,
                onValueChange = { viewModel.setWeight(WeightGroup.GOALS, it) },
            )
            WeightSlider(
                label = stringResource(Res.string.planner_weight_fit),
                value = weights.fit,
                onValueChange = { viewModel.setWeight(WeightGroup.FIT, it) },
            )
        }
    }
}

@Composable
private fun LeaveReminderRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.leave_setting), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.leave_setting_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = null)
    }
}

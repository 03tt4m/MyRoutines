package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerStyle
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_morning_setting
import it.matteopinna.myroutines.feature.calendar.resources.planner_morning_setting_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_advanced_hide
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_advanced_show
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_balanced
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_custom
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_deadline_first
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_goals_first
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_deadlines
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_fit
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_goals
import it.matteopinna.myroutines.feature.calendar.resources.planner_weight_priority
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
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
) : ViewModel() {
    val weights: StateFlow<ScoreWeights> =
        source.observeWeights().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ScoreWeights(),
        )

    val proposeEveryMorning: StateFlow<Boolean> =
        source.observeProposeEveryMorning().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            false,
        )

    fun setProposeEveryMorning(enabled: Boolean) {
        viewModelScope.launch { source.setProposeEveryMorning(enabled) }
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
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        val proposeEveryMorning by viewModel.proposeEveryMorning.collectAsStateWithLifecycle()
        MorningSwitch(checked = proposeEveryMorning, onCheckedChange = viewModel::setProposeEveryMorning)
        Text(
            stringResource(Res.string.planner_style_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
private fun MorningSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.planner_morning_setting), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.planner_morning_setting_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun StyleRow(selected: PlannerStyle, onSelected: (PlannerStyle) -> Unit) {
    val options =
        listOf(
            PlannerStyle.BALANCED,
            PlannerStyle.DEADLINE_FIRST,
            PlannerStyle.GOALS_FIRST,
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    label = { Text(stringResource(styleLabel(option))) },
                )
            }
        }
        if (selected == PlannerStyle.CUSTOM) {
            Text(
                stringResource(Res.string.planner_style_custom),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeightSlider(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text("$value%")
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..200f,
            steps = 19,
        )
    }
}

private fun styleLabel(style: PlannerStyle): StringResource =
    when (style) {
        PlannerStyle.BALANCED -> Res.string.planner_style_balanced
        PlannerStyle.DEADLINE_FIRST -> Res.string.planner_style_deadline_first
        PlannerStyle.GOALS_FIRST -> Res.string.planner_style_goals_first
        PlannerStyle.CUSTOM -> Res.string.planner_style_custom
    }

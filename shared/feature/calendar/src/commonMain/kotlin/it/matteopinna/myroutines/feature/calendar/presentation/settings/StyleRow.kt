package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerStyle
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_balanced
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_custom
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_deadline_first
import it.matteopinna.myroutines.feature.calendar.resources.planner_style_goals_first
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StyleRow(selected: PlannerStyle, onSelected: (PlannerStyle) -> Unit) {
    val options =
        listOf(
            PlannerStyle.BALANCED,
            PlannerStyle.DEADLINE_FIRST,
            PlannerStyle.GOALS_FIRST,
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SegmentedPills(
            options = options.map { option -> stringResource(styleLabel(option)) },
            selected = options.indexOfFirst { option -> option == selected },
            onSelected = { chosen ->
                val option = options[chosen]
                onSelected(option)
            },
            modifier = Modifier.fillMaxWidth(),
        )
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
internal fun WeightSlider(label: String, value: Int, onValueChange: (Int) -> Unit) {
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

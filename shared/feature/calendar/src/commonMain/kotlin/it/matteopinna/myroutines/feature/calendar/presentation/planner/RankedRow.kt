package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.PriorityLevel
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.level_critical
import it.matteopinna.myroutines.feature.calendar.resources.level_high
import it.matteopinna.myroutines.feature.calendar.resources.level_low
import it.matteopinna.myroutines.feature.calendar.resources.level_medium
import it.matteopinna.myroutines.feature.calendar.resources.level_unranked
import it.matteopinna.myroutines.feature.calendar.resources.level_very_high
import it.matteopinna.myroutines.feature.calendar.resources.level_very_low
import it.matteopinna.myroutines.feature.calendar.resources.planner_choose_time
import it.matteopinna.myroutines.feature.calendar.resources.planner_confirm
import it.matteopinna.myroutines.feature.calendar.resources.planner_exclude
import it.matteopinna.myroutines.feature.calendar.resources.planner_for_this_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_in_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_late_row
import it.matteopinna.myroutines.feature.calendar.resources.planner_left_out
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A ranked task: how much it matters in words and colour, with the reasons one tap away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RankedRow(
    scored: Scored,
    block: ProposedBlock?,
    late: Boolean,
    onOpen: () -> Unit,
    onConfirm: () -> Unit,
    onChooseTime: () -> Unit,
    onExclude: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val level = PriorityLevel.of(scored)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = AppTheme.spacing.item, horizontal = AppTheme.spacing.cardPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                scored.candidate.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (block != null) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // Small and tight, so the title keeps the width of the card.
            TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(stringResource(level.label()), color = level.color(), style = MaterialTheme.typography.labelSmall)
            }
        }
        val place =
            if (block != null) {
                stringResource(Res.string.planner_in_plan, timeText(block.startMinute.toTime()))
            } else {
                stringResource(Res.string.planner_left_out)
            }
        val chosenDay = stringResource(Res.string.planner_for_this_day)
        Text(
            listOfNotNull(place, chosenDay.takeIf { scored.candidate.plannedDate != null }).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (late) {
            Text(
                stringResource(Res.string.planner_late_row),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.semanticColors.negative,
            )
        }
        FlowRow {
            if (!scored.candidate.forGoal) {
                if (block != null) {
                    TextButton(onClick = onConfirm) { Text(stringResource(Res.string.planner_confirm)) }
                }
                TextButton(onClick = onChooseTime) { Text(stringResource(Res.string.planner_choose_time)) }
            }
            TextButton(onClick = onExclude) { Text(stringResource(Res.string.planner_exclude)) }
        }
        if (expanded) {
            scored.factors.forEach { factor ->
                val label = stringResource(factor.reason.label())
                Text(
                    factor.detail?.let { "$label ($it)" } ?: label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

private fun PriorityLevel.label(): StringResource =
    when (this) {
        PriorityLevel.UNRANKED -> Res.string.level_unranked
        PriorityLevel.VERY_LOW -> Res.string.level_very_low
        PriorityLevel.LOW -> Res.string.level_low
        PriorityLevel.MEDIUM -> Res.string.level_medium
        PriorityLevel.HIGH -> Res.string.level_high
        PriorityLevel.VERY_HIGH -> Res.string.level_very_high
        PriorityLevel.CRITICAL -> Res.string.level_critical
    }

@Composable
private fun PriorityLevel.color(): Color =
    when (this) {
        PriorityLevel.UNRANKED, PriorityLevel.VERY_LOW -> MaterialTheme.colorScheme.onSurfaceVariant
        PriorityLevel.LOW -> AppTheme.semanticColors.positive
        PriorityLevel.MEDIUM -> MaterialTheme.colorScheme.primary
        PriorityLevel.HIGH, PriorityLevel.VERY_HIGH -> AppTheme.semanticColors.warning
        PriorityLevel.CRITICAL -> AppTheme.semanticColors.negative
    }

package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Shape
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
import it.matteopinna.myroutines.feature.calendar.presentation.TaskCheckBox
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_choose_time
import it.matteopinna.myroutines.feature.calendar.resources.planner_confirm
import it.matteopinna.myroutines.feature.calendar.resources.planner_exclude
import it.matteopinna.myroutines.feature.calendar.resources.planner_for_this_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_in_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_late_row
import it.matteopinna.myroutines.feature.calendar.resources.planner_left_out
import org.jetbrains.compose.resources.stringResource

/** A ranked task: handle, check box, how much it matters in words and colour, with the reasons one tap away. */
@Composable
internal fun RankedRow(
    scored: Scored,
    block: ProposedBlock?,
    late: Boolean,
    card: CardPlace,
    modifier: Modifier,
    handle: @Composable () -> Unit,
    onOpen: () -> Unit,
    onConfirm: () -> Unit,
    onChooseTime: () -> Unit,
    onExclude: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val level = PriorityLevel.of(scored)
    val task = scored.candidate.id.takeUnless { scored.candidate.forGoal }
    Column(
        modifier
            .fillMaxWidth()
            .clip(card.shape())
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        if (!card.first) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.padding(horizontal = AppTheme.spacing.item, vertical = AppTheme.spacing.item),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            handle()
            Box(Modifier.size(32.dp, 40.dp), contentAlignment = Alignment.Center) {
                TaskCheckBox(task, done = false, touch = 32.dp)
            }
            Column(Modifier.weight(1f)) {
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
                        Text(
                            stringResource(level.label()),
                            color = level.color(),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                RankedDetails(scored, block, late)
                RankedButtons(task != null, block != null, onConfirm, onChooseTime, onExclude)
                if (expanded) Factors(scored)
            }
        }
    }
}

@Composable
private fun CardPlace.shape(): Shape {
    val base = MaterialTheme.shapes.medium
    val flat = CornerSize(0.dp)
    return base.copy(
        topStart = if (first) base.topStart else flat,
        topEnd = if (first) base.topEnd else flat,
        bottomStart = if (last) base.bottomStart else flat,
        bottomEnd = if (last) base.bottomEnd else flat,
    )
}

@Composable
private fun RankedDetails(scored: Scored, block: ProposedBlock?, late: Boolean) {
    val minutes = block?.let { it.endMinute - it.startMinute } ?: scored.candidate.plannedLength
    val place =
        if (block != null) {
            stringResource(Res.string.planner_in_plan, timeText(block.startMinute.toTime()))
        } else {
            stringResource(Res.string.planner_left_out)
        }
    val chosenDay = stringResource(Res.string.planner_for_this_day)
    Text(
        listOfNotNull(
            minutes?.let { durationText(it) },
            scored.candidate.placeTitle?.takeIf { it.isNotBlank() },
            place,
            chosenDay.takeIf { scored.candidate.plannedDate != null },
        ).joinToString(" · "),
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankedButtons(
    hasTask: Boolean,
    inPlan: Boolean,
    onConfirm: () -> Unit,
    onChooseTime: () -> Unit,
    onExclude: () -> Unit,
) {
    FlowRow {
        if (hasTask) {
            if (inPlan) {
                TextButton(onClick = onConfirm) { Text(stringResource(Res.string.planner_confirm)) }
            }
            TextButton(onClick = onChooseTime) { Text(stringResource(Res.string.planner_choose_time)) }
        }
        TextButton(onClick = onExclude) { Text(stringResource(Res.string.planner_exclude)) }
    }
}

@Composable
private fun Factors(scored: Scored) {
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

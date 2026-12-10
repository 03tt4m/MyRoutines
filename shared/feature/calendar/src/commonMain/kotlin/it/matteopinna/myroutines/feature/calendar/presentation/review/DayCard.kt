package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.Warning
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_score
import it.matteopinna.myroutines.feature.calendar.resources.week_choose_day
import it.matteopinna.myroutines.feature.calendar.resources.week_day_empty
import it.matteopinna.myroutines.feature.calendar.resources.week_left
import it.matteopinna.myroutines.feature.calendar.resources.week_load
import it.matteopinna.myroutines.feature.calendar.resources.week_move
import it.matteopinna.myroutines.feature.calendar.resources.week_overload
import it.matteopinna.myroutines.feature.calendar.resources.week_proposed
import it.matteopinna.myroutines.feature.calendar.resources.week_unplanned
import it.matteopinna.myroutines.feature.calendar.resources.week_unplanned_empty
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayCard(state: WeekPlanUiState, day: WeekDay, viewModel: WeekPlanViewModel, onOpenTask: (String) -> Unit) {
    val past = day.day < state.today
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = AppTheme.spacing.cardGap)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                day.day.longLabel(state.today),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (day.day == state.today) FontWeight.Bold else FontWeight.Medium,
                color = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
        if (!past) DayLoad(day)
        if (day.tasks.isEmpty()) {
            Text(
                stringResource(Res.string.week_day_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Divided(day.tasks) { task ->
            TaskLine(
                scored = task.scored,
                detail =
                    listOfNotNull(
                        durationText(task.minutes),
                        if (task.proposed) stringResource(Res.string.week_proposed) else null,
                    ).joinToString(" · "),
                highlight = task.proposed,
                days = state.days.map { it.day }.filter { it >= state.today },
                today = state.today,
                moveLabel = stringResource(Res.string.week_move),
                onOpen = { onOpenTask(task.scored.candidate.id) },
                onMove = { viewModel.moveTask(task.scored, it) },
                canRemove = true,
            )
        }
    }
}

/** How full the day is: the bar, the sentence and, when over, how much is missing. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayLoad(day: WeekDay) {
    val load = day.load
    LinearProgressIndicator(
        progress = {
            if (load.capacityMinutes >
                0
            ) {
                (load.plannedMinutes.toFloat() / load.capacityMinutes).coerceIn(0f, 1f)
            } else {
                1f
            }
        },
        color = if (load.overloaded) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            stringResource(
                Res.string.week_load,
                durationText(day.commitmentMinutes),
                durationText(load.plannedMinutes),
                durationText(load.capacityMinutes),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (load.overloaded) {
            Warning(
                stringResource(
                    Res.string.week_overload,
                    durationText(load.plannedMinutes - load.capacityMinutes),
                ),
                AppTheme.semanticColors.warning,
            )
        }
    }
}

internal fun LazyListScope.unplanned(
    state: WeekPlanUiState,
    viewModel: WeekPlanViewModel,
    onOpenTask: (String) -> Unit,
) {
    item(key = "unplanned-header") {
        Column(Modifier.fillMaxWidth().cardPiece(first = true, last = false)) {
            CardTitle(stringResource(if (state.hasProposal) Res.string.week_left else Res.string.week_unplanned))
        }
    }
    if (state.unplanned.isEmpty()) {
        item(key = "unplanned-empty") {
            Text(
                stringResource(Res.string.week_unplanned_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().cardPiece(first = false, last = true),
            )
        }
    }
    itemsIndexed(state.unplanned, key = { _, scored -> "unplanned-${scored.candidate.id}" }) { index, scored ->
        Column(Modifier.cardPiece(first = false, last = index == state.unplanned.lastIndex)) {
            if (index > 0) RowDivider()
            TaskLine(
                scored = scored,
                detail =
                    listOfNotNull(
                        durationText(scored.candidate.plannedLength ?: state.defaultMinutes),
                        scored.candidate.dueDate?.longLabel(state.today),
                        stringResource(Res.string.planner_score, scored.score),
                    ).joinToString(" · "),
                highlight = false,
                days = state.days.map { it.day }.filter { it >= state.today },
                today = state.today,
                moveLabel = stringResource(Res.string.week_choose_day),
                onOpen = { onOpenTask(scored.candidate.id) },
                onMove = { viewModel.moveTask(scored, it) },
                canRemove = false,
            )
        }
    }
}

/** One slice of a card drawn across the items of a list, so the list stays lazy. */
@Composable
private fun Modifier.cardPiece(first: Boolean, last: Boolean): Modifier {
    val corner = CornerSize(12.dp)
    val none = CornerSize(0.dp)
    val shape =
        RoundedCornerShape(
            topStart = if (first) corner else none,
            topEnd = if (first) corner else none,
            bottomEnd = if (last) corner else none,
            bottomStart = if (last) corner else none,
        )
    val padding = AppTheme.spacing.cardPadding
    return clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(
            start = padding,
            end = padding,
            top = if (first) padding else 0.dp,
            bottom = if (last) padding else 0.dp,
        )
}

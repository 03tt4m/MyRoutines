package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_quick_duration
import it.matteopinna.myroutines.feature.tasks.resources.editor_quick_none
import it.matteopinna.myroutines.feature.tasks.resources.editor_quick_today
import it.matteopinna.myroutines.feature.tasks.resources.editor_quick_tomorrow
import it.matteopinna.myroutines.feature.tasks.resources.editor_quick_when
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private val QUICK_MINUTES = listOf(15, 30, 45, 60, 120)

/** One tap for the usual planned days: today, tomorrow or none. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickWhenChips(current: TaskDetails, today: LocalDate, update: (TaskDetails) -> Unit) {
    val tomorrow = today.plus(1, DateTimeUnit.DAY)
    Text(stringResource(Res.string.editor_quick_when), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Res.string.editor_quick_today to today,
            Res.string.editor_quick_tomorrow to tomorrow,
            Res.string.editor_quick_none to null,
        ).forEach { (label, day) ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = current.plannedDate == day,
                onClick = {
                    update(
                        current.copy(
                            plannedDate = day,
                            plannedMinute =
                                if (day ==
                                    null
                                ) {
                                    null
                                } else {
                                    current.plannedMinute
                                },
                        ),
                    )
                },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

/** The usual durations in one tap; they set a fixed estimate. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickDurationChips(current: TaskDetails, update: (TaskDetails) -> Unit) {
    Text(stringResource(Res.string.editor_quick_duration), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QUICK_MINUTES.forEach { minutes ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = current.estimateMinutes == minutes,
                onClick = {
                    val chosen = if (current.estimateMinutes == minutes) null else minutes
                    update(current.copy(estimateMinutes = chosen, estimateMinMinutes = null, estimateMaxMinutes = null))
                },
                label = { Text("%d:%02d".format(minutes / 60, minutes % 60)) },
            )
        }
    }
}

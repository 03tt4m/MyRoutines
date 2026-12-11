package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_add
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_day
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_every
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_from
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_remove
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_to
import it.matteopinna.myroutines.feature.calendar.resources.planner_blocked_weekday
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60
private const val END_OF_DAY = 24 * MINUTES_PER_HOUR
private val LUNCH = LocalTime(13, 0)
private val LUNCH_END = LocalTime(14, 0)

/** Times with no proposals: add, remove, and say which days a change is for. */
@Composable
internal fun BlockedHoursSection(blocked: List<IntRange>, onSave: (List<IntRange>, BlockedScope) -> Unit) {
    var scope by remember { mutableStateOf(BlockedScope.EVERY_DAY) }
    var start by remember { mutableStateOf<Int?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(stringResource(Res.string.planner_blocked_title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(Res.string.planner_blocked_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DayScopeChips(scope) { scope = it }
        blocked.forEach { range ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val end = if (range.last >= END_OF_DAY) "24:00" else timeText(range.last.toTime())
                Text("${timeText(range.first.toTime())} - $end")
                IconButton(onClick = { onSave(blocked - setOf(range), scope) }) {
                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.planner_blocked_remove))
                }
            }
        }
        TextButton(onClick = { adding = true }) { Text(stringResource(Res.string.planner_blocked_add)) }
    }
    if (adding) {
        val from = start
        TimePickDialog(
            title =
                stringResource(
                    if (from ==
                        null
                    ) {
                        Res.string.planner_blocked_from
                    } else {
                        Res.string.planner_blocked_to
                    },
                ),
            initial = if (from == null) LUNCH else LUNCH_END,
            onDismiss = {
                adding = false
                start = null
            },
            onConfirm = { picked ->
                val minute = picked.hour * MINUTES_PER_HOUR + picked.minute
                if (from == null) {
                    start = minute
                } else {
                    adding = false
                    start = null
                    onSave(blocked + BlockedHours.of(from, minute), scope)
                }
            },
        )
    }
}

/** Which days a rest or a kept-free time is for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayScopeChips(selected: BlockedScope, onSelect: (BlockedScope) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        listOf(
            BlockedScope.EVERY_DAY to Res.string.planner_blocked_every,
            BlockedScope.THIS_WEEKDAY to Res.string.planner_blocked_weekday,
            BlockedScope.THIS_DAY to Res.string.planner_blocked_day,
        ).forEach { (option, label) ->
            FilterChip(selected == option, { onSelect(option) }, { Text(stringResource(label)) })
        }
    }
}

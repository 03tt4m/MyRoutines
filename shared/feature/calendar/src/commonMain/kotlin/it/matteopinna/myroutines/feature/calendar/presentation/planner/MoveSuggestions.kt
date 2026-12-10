package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.MoveReason
import it.matteopinna.myroutines.feature.calendar.domain.planner.MoveSuggestion
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_accept
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_deadline
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_place
import it.matteopinna.myroutines.feature.calendar.resources.planner_move_room
import org.jetbrains.compose.resources.stringResource

/** The placed tasks that would do better at another time, each moved only on the user's yes. */
@Composable
internal fun MoveSuggestions(moves: List<MoveSuggestion>, onAccept: (String, Int) -> Unit) {
    if (moves.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = AppTheme.spacing.item)) {
        moves.forEach { move ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    move.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onAccept(move.taskId, move.toMinute) }) {
                    Text(stringResource(Res.string.planner_move_accept))
                }
            }
        }
    }
}

@Composable
private fun MoveSuggestion.text(): String {
    val from = timeText(fromMinute.toTime())
    val to = timeText(toMinute.toTime())
    return when (val why = reason) {
        MoveReason.BeforeDeadline -> stringResource(Res.string.planner_move_deadline, title, from, to)
        MoveReason.SamePlace -> stringResource(Res.string.planner_move_place, title, from, to)
        is MoveReason.MakesRoom -> stringResource(Res.string.planner_move_room, title, from, to, why.title)
    }
}

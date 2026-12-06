package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.streak_best
import it.matteopinna.myroutines.feature.routines.resources.streak_current
import it.matteopinna.myroutines.feature.routines.resources.streak_this_week
import it.matteopinna.myroutines.feature.routines.resources.streak_week
import it.matteopinna.myroutines.feature.routines.resources.streak_weeks
import org.jetbrains.compose.resources.stringResource

/** The streak of a routine, when it has a schedule or a weekly target. */
@Composable
internal fun StreakLine(item: RoutineItem) {
    val routine = item.routine
    val colors = MaterialTheme.colorScheme
    val weeklyTarget = routine.streakRules.weeklyTarget
    if (routine.schedule.isScheduled || weeklyTarget != null) {
        val streak = item.streak
        Text(
            buildList {
                if (routine.schedule.isScheduled) {
                    add(stringResource(Res.string.streak_current, streak.current))
                    add(stringResource(Res.string.streak_best, streak.best))
                }
                if (weeklyTarget != null) {
                    add(stringResource(Res.string.streak_this_week, streak.thisWeek, weeklyTarget))
                    add(stringResource(Res.string.streak_weeks, streak.weeksInARow))
                } else {
                    add(stringResource(Res.string.streak_week, streak.lastWeek))
                }
            }.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

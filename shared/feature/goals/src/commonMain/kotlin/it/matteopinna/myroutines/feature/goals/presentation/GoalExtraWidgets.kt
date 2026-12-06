package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.Reached
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.level_bonus
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_maximum
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_original
import it.matteopinna.myroutines.feature.goals.resources.level_target
import it.matteopinna.myroutines.feature.goals.resources.over_maximum
import it.matteopinna.myroutines.feature.goals.resources.pace_ahead
import it.matteopinna.myroutines.feature.goals.resources.pace_behind
import it.matteopinna.myroutines.feature.goals.resources.pace_elapsed
import it.matteopinna.myroutines.feature.goals.resources.pace_none
import it.matteopinna.myroutines.feature.goals.resources.pace_progress
import it.matteopinna.myroutines.feature.goals.resources.reached_mark
import it.matteopinna.myroutines.feature.goals.resources.section_levels
import it.matteopinna.myroutines.feature.goals.resources.section_pace
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT = 100

/** Time gone against progress made: the quickest way to see whether the goal is ahead or behind (spec §9). */
@Composable
internal fun PaceSection(status: GoalStatus, today: LocalDate) {
    SectionHeader(stringResource(Res.string.section_pace))
    val length = status.window.length
    if (length == null || length <= 0) {
        Hint(stringResource(Res.string.pace_none))
        return
    }
    val elapsed = (status.window.elapsedDays(today).toDouble() / length * PERCENT).coerceIn(0.0, PERCENT.toDouble())
    val progress = (status.value / status.levels.target * PERCENT).coerceAtLeast(0.0)
    Card {
        InfoRow(stringResource(Res.string.pace_elapsed), "${elapsed.roundToInt()}%")
        InfoRow(stringResource(Res.string.pace_progress), "${progress.roundToInt()}%")
        Hint(stringResource(if (progress >= elapsed) Res.string.pace_ahead else Res.string.pace_behind))
    }
}

/** Every level of the goal with what was reached: minimum, target, ideal, bonus and the maximum. */
@Composable
internal fun LevelsSection(status: GoalStatus) {
    SectionHeader(stringResource(Res.string.section_levels))
    val goal = status.goal
    val levels = status.levels
    val mark = stringResource(Res.string.reached_mark)

    @Composable
    fun row(label: String, value: Double?, reached: Boolean) =
        value?.let { Triple(label, formatAmount(goal.kind, goal.unit, it) + if (reached) " $mark" else "", it) }
    Card {
        listOfNotNull(
            row(
                stringResource(Res.string.level_minimum),
                levels.minimum?.takeIf { it > 0 },
                status.reached >= Reached.MINIMUM,
            ),
            row(stringResource(Res.string.level_target), levels.target, status.reached >= Reached.TARGET),
            row(stringResource(Res.string.level_ideal), levels.ideal, status.reached >= Reached.IDEAL),
            row(stringResource(Res.string.level_bonus), levels.bonus, status.reached >= Reached.BONUS),
            row(stringResource(Res.string.level_maximum), levels.maximum, status.overMaximum),
        ).forEach { (label, text, _) -> InfoRow(label, text) }
        if (status.overMaximum) Hint(stringResource(Res.string.over_maximum))
    }
}

/** What was reached, a warning over the maximum, and the levels the goal started with. */
@Composable
internal fun LevelNotes(status: GoalStatus) {
    val goal = status.goal
    val color = status.risk.level.color()
    status.reached.label()?.let {
        Text(stringResource(it), style = MaterialTheme.typography.labelLarge, color = color)
    }
    if (status.overMaximum) {
        Text(
            stringResource(Res.string.over_maximum),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (goal.isResized) {
        Hint(stringResource(Res.string.level_original, levelsText(goal.kind, goal.unit, goal.original)))
    }
}

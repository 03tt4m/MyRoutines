package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.Levels
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

internal const val DECIMAL_MINUTES_PER_HOUR = 60.0

/** The editor's fields. Levels stay text while typing; time goals are typed in hours, stored in minutes. */
data class GoalForm(
    val title: String,
    val kind: GoalKind,
    val period: GoalPeriod,
    val startDate: LocalDate,
    val dueDate: LocalDate? = null,
    val unit: String = "",
    val minimum: String = "",
    val target: String = "",
    val ideal: String = "",
    val bonus: String = "",
    val maximum: String = "",
    val color: Int = 0,
    val notes: String = "",
    val reason: String = "",
    /** Where an outcome starts from, as typed. */
    val startValue: String = "",
    val parentId: String? = null,
) {
    /** Outcome and compound goals have only a target. */
    val hasRange: Boolean get() = kind != GoalKind.OUTCOME && kind != GoalKind.COMPOUND

    fun levels(): Levels? {
        val target = parseLevel(target) ?: return null
        return if (hasRange) {
            Levels(parseLevel(minimum), target, parseLevel(ideal), parseLevel(bonus), parseLevel(maximum))
        } else {
            Levels(null, target, null)
        }
    }

    fun start(): Double? = if (kind == GoalKind.OUTCOME) parseNumber(startValue) else null

    /** Time levels are typed in hours and kept in whole minutes, so editing never drifts by rounding. */
    private fun parseLevel(text: String): Double? =
        parseNumber(text)?.let {
            if (kind ==
                GoalKind.TIME
            ) {
                (it * DECIMAL_MINUTES_PER_HOUR).roundToInt().toDouble()
            } else {
                it
            }
        }
}

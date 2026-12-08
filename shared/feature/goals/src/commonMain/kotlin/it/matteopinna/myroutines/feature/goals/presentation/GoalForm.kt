package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.domain.RuleNode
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
    val rules: RuleNode = defaultRules,
) {
    /** Outcome and compound goals have only a target. */
    val hasRange: Boolean get() = kind != GoalKind.OUTCOME && kind != GoalKind.COMPOUND

    fun levels(): Levels? {
        // Conditions are met or not: the target is all of them.
        if (kind == GoalKind.RULES) return Levels(null, 1.0, null)
        val target = parseLevel(target) ?: return null
        return if (hasRange) {
            Levels(parseLevel(minimum), target, parseLevel(ideal), parseLevel(bonus), parseLevel(maximum))
        } else {
            Levels(null, target, null)
        }
    }

    fun start(): Double? = if (kind == GoalKind.OUTCOME) parseNumber(startValue) else null

    /** Time levels are typed as "h:mm" or as hours, and kept in whole minutes. */
    private fun parseLevel(text: String): Double? =
        when {
            kind != GoalKind.TIME -> parseNumber(text)
            ':' in text -> parseClock(text)
            else -> parseNumber(text)?.let { (it * DECIMAL_MINUTES_PER_HOUR).roundToInt().toDouble() }
        }

    /** What is wrong with the levels as typed so far; null while nothing is. */
    fun levelsProblem(): LevelsProblem? {
        if (kind == GoalKind.RULES) return null
        val typed =
            if (hasRange) listOf(minimum, target, ideal, bonus, maximum) else listOf(target)
        if (typed.any { it.isNotBlank() && parseLevel(it) == null }) return LevelsProblem.UNREADABLE
        return when (levels()?.validate()?.field) {
            "target" -> LevelsProblem.TARGET
            "minimum" -> LevelsProblem.MINIMUM
            "ideal" -> LevelsProblem.IDEAL
            "bonus" -> LevelsProblem.BONUS
            "maximum" -> LevelsProblem.MAXIMUM
            else -> null
        }
    }
}

/** The form with another kind, keeping a period the new kind accepts. */
internal fun GoalForm.withKind(kind: GoalKind): GoalForm {
    val period =
        when {
            !kind.hasPeriod -> GoalPeriod.NONE
            kind == GoalKind.RULES -> GoalPeriod.WEEK
            else -> this.period
        }
    // Levels typed in another measure would be read wrong.
    return if (kind == this.kind) {
        this
    } else {
        copy(kind = kind, period = period, minimum = "", target = "", ideal = "", bonus = "", maximum = "")
    }
}

internal val offeredKinds: List<GoalKind>
    get() = listOf(GoalKind.RULES) + GoalKind.entries.filter { it != GoalKind.RULES && it != GoalKind.COMPOUND }

enum class LevelsProblem { UNREADABLE, TARGET, MINIMUM, IDEAL, BONUS, MAXIMUM }

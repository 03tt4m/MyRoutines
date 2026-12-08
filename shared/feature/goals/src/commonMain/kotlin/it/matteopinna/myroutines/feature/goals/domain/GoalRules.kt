package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What a condition counts: minutes, how many times, or days with something done. */
enum class RuleMetric { TIME, COUNT, ACTIVE_DAYS }

/** The days a condition looks at. LAST_* move with today; WEEK and MONTH are the calendar ones. */
enum class RuleSpan(
    val maxDays: Int,
) {
    DAY(1),
    WEEK(7),
    MONTH(31),
    LAST_7(7),
    LAST_14(14),
    LAST_30(30),
}

enum class RuleProblem { EMPTY, VALUE, TOO_MANY_DAYS, TOO_MUCH_TIME, DAYS_IN_A_DAY }

/**
 * A condition ([metric] set) or a group of them (all of [children], or at least one when [any]).
 * A condition asks for at least [value], or less than [value] when [lessThan].
 */
@Serializable
data class RuleNode(
    val metric: RuleMetric? = null,
    val lessThan: Boolean = false,
    val value: Int = 0,
    val span: RuleSpan = RuleSpan.DAY,
    val any: Boolean = false,
    val children: List<RuleNode> = emptyList(),
) {
    val isGroup: Boolean get() = metric == null

    /** Every condition in the tree, in reading order. */
    fun conditions(): List<RuleNode> = if (isGroup) children.flatMap { it.conditions() } else listOf(this)

    fun problem(): RuleProblem? =
        when {
            isGroup -> if (children.isEmpty()) RuleProblem.EMPTY else children.firstNotNullOfOrNull { it.problem() }
            value <= 0 -> RuleProblem.VALUE
            metric == RuleMetric.ACTIVE_DAYS -> daysProblem()
            metric == RuleMetric.TIME && value > span.maxDays * MINUTES_PER_DAY -> RuleProblem.TOO_MUCH_TIME
            else -> null
        }

    private fun daysProblem(): RuleProblem? =
        when {
            span == RuleSpan.DAY -> RuleProblem.DAYS_IN_A_DAY
            value > span.maxDays -> RuleProblem.TOO_MANY_DAYS
            else -> null
        }

    /** The tree without the conditions [drop] matches; null when nothing is left. */
    fun without(drop: (RuleNode) -> Boolean): RuleNode? {
        if (!isGroup) return takeUnless(drop)
        val kept = children.mapNotNull { it.without(drop) }
        return if (kept.isEmpty()) null else copy(children = kept)
    }

    fun holds(met: (RuleNode) -> Boolean): Boolean =
        when {
            !isGroup -> met(this)
            any -> children.any { it.holds(met) }
            else -> children.all { it.holds(met) }
        }

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private const val MINUTES_PER_DAY = 1440
        private val json = Json { ignoreUnknownKeys = true }

        fun decode(text: String): RuleNode? =
            text.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

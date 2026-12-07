package it.matteopinna.myroutines.feature.routines.domain

/** One thing a run can be asked to reach (spec §4 Completion criteria). */
enum class Criterion {
    /** Every mandatory step done. */
    STEPS,

    /** At least the target minutes of active time. */
    TIME,

    /** At least the target quantity. */
    QUANTITY,

    /** The result the routine is for, as declared when finishing. */
    RESULT,
}

/**
 * When finishing a run counts it as completed rather than partial: all the [criteria], or just one of them
 * with [anyOf] (ADR 0036). With no criteria finishing is enough.
 */
data class CompletionRule(
    val criteria: Set<Criterion>,
    val anyOf: Boolean = false,
) {
    val needsMinutes: Boolean get() = Criterion.TIME in criteria
    val needsQuantity: Boolean get() = Criterion.QUANTITY in criteria
    val needsResult: Boolean get() = Criterion.RESULT in criteria

    /** The four rules of before keep their old name, so older apps still read them. */
    val storage: String
        get() {
            val rule = normalized()
            val legacy = LEGACY.entries.firstOrNull { it.value == rule }?.key
            val names = rule.criteria.sorted().joinToString("+") { it.name }
            return legacy ?: ((if (rule.anyOf) ANY_PREFIX else ALL_PREFIX) + names)
        }

    /** With fewer than two criteria "all" and "one" mean the same. */
    fun normalized(): CompletionRule = if (criteria.size < 2) copy(anyOf = false) else this

    fun toggle(criterion: Criterion): CompletionRule =
        copy(criteria = if (criterion in criteria) criteria - criterion else criteria + criterion).normalized()

    companion object {
        val STEPS = CompletionRule(setOf(Criterion.STEPS))
        val TIME = CompletionRule(setOf(Criterion.TIME))
        val STEPS_AND_TIME = CompletionRule(setOf(Criterion.STEPS, Criterion.TIME))
        val MANUAL = CompletionRule(emptySet())

        private const val ALL_PREFIX = "ALL:"
        private const val ANY_PREFIX = "ANY:"
        private val LEGACY =
            mapOf("STEPS" to STEPS, "TIME" to TIME, "STEPS_AND_TIME" to STEPS_AND_TIME, "MANUAL" to MANUAL)

        fun fromStorage(value: String): CompletionRule {
            LEGACY[value]?.let { return it }
            val anyOf = value.startsWith(ANY_PREFIX)
            if (!anyOf && !value.startsWith(ALL_PREFIX)) return STEPS
            val names = value.substringAfter(':').split('+')
            val criteria = Criterion.entries.filterTo(mutableSetOf()) { it.name in names }
            return if (criteria.isEmpty()) STEPS else CompletionRule(criteria, anyOf).normalized()
        }
    }
}

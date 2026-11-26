package it.matteopinna.myroutines.feature.tasks.domain

/**
 * What the app does with late tasks (spec §3 Overdue). The original deadline is always kept.
 * MARK: they only show in "In ritardo". PROPOSE: Today also offers to move them.
 * AUTO: flexible deadlines move to today by themselves; hard ones are only proposed.
 */
enum class OverduePolicy {
    MARK,
    PROPOSE,
    AUTO,
    ;

    companion object {
        val DEFAULT = PROPOSE

        fun fromStorage(value: String?): OverduePolicy = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

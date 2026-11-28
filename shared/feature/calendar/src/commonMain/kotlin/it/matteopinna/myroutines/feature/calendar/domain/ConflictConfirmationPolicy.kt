package it.matteopinna.myroutines.feature.calendar.domain

/** Which calendar overlaps require an extra confirmation before an editor saves. */
enum class ConflictConfirmationPolicy {
    SERIOUS,
    ALL,
    NONE,
    ;

    fun confirmedConflicts(check: ConflictCheck): List<TimeConflict> =
        when (this) {
            SERIOUS -> check.conflicts.filter { it.severity == ConflictSeverity.SERIOUS }
            ALL -> check.conflicts
            NONE -> emptyList()
        }

    fun requiresConfirmation(check: ConflictCheck): Boolean = confirmedConflicts(check).isNotEmpty()

    companion object {
        val DEFAULT = SERIOUS

        fun fromStorage(value: String?): ConflictConfirmationPolicy =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

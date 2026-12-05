package it.matteopinna.myroutines.feature.tasks.domain

enum class RepeatFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    ;

    companion object {
        fun fromStorage(value: String): RepeatFrequency = entries.firstOrNull { it.name == value } ?: DAILY
    }
}

/** SCHEDULE: dates follow the rule. COMPLETION: the next date counts from the day the last one was closed. */
enum class RepeatAnchor {
    SCHEDULE,
    COMPLETION,
    ;

    companion object {
        fun fromStorage(value: String): RepeatAnchor = if (value == COMPLETION.name) COMPLETION else SCHEDULE
    }
}

/**
 * Which day of the month a monthly rule uses, taken from its start date: the same day number (the 14th),
 * the same weekday in the same week (the second Thursday) or the last such weekday (the last Friday).
 */
enum class MonthlyBy {
    DAY,
    WEEKDAY,
    LAST_WEEKDAY,
}

/** What happens to an occurrence left open when a newer one is due. */
enum class MissedOccurrences {
    KEEP,
    SKIP,
    ;

    companion object {
        fun fromStorage(value: String): MissedOccurrences = if (value == SKIP.name) SKIP else KEEP
    }
}

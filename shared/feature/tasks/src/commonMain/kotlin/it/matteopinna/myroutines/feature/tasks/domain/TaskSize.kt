package it.matteopinna.myroutines.feature.tasks.domain

/** How big a task is (ADR 0046): quick (2-5 minutes), normal (10-15) or with a duration of its own. */
enum class TaskSize {
    QUICK,
    NORMAL,
    TIMED,
    ;

    companion object {
        /** From this duration on, a task has a duration of its own. */
        const val TIMED_FROM_MINUTES = 15

        fun fromStorage(value: String?): TaskSize = entries.firstOrNull { it.name == value } ?: NORMAL

        /** The size to keep for a task of [minutes] where the user chose [chosen]: a long duration decides. */
        fun of(chosen: TaskSize, minutes: Int?): TaskSize =
            when {
                minutes != null && minutes >= TIMED_FROM_MINUTES -> TIMED
                chosen == TIMED -> NORMAL
                else -> chosen
            }
    }
}

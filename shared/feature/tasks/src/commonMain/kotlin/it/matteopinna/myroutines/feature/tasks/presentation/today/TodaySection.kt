package it.matteopinna.myroutines.feature.tasks.presentation.today

/** Blocks of the Today page. The user chooses which are visible and in which order. */
enum class TodaySection {
    INBOX,
    EVENTS,
    ROUTINES,
    GOALS,
    AGENDA,
    ;

    companion object {
        val default: List<TodaySection> = entries.toList()
    }
}

package it.matteopinna.myroutines.core.rule

import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate

/**
 * Supplies the day-scoped signals a [RuleContext] needs but a background consumer cannot know on its own
 * (ADR 0012): where the user is ([places]) and which days have an event ([calendarDays]). The Planner has a
 * real source (the day situation and the calendar); data-layer consumers (recurrences, dependencies) use
 * [EmptyRuleContextProvider] until a source is wired, so [RuleCondition.PlaceIs] and
 * [RuleCondition.CalendarEventOn] simply never hold there. Kept in `shared/core` so no feature depends on
 * another (ADR 0002).
 */
interface RuleContextProvider {
    /** Names of the places the user is in today. */
    fun places(): Set<String> = emptySet()

    /** Days that have an event (internal or Google). */
    fun calendarDays(): Set<LocalDate> = emptySet()

    /** The energy the user declared today. */
    fun energy(): Energy? = null

    /** Today's day profile, by name. */
    fun profile(): String? = null
}

/** The default provider: no places and no events, so place/calendar conditions never hold. */
object EmptyRuleContextProvider : RuleContextProvider

package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef

/** The ways of opening the full editor or another page from the Calendar. */
internal class EditorOpeners(
    private val carried: CarriedDraft,
    private val beforeOpening: () -> Unit,
    private val edit: (String) -> Unit,
    private val reserve: (CalendarItem) -> Unit,
    private val outside: (ItemRef) -> Unit,
) {
    fun full(item: CalendarItem) {
        beforeOpening()
        val ref = item.ref
        if (ref is ItemRef.Reserved) {
            reserve(item)
        } else {
            ref.editorTarget()?.let(edit) ?: outside(ref)
        }
    }

    fun newEvent(calendarId: String?) {
        beforeOpening()
        edit(newEventTarget(calendarId, ""))
    }

    /** A new event moved to another calendar keeps what was typed. */
    fun switchCalendar(calendarId: String?, typed: CalendarEvent) {
        beforeOpening()
        carried.event = typed
        edit(newEventTarget(calendarId, typed.newSlot().encode()))
    }
}

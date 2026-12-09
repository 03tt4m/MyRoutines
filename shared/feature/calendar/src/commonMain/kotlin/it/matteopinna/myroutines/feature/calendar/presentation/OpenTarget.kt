package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.ItemRef

/** The editor target of an event, the app's or Google's; null for what does not open in the Calendar. */
internal fun ItemRef.editorTarget(): String? =
    when (this) {
        is ItemRef.Event -> EditorTarget(id, occurrence.toString(), "").encode()
        is ItemRef.Google -> EditorTarget.google(id).encode()
        else -> null
    }

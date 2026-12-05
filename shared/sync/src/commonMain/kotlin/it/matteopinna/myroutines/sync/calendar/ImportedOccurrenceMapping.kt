package it.matteopinna.myroutines.sync.calendar

internal fun RemoteEvent.toImportedOccurrence() =
    GoogleImportedOccurrence(googleId, title, notes, location, startAt, endAt, startDate, endDate, timeZone)

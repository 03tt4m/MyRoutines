package it.matteopinna.myroutines.sync.calendar

internal fun kotlinx.datetime.LocalTime.minuteOfDay(): Long = (hour * 60 + minute).toLong()

internal fun RemoteEvent.toImportedOccurrence() =
    GoogleImportedOccurrence(googleId, title, notes, location, startAt, endAt, startDate, endDate, timeZone)

package it.matteopinna.myroutines.sync.calendar

data class GoogleImportedOccurrence(
    val googleId: String,
    val title: String,
    val notes: String,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val startDate: String?,
    val endDate: String?,
    val timeZone: String?,
)

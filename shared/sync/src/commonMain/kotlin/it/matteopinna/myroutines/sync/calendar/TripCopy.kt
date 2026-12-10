package it.matteopinna.myroutines.sync.calendar

/** Where the trips are copied and with which colour, as chosen in the settings. */
internal data class TripCopy(
    val calendar: String,
    val color: String?,
)

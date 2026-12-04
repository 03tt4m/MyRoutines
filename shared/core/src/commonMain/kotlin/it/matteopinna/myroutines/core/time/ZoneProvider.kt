package it.matteopinna.myroutines.core.time

import kotlinx.datetime.TimeZone

/**
 * The zone the user is in. Ask at every use instead of keeping the answer: it changes while the app
 * runs, when the device travels.
 */
fun interface ZoneProvider {
    fun current(): TimeZone
}

/** The zone of the device, the only place that reads it. */
val SystemZoneProvider = ZoneProvider { TimeZone.currentSystemDefault() }

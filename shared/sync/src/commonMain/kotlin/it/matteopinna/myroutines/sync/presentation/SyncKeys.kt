package it.matteopinna.myroutines.sync.presentation

/** Device-local keys of the sync settings (never leave the device). */
object SyncKeys {
    /**
     * Background jobs (cloud sync and Google Calendar) wait for an unmetered network only.
     * Stored as "true"/"false"; absent means false, so everything works as before.
     */
    const val WIFI_ONLY = "sync.wifi_only"
}

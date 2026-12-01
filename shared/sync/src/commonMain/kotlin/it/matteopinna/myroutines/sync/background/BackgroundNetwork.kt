package it.matteopinna.myroutines.sync.background

/**
 * Network a background job waits for. Kept free of Android types so the choice can be tested
 * without a device; the Android schedulers map it to a WorkManager [androidx.work.NetworkType].
 */
enum class BackgroundNetwork {
    /** Any connection, the default: the job runs on Wi-Fi or mobile data. */
    ANY,

    /** Unmetered only (Wi-Fi): the job waits when on mobile data. */
    UNMETERED,
}

/** The network a background job should wait for, given the "Wi-Fi only" preference. */
fun backgroundNetwork(wifiOnly: Boolean): BackgroundNetwork =
    if (wifiOnly) BackgroundNetwork.UNMETERED else BackgroundNetwork.ANY

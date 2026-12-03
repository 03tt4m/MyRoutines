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

/** What to do with a one-time job already waiting when the same job is asked again. */
enum class PendingJob {
    KEEP,

    /** Drop the waiting job and enqueue the new one. */
    REPLACE,
}

/**
 * A waiting job keeps the network it was enqueued with, so after the preference changes it must be
 * replaced; otherwise it is kept, and repeated requests do not push it further away.
 */
fun pendingJob(networkChanged: Boolean): PendingJob = if (networkChanged) PendingJob.REPLACE else PendingJob.KEEP

/** The network a background job should wait for, given the "Wi-Fi only" preference. */
fun backgroundNetwork(wifiOnly: Boolean): BackgroundNetwork =
    if (wifiOnly) BackgroundNetwork.UNMETERED else BackgroundNetwork.ANY

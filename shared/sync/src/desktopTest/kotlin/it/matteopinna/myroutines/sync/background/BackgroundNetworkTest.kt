package it.matteopinna.myroutines.sync.background

import kotlin.test.Test
import kotlin.test.assertEquals

class BackgroundNetworkTest {
    @Test
    fun defaultIsAnyNetwork() {
        assertEquals(BackgroundNetwork.ANY, backgroundNetwork(false))
    }

    @Test
    fun wifiOnlyWaitsForUnmetered() {
        assertEquals(BackgroundNetwork.UNMETERED, backgroundNetwork(true))
    }

    @Test
    fun aWaitingJobIsReplacedOnlyWhenTheNetworkChanges() {
        assertEquals(PendingJob.REPLACE, pendingJob(networkChanged = true))
        assertEquals(PendingJob.KEEP, pendingJob(networkChanged = false))
    }
}

package it.matteopinna.myroutines.app.shell

import it.matteopinna.myroutines.sync.auth.Account
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UnsyncedBannerTest {
    private fun status(problem: SyncProblem?, linked: Boolean = true) =
        SyncStatus(
            configured = true,
            account = if (linked) Account("uid", "a@b.c") else null,
            problem = problem,
        )

    @Test
    fun offlineAlwaysShowsAndCarriesTheQueue() {
        assertEquals(Unsynced.Offline(0), unsynced(status(SyncProblem.OFFLINE), 0))
        assertEquals(Unsynced.Offline(7), unsynced(status(SyncProblem.OFFLINE), 7))
    }

    @Test
    fun otherProblemsShowOnlyWithChangesWaiting() {
        assertNull(unsynced(status(SyncProblem.SERVER), 0))
        assertEquals(Unsynced.Waiting(3), unsynced(status(SyncProblem.QUOTA), 3))
    }

    @Test
    fun nothingShowsWhenAllIsWellOrNotLinked() {
        assertNull(unsynced(status(null), 5))
        assertNull(unsynced(status(SyncProblem.OFFLINE, linked = false), 5))
        assertNull(unsynced(status(SyncProblem.SIGNED_OUT), 5))
    }
}

package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.database.sync.RemoteChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncEngineCompatibilityTest : SyncEngineFixture() {
    @Test
    fun aTaskRowFromAnOlderVersionKeepsTheLocalScheduleAndANewOneGetsTheDefaults() {
        phone.database.taskQueries.insert(
            "t1",
            null,
            "Tesi",
            "",
            "TODO",
            0,
            0,
            "2026-12-20",
            0,
            null,
            null,
            1,
            null,
            1,
            1,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        phone.database.taskQueries.setSchedule("2026-12-10", "2026-12-12", 30, 60, 1, 4, null, null, null, "t1")

        phone.rows.apply(
            listOf(
                RemoteChange(oldTaskRow("t1", "Tesi rivista"), "other"),
                RemoteChange(oldTaskRow("t2", "Nuova"), "other"),
            ),
        )

        val kept =
            phone.database.taskQueries
                .selectById("t1")
                .executeAsOne()
        assertEquals("Tesi rivista", kept.title)
        assertEquals("2026-12-10", kept.start_date)
        assertEquals("2026-12-12", kept.preferred_date)
        assertEquals(30, kept.estimate_min_minutes)
        assertEquals(60, kept.estimate_max_minutes)
        assertEquals(1, kept.opportunistic)
        assertEquals(4, kept.difficulty)
        val added =
            phone.database.taskQueries
                .selectById("t2")
                .executeAsOne()
        assertNull(added.start_date)
        assertEquals(0, added.opportunistic)
        assertNull(added.difficulty)
    }
}

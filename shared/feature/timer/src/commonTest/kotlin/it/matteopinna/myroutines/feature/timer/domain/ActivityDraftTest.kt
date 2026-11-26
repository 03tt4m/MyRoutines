package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ActivityDraftTest {
    private val start = Instant.fromEpochMilliseconds(1_000_000_000_000)
    private val valid = ActivityDraft("Lettura", null, start, start + 40.minutes, 10.minutes, ActivityOutcome.COMPLETED)

    @Test
    fun durationExcludesThePause() {
        assertEquals(30.minutes, valid.duration)
        assertNull(valid.validate())
    }

    @Test
    fun invalidDraftsNameTheField() {
        assertEquals("title", valid.copy(title = " ").validate()?.field)
        assertEquals("endedAt", valid.copy(endedAt = start).validate()?.field)
        assertEquals("pause", valid.copy(pause = 40.minutes).validate()?.field)
    }
}

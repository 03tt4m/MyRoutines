package it.matteopinna.myroutines.database.task

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TaskSyncTest {
    private val json = Json { ignoreUnknownKeys = true }

    /** A version 7 payload, plus a field no version knows. */
    private val old =
        """{"id":"t1","parentId":null,"title":"Tesi","notes":"","state":"TODO","priority":0,"asap":false,""" +
            """"dueDate":null,"hardDeadline":false,"plannedDate":null,"estimateMinutes":null,"position":1,""" +
            """"sourceInboxId":null,"createdAt":1,"updatedAt":1,"completedAt":null,"deletedAt":null,"version":1,""" +
            """"projectId":null,"categoryId":null,"tier":"TARGET","somethingNew":3}"""

    @Test
    fun aPayloadFromBeforeTheScheduleFieldsReadsWithTheDefaults() {
        val payload = json.decodeFromString<TaskPayload>(old)

        assertEquals("Tesi", payload.title)
        assertNull(payload.startDate)
        assertNull(payload.preferredDate)
        assertNull(payload.estimateMinMinutes)
        assertNull(payload.estimateMaxMinutes)
        assertEquals(false, payload.opportunistic)
        assertNull(payload.difficulty)
    }
}

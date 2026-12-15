package it.matteopinna.myroutines.database.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class CalendarOutboxTest {
    private val database =
        MyRoutinesDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema))
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }
    private val outbox = DeviceIdentityFactory.outbox(database, IdGenerator { "id" }, clock)

    private fun queued() = database.syncOutboxQueries.selectSendable(10).executeAsList()

    private fun keys(payload: String) = Json.parseToJsonElement(payload).jsonObject.keys

    @Test
    fun aCopyAndItsDeviceAreQueuedWithTheirWholeContent() {
        database.googleCopyQueries.upsertCopy("event", "calendar", "hash", 5)
        database.googleCopyQueries.upsertDevice("phone", "Pixel", "Android", 1, 5)

        outbox.recordGoogleCopy(database.googleCopyQueries.selectCopy("event").executeAsOne())
        outbox.recordGoogleCopyDevice(database.googleCopyQueries.selectDevice("phone").executeAsOne())

        val (copy, device) = queued()
        assertEquals(
            setOf("id", "calendarId", "contentHash", "copiedAt", "createdAt", "updatedAt", "deletedAt", "version"),
            keys(copy.payload),
        )
        assertEquals("google_copy_device", device.entity_type)
        // Readiness for Google Tasks and the manual exclusion travel too (ADR 0059).
        assertEquals(11, keys(device.payload).size)
    }
}

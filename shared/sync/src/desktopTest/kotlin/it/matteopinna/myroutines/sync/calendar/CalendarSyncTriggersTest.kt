package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.FakeTokens
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarSyncTriggersTest {
    private val database =
        MyRoutinesDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema))

    private class FakeSignal : RealtimeSyncSignal {
        override val enabled = true
        val senders = MutableSharedFlow<String?>(extraBufferCapacity = 8)

        override fun observe(uid: String): Flow<String?> = senders

        override suspend fun publish(uid: String, deviceId: String) = Unit
    }

    @Test
    fun theDeviceDoesNotAnswerItsOwnSignal() =
        runTest {
            val signal = FakeSignal()
            var requests = 0
            backgroundScope.launchCalendarTriggers(database, FakeTokens(), signal, { "phone" }) { requests++ }
            runCurrent()
            val atStart = requests

            signal.senders.emit("phone")
            runCurrent()
            assertEquals(atStart, requests)

            signal.senders.emit("laptop")
            runCurrent()
            assertEquals(atStart + 1, requests)
        }
}

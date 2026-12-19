package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.FakeCloud
import it.matteopinna.myroutines.sync.engine.FakeTokens
import it.matteopinna.myroutines.sync.engine.SyncTestDevice
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The shared writer lease (ADR 0059): the cloud is read before writing to Google, so the links of the previous
 * writer are known (E-A2-1, E-A2-3), and published after, also when the pass stops half way (E-A3-1).
 */
class GoogleWriterExecutionTest {
    private val cloud = FakeCloud()
    private val calls = mutableListOf<String>()
    private var publishFails = false
    private var keptLease = false
    private val logger =
        object : Logger {
            override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
        }
    private val gate =
        GoogleWriterGate(
            SyncConfig("project", "key", "web", "", ""),
            FakeTokens(),
            cloud,
            SyncTestDevice("phone", cloud, TestClock()).rows,
            { "phone" },
            TestClock(),
        )
    private val execution =
        GoogleWriterExecution(gate, logger) {
            calls += "cloud"
            if (publishFails && calls.size > 1) throw CloudException.Offline(IOException("offline"))
        }
    private val shared = GoogleWriterGate.Claim.Distributed("user-1", GoogleWriterGate.CALENDAR, "phone")

    @Test
    fun theCloudIsReadBeforeGoogleAndPublishedAfter() =
        runTest {
            execution.run(shared, { keptLease = true }) { distributed ->
                calls += "google:$distributed"
            }

            assertEquals(listOf("cloud", "google:true", "cloud"), calls)
            assertFalse(keptLease)
        }

    @Test
    fun aPassThatStopsHalfWayStillPublishesWhatItWrote() =
        runTest {
            assertFailsWith<IllegalStateException> {
                execution.run(shared, { keptLease = true }) {
                    calls += "google"
                    error("third insert failed")
                }
            }

            assertEquals(listOf("cloud", "google", "cloud"), calls)
            assertFalse(keptLease)
        }

    @Test
    fun whenThatPublishFailsTooTheLeaseIsKeptAndTheGoogleErrorReported() =
        runTest {
            publishFails = true

            assertFailsWith<IllegalStateException> {
                execution.run(shared, { keptLease = true }) {
                    calls += "google"
                    error("third insert failed")
                }
            }

            assertTrue(keptLease)
        }
}

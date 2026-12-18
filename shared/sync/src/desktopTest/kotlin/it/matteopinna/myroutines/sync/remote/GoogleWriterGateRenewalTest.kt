package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.FakeCloud
import it.matteopinna.myroutines.sync.engine.FakeTokens
import it.matteopinna.myroutines.sync.engine.SyncTestDevice
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A lease that cannot be renewed in time is not trusted any more: another device may hold it. */
class GoogleWriterGateRenewalTest {
    private val inner = FakeCloud()
    private var renewalsFailing = false
    private val cloud =
        object : CloudStore by inner {
            override suspend fun acquireGoogleWriter(
                uid: String,
                token: String,
                service: String,
                deviceId: String,
                now: Long,
                expiresAt: Long,
            ): Boolean {
                if (renewalsFailing) throw CloudException.Offline(RuntimeException("offline"))
                return true
            }
        }
    private val logger =
        object : Logger {
            override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
        }
    private val claim = GoogleWriterGate.Claim.Distributed("user-1", GoogleWriterGate.CALENDAR, "phone")

    private fun TestScope.gate(): GoogleWriterGate {
        val clock =
            object : Clock {
                override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
            }
        val device = SyncTestDevice("phone", cloud, TestClock())
        return GoogleWriterGate(SyncConfig("project", "key", "web", "", ""), FakeTokens(), cloud, device.rows, {
            "phone"
        }, clock)
    }

    @Test
    fun theWorkStopsWhenTheLeaseCannotBeRenewedBeforeItExpires() =
        runTest {
            val gate = gate()
            renewalsFailing = true

            assertFailsWith<WriterLeaseLostFailure> {
                gate.whileOwned(claim, logger) { delay(10.minutes) }
            }

            assertTrue(testScheduler.currentTime < 2.minutes.inWholeMilliseconds)
        }

    @Test
    fun aSingleFailedRenewalDoesNotStopTheWork() =
        runTest {
            val gate = gate()

            val result =
                gate.whileOwned(claim, logger) {
                    renewalsFailing = true
                    delay(40_000)
                    renewalsFailing = false
                    delay(60_000)
                    "done"
                }

            assertEquals("done", result)
        }
}

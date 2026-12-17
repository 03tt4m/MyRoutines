package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse

class GoogleWriterLeaseRaceTest {
    @Test
    fun aDocumentCreatedByAnotherDeviceInTheMeantimeIsALostRace() =
        runTest {
            val engine =
                MockEngine { request ->
                    if (request.method == HttpMethod.Get) {
                        respond("{}", HttpStatusCode.NotFound)
                    } else {
                        respond(
                            """{"error":{"status":"ALREADY_EXISTS","message":"Document already exists"}}""",
                            HttpStatusCode.Conflict,
                        )
                    }
                }
            val lease = FirestoreGoogleWriterLease(HttpClient(engine), "project")

            assertFalse(lease.acquire("uid", "token", "calendar", "device", now = 0, expiresAt = 1))
        }
}

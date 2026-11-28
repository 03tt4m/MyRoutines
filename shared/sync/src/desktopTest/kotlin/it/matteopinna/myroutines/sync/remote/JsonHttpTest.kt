package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** How Google's error answers become [CloudException]s, for both shapes Google uses. */
class JsonHttpTest {
    private suspend fun call(status: Int, body: String) =
        HttpClient(
            MockEngine {
                respond(body, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }.jsonCall(HttpMethod.Get, "https://example.com")

    @Test
    fun anOAuthInvalidGrantMeansSignedOutWithGooglesWords() =
        runTest {
            val error =
                assertFailsWith<CloudException.SignedOut> {
                    call(400, """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}""")
                }
            assertEquals("invalid_grant: Token has been expired or revoked.", error.message)
        }

    @Test
    fun aFirebaseExpiredRefreshTokenMeansSignedOut() =
        runTest {
            assertFailsWith<CloudException.SignedOut> {
                call(400, """{"error":{"code":400,"message":"TOKEN_EXPIRED","status":"INVALID_ARGUMENT"}}""")
            }
        }

    @Test
    fun theReasonsOfAGoogleApiErrorAreKept() =
        runTest {
            val error =
                assertFailsWith<CloudException.Server> {
                    call(
                        403,
                        """{"error":{"code":403,"message":"Google Calendar API has not been used in project 1",""" +
                            """"status":"PERMISSION_DENIED","details":[{"reason":"SERVICE_DISABLED"}]}}""",
                    )
                }
            assertEquals(403, error.status)
            assertTrue("SERVICE_DISABLED" in error.message.orEmpty(), error.message)
        }

    @Test
    fun aQuotaStatusIsAQuotaError() =
        runTest {
            assertFailsWith<CloudException.QuotaExceeded> {
                call(403, """{"error":{"code":403,"message":"Quota exceeded.","status":"RESOURCE_EXHAUSTED"}}""")
            }
        }

    @Test
    fun aBodyThatIsNotJsonIsShownAsItIs() =
        runTest {
            val error = assertFailsWith<CloudException.Server> { call(502, "Bad Gateway") }
            assertEquals("HTTP 502: Bad Gateway", error.message)
        }
}

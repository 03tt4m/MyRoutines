package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DriveFileStoreTest {
    private object Tokens : DriveTokens {
        override val available = true

        override suspend fun accessToken() = "token"

        override suspend fun invalidate(token: String) = Unit

        override suspend fun revoke() = Unit
    }

    private val drive = FakeDrive()
    private val settings = MemorySettings()
    private var uploaded = ByteArray(0)
    private var location = "https://www.googleapis.com/upload/session-1"

    private fun store(connected: Boolean = true): DriveFileStore {
        val engine =
            MockEngine { request ->
                if (request.method == HttpMethod.Post) {
                    respond("", HttpStatusCode.OK, headersOf(HttpHeaders.Location, location))
                } else {
                    uploaded = request.body.toByteArray()
                    respond("""{"id":"abc"}""")
                }
            }
        return DriveFileStore(drive, HttpClient(engine), Tokens, settings) { connected }
    }

    @Test
    fun theBytesGoToTheUploadAddressAndTheLinkComesBack() =
        runTest {
            val bytes = byteArrayOf(0, -1, 10, 13)
            val link = store().upload("foto.jpg", "image/jpeg", bytes)

            assertEquals("https://drive.google.com/file/d/abc/view", link)
            assertContentEquals(bytes, uploaded)
            assertEquals(1, drive.foldersCreated)
        }

    @Test
    fun theFolderIsMadeOnce() =
        runTest {
            val store = store()
            store.upload("a.pdf", "application/pdf", byteArrayOf(1))
            store.upload("b", "*/*", byteArrayOf(2))
            assertEquals(1, drive.foldersCreated)
        }

    @Test
    fun anUploadAddressOutsideGoogleIsRefused() =
        runTest {
            location = "https://example.com/steal"
            assertFailsWith<CloudException.Server> { store().upload("a", "image/png", byteArrayOf(1)) }
            assertTrue(uploaded.isEmpty())
        }

    @Test
    fun withoutAGrantItIsNotConnected() =
        runTest {
            assertFalse(store(connected = false).connected())
            assertTrue(store().connected())
        }
}

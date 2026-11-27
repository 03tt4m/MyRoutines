package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FirestoreCloudStoreTest {
    private val config = SyncConfig("demo", "key", "web", "", "")
    private val row =
        SyncRow(
            table = "task",
            id = "t1",
            updatedAt = 1_700_000_000_123,
            version = 3,
            deleted = false,
            row =
                buildJsonObject {
                    put("id", "t1")
                    put("title", "Studiare")
                },
        )

    @Test
    fun pushWritesOneDocumentPerRowWithServerTime() =
        runTest {
            var body = ""
            var url = ""
            val store =
                store { request ->
                    url = request.url.toString()
                    body = request.body.toByteArray().decodeToString()
                    respond("{}", HttpStatusCode.OK, json)
                }

            store.push("u1", "tok", "dev", 13, listOf(row))

            assertTrue(url.endsWith("/projects/demo/databases/(default)/documents:commit"))
            val write =
                cloudJson
                    .parseToJsonElement(body)
                    .jsonObject["writes"]!!
                    .jsonArray
                    .single()
                    .jsonObject
            val update = write["update"]!!.jsonObject
            val name = update["name"]!!.jsonPrimitive.content
            assertEquals("projects/demo/databases/(default)/documents/users/u1/rows/task~t1", name)
            val fields = update["fields"]!!.jsonObject
            assertEquals("1700000000123", fields["updatedAt"]!!.jsonObject["integerValue"]!!.jsonPrimitive.content)
            val transform = write["updateTransforms"]!!.jsonArray.single().jsonObject
            assertEquals("REQUEST_TIME", transform["setToServerValue"]!!.jsonPrimitive.content)
        }

    @Test
    fun pullDecodesRowsAndReturnsTheCursorOfTheLastOne() =
        runTest {
            val syncedAt = buildJsonObject { put("timestampValue", "2026-11-27T09:00:00.000001Z") }
            val fields = JsonObject(FirestoreCloudStore.encode(row, "dev", 13) + ("syncedAt" to syncedAt))
            val document =
                buildJsonObject {
                    put("name", "projects/demo/databases/(default)/documents/users/u1/rows/task~t1")
                    put("fields", fields)
                }
            val response = "[{\"document\":$document,\"readTime\":\"x\"}]"
            val store = store { respond(response, HttpStatusCode.OK, json) }

            val page = store.pull("u1", "tok", null, 300)

            val change = page.changes.single()
            assertEquals(row, change.row)
            assertEquals("dev", change.deviceId)
            assertEquals("2026-11-27T09:00:00.000001Z", page.next?.time)
        }

    @Test
    fun anExhaustedQuotaIsReportedAsSuch() =
        runTest {
            val error = "{\"error\":{\"status\":\"RESOURCE_EXHAUSTED\"}}"
            val store = store { respond(error, HttpStatusCode.TooManyRequests, json) }
            assertFailsWith<CloudException.QuotaExceeded> { store.pull("u1", "tok", null, 10) }
        }

    @Test
    fun removeDeviceDeletesOnlyItsDirectoryDocument() =
        runTest {
            var method: HttpMethod? = null
            var url = ""
            val store =
                store { request ->
                    method = request.method
                    url = request.url.toString()
                    respond("", HttpStatusCode.NoContent, json)
                }

            store.removeDevice("u1", "tok", "device-1")
            store.removeDevice("u1", "tok", "device-1")

            assertEquals(HttpMethod.Delete, method)
            assertTrue(url.endsWith("/projects/demo/databases/(default)/documents/users/u1/devices/device-1"))
        }

    private fun store(handler: MockRequestHandler) =
        FirestoreCloudStore(HttpClient(MockEngine(handler)) { expectSuccess = false }, config)

    private val json = headersOf(HttpHeaders.ContentType, "application/json")
}

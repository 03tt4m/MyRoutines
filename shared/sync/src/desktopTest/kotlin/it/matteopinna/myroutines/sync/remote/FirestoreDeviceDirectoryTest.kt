package it.matteopinna.myroutines.sync.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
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

/** Device list, sessions and the refusal of the rules (ADR 0026). */
class FirestoreDeviceDirectoryTest {
    private val config = SyncConfig("demo", "key", "web", "", "")
    private val row =
        SyncRow(
            table = "task",
            id = "t1",
            updatedAt = 1,
            version = 1,
            deleted = false,
            row = buildJsonObject { put("id", "t1") },
        )

    @Test
    fun everyCallGoesToTheFirestoreApi() =
        runTest {
            val urls = mutableListOf<String>()
            val store =
                store { request ->
                    urls += request.url.toString()
                    respond(if (request.url.encodedPath.endsWith("runQuery")) "[]" else "{}", HttpStatusCode.OK, json)
                }
            val device = CloudDevice("d1", "Telefono", "Android", 5, 1_765_000_000)

            store.push("u1", "tok", "dev", 13, listOf(row))
            store.pull("u1", "tok", null, 10)
            store.registerDevice("u1", "tok", device)
            store.devices("u1", "tok")
            store.removeDevice("u1", "tok", "d1")
            store.revokeDevice("u1", "tok", device, 1_765_000_000, 7)

            val base = "https://firestore.googleapis.com/v1/projects/demo/databases/(default)/documents"
            assertTrue(urls.all { it.startsWith(base) }, urls.toString())
        }

    @Test
    fun registeringADeviceWritesItsSession() =
        runTest {
            var body = ""
            val store =
                store { request ->
                    body = request.body.toByteArray().decodeToString()
                    respond("{}", HttpStatusCode.OK, json)
                }

            store.registerDevice("u1", "tok", CloudDevice("d1", "Telefono", "Android", 5, 1_765_000_000))
            val withSession = fieldsOf(body, 0)
            store.registerDevice("u1", "tok", CloudDevice("d1", "Telefono", "Android", 5))
            val without = fieldsOf(body, 0)

            assertEquals("1765000000", withSession["session"]!!.jsonObject["integerValue"]!!.jsonPrimitive.content)
            assertTrue("session" !in without)
        }

    @Test
    fun theDeviceListCarriesTheSessions() =
        runTest {
            val answer =
                """{"documents":[
                {"name":"projects/demo/databases/(default)/documents/users/u1/devices/d1",
                 "fields":{"name":{"stringValue":"Telefono"},"session":{"integerValue":"1765000000"}}},
                {"name":"projects/demo/databases/(default)/documents/users/u1/devices/d2",
                 "fields":{"name":{"stringValue":"Vecchio"}}}]}"""
            val store = store { respond(answer, HttpStatusCode.OK, json) }

            val devices = store.devices("u1", "tok")

            assertEquals(listOf(1_765_000_000L, null), devices.map { it.session })
        }

    @Test
    fun revokingWritesTheSessionAndDeletesTheEntryInOneCommit() =
        runTest {
            var body = ""
            var calls = 0
            val store =
                store { request ->
                    calls++
                    body = request.body.toByteArray().decodeToString()
                    respond("{}", HttpStatusCode.OK, json)
                }

            store.revokeDevice("u1", "tok", CloudDevice("d1", "Telefono", "Android", 5), 1_765_000_000, 99)

            val writes = cloudJson.parseToJsonElement(body).jsonObject["writes"]!!.jsonArray
            assertEquals(1, calls)
            assertEquals(2, writes.size)
            val update = writes[0].jsonObject["update"]!!.jsonObject
            assertTrue(update["name"]!!.jsonPrimitive.content.endsWith("/users/u1/revoked/1765000000"))
            assertEquals(
                "99",
                update["fields"]!!
                    .jsonObject["revokedAt"]!!
                    .jsonObject["integerValue"]!!
                    .jsonPrimitive.content,
            )
            assertTrue(
                writes[1]
                    .jsonObject["delete"]!!
                    .jsonPrimitive.content
                    .endsWith("/users/u1/devices/d1"),
            )
        }

    @Test
    fun theRulesRefusingARequestMeansAccessDenied() =
        runTest {
            val denied =
                "{\"error\":{\"code\":403,\"message\":\"Missing or insufficient permissions.\"," +
                    "\"status\":\"PERMISSION_DENIED\"}}"
            val store = store { respond(denied, HttpStatusCode.Forbidden, json) }

            assertFailsWith<CloudException.AccessDenied> { store.pull("u1", "tok", null, 10) }
            assertFailsWith<CloudException.AccessDenied> { store.push("u1", "tok", "dev", 13, listOf(row)) }
            assertFailsWith<CloudException.AccessDenied> { store.devices("u1", "tok") }
            assertFailsWith<CloudException.AccessDenied> { store.removeDevice("u1", "tok", "d1") }
        }

    @Test
    fun aDisabledApiIsNotARevocation() =
        runTest {
            val disabled =
                "{\"error\":{\"code\":403,\"message\":\"Cloud Firestore API has not been used\"," +
                    "\"status\":\"PERMISSION_DENIED\",\"details\":[{\"reason\":\"SERVICE_DISABLED\"}]}}"
            val store = store { respond(disabled, HttpStatusCode.Forbidden, json) }

            assertFailsWith<CloudException.Server> { store.pull("u1", "tok", null, 10) }
        }

    private fun fieldsOf(body: String, index: Int): JsonObject =
        cloudJson
            .parseToJsonElement(body)
            .jsonObject["writes"]!!
            .jsonArray[index]
            .jsonObject["update"]!!
            .jsonObject["fields"]!!
            .jsonObject

    private fun store(handler: MockRequestHandler) =
        FirestoreCloudStore(HttpClient(MockEngine(handler)) { expectSuccess = false }, config)

    private val json = headersOf(HttpHeaders.ContentType, "application/json")
}

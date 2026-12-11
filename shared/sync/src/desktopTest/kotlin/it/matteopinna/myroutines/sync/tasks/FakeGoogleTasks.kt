package it.matteopinna.myroutines.sync.tasks

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlin.time.Instant

/** Google Tasks in memory: enough of the REST API for a pass. */
internal class FakeGoogleTasks(
    private val now: () -> Long,
) {
    val lists = linkedMapOf("inbox" to "Le mie attività", "work" to "Lavoro")

    /** Tasks by id, each with the list it is in. */
    val tasks = linkedMapOf<String, Pair<String, JsonObject>>()
    val calls = mutableListOf<String>()
    var pageSize = 100
    var failure: Pair<HttpStatusCode, String>? = null

    /** Fails the writes only, as a rate limit in the middle of a pass would. */
    var writeFailure: Pair<HttpStatusCode, String>? = null
    private var next = 0

    val client = HttpClient(MockEngine { handle(it) }) { expectSuccess = false }

    fun add(list: String, title: String, id: String = "g${++next}", extra: Map<String, String> = emptyMap()): String {
        tasks[id] = list to task(id, mapOf("title" to title, "status" to "needsAction") + extra)
        return id
    }

    fun edit(id: String, vararg changes: Pair<String, Any?>) {
        val (list, task) = tasks.getValue(id)
        val updated = task.toMutableMap()
        changes.forEach { (name, value) ->
            updated[name] = if (value is Boolean) JsonPrimitive(value) else JsonPrimitive(value as String?)
        }
        updated["updated"] = JsonPrimitive(stamp())
        tasks[id] = list to JsonObject(updated)
    }

    fun field(id: String, name: String): String? = tasks.getValue(id).second.text(name)

    fun isDeleted(id: String): Boolean = field(id, "deleted") == "true"

    fun live(list: String): List<String> = tasks.filter { it.value.first == list && !isDeleted(it.key) }.keys.toList()

    private fun task(id: String, fields: Map<String, String>): JsonObject =
        buildJsonObject {
            put("id", id)
            put("updated", stamp())
            fields.forEach { (name, value) -> put(name, value) }
        }

    private fun stamp() = Instant.fromEpochMilliseconds(now()).toString()

    @Suppress("ReturnCount") // A fake router: one exit per route.
    private suspend fun MockRequestHandleScope.handle(request: HttpRequestData): HttpResponseData {
        val path = request.url.encodedPath.removePrefix("/tasks/v1/")
        calls += "${request.method.value} $path"
        failure?.let { return respond(it.second, it.first) }
        if (request.method != HttpMethod.Get) writeFailure?.let { return respond(it.second, it.first) }
        val parts = path.split('/')
        if (parts[0] == "users") return users(path, request)
        val listId = parts[1]
        val taskId = parts.getOrNull(3)
        return when {
            request.method == HttpMethod.Get -> {
                page(changed(listId, request.url.parameters["updatedMin"]), request)
            }

            request.method == HttpMethod.Post && parts.getOrNull(4) == "move" -> {
                move(parts[3], request.url.parameters["destinationTasklist"]!!)
            }

            request.method == HttpMethod.Post -> {
                insert(listId, request)
            }

            taskId == null || taskId !in tasks || isDeleted(taskId) -> {
                respond("{}", HttpStatusCode.NotFound)
            }

            request.method == HttpMethod.Delete -> {
                delete(taskId)
            }

            else -> {
                patch(taskId, request)
            }
        }
    }

    /** Gives the task a new id, as the harder of the two things Google may do. */
    private fun MockRequestHandleScope.move(id: String, destination: String): HttpResponseData {
        val (list, task) = tasks.getValue(id)
        val moved = "$id-moved"
        tasks[moved] = destination to JsonObject(task + ("id" to JsonPrimitive(moved)))
        tasks[id] = list to JsonObject(task + ("deleted" to JsonPrimitive(true)))
        return respond(tasks.getValue(moved).second.toString())
    }

    private suspend fun MockRequestHandleScope.users(path: String, request: HttpRequestData): HttpResponseData =
        when {
            path == "users/@me/lists/@default" -> {
                respond(listJson("inbox", "Le mie attività").toString())
            }

            request.method == HttpMethod.Post -> {
                val id = "list${++next}"
                lists[id] = body(request)["title"]?.jsonPrimitive?.content.orEmpty()
                respond(listJson(id, lists.getValue(id)).toString())
            }

            else -> {
                page(lists.map { listJson(it.key, it.value) }, request)
            }
        }

    private fun listJson(id: String, title: String) =
        buildJsonObject {
            put("id", id)
            put("title", title)
        }

    private fun changed(list: String, since: String?): List<JsonObject> {
        val limit = since?.let(Instant::parse)
        return tasks.values
            .filter { it.first == list }
            .map { it.second }
            .filter { limit == null || Instant.parse(it.text("updated")!!) >= limit }
    }

    private fun MockRequestHandleScope.page(items: List<JsonObject>, request: HttpRequestData): HttpResponseData {
        val from = request.url.parameters["pageToken"]?.toInt() ?: 0
        val body =
            buildJsonObject {
                putJsonArray("items") { items.drop(from).take(pageSize).forEach { add(it) } }
                if (from + pageSize < items.size) put("nextPageToken", (from + pageSize).toString())
            }
        return respond(body.toString())
    }

    private suspend fun MockRequestHandleScope.insert(list: String, request: HttpRequestData): HttpResponseData {
        val id = "g${++next}"
        val parent = request.url.parameters["parent"]
        val fields = body(request).toMutableMap()
        fields["id"] = JsonPrimitive(id)
        fields["updated"] = JsonPrimitive(stamp())
        if (parent != null) fields["parent"] = JsonPrimitive(parent)
        tasks[id] = list to JsonObject(fields)
        return respond(JsonObject(fields).toString())
    }

    private suspend fun MockRequestHandleScope.patch(id: String, request: HttpRequestData): HttpResponseData {
        val (list, task) = tasks.getValue(id)
        val merged = JsonObject(task + body(request) + ("updated" to JsonPrimitive(stamp())))
        tasks[id] = list to merged
        return respond(merged.toString())
    }

    private fun MockRequestHandleScope.delete(id: String): HttpResponseData {
        edit(id, "deleted" to true)
        return respond("", HttpStatusCode.NoContent)
    }

    private suspend fun body(request: HttpRequestData): JsonObject =
        Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
}

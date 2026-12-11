package it.matteopinna.myroutines.sync.tasks

import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private const val BASE = "https://tasks.googleapis.com/tasks/v1"
private const val PAGE = 100
private const val HTTP_BAD_REQUEST = 400

/** The few calls of the Tasks API the app needs (ADR 0016). */
internal class GoogleTasksApi(
    private val calls: GoogleTasksCalls,
) {
    constructor(http: HttpClient, tokens: TasksTokens) : this(GoogleTasksCalls(http, tokens))

    suspend fun lists(): List<RemoteTaskList> =
        pages("$BASE/users/@me/lists?maxResults=$PAGE").mapNotNull { json ->
            json.text("id")?.let { RemoteTaskList(it, json.text("title").orEmpty()) }
        }

    /** Creates a list called [title]. */
    suspend fun insertList(title: String): RemoteTaskList {
        val body = buildJsonObject { put("title", title) }.toString()
        val answer = calls.call(HttpMethod.Post, "$BASE/users/@me/lists", body).jsonObject
        return RemoteTaskList(answer.text("id") ?: error("Google Tasks answered without an id"), title)
    }

    /** The id of the account's own list ("My tasks"); null when Google does not say. */
    suspend fun defaultListId(): String? =
        (calls.callIfPresent(HttpMethod.Get, "$BASE/users/@me/lists/@default") as? JsonObject)?.text("id")

    /** Every task changed since [updatedMin] (all of them when null), completed and deleted ones included. */
    suspend fun tasks(listId: String, updatedMin: String?): List<RemoteTask> {
        val since = updatedMin?.let { "&updatedMin=${it.encodeURLParameter()}" }.orEmpty()
        val url = "${tasksUrl(listId)}?maxResults=$PAGE&showCompleted=true&showDeleted=true&showHidden=true$since"
        return pages(url).mapNotNull(::parseRemoteTask)
    }

    suspend fun insert(listId: String, fields: TaskSnapshot, parentId: String?): RemoteTask {
        val under = parentId?.let { "?parent=${it.encodeURLParameter()}" }.orEmpty()
        val answer = calls.call(HttpMethod.Post, tasksUrl(listId) + under, taskBody(fields).toString())
        return parseRemoteTask(answer.jsonObject) ?: error("Google Tasks answered without an id")
    }

    /** False when the task is not there any more. */
    suspend fun patch(listId: String, taskId: String, fields: TaskSnapshot): Boolean =
        calls.callIfPresent(HttpMethod.Patch, taskUrl(listId, taskId), taskBody(fields).toString()) != null

    /** Moves a task to another list and says its id there; null when Google does not move it. */
    suspend fun move(listId: String, taskId: String, destination: String): String? {
        val url = "${taskUrl(listId, taskId)}/move?destinationTasklist=${destination.encodeURLParameter()}"
        val answer =
            try {
                calls.callIfPresent(HttpMethod.Post, url)
            } catch (error: CloudException.Server) {
                // A repeating task of Google stays in its list: not a reason to stop the pass.
                if (error.status != HTTP_BAD_REQUEST) throw error
                null
            }
        return (answer as? JsonObject)?.text("id")
    }

    /** A task already gone counts as deleted. */
    suspend fun delete(listId: String, taskId: String) {
        calls.callIfPresent(HttpMethod.Delete, taskUrl(listId, taskId))
    }

    private suspend fun pages(url: String): List<JsonObject> {
        val items = mutableListOf<JsonObject>()
        var token: String? = null
        do {
            val next = token?.let { "&pageToken=${it.encodeURLParameter()}" }.orEmpty()
            val page: JsonElement = calls.call(HttpMethod.Get, url + next)
            (page.jsonObject["items"] as? JsonArray)?.forEach { items += it.jsonObject }
            token = page.jsonObject.text("nextPageToken")
        } while (token != null)
        return items
    }

    private fun tasksUrl(listId: String) = "$BASE/lists/${listId.encodeURLPathPart()}/tasks"

    private fun taskUrl(listId: String, taskId: String) = "${tasksUrl(listId)}/${taskId.encodeURLPathPart()}"
}

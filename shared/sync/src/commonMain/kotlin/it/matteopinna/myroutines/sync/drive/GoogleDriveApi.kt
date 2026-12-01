package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import it.matteopinna.myroutines.sync.remote.textCall
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Instant

/** A backup file in the app's Drive folder. [device] is the installation that uploaded it. */
data class DriveFile(
    val id: String,
    val name: String,
    val createdAt: Instant,
    val sizeBytes: Long,
    val device: String?,
)

/** The folder or file is gone from Drive (HTTP 404), for example deleted by hand. */
internal class DriveFileMissing : Exception("Drive file not found")

/**
 * The few Drive API v3 calls the backups need, over REST (ADR 0015). Free; with `drive.file` the app sees
 * only what it created itself.
 */
internal open class GoogleDriveApi(
    private val http: HttpClient,
    private val tokens: DriveTokens,
) {
    /** The id of the app's folder named [name] in the Drive root, created when missing. */
    open suspend fun folder(name: String): String {
        val query = "name = '${name.replace("'", "\\'")}' and mimeType = '$FOLDER_TYPE' and trashed = false"
        val found =
            call(HttpMethod.Get, "$FILES?q=${query.encodeURLParameter()}&spaces=drive&fields=files(id)")
                .jsonObject["files"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.string("id")
        if (found != null) return found
        val body =
            buildJsonObject {
                put("name", name)
                put("mimeType", FOLDER_TYPE)
            }
        return call(HttpMethod.Post, "$FILES?fields=id", body.toString()).jsonObject.string("id")
            ?: throw CloudException.Server(HTTP_OK, "Missing folder id")
    }

    /** Uploads [content] as a JSON file in [folderId] in one request (multipart). */
    open suspend fun upload(folderId: String, name: String, device: String, content: String): DriveFile {
        val metadata =
            buildJsonObject {
                put("name", name)
                put("mimeType", "application/json")
                putJsonArray("parents") { add(JsonPrimitive(folderId)) }
                putJsonObject("appProperties") { put(DEVICE, device) }
            }
        val body =
            buildString {
                append("--$BOUNDARY\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata.toString())
                append("\r\n--$BOUNDARY\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                append(content)
                append("\r\n--$BOUNDARY--")
            }
        val type = ContentType.parse("multipart/related; boundary=$BOUNDARY")
        val result = call(HttpMethod.Post, "$UPLOAD?uploadType=multipart&fields=$FILE_FIELDS", body, type)
        return result.jsonObject.toFile() ?: throw CloudException.Server(HTTP_OK, "Missing file id")
    }

    /** The backups in [folderId], newest first. */
    open suspend fun list(folderId: String): List<DriveFile> {
        val files = mutableListOf<DriveFile>()
        var pageToken: String? = null
        do {
            val query = "'$folderId' in parents and trashed = false"
            val url =
                "$FILES?q=${query.encodeURLParameter()}&orderBy=createdTime%20desc&pageSize=100" +
                    "&fields=nextPageToken,files($FILE_FIELDS)" +
                    (pageToken?.let { "&pageToken=${it.encodeURLParameter()}" } ?: "")
            val page = call(HttpMethod.Get, url).jsonObject
            page["files"]?.jsonArray?.mapNotNullTo(files) { it.jsonObject.toFile() }
            pageToken = page.string("nextPageToken")
        } while (pageToken != null)
        return files
    }

    /** The file exactly as uploaded: the backup's checksum covers its bytes. */
    open suspend fun download(fileId: String): String =
        authorized { token ->
            http.textCall(HttpMethod.Get, "$FILES/${fileId.encodeURLPathPart()}?alt=media") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
        }

    open suspend fun delete(fileId: String) {
        call(HttpMethod.Delete, "$FILES/${fileId.encodeURLPathPart()}")
    }

    private suspend fun call(
        method: HttpMethod,
        url: String,
        body: String? = null,
        type: ContentType = ContentType.Application.Json,
    ): JsonElement =
        authorized { token ->
            http.jsonCall(method, url, body, type) { header(HttpHeaders.Authorization, "Bearer $token") }
        }

    /** Runs [request] with a token; a refused token is dropped and the request tried once more. */
    private suspend fun <T> authorized(request: suspend (String) -> T): T {
        val token = tokens.accessToken()
        return try {
            missingAsTyped { request(token) }
        } catch (_: CloudException.SignedOut) {
            tokens.invalidate(token)
            missingAsTyped { request(tokens.accessToken()) }
        }
    }

    private suspend fun <T> missingAsTyped(block: suspend () -> T): T =
        try {
            block()
        } catch (error: CloudException.Server) {
            if (error.status == HTTP_NOT_FOUND) throw DriveFileMissing()
            throw error
        }

    private fun JsonObject.toFile(): DriveFile? {
        val id = string("id") ?: return null
        val created = string("createdTime")?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return DriveFile(
            id = id,
            name = string("name").orEmpty(),
            createdAt = created ?: Instant.DISTANT_PAST,
            sizeBytes = string("size")?.toLongOrNull() ?: 0,
            device = (this["appProperties"] as? JsonObject)?.string(DEVICE),
        )
    }

    private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

    private companion object {
        const val FILES = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        const val FOLDER_TYPE = "application/vnd.google-apps.folder"
        const val FILE_FIELDS = "id,name,createdTime,size,appProperties"
        const val BOUNDARY = "myroutines-backup-boundary"
        const val DEVICE = "device"
        const val HTTP_OK = 200
        const val HTTP_NOT_FOUND = 404
    }
}

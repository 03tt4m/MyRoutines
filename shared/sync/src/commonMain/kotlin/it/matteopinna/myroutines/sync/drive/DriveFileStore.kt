package it.matteopinna.myroutines.sync.drive

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.jsonCall
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Files shared to the Inbox, in their own Drive folder, apart from the backups (ADR 0029). Same grant as the
 * backups (`drive.file`). Uses a resumable session, which takes any size in one request after the first.
 */
internal class DriveFileStore(
    private val api: GoogleDriveApi,
    private val http: HttpClient,
    private val tokens: DriveTokens,
    private val settings: KeyValueStore,
    private val isConnected: suspend () -> Boolean,
) : DriveUploads {
    override suspend fun connected(): Boolean = tokens.available && isConnected()

    override suspend fun upload(name: String, mimeType: String, content: ByteArray): String =
        uploadIn(FOLDER_KEY, FOLDER_NAME, name, mimeType, content)

    override suspend fun uploadToProject(
        projectId: String,
        projectName: String,
        name: String,
        mimeType: String,
        content: ByteArray,
    ): String = uploadIn("$PROJECT_KEY$projectId", "$PROJECT_FOLDER$projectName", name, mimeType, content)

    private suspend fun uploadIn(
        key: String,
        folderName: String,
        name: String,
        mimeType: String,
        content: ByteArray,
    ): String =
        try {
            send(folder(key, folderName), name, mimeType, content)
        } catch (_: DriveFileMissing) {
            // The folder was deleted on Drive: make a new one.
            settings.put(key, "")
            send(folder(key, folderName), name, mimeType, content)
        }

    private suspend fun folder(key: String, name: String): String =
        settings.observe(key).first()?.takeIf { it.isNotBlank() }
            ?: api.folder(name).also { settings.put(key, it) }

    private suspend fun send(folderId: String, name: String, mimeType: String, content: ByteArray): String {
        val token = tokens.accessToken()
        val session =
            try {
                session(token, folderId, name, mimeType)
            } catch (_: CloudException.SignedOut) {
                tokens.invalidate(token)
                session(tokens.accessToken(), folderId, name, mimeType)
            }
        val result =
            http
                .jsonCall(HttpMethod.Put, session) {
                    contentType(typeOf(mimeType))
                    setBody(content)
                }.jsonObject
        val id = (result["id"] as? JsonPrimitive)?.contentOrNull
        return id?.let { "https://drive.google.com/file/d/$it/view" }
            ?: throw CloudException.Server(HTTP_OK, "Missing file id")
    }

    /** The address that accepts the bytes of one new file; it carries its own authorisation. */
    private suspend fun session(token: String, folderId: String, name: String, mimeType: String): String {
        val metadata =
            buildJsonObject {
                put("name", name)
                putJsonArray("parents") { add(JsonPrimitive(folderId)) }
            }
        val response = start(token, metadata.toString(), mimeType)
        val status = response.status.value
        // The file goes only to Google, whatever the answer says.
        val address =
            response.headers[HttpHeaders.Location]?.takeIf { response.status.isSuccess() && it.startsWith(GOOGLE) }
        return address ?: throw failure(status)
    }

    private fun failure(status: Int): Exception =
        when (status) {
            HTTP_UNAUTHORIZED -> CloudException.SignedOut("Drive refused the token")
            HTTP_NOT_FOUND -> DriveFileMissing()
            else -> CloudException.Server(status, "Upload not started")
        }

    private suspend fun start(token: String, metadata: String, mimeType: String): HttpResponse =
        try {
            http.request(START) {
                method = HttpMethod.Post
                header(HttpHeaders.Authorization, "Bearer $token")
                header("X-Upload-Content-Type", typeOf(mimeType).toString())
                contentType(ContentType.Application.Json)
                setBody(metadata)
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            throw CloudException.Offline(error)
        }

    private fun typeOf(mimeType: String): ContentType =
        runCatching { ContentType.parse(mimeType) }
            .getOrNull()
            ?.takeUnless { it.contentType == "*" || it.contentSubtype == "*" }
            ?: ContentType.Application.OctetStream

    companion object {
        const val FOLDER_NAME = "MyRoutines Inbox"
        const val FOLDER_KEY = "drive.inbox.folder"
        const val PROJECT_FOLDER = "MyRoutines - "
        const val PROJECT_KEY = "drive.project.folder."
        private const val GOOGLE = "https://www.googleapis.com/"
        private const val START = "${GOOGLE}upload/drive/v3/files?uploadType=resumable&fields=id"
        private const val HTTP_OK = 200
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_NOT_FOUND = 404
    }
}

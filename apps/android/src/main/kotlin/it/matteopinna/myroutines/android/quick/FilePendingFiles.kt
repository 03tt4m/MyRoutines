package it.matteopinna.myroutines.android.quick

import it.matteopinna.myroutines.sync.drive.PendingFiles
import it.matteopinna.myroutines.sync.drive.PendingUpload
import java.io.File
import java.util.Properties
import java.util.UUID

/**
 * Shared files waiting for Drive, in the app's private storage: `<id>.bin` with the bytes and
 * `<id>.properties` with what to do with them. The description is written last, so a copy cut short by the
 * system is never uploaded.
 */
class FilePendingFiles(
    private val directory: File,
) : PendingFiles {
    fun add(name: String, mimeType: String, inboxId: String, placeholder: String, content: ByteArray) {
        directory.mkdirs()
        val id = UUID.randomUUID().toString()
        File(directory, "$id.bin").writeBytes(content)
        update(PendingUpload(id, name, mimeType, inboxId, placeholder))
    }

    override fun all(): List<PendingUpload> =
        directory
            .listFiles { file -> file.extension == "properties" }
            .orEmpty()
            .sortedBy { it.lastModified() }
            .mapNotNull(::read)

    override fun content(id: String): ByteArray? = File(directory, "$id.bin").takeIf { it.exists() }?.readBytes()

    override fun update(upload: PendingUpload) {
        val values = Properties()
        values["name"] = upload.name
        values["mime"] = upload.mimeType
        values["inbox"] = upload.inboxId
        values["placeholder"] = upload.placeholder
        upload.link?.let { values["link"] = it }
        File(directory, "${upload.id}.properties").outputStream().use { values.store(it, null) }
    }

    override fun remove(id: String) {
        File(directory, "$id.properties").delete()
        File(directory, "$id.bin").delete()
    }

    private fun read(file: File): PendingUpload? {
        val values = Properties()
        runCatching { file.inputStream().use(values::load) }
        val name = values.getProperty("name")
        val inbox = values.getProperty("inbox")
        // An unreadable description is left alone rather than guessed at.
        return if (name == null || inbox == null) {
            null
        } else {
            PendingUpload(
                id = file.nameWithoutExtension,
                name = name,
                mimeType = values.getProperty("mime").orEmpty(),
                inboxId = inbox,
                placeholder = values.getProperty("placeholder").orEmpty(),
                link = values.getProperty("link"),
            )
        }
    }
}

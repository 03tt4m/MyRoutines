package it.matteopinna.myroutines.android.quick

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns

/** Bigger files stay out: they are held in memory while uploading, and Drive is one tap away. */
private const val MAX_BYTES = 25 * 1024 * 1024

/** A file another app shared, as far as it could be read. */
sealed interface SharedFile {
    class Read(
        val name: String,
        val mimeType: String,
        val content: ByteArray,
    ) : SharedFile

    data object TooBig : SharedFile

    companion object {
        /**
         * Only content offered by another app: a `file:` address or our own provider could make the app send
         * its private files to the Inbox or to Drive on behalf of whoever shared them. Null when unreadable.
         */
        fun read(resolver: ContentResolver, uri: Uri, ownPackage: String): SharedFile? {
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
            if (uri.authority.orEmpty().contains(ownPackage)) return null
            // Another app's provider can fail in any way: the person gets the same message for all of them.
            return runCatching {
                val bytes = resolver.openInputStream(uri)?.use { it.readNBytes(MAX_BYTES + 1) }
                when {
                    bytes == null || bytes.isEmpty() -> null
                    bytes.size > MAX_BYTES -> TooBig
                    else -> Read(nameOf(resolver, uri), resolver.getType(uri) ?: "application/octet-stream", bytes)
                }
            }.getOrNull()
        }

        private fun nameOf(resolver: ContentResolver, uri: Uri): String {
            val shown =
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            return shown?.takeIf { it.isNotBlank() } ?: "file"
        }
    }
}

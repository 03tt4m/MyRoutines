package it.matteopinna.myroutines.app.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Moves files between the app and a place the user chooses: the system file picker on Android (SAF),
 * the Windows file dialog on desktop. Nothing is stored by the app; each call is one user choice.
 */
interface FileTransfer {
    /** Asks where to save, writes [bytes] there. False if the user cancelled. */
    suspend fun save(fileName: String, mimeType: String, bytes: ByteArray): Boolean

    /** Asks for a file and returns its content; null if the user cancelled. */
    suspend fun open(): ByteArray?

    /** Like [open], for an audio file. */
    suspend fun openAudio(): ByteArray? = open()

    /** Asks for any file; null if the user cancelled. */
    suspend fun openDocument(): PickedFile? = null
}

/** A chosen file. [content] is null when it is larger than [MAX_PICKED_BYTES], and is not read. */
class PickedFile(
    val name: String,
    val mimeType: String,
    val content: ByteArray?,
)

const val MAX_PICKED_BYTES = 50L * 1024 * 1024

val LocalFileTransfer =
    staticCompositionLocalOf<FileTransfer> { error("FileTransfer not provided by the platform entry point") }

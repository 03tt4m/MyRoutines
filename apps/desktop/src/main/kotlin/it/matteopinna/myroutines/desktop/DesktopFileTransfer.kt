package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.platform.MAX_PICKED_BYTES
import it.matteopinna.myroutines.app.platform.PickedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.file.Files

/** Native Windows file dialogs (AWT), run off the UI thread so the window keeps repainting. */
internal class DesktopFileTransfer : FileTransfer {
    override suspend fun save(fileName: String, mimeType: String, bytes: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            chooseFile(FileDialog.SAVE, fileName)?.also { it.writeBytes(bytes) } != null
        }

    override suspend fun open(): ByteArray? =
        withContext(Dispatchers.IO) { chooseFile(FileDialog.LOAD, null)?.readBytes() }

    override suspend fun openDocument(): PickedFile? =
        withContext(Dispatchers.IO) {
            chooseFile(FileDialog.LOAD, null)?.let { file ->
                val type = Files.probeContentType(file.toPath()) ?: "application/octet-stream"
                PickedFile(file.name, type, file.takeIf { it.length() <= MAX_PICKED_BYTES }?.readBytes())
            }
        }

    private fun chooseFile(mode: Int, suggestedName: String?): File? {
        val dialog = FileDialog(null as Frame?, "MyRoutines", mode)
        suggestedName?.let { dialog.file = it }
        dialog.isVisible = true
        val name = dialog.file ?: return null
        return File(dialog.directory, name)
    }
}

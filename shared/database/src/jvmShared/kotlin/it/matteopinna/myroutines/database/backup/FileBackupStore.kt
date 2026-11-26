package it.matteopinna.myroutines.database.backup

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Backups as plain files in [directory]. Shared by Android (private storage) and Windows (%APPDATA%). */
class FileBackupStore(
    private val directory: File,
) : BackupStore {
    override fun list(): List<StoredBackup> =
        directory
            .listFiles()
            .orEmpty()
            .mapNotNull { BackupFileName.parse(it.name, it.length()) }

    override fun read(name: String): ByteArray = file(name).readBytes()

    override fun writeNew(name: String, bytes: ByteArray, verify: (ByteArray) -> Boolean): Boolean {
        directory.mkdirs()
        val target = file(name)
        if (target.exists()) return false
        val partial = File(directory, "$name.part")
        try {
            partial.outputStream().use { out ->
                out.write(bytes)
                out.fd.sync()
            }
            if (!verify(partial.readBytes())) throw IOException("Backup failed verification")
            Files.move(partial.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            partial.delete()
        }
        return true
    }

    override fun delete(name: String) {
        file(name).delete()
    }

    // Names come from listings, never from the user, but a stray separator must not leave the folder.
    private fun file(name: String): File = File(directory, File(name).name)
}

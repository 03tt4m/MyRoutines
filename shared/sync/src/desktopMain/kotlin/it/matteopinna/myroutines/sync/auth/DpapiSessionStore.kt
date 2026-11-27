package it.matteopinna.myroutines.sync.auth

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

@Suppress("ktlint:standard:function-naming", "FunctionName")
private interface Crypt32 : Library {
    fun CryptProtectData(
        dataIn: DataBlob,
        description: Pointer?,
        entropy: DataBlob?,
        reserved: Pointer?,
        prompt: Pointer?,
        flags: Int,
        dataOut: DataBlob,
    ): Boolean

    fun CryptUnprotectData(
        dataIn: DataBlob,
        description: Pointer?,
        entropy: DataBlob?,
        reserved: Pointer?,
        prompt: Pointer?,
        flags: Int,
        dataOut: DataBlob,
    ): Boolean
}

@Suppress("ktlint:standard:function-naming", "FunctionName")
private interface LocalMemory : Library {
    fun LocalFree(memory: Pointer?): Pointer?
}

@Structure.FieldOrder("size", "data")
internal class DataBlob : Structure() {
    @JvmField var size: Int = 0

    @JvmField var data: Pointer? = null

    fun bytes(): ByteArray = data?.getByteArray(0, size) ?: ByteArray(0)

    companion object {
        fun of(bytes: ByteArray): DataBlob =
            DataBlob().apply {
                size = bytes.size
                data = Memory(bytes.size.coerceAtLeast(1).toLong()).apply { write(0, bytes, 0, bytes.size) }
            }
    }
}

/**
 * The session in a file encrypted with Windows DPAPI (spec §19): only this Windows user can read it.
 * Off Windows (development) the file is written readable by the owner only.
 */
internal class DpapiSessionStore(
    private val file: File,
) : SessionStore {
    private val windows = System.getProperty("os.name").orEmpty().startsWith("Windows")
    private val crypt32 by lazy { Native.load("crypt32", Crypt32::class.java) }
    private val kernel32 by lazy { Native.load("kernel32", LocalMemory::class.java) }

    override fun load(): StoredSession? {
        if (!file.exists()) return null
        return runCatching {
            val plain = if (windows) unprotect(file.readBytes()) else file.readBytes()
            Json.decodeFromString<StoredSession>(plain.decodeToString())
        }.getOrNull()
    }

    override fun save(session: StoredSession) {
        val plain = Json.encodeToString(session).encodeToByteArray()
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeBytes(if (windows) protect(plain) else plain)
        if (!windows) {
            runCatching {
                Files.setPosixFilePermissions(
                    temp.toPath(),
                    PosixFilePermissions.fromString("rw-------"),
                )
            }
        }
        if (!temp.renameTo(file)) {
            file.delete()
            temp.renameTo(file)
        }
    }

    override fun clear() {
        file.delete()
    }

    private fun protect(plain: ByteArray): ByteArray =
        call(
            plain,
        ) { input, output -> crypt32.CryptProtectData(input, null, null, null, null, UI_FORBIDDEN, output) }

    private fun unprotect(encrypted: ByteArray): ByteArray =
        call(
            encrypted,
        ) { input, output -> crypt32.CryptUnprotectData(input, null, null, null, null, UI_FORBIDDEN, output) }

    private fun call(bytes: ByteArray, function: (DataBlob, DataBlob) -> Boolean): ByteArray {
        val output = DataBlob()
        check(function(DataBlob.of(bytes), output)) { "DPAPI error ${Native.getLastError()}" }
        return try {
            output.read()
            output.bytes()
        } finally {
            kernel32.LocalFree(output.data)
        }
    }

    private companion object {
        const val UI_FORBIDDEN = 0x1
    }
}

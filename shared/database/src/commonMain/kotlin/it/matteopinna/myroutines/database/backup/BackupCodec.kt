package it.matteopinna.myroutines.database.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** JSON encoding with an integrity checksum. Decoding fails on anything that is not an intact backup. */
internal object BackupCodec {
    private val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    private const val SNIFF_BYTES = 256

    fun encode(snapshot: BackupSnapshot): ByteArray {
        val unsigned = snapshot.copy(checksum = "")
        val signed = unsigned.copy(checksum = checksumOf(unsigned))
        return json.encodeToString(BackupSnapshot.serializer(), signed).encodeToByteArray()
    }

    fun decode(bytes: ByteArray): DecodeResult {
        // Unreadable text that still names our format is a damaged backup, anything else is a foreign file.
        val unreadable =
            if (bytes.copyOf(minOf(bytes.size, SNIFF_BYTES)).decodeToString().contains(BackupSnapshot.FORMAT_ID)) {
                DecodeResult.Damaged
            } else {
                DecodeResult.NotABackup
            }
        val snapshot =
            try {
                json.decodeFromString(BackupSnapshot.serializer(), bytes.decodeToString(throwOnInvalidSequence = true))
            } catch (_: SerializationException) {
                return unreadable
            } catch (_: IllegalArgumentException) {
                return unreadable
            }
        return when {
            snapshot.format != BackupSnapshot.FORMAT_ID -> DecodeResult.NotABackup
            snapshot.formatVersion > BackupSnapshot.FORMAT_VERSION -> DecodeResult.TooNew
            snapshot.checksum != checksumOf(snapshot.copy(checksum = "")) -> DecodeResult.Damaged
            else -> DecodeResult.Valid(snapshot)
        }
    }

    private fun checksumOf(unsigned: BackupSnapshot): String =
        crc32(json.encodeToString(BackupSnapshot.serializer(), unsigned).encodeToByteArray())
            .toString(16)
            .padStart(8, '0')

    sealed interface DecodeResult {
        data class Valid(
            val snapshot: BackupSnapshot,
        ) : DecodeResult

        data object NotABackup : DecodeResult

        data object Damaged : DecodeResult

        data object TooNew : DecodeResult
    }
}

/** Standard CRC-32 (IEEE), enough to detect accidental corruption. */
internal fun crc32(bytes: ByteArray): Long {
    var crc = 0xFFFFFFFFL
    for (byte in bytes) {
        crc = crc xor (byte.toLong() and 0xFF)
        repeat(8) { crc = if (crc and 1L != 0L) (crc ushr 1) xor 0xEDB88320L else crc ushr 1 }
    }
    return crc xor 0xFFFFFFFFL
}

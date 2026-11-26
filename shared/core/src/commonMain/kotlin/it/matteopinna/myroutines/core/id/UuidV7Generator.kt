package it.matteopinna.myroutines.core.id

import kotlin.random.Random
import kotlin.time.Clock

/**
 * RFC 9562 UUID version 7: 48-bit Unix milliseconds followed by random bits.
 * Time-ordered IDs keep SQLite indexes compact and make sync batches sortable by creation.
 */
class UuidV7Generator(
    private val clock: Clock,
    private val random: Random = Random.Default,
) : IdGenerator {
    override fun newId(): String {
        val bytes = random.nextBytes(UUID_BYTES)
        val millis = clock.now().toEpochMilliseconds()
        for (index in 0 until TIMESTAMP_BYTES) {
            bytes[index] = (millis ushr (8 * (TIMESTAMP_BYTES - 1 - index))).toByte()
        }
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
        return format(bytes)
    }

    private fun format(bytes: ByteArray): String {
        val hex = bytes.joinToString(separator = "") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
            "${hex.substring(16, 20)}-${hex.substring(20)}"
    }

    private companion object {
        const val UUID_BYTES = 16
        const val TIMESTAMP_BYTES = 6
    }
}

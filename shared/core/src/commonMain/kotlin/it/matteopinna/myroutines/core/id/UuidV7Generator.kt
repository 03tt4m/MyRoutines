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
    override fun newId(): String = build(clock.now().toEpochMilliseconds(), random.nextBytes(UUID_BYTES))

    companion object {
        private const val UUID_BYTES = 16
        private const val TIMESTAMP_BYTES = 6
        private const val FNV_OFFSET = -0x340d631b7bdddcdbL
        private const val FNV_PRIME = 0x100000001b3L

        /**
         * A UUID v7 that every device computes the same from the same inputs: [millis] as the time part,
         * the random part seeded by [seed]. For rows two devices may create on their own, such as the
         * automatic next timer phase (ADR 0009), so that sync merges them into one.
         */
        fun derived(millis: Long, seed: String): String = build(millis, Random(fnv1a(seed)).nextBytes(UUID_BYTES))

        private fun build(millis: Long, bytes: ByteArray): String {
            for (index in 0 until TIMESTAMP_BYTES) {
                bytes[index] = (millis ushr (8 * (TIMESTAMP_BYTES - 1 - index))).toByte()
            }
            bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte()
            bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
            val hex = bytes.joinToString(separator = "") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
            return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
                "${hex.substring(16, 20)}-${hex.substring(20)}"
        }

        private fun fnv1a(text: String): Long {
            var hash = FNV_OFFSET
            for (byte in text.encodeToByteArray()) {
                hash = (hash xor (byte.toLong() and 0xFF)) * FNV_PRIME
            }
            return hash
        }
    }
}

package it.matteopinna.myroutines.core.id

import kotlin.random.Random
import kotlin.time.Clock

private const val BYTE_BITS = 8
private const val FIRST_DASH = 8
private const val SECOND_DASH = 12
private const val THIRD_DASH = 16
private const val LAST_DASH = 20
private const val VERSION_BYTE = 6
private const val VARIANT_BYTE = 8
private const val LOW_NIBBLE = 0x0F
private const val VERSION_7 = 0x70
private const val LOW_SIX_BITS = 0x3F
private const val RFC_VARIANT = 0x80
private const val BYTE_MASK = 0xFFL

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
                bytes[index] = (millis ushr (BYTE_BITS * (TIMESTAMP_BYTES - 1 - index))).toByte()
            }
            bytes[VERSION_BYTE] = ((bytes[VERSION_BYTE].toInt() and LOW_NIBBLE) or VERSION_7).toByte()
            bytes[VARIANT_BYTE] = ((bytes[VARIANT_BYTE].toInt() and LOW_SIX_BITS) or RFC_VARIANT).toByte()
            val hex = bytes.joinToString(separator = "") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
            return listOf(0, FIRST_DASH, SECOND_DASH, THIRD_DASH, LAST_DASH, hex.length)
                .zipWithNext { from, to -> hex.substring(from, to) }
                .joinToString("-")
        }

        private fun fnv1a(text: String): Long {
            var hash = FNV_OFFSET
            for (byte in text.encodeToByteArray()) {
                hash = (hash xor (byte.toLong() and BYTE_MASK)) * FNV_PRIME
            }
            return hash
        }
    }
}

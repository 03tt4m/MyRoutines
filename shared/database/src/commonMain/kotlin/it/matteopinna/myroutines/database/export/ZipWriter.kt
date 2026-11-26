package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.crc32

/** Minimal ZIP (entries stored, not compressed): enough to bundle a few CSVs without platform code. */
internal object ZipWriter {
    // Fixed DOS date (2000-01-01) keeps the output reproducible; the real time is in the file name.
    private const val DOS_TIME = 0
    private const val DOS_DATE = 0x2821
    private const val UTF8_FLAG = 0x0800

    fun build(files: Map<String, ByteArray>): ByteArray {
        val out = ByteSink()
        val central = ByteSink()
        files.forEach { (name, data) ->
            val nameBytes = name.encodeToByteArray()
            val crc = crc32(data)
            val offset = out.size
            out
                .int(0x04034b50)
                .short(20)
                .short(UTF8_FLAG)
                .short(0)
                .short(DOS_TIME)
                .short(DOS_DATE)
            out
                .int(crc)
                .int(data.size)
                .int(data.size)
                .short(nameBytes.size)
                .short(0)
            out.bytes(nameBytes).bytes(data)

            central
                .int(0x02014b50)
                .short(20)
                .short(20)
                .short(UTF8_FLAG)
                .short(0)
                .short(DOS_TIME)
                .short(DOS_DATE)
            central
                .int(crc)
                .int(data.size)
                .int(data.size)
                .short(nameBytes.size)
                .short(0)
                .short(0)
            central
                .short(0)
                .short(0)
                .int(0)
                .int(offset)
                .bytes(nameBytes)
        }
        val centralOffset = out.size
        out.bytes(central.toByteArray())
        out
            .int(0x06054b50)
            .short(0)
            .short(0)
            .short(files.size)
            .short(files.size)
        out.int(central.size).int(centralOffset).short(0)
        return out.toByteArray()
    }

    private class ByteSink {
        private val buffer = ArrayList<Byte>()
        val size: Int get() = buffer.size

        fun short(value: Int) = apply { repeat(2) { buffer += (value shr (8 * it)).toByte() } }

        fun int(value: Int) = apply { repeat(4) { buffer += (value shr (8 * it)).toByte() } }

        fun int(value: Long) = int(value.toInt())

        fun bytes(value: ByteArray) = apply { value.forEach { buffer += it } }

        fun toByteArray(): ByteArray = buffer.toByteArray()
    }
}

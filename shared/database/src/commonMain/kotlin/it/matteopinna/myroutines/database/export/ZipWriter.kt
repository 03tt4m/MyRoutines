package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.crc32

private const val LOCAL_HEADER_SIGNATURE = 0x04034b50
private const val CENTRAL_HEADER_SIGNATURE = 0x02014b50
private const val END_RECORD_SIGNATURE = 0x06054b50
private const val ZIP_VERSION = 20
private const val SHORT_BYTES = 2
private const val INT_BYTES = 4
private const val BITS_PER_BYTE = 8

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
                .int(LOCAL_HEADER_SIGNATURE)
                .short(ZIP_VERSION)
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
                .int(CENTRAL_HEADER_SIGNATURE)
                .short(ZIP_VERSION)
                .short(ZIP_VERSION)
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
            .int(END_RECORD_SIGNATURE)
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

        fun short(value: Int) = apply { repeat(SHORT_BYTES) { buffer += (value shr (BITS_PER_BYTE * it)).toByte() } }

        fun int(value: Int) = apply { repeat(INT_BYTES) { buffer += (value shr (BITS_PER_BYTE * it)).toByte() } }

        fun int(value: Long) = int(value.toInt())

        fun bytes(value: ByteArray) = apply { value.forEach { buffer += it } }

        fun toByteArray(): ByteArray = buffer.toByteArray()
    }
}

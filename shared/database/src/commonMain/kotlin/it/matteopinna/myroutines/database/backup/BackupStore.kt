package it.matteopinna.myroutines.database.backup

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A backup kept in the app's private folder. Name and metadata are the same thing (see [BackupFileName]). */
data class StoredBackup(
    val name: String,
    val reason: BackupReason,
    val createdAt: Long,
    val schemaVersion: Long,
    val sizeBytes: Long,
)

/** The app's own backup folder: automatic, pre-migration and pre-restore copies. */
interface BackupStore {
    fun list(): List<StoredBackup>

    fun read(name: String): ByteArray

    /**
     * Writes [bytes] under a new name: never on top of an existing file. The file becomes visible only
     * after [verify] accepts what was really written, so a crash or a full disk cannot leave a broken
     * backup in place of a good one. Returns false when [name] is already taken; throws when writing or
     * verification fails.
     */
    fun writeNew(name: String, bytes: ByteArray, verify: (ByteArray) -> Boolean): Boolean

    fun delete(name: String)
}

/** `myroutines-<reason>-<yyyyMMdd-HHmmss>-db<schema>.json`, time in UTC. */
internal object BackupFileName {
    private const val PREFIX = "myroutines-"
    private const val SUFFIX = ".json"
    private val pattern = Regex("""myroutines-([a-z-]+)-(\d{8})-(\d{6})(?:-\d+)?-db(\d+)\.json""")

    fun of(reason: BackupReason, createdAt: Long, schemaVersion: Long, attempt: Int = 1): String {
        val time = Instant.fromEpochMilliseconds(createdAt).toLocalDateTime(TimeZone.UTC)
        val stamp =
            time.year.pad(4) + time.month.number.pad(2) + time.day.pad(2) + "-" +
                time.hour.pad(2) + time.minute.pad(2) + time.second.pad(2)
        val collision = if (attempt > 1) "-$attempt" else ""
        return "$PREFIX${reason.slug}-$stamp$collision-db$schemaVersion$SUFFIX"
    }

    fun parse(name: String, sizeBytes: Long): StoredBackup? {
        val match = pattern.matchEntire(name) ?: return null
        val (slug, date, time, schema) = match.destructured
        val reason = BackupReason.entries.firstOrNull { it.slug == slug } ?: return null
        val createdAt =
            LocalDateTime(
                year = date.substring(0, 4).toInt(),
                month = date.substring(4, 6).toInt(),
                day = date.substring(6, 8).toInt(),
                hour = time.substring(0, 2).toInt(),
                minute = time.substring(2, 4).toInt(),
                second = time.substring(4, 6).toInt(),
            ).toInstant(TimeZone.UTC).toEpochMilliseconds()
        return StoredBackup(name, reason, createdAt, schema.toLong(), sizeBytes)
    }

    private val BackupReason.slug: String get() = name.lowercase().replace('_', '-')

    private fun Int.pad(length: Int): String = toString().padStart(length, '0')
}

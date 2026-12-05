package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.di.createDesktopDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupFilesTest : BackupServiceFixture() {
    @Test
    fun remindersQuietHoursAndNotificationHistorySurviveBackupAndRestore() =
        runTest {
            val service = service(this)
            database.reminderQueries.insert("r1", "TASK", "t1", "DUE", 1440, 540, 1, 1, 1)
            database.quietPeriodQueries.insert("q1", 1320, 420, 127, 1, 1, 1)
            database.notificationEntryQueries.insert(
                "n1",
                "REMINDER",
                "r1@5",
                "r1",
                "TASK",
                "t1",
                "Pagare la bolletta",
                "Scade oggi",
                5,
                6,
                0,
                1,
                6,
                6,
            )
            val bytes = (service.exportJson() as Outcome.Success).value
            driver.execute(null, "DELETE FROM reminder", 0)
            driver.execute(null, "DELETE FROM quiet_period", 0)
            driver.execute(null, "DELETE FROM notification_entry", 0)

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            val reminder = database.reminderQueries.selectById("r1").executeAsOne()
            assertEquals(540L, reminder.at_minute)
            assertEquals(1L, reminder.important)
            assertEquals(
                420L,
                database.quietPeriodQueries
                    .selectById("q1")
                    .executeAsOne()
                    .end_minute,
            )
            assertEquals(
                "Pagare la bolletta",
                database.notificationEntryQueries
                    .selectById("n1")
                    .executeAsOne()
                    .title,
            )
        }

    @Test
    fun backupFilesNeverOverwriteAndFailedVerificationLeavesNothing() =
        runTest {
            val service = service(this)
            val first = (service.saveToStore(BackupReason.MANUAL) as Outcome.Success).value
            val second = (service.saveToStore(BackupReason.MANUAL) as Outcome.Success).value
            assertNotEquals(first, second)
            assertEquals(2, store.list().size)

            val refused =
                runCatching { store.writeNew("myroutines-manual-20990101-000000-db1.json", byteArrayOf(1)) { false } }
            assertTrue(refused.isFailure)
            assertEquals(2, store.list().size)
            assertEquals(emptyList(), directory.listFiles().orEmpty().filter { it.name.endsWith(".part") })
        }

    @Test
    fun rotationKeepsTheNewestOfEachKindAndOneAutomaticCopyPerWeek() {
        val day = 24 * 60 * 60 * 1000L
        val start = 1_700_000_000_000
        repeat(30) { i ->
            store.writeNew(BackupFileName.of(BackupReason.AUTOMATIC, start + i * day, 9), byteArrayOf(0)) { true }
        }
        repeat(8) { i ->
            store.writeNew(BackupFileName.of(BackupReason.PRE_MIGRATION, start + i * day, 9), byteArrayOf(0)) { true }
        }

        AutomaticBackups.rotate(
            store,
            it.matteopinna.myroutines.core.logging
                .ConsoleLogger(it.matteopinna.myroutines.core.logging.LogLevel.ERROR),
        )

        val kept = store.list()
        assertEquals(5, kept.count { it.reason == BackupReason.PRE_MIGRATION })
        val automatic = kept.filter { it.reason == BackupReason.AUTOMATIC }.sortedByDescending { it.createdAt }
        assertTrue(automatic.size in 8..11, "kept ${automatic.size}")
        assertEquals(start + 29 * day, automatic.first().createdAt)
    }

    @Test
    fun migrationOfARealFileSavesTheOldDataFirst() {
        val file = java.io.File(directory, "old.db")
        val url = "jdbc:sqlite:${file.absolutePath}"
        JdbcSqliteDriver(url).apply {
            execute(
                null,
                "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
                0,
            )
            execute(null, "INSERT INTO app_setting VALUES ('appearance.theme_mode', 'DARK', 1)", 0)
            execute(null, "PRAGMA user_version = 1", 0)
            close()
        }

        val migrated = createDesktopDriver(url, FileBackupStore(java.io.File(directory, "bk")), clock)
        migrated.close()

        val saved = FileBackupStore(java.io.File(directory, "bk")).list().single()
        assertEquals(BackupReason.PRE_MIGRATION, saved.reason)
        assertEquals(1L, saved.schemaVersion)
    }

    @Test
    fun restoresATaskFromABackupOfSchema33() =
        runTest {
            val service = service(this)
            val old = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            old.execute(
                null,
                "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
                0,
            )
            MyRoutinesDatabase.Schema.migrate(old, oldVersion = 1, newVersion = 33)
            val schema = SqliteTables(old).schemaObjects()
            val columns = listOf("id", "title", "state", "estimate_minutes", "created_at", "updated_at")
            val backup =
                BackupSnapshot(
                    schemaVersion = 33,
                    createdAt = 1,
                    reason = BackupReason.MANUAL,
                    schema = schema,
                    tables =
                        listOf(
                            TableData(
                                "task",
                                columns,
                                listOf(listOf("t1", "Tesi", "TODO", 45L, 1L, 1L).map(::primitive)),
                            ),
                        ),
                )

            val preview = (service.inspect(BackupCodec.encode(backup)) as BackupInspection.Ready).preview
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            val row = database.taskQueries.selectById("t1").executeAsOne()
            assertEquals("Tesi", row.title)
            assertEquals(45, row.estimate_minutes)
            assertEquals(null, row.start_date)
            assertEquals(0, row.opportunistic)
        }
}

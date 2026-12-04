package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.di.createDesktopDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BackupServiceTest {
    private val directory = Files.createTempDirectory("backups").toFile()
    private val clock = FakeClock(1_700_000_000_000)
    private val driver: SqlDriver = createDesktopDriver(JdbcSqliteDriver.IN_MEMORY)
    private val database = MyRoutinesDatabase(driver)
    private val store = FileBackupStore(directory)

    private fun service(scope: TestScope): BackupService {
        val dispatcher = StandardTestDispatcher(scope.testScheduler)
        return BackupService(
            database = database,
            driver = driver,
            store = store,
            scratchDrivers = { JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) },
            deviceIdentity = DeviceIdentity(database, UuidV7Generator(clock), clock),
            dispatchers = AppDispatchers(dispatcher, dispatcher, dispatcher),
            clock = clock,
        )
    }

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun seed() {
        database.inboxItemQueries.insert("i1", "Comprare il latte; \"intero\"", "QUICK_CAPTURE", 1, 1)
        database.inboxItemQueries.insert("i2", "Chiamare Anna", "QUICK_CAPTURE", 2, 2)
        database.appSettingQueries.upsert("appearance.theme_mode", "DARK", 1)
    }

    private fun inboxTexts(): List<String> =
        database.inboxItemQueries
            .selectOpen()
            .executeAsList()
            .map { it.raw_text }
            .sorted()

    @Test
    fun exportThenRestoreBringsBackEveryRow() =
        runTest {
            seed()
            val service = service(this)
            val bytes = (service.exportJson() as Outcome.Success).value

            database.inboxItemQueries.insert("i3", "Aggiunta dopo il backup", "QUICK_CAPTURE", 3, 3)
            database.appSettingQueries.upsert("appearance.theme_mode", "LIGHT", 3)

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertEquals(
                3L,
                preview.totalRows -
                    preview.tables.filter { it.table != "inbox_item" && it.table != "app_setting" }.sumOf { it.rows },
            )
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            assertEquals(listOf("Chiamare Anna", "Comprare il latte; \"intero\""), inboxTexts())
            assertEquals("DARK", database.appSettingQueries.selectValue("appearance.theme_mode").executeAsOne())
        }

    @Test
    fun restoreSavesCurrentDataFirstAndFlagsFullResync() =
        runTest {
            seed()
            val service = service(this)
            val preview =
                (
                    service.inspect(
                        (service.exportJson() as Outcome.Success).value,
                    ) as BackupInspection.Ready
                ).preview
            database.inboxItemQueries.insert("i3", "Solo nello stato attuale", "QUICK_CAPTURE", 3, 3)

            service.restore(preview)

            val saved = store.list().single { it.reason == BackupReason.PRE_RESTORE }
            val savedPreview = (service.inspect(store.read(saved.name)) as BackupInspection.Ready).preview
            assertTrue(savedPreview.tables.any { it.table == "inbox_item" && it.rows == 3L })
            assertEquals("true", database.appSettingQueries.selectValue(BackupService.KEY_FULL_RESYNC).executeAsOne())
        }

    @Test
    fun rejectsFilesThatAreNotIntactBackups() =
        runTest {
            seed()
            val service = service(this)
            val good = (service.exportJson() as Outcome.Success).value

            assertEquals(RejectReason.NOT_A_BACKUP, rejection(service.inspect("ciao".encodeToByteArray())))
            assertEquals(
                RejectReason.NOT_A_BACKUP,
                rejection(
                    service.inspect(
                        "{\"format\":\"altro\",\"schemaVersion\":1,\"createdAt\":1,\"reason\":\"MANUAL\",\"schema\":[],\"tables\":[]}"
                            .encodeToByteArray(),
                    ),
                ),
            )
            assertEquals(
                RejectReason.DAMAGED,
                rejection(
                    service.inspect(
                        good.decodeToString().replace("Chiamare Anna", "Chiamare Bruno").encodeToByteArray(),
                    ),
                ),
            )
            assertEquals(RejectReason.DAMAGED, rejection(service.inspect(good.copyOf(good.size / 2))))
        }

    @Test
    fun rejectsBackupsFromNewerSchemaOrNewerFormat() =
        runTest {
            val service = service(this)
            val snapshot = service.snapshot(BackupReason.MANUAL)

            val newerSchema = BackupCodec.encode(snapshot.copy(schemaVersion = snapshot.schemaVersion + 1))
            val newerFormat = BackupCodec.encode(snapshot.copy(formatVersion = BackupSnapshot.FORMAT_VERSION + 1))

            assertEquals(RejectReason.NEWER_APP, rejection(service.inspect(newerSchema)))
            assertEquals(RejectReason.NEWER_APP, rejection(service.inspect(newerFormat)))
        }

    @Test
    fun rejectsRowsWithMissingParentsAndLeavesDataUntouched() =
        runTest {
            seed()
            val service = service(this)
            val snapshot = service.snapshot(BackupReason.MANUAL)
            val orphan =
                TableData(
                    name = "checklist_item",
                    columns =
                        listOf(
                            "id",
                            "task_id",
                            "title",
                            "done",
                            "required",
                            "position",
                            "created_at",
                            "updated_at",
                            "deleted_at",
                            "version",
                        ),
                    rows =
                        listOf(
                            listOf("c1", "missing-task", "Voce", 0L, 1L, 0L, 1L, 1L, null, 1L).map(::primitive),
                        ),
                )
            val broken = snapshot.copy(tables = snapshot.tables.filter { it.name != "checklist_item" } + orphan)

            val result = service.inspect(BackupCodec.encode(broken))

            assertEquals(RejectReason.INCONSISTENT, rejection(result))
            assertEquals(2, inboxTexts().size)
        }

    @Test
    fun upgradesBackupsMadeWithAnOlderSchema() =
        runTest {
            seed()
            val service = service(this)
            val current = service.snapshot(BackupReason.MANUAL)
            // What 0.1.0-alpha.1 produced: schema version 1 with only the app_setting table.
            val old =
                BackupSnapshot(
                    schemaVersion = 1,
                    createdAt = 1,
                    reason = BackupReason.MANUAL,
                    schema =
                        listOf(
                            SchemaObject(
                                "table",
                                "app_setting",
                                "CREATE TABLE app_setting (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL)",
                            ),
                        ),
                    tables =
                        listOf(
                            TableData(
                                "app_setting",
                                listOf("key", "value", "updated_at"),
                                listOf(listOf("appearance.amoled", "true", 5L).map(::primitive)),
                            ),
                        ),
                )

            val preview = (service.inspect(BackupCodec.encode(old)) as BackupInspection.Ready).preview
            assertEquals(1L, preview.schemaVersion)
            assertEquals(
                current.tables.map { it.name }.toSet(),
                preview.snapshot.tables
                    .map { it.name }
                    .toSet(),
            )

            assertIs<Outcome.Success<Unit>>(service.restore(preview))
            assertEquals("true", database.appSettingQueries.selectValue("appearance.amoled").executeAsOne())
            assertEquals(emptyList(), inboxTexts())
        }

    @Test
    fun anyFutureTableIsCoveredWithoutCodeChanges() =
        runTest {
            val service = service(this)
            driver.execute(
                null,
                "CREATE TABLE future_thing (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, weight REAL, cover BLOB)",
                0,
            )
            driver.execute(null, "INSERT INTO future_thing VALUES ('g1', 'Maratona', 0.5, x'00FF10')", 0)
            val bytes = (service.exportJson() as Outcome.Success).value
            driver.execute(null, "DELETE FROM future_thing", 0)

            // The new table exists in the rehearsal, so the restore refills it.
            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            service.restore(preview)

            val row =
                driver
                    .executeQuery(null, "SELECT title, weight, hex(cover) FROM future_thing", { c ->
                        c.next()
                        app.cash.sqldelight.db.QueryResult
                            .Value(Triple(c.getString(0), c.getDouble(1), c.getString(2)))
                    }, 0)
                    .value
            assertEquals(Triple("Maratona", 0.5, "0010FF".let { "00FF10" }), row)
        }

    @Test
    fun goalsAndMilestonesSurviveBackupAndRestore() =
        runTest {
            val service = service(this)
            driver.execute(
                null,
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, " +
                    "created_at, updated_at) " +
                    "VALUES ('g1', 'Maratona', 'TIME', '2026-01-01', 100.5, 100.5, 1, 1)",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO goal_milestone(id, goal_id, title, threshold, created_at, updated_at) " +
                    "VALUES ('m1', 'g1', 'Meta', 50.0, 1, 1)",
                0,
            )
            val bytes = (service.exportJson() as Outcome.Success).value
            driver.execute(null, "DELETE FROM goal_milestone", 0)
            driver.execute(null, "DELETE FROM goal", 0)

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertTrue(preview.tables.any { it.table == "goal" && it.rows == 1L })
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            assertEquals(
                1,
                database.goalQueries
                    .selectAll()
                    .executeAsList()
                    .size,
            )
            assertEquals(
                "Meta",
                database.goalMilestoneQueries
                    .selectById("m1")
                    .executeAsOne()
                    .title,
            )
        }

    @Test
    fun repeatingTasksAndDependenciesSurviveBackupAndRestore() =
        runTest {
            val service = service(this)
            database.taskRecurrenceQueries.insert(
                "s1",
                "WEEKLY",
                2,
                5,
                "SCHEDULE",
                "2026-11-23",
                "2026-12-07",
                null,
                null,
                1,
                0,
                "SKIP",
                90,
                1,
                1,
                "",
            )
            listOf("t1" to "s1", "t2" to null).forEach { (id, series) ->
                database.taskQueries.insertOccurrence(
                    id,
                    null,
                    "Attività $id",
                    "",
                    "TODO",
                    0,
                    0,
                    "2026-11-23",
                    0,
                    null,
                    null,
                    0,
                    null,
                    1,
                    1,
                    null,
                    null,
                    "TARGET",
                    series,
                    series?.let { "2026-11-23" },
                )
            }
            database.taskDependencyQueries.insert("d1", "t2", "t1", "STRICT", "AND", 1, 1)
            val bytes = (service.exportJson() as Outcome.Success).value
            // Children first: the restore must cope with any order of the foreign keys.
            driver.execute(null, "DELETE FROM task_dependency", 0)
            driver.execute(null, "DELETE FROM task", 0)
            driver.execute(null, "DELETE FROM task_recurrence", 0)

            val preview = (service.inspect(bytes) as BackupInspection.Ready).preview
            assertTrue(preview.tables.any { it.table == "task_recurrence" && it.rows == 1L })
            assertIs<Outcome.Success<Unit>>(service.restore(preview))

            val series = database.taskRecurrenceQueries.selectById("s1").executeAsOne()
            assertEquals("SKIP", series.missed)
            assertEquals(90L, series.keep_days)
            assertEquals(
                "s1",
                database.taskQueries
                    .selectById("t1")
                    .executeAsOne()
                    .recurrence_id,
            )
            assertEquals(
                "t1",
                database.taskDependencyQueries
                    .selectPrerequisites("t2")
                    .executeAsOne()
                    .other_id,
            )
        }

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

    private fun rejection(result: BackupInspection): RejectReason = assertIs<BackupInspection.Rejected>(result).reason

    private fun primitive(value: Any?) =
        when (value) {
            null -> kotlinx.serialization.json.JsonNull
            is Long -> kotlinx.serialization.json.JsonPrimitive(value)
            else -> kotlinx.serialization.json.JsonPrimitive(value.toString())
        }

    private class FakeClock(
        private var millis: Long,
    ) : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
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

package it.matteopinna.myroutines.database.backup

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupServiceTest : BackupServiceFixture() {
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
            // Text that is not UTF-8: saved as UTF-16 by an editor, or a picture (E-A4-1).
            val utf16 = good.decodeToString().toByteArray(Charsets.UTF_16)
            assertEquals(RejectReason.NOT_A_BACKUP, rejection(service.inspect(utf16)))
            val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0xFF.toByte(), 0xC3.toByte())
            assertEquals(RejectReason.NOT_A_BACKUP, rejection(service.inspect(png)))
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
}

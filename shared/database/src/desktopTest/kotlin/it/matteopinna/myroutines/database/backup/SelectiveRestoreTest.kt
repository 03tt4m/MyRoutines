package it.matteopinna.myroutines.database.backup

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SelectiveRestoreTest : BackupServiceFixture() {
    private fun selective(scope: TestScope, backups: BackupService): SelectiveRestore {
        val dispatcher = StandardTestDispatcher(scope.testScheduler)
        val identity = DeviceIdentity(database, UuidV7Generator(clock), clock)
        return SelectiveRestore(
            database,
            driver,
            SyncOutbox(database, identity, clock),
            clock,
            AppDispatchers(dispatcher, dispatcher, dispatcher),
            backups,
        ) { SharedSettings(emptySet()) }
    }

    private suspend fun BackupService.preview(): BackupPreview =
        (inspect((exportJson() as Outcome.Success).value) as BackupInspection.Ready).preview

    private fun execute(sql: String) {
        driver.execute(null, sql, 0)
    }

    @Test
    fun bringsBackMissingAndChangedItemsOfTheChosenAreaOnly() =
        runTest {
            seed()
            val backups = service(this)
            val preview = backups.preview()
            execute("DELETE FROM inbox_item WHERE id = 'i1'")
            execute("UPDATE inbox_item SET raw_text = 'Cambiata' WHERE id = 'i2'")
            database.inboxItemQueries.insert("i3", "Nuova", "QUICK_CAPTURE", 3, 3)

            val result = selective(this, backups).restore(preview, setOf(RestoreArea.INBOX))

            assertEquals(Outcome.Success(2), result)
            assertEquals(listOf("Chiamare Anna", "Comprare il latte; \"intero\"", "Nuova"), inboxTexts())
            assertEquals(2L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun aSecondRecoveryChangesNothing() =
        runTest {
            seed()
            val backups = service(this)
            val preview = backups.preview()
            execute("DELETE FROM inbox_item")
            val selective = selective(this, backups)
            selective.restore(preview, setOf(RestoreArea.INBOX))

            assertEquals(Outcome.Success(0), selective.restore(preview, setOf(RestoreArea.INBOX)))
        }

    @Test
    fun itemsDeletedForGoodStayDeleted() =
        runTest {
            seed()
            val backups = service(this)
            val preview = backups.preview()
            execute("DELETE FROM inbox_item WHERE id = 'i1'")
            database.purgedRowQueries.insert("inbox_item/i1", "inbox_item", "i1", 5, 5)

            selective(this, backups).restore(preview, setOf(RestoreArea.INBOX))

            assertEquals(listOf("Chiamare Anna"), inboxTexts())
        }

    @Test
    fun bringsTheParentsAChosenItemNeeds() =
        runTest {
            execute(
                "INSERT INTO task(id, title, state, created_at, updated_at) VALUES ('t1', 'Madre', 'TODO', 1, 1)",
            )
            execute(
                "INSERT INTO activity_entry(id, task_id, title, source, started_at, ended_at, duration_ms, " +
                    "outcome, device_id, created_at, updated_at) " +
                    "VALUES ('a1', 't1', 'Lavoro', 'MANUAL', 1, 2, 1, 'COMPLETED', 'd', 1, 1)",
            )
            val backups = service(this)
            val preview = backups.preview()
            execute("DELETE FROM activity_entry")
            execute("DELETE FROM task")

            assertEquals(Outcome.Success(2), selective(this, backups).restore(preview, setOf(RestoreArea.TIME)))
        }
}

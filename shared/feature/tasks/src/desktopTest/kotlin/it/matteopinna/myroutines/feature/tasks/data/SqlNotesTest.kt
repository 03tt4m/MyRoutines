package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/** Ideas, notes, links and references kept from the Inbox (ADR 0024). */
class SqlNotesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)
    private val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)
    private val notes = SqlNoteRepository(database, outbox, ids, Clock.System, dispatchers)

    private suspend fun capture(text: String) = assertIs<Outcome.Success<InboxItem>>(inbox.capture(text)).value.id

    @Test
    fun keepingACaptureMovesItFromTheInboxToTheNotesAndQueuesBoth() =
        runTest {
            val id = capture("Idea: un orto sul balcone")
            val before = database.syncOutboxQueries.countPending().executeAsOne()

            val noteId = assertIs<Outcome.Success<String>>(inbox.convertToNote(id, NoteKind.IDEA)).value

            assertTrue(inbox.observeOpen().first().isEmpty())
            val note = notes.observeAll().first().single()
            assertEquals(noteId, note.id)
            assertEquals("un orto sul balcone", note.title)
            val row = database.inboxItemQueries.selectById(id).executeAsOne()
            assertEquals("IDEA", row.converted_type)
            assertEquals(noteId, row.converted_id)
            assertTrue(database.syncOutboxQueries.countPending().executeAsOne() >= before + 2)
        }

    @Test
    fun aCaptureAlreadyKeptCannotBeKeptTwice() =
        runTest {
            val id = capture("https://example.com")
            assertIs<Outcome.Success<String>>(inbox.convertToNote(id, NoteKind.LINK))

            assertIs<Outcome.Failure>(inbox.convertToNote(id, NoteKind.LINK))
            assertEquals(1, notes.observeAll().first().size)
        }

    @Test
    fun undoingPutsTheCaptureBackAndDeletingIsReversible() =
        runTest {
            val id = capture("nota: il codice è 1234")
            val noteId = assertIs<Outcome.Success<String>>(inbox.convertToNote(id, NoteKind.NOTE)).value

            notes.delete(noteId)
            inbox.reopen(id)
            assertEquals(1, inbox.observeOpen().first().size)
            assertTrue(notes.observeAll().first().isEmpty())

            notes.restore(noteId)
            assertNotNull(notes.observeAll().first().singleOrNull())
        }

    @Test
    fun editingChangesKindTitleAndAddress() =
        runTest {
            val id = capture("Guida https://example.com")
            val noteId = assertIs<Outcome.Success<String>>(inbox.convertToNote(id, NoteKind.LINK)).value

            notes.update(
                notes.observeAll().first().single().copy(
                    kind = NoteKind.REFERENCE,
                    title = " Guida buona ",
                    url = "https://example.org",
                ),
            )

            val edited = notes.observeAll().first().single()
            assertEquals(noteId, edited.id)
            assertEquals(NoteKind.REFERENCE, edited.kind)
            assertEquals("Guida buona", edited.title)
            assertEquals("https://example.org", edited.url)
        }

    @Test
    fun aNoteWrittenInAppuntiIsKeptAndQueued() =
        runTest {
            val before = database.syncOutboxQueries.countPending().executeAsOne()

            val id = assertIs<Outcome.Success<String>>(notes.create(NoteKind.IDEA, " Orto ", "sul balcone", "")).value

            val note = notes.observeAll().first().single()
            assertEquals(id, note.id)
            assertEquals("Orto", note.title)
            assertTrue(database.syncOutboxQueries.countPending().executeAsOne() > before)
        }
}

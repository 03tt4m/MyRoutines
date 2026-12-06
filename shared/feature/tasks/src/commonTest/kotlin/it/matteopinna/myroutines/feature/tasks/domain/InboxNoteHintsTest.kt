package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Notes and the extra local suggestions of the Inbox (ADR 0024). */
class InboxNoteHintsTest {
    private val today = LocalDate(2026, 12, 4)
    private val categories = listOf(Label("c1", "Studio", 0))
    private val tags = listOf(Label("g1", "Urgenze", 0), Label("g2", "Casa", 0))

    private fun hint(text: String) = InboxHints.suggest(text, emptyList(), today, categories, tags)

    @Test
    fun anAddressIsALinkAndAWordAtTheStartNamesTheKind() {
        assertEquals(NoteKind.LINK, hint("guarda https://example.com/guida.")?.note)
        assertEquals(NoteKind.IDEA, hint("Idea: un orto sul balcone")?.note)
        assertEquals(NoteKind.NOTE, hint("nota - il codice è 1234")?.note)
        assertEquals(NoteKind.REFERENCE, hint("Rif. contratto affitto")?.note)
        assertNull(hint("idea geniale per il weekend"))
    }

    @Test
    fun priorityMinutesPlaceCategoryAndTagsAreRead() {
        val found = hint("Ripassare lo studio urgente per 45 minuti a casa #urgenze")!!

        assertEquals(Priority.HIGH, found.priority)
        assertEquals(45, found.estimateMinutes)
        assertEquals(WorkContext.HOME, found.context)
        assertEquals("c1", found.categoryId)
        assertEquals(setOf("g1"), found.tagIds)
        assertNull(found.note)
    }

    @Test
    fun hoursAndHalfHoursBecomeMinutes() {
        assertEquals(120, hint("Leggere per 2 ore")?.estimateMinutes)
        assertEquals(60, hint("Correre per un'ora")?.estimateMinutes)
        assertEquals(30, hint("Chiamare per mezz'ora")?.estimateMinutes)
        assertEquals(Priority.LOW, hint("Sistemare il cassetto quando puoi")?.priority)
        assertNull(hint("Comprare il pane"))
    }

    @Test
    fun aTagThatDoesNotExistProposesNothing() {
        assertNull(hint("Chiamare Luca #inventato"))
    }

    @Test
    fun linksAndNotesGetTitleBodyAndAddress() {
        val link = NoteContent.from(NoteKind.LINK, "Guida utile https://example.com/a?b=1.")
        assertEquals(NoteContent("Guida utile", "", "https://example.com/a?b=1"), link)
        assertEquals("https://example.com", NoteContent.from(NoteKind.LINK, "https://example.com").title)

        val idea = NoteContent.from(NoteKind.IDEA, "Idea: un orto sul balcone\nconviene a sud\nchiedere al padrone")
        assertEquals(NoteContent("un orto sul balcone", "conviene a sud\nchiedere al padrone", ""), idea)
    }
}

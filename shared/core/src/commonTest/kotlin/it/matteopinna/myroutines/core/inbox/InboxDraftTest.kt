package it.matteopinna.myroutines.core.inbox

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class InboxDraftTest {
    @Test
    fun firstLineIsTheTitleAndTheRestAreTheNotes() {
        val draft = InboxDraft.of("a", ConversionType.PROJECT, "  Tesi  \r\nprimo capitolo\nsecondo\n\n")
        assertEquals("Tesi", draft.title)
        assertEquals("primo capitolo\nsecondo", draft.notes)
    }

    @Test
    fun oneLineAndEmptyTextHaveNoNotes() {
        assertEquals("", InboxDraft.of("a", ConversionType.GOAL, "Correre").notes)
        assertEquals("", InboxDraft.of("a", ConversionType.GOAL, "   ").title)
    }

    @Test
    fun twoConversionsOfTheSameCaptureAreDifferent() {
        assertNotEquals(
            InboxDraft.of("a", ConversionType.EVENT, "x").requestId,
            InboxDraft.of("a", ConversionType.EVENT, "x").requestId,
        )
    }

    @Test
    fun savedValuesRestoreTheSameDraft() {
        val full =
            InboxDraft
                .of("a", ConversionType.EVENT, "Cena | con Anna\nportare il dolce")
                .copy(date = LocalDate(2026, 12, 31), time = LocalTime(23, 59), projectId = "p")
        val bare = InboxDraft.of("b", ConversionType.ROUTINE, "Stretching")
        assertEquals(full, InboxDraft.fromSaved(full.toSaved()))
        assertEquals(bare, InboxDraft.fromSaved(bare.toSaved()))
    }

    @Test
    fun unreadableSavedValuesGiveNoDraft() {
        val good = InboxDraft.of("a", ConversionType.EVENT, "x").toSaved()
        assertNull(InboxDraft.fromSaved(emptyList()))
        assertNull(InboxDraft.fromSaved(good.toMutableList().apply { this[1] = "NOTE" }))
        assertNull(InboxDraft.fromSaved(good.toMutableList().apply { this[4] = "ieri" }))
    }
}

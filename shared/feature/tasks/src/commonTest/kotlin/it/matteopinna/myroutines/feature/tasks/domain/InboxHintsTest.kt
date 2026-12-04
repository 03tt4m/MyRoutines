package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.inbox.ConversionType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InboxHintsTest {
    /** A Friday. */
    private val today = LocalDate(2026, 12, 4)

    private val projects =
        listOf(
            Project(id = "t", name = "Tesi"),
            Project(id = "tm", name = "Tesi magistrale"),
            Project(id = "c", name = "Casa (nuova)"),
            Project(id = "old", name = "Trasloco", state = ProjectState.ARCHIVED),
            Project(id = "blank", name = "  "),
        )

    private fun suggest(text: String, on: LocalDate = today) = InboxHints.suggest(text, projects, on)

    private fun date(text: String, on: LocalDate = today) = suggest(text, on)?.date

    @Test
    fun relativeDays() {
        assertEquals(today, date("Chiamare Anna oggi"))
        assertEquals(LocalDate(2026, 12, 5), date("DOMANI spesa"))
        assertEquals(LocalDate(2026, 12, 6), date("spesa dopodomani."))
    }

    @Test
    fun weekdaysMeanTheNextOneAndNeverToday() {
        assertEquals(LocalDate(2026, 12, 7), date("lunedì palestra"))
        assertEquals(LocalDate(2026, 12, 11), date("venerdi esame"))
        assertEquals(LocalDate(2026, 12, 6), date("pranzo Domenica"))
    }

    @Test
    fun daysAndWeeksAhead() {
        assertEquals(LocalDate(2026, 12, 7), date("consegna tra 3 giorni"))
        assertEquals(LocalDate(2026, 12, 18), date("tra 2 settimane dentista"))
        assertEquals(LocalDate(2026, 12, 5), date("tra 1 giorno"))
        assertEquals(LocalDate(2027, 12, 4), date("tra 365 giorni"))
        assertNull(suggest("tra 0 giorni"))
        assertNull(suggest("tra 366 giorni"))
        assertNull(suggest("tra 9999999 giorni"))
    }

    @Test
    fun numericDates() {
        assertEquals(LocalDate(2026, 12, 15), date("esame 15/12"))
        assertEquals(LocalDate(2027, 12, 15), date("esame 15/12/2027"))
        assertEquals(today, date("oggi cioè 4/12"))
        assertEquals(LocalDate(2027, 12, 3), date("3/12 anniversario"))
        assertEquals(LocalDate(2027, 1, 1), date("domani", LocalDate(2026, 12, 31)))
        assertEquals(LocalDate(2027, 1, 2), date("2/1 saldi", LocalDate(2026, 12, 31)))
        assertEquals(LocalDate(2028, 2, 29), date("29/02", LocalDate(2027, 3, 1)))
    }

    @Test
    fun unreadableDatesAreIgnored() {
        assertNull(suggest("31/02 impossibile"))
        assertNull(suggest("riunione 15/13"))
        assertNull(suggest("voce 15/12/27"))
        assertNull(suggest("versione 1/2/3/4"))
        assertEquals(LocalDate(2026, 12, 5), date("31/02 oppure domani"))
    }

    @Test
    fun theFirstDayInTheTextWins() {
        assertEquals(LocalDate(2026, 12, 20), date("il 20/12, non domani"))
    }

    @Test
    fun aDayWithATimeIsAnEvent() {
        val hint = suggest("domani alle 15 dentista")
        assertEquals(InboxHint(ConversionType.EVENT, LocalDate(2026, 12, 5), LocalTime(15, 0), null), hint)
        assertEquals(LocalTime(15, 30), suggest("oggi alle 15:30")?.time)
        assertEquals(LocalTime(9, 45), suggest("sabato Alle 9.45.")?.time)
        assertEquals(LocalTime(0, 0), suggest("oggi alle 0")?.time)
        assertEquals(LocalTime(23, 59), suggest("oggi alle 23:59")?.time)
    }

    @Test
    fun anImpossibleTimeLeavesATask() {
        listOf("oggi alle 25", "oggi alle 24:00", "oggi alle 10:75", "oggi alle 15.5", "oggi dalle 15").forEach {
            assertEquals(InboxHint(null, today, null, null), suggest(it), it)
        }
    }

    @Test
    fun aTimeAloneProposesNothing() {
        assertNull(suggest("chiamare alle 15"))
    }

    @Test
    fun nothingRecognised() {
        assertNull(suggest(""))
        assertNull(suggest("comprare il latte"))
        assertNull(suggest("domanier oggigiorno lunedìx"))
    }

    @Test
    fun openProjectsAreFoundByWholeNameAndTheLongestWins() {
        assertEquals("t", suggest("rileggere la tesi")?.projectId)
        assertEquals("tm", suggest("indice Tesi Magistrale")?.projectId)
        assertEquals("c", suggest("misure Casa (nuova)")?.projectId)
        assertNull(suggest("ipotesi da verificare"))
        assertNull(suggest("scatole per il trasloco"))
    }

    @Test
    fun projectDayAndTimeTogether() {
        assertEquals(
            InboxHint(ConversionType.EVENT, LocalDate(2026, 12, 7), LocalTime(11, 0), "t"),
            suggest("Ricevimento tesi\nlunedì alle 11"),
        )
    }
}

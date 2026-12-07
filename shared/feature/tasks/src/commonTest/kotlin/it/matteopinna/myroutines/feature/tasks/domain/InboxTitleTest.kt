package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class InboxTitleTest {
    private val today = LocalDate(2026, 3, 10)

    private fun clean(text: String, tags: Set<String> = emptySet()): String {
        val hint = InboxHints.suggest(text, emptyList(), today)!!
        return InboxTitle.clean(text, hint, tags)
    }

    @Test
    fun detailsLeaveTheTitle() {
        assertEquals("Chiamare Marco", clean("Chiamare Marco domani urgente al telefono"))
        assertEquals("Ripassare analisi", clean("Ripassare analisi per 2 ore entro venerdì"))
        assertEquals("Dentista", clean("Dentista il 12/04 alle 15:30"))
        assertEquals("Spesa #latte", clean("Spesa #latte #casa domani", setOf("Casa")))
    }

    @Test
    fun adjectivesAndAnEmptyRestStay() {
        assertEquals("Documento importante", clean("Documento importante domani"))
        assertEquals("domani", clean("domani"))
    }
}

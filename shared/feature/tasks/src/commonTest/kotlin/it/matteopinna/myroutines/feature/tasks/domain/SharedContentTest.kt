package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedContentTest {
    @Test
    fun `body alone is kept as is, trimmed`() {
        assertEquals("https://example.org/a", sharedCaptureText(null, "  https://example.org/a \n"))
    }

    @Test
    fun `subject goes before a link`() {
        assertEquals("Articolo\nhttps://example.org", sharedCaptureText("Articolo", "https://example.org"))
    }

    @Test
    fun `subject already inside the body is not repeated`() {
        assertEquals("Articolo: https://example.org", sharedCaptureText("Articolo", "Articolo: https://example.org"))
    }

    @Test
    fun `subject alone is used when the body is empty`() {
        assertEquals("Promemoria", sharedCaptureText("Promemoria", " "))
    }

    @Test
    fun `nothing to save returns null`() {
        assertNull(sharedCaptureText(null, null))
        assertNull(sharedCaptureText(" ", "\n"))
    }

    @Test
    fun `very long text is cut`() {
        assertEquals(2000, sharedCaptureText(null, "a".repeat(5000))?.length)
    }
}

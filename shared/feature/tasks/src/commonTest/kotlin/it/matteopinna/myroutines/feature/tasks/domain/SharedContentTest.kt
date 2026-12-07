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

    @Test
    fun aTextFileBecomesItsNameAndItsText() {
        assertEquals("spesa.txt\nlatte\nuova", sharedFileCapture("spesa.txt", "latte\nuova".encodeToByteArray()))
        assertEquals("ciao", sharedFileCapture(null, "\uFEFFciao".encodeToByteArray()))
    }

    @Test
    fun anEmptyOrBinaryFileIsNotCaptured() {
        assertNull(sharedFileCapture("vuoto.txt", ByteArray(0)))
        assertNull(sharedFileCapture("spazi.txt", "   \n ".encodeToByteArray()))
        assertNull(sharedFileCapture("foto.jpg", byteArrayOf(-1, -40, -1, -32)))
        assertNull(sharedFileCapture("zeri.bin", ByteArray(16)))
    }

    @Test
    fun aLongFileCutInsideACharacterKeepsWhatCameBefore() {
        // Two bytes per letter after one single-byte one: the last letter read is cut in half.
        val bytes = ("a" + "\u00e8".repeat(SHARED_FILE_BYTES)).encodeToByteArray().copyOf(SHARED_FILE_BYTES)
        val capture = sharedFileCapture(null, bytes)!!
        assertEquals(2000, capture.length)
        assertEquals('a', capture.first())
    }
}

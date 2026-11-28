package it.matteopinna.myroutines.app.settings.diagnostics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class DiagnosticReportTest {
    private val at = Instant.parse("2026-11-29T10:15:00Z")

    @Test
    fun theReportCarriesVersionsZoneAndLog() {
        val text = DiagnosticReport.build("0.1.0-alpha.3", 29, "Europe/Rome", at, "I/Sync: ok\n")
        assertTrue("Versione app: 0.1.0-alpha.3" in text)
        assertTrue("Versione database: 29" in text)
        assertTrue("Fuso orario: Europe/Rome" in text)
        assertTrue(text.endsWith("I/Sync: ok\n"))
    }

    @Test
    fun anEmptyLogSaysSoAndTheFileIsNamedByDay() {
        assertTrue("(vuoto)" in DiagnosticReport.build("1", 1, "UTC", at, ""))
        assertEquals("myroutines-diagnostica-2026-11-29.txt", DiagnosticReport.fileName(at))
    }
}

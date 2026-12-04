package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsIndexTest {
    private val entries =
        listOf(
            SettingsEntry("theme", SettingsSection.APPEARANCE, "Tema", "Aspetto colore scuro"),
            SettingsEntry("amoled", SettingsSection.APPEARANCE, "Nero pieno (AMOLED)", "Aspetto", advanced = true),
            SettingsEntry("backup", SettingsSection.BACKUP, "Backup e esportazione", "copia ripristino"),
        )

    private fun ids(query: String, advanced: Boolean = false) =
        filterEntries(entries, query, advanced).map { it.id }

    @Test
    fun blankQueryHidesAdvancedUnlessRequested() {
        assertEquals(listOf("theme", "backup"), ids(""))
        assertEquals(listOf("theme", "amoled", "backup"), ids("  ", advanced = true))
    }

    @Test
    fun searchReachesAdvancedEntries() {
        assertEquals(listOf("amoled"), ids("amoled"))
    }

    @Test
    fun matchingIgnoresCaseAndAccents() {
        assertEquals(listOf("theme"), ids("COLORE"))
        assertEquals(listOf("backup"), ids("esportazióne"))
    }

    @Test
    fun everyWordMustMatch() {
        assertEquals(listOf("theme"), ids("tema scuro"))
        assertEquals(emptyList(), ids("tema ripristino"))
    }
}

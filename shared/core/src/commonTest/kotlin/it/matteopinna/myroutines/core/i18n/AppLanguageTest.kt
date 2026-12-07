package it.matteopinna.myroutines.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class AppLanguageTest {
    @Test
    fun unknownOrMissingLanguagesFallBackToItalian() {
        assertEquals(AppLanguage.ITALIAN, AppLanguage.of(null))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.of(""))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.of("fr-FR"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.of("es-419"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.of("EN"))
    }
}

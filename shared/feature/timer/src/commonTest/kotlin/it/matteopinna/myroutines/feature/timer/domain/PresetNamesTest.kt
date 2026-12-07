package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.i18n.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class PresetNamesTest {
    private val study = TimerPreset.BUILT_IN.first()

    @Test
    fun aShippedNameFollowsTheLanguage() {
        assertEquals("Studio", study.nameIn(AppLanguage.ITALIAN))
        assertEquals("Study", study.nameIn(AppLanguage.ENGLISH))
    }

    @Test
    fun aRenamedOrOwnPresetKeepsItsName() {
        assertEquals("Esami", study.copy(name = "Esami").nameIn(AppLanguage.ENGLISH))
        assertEquals("Studio", study.copy(id = "mine").nameIn(AppLanguage.ENGLISH))
    }
}

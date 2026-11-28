package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.sync.calendar.CopySettings
import kotlin.test.Test
import kotlin.test.assertTrue

class SettingKeysTest {
    @Test
    fun conflictConfirmationPreferenceIsShared() {
        assertTrue(SettingKeys.shared.any { it.key == ConflictConfirmationSettings.KEY })
    }

    @Test
    fun googleCopyRulesAreShared() {
        assertTrue(CopySettings.keys.all { key -> SettingKeys.shared.any { it.key == key } })
    }
}

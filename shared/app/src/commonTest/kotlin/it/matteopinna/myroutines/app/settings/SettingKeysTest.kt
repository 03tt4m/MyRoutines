package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import kotlin.test.Test
import kotlin.test.assertTrue

class SettingKeysTest {
    @Test
    fun conflictConfirmationPreferenceIsShared() {
        assertTrue(SettingKeys.shared.any { it.key == ConflictConfirmationSettings.KEY })
    }
}

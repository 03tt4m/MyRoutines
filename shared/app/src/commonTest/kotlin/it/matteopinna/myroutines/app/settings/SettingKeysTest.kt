package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.core.storage.SharedSettings
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.sync.calendar.CopySettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingKeysTest {
    @Test
    fun conflictConfirmationPreferenceIsShared() {
        assertTrue(SettingKeys.shared.any { it.key == ConflictConfirmationSettings.KEY })
    }

    private val shared =
        SharedSettings(
            SettingKeys.shared.map { it.key }.toSet(),
            SettingKeys.sharedPrefixes,
            SettingKeys.deviceOnly,
        )

    @Test
    fun preferencesWrittenByTheFeaturesAreShared() {
        listOf(
            "appearance.accent",
            "planner.rest",
            "planner.rest.MONDAY",
            "planner.hours.2026-12-11",
            "planner.blocked.EVERY_DAY",
            "planner.weights",
            "calendar.color.7.label",
            "calendar.default_calendar",
            "reminders.snooze_minutes",
            "tasks.list.grouping",
            "timer.show_summary",
        ).forEach { assertTrue(it in shared, it) }
    }

    @Test
    fun whatBelongsToTheMachineStaysOnIt() {
        listOf(
            "lock.enabled",
            "lock.delay_minutes",
            "windows.close_behavior",
            "sync.wifi_only",
            "sync.shared_settings_set",
            "timer.sound_volume",
            "appearance.language",
            "calendar.view",
            "calendar.hidden",
            "planner.leave_reminder",
            "google_calendar.account",
            "google_tasks.connected",
            "drive.backup.connected",
            "reminders.enabled",
            "reminders.last_check",
            "planner.last_propose_date",
        ).forEach { assertFalse(it in shared, it) }
    }

    @Test
    fun everyKeyDeclaredForTheDeviceStaysOnIt() {
        SettingKeys.all.filter { it.scope == SettingScope.DEVICE }.forEach { assertFalse(it.key in shared, it.key) }
    }

    @Test
    fun googleCopyRulesAreShared() {
        assertTrue(CopySettings.keys.all { key -> SettingKeys.shared.any { it.key == key } })
    }
}

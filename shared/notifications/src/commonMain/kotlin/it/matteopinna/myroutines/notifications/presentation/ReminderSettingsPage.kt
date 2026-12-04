package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.settings_group_reminders
import it.matteopinna.myroutines.notifications.resources.settings_reminders
import it.matteopinna.myroutines.notifications.resources.settings_reminders_keywords
import org.jetbrains.compose.resources.stringResource

/** Reminders, sounds and quiet hours. */
internal class ReminderSettingsPage : SettingsPage {
    override val section = SettingsSection.REMINDERS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_reminders),
            stringResource(Res.string.settings_group_reminders),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "reminders",
                stringResource(Res.string.settings_reminders),
                stringResource(Res.string.settings_reminders_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        NotificationSettingsSection()
    }
}

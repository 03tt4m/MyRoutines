package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.settings_calendar
import it.matteopinna.myroutines.sync.resources.settings_calendar_keywords
import it.matteopinna.myroutines.sync.resources.settings_group_calendar
import org.jetbrains.compose.resources.stringResource

/** Google Calendar connection. */
internal class GoogleCalendarSettingsPage : SettingsPage {
    override val section = SettingsSection.CALENDAR
    override val position = 1

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_calendar),
            stringResource(Res.string.settings_group_calendar),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "calendar",
                stringResource(Res.string.settings_calendar),
                stringResource(Res.string.settings_calendar_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        CalendarSection()
    }
}

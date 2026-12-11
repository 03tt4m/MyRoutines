package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_keywords
import it.matteopinna.myroutines.feature.calendar.resources.calendar_labels_title
import it.matteopinna.myroutines.feature.calendar.resources.default_calendar_keywords
import it.matteopinna.myroutines.feature.calendar.resources.default_calendar_title
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_keywords
import it.matteopinna.myroutines.feature.calendar.resources.google_colors_title
import it.matteopinna.myroutines.feature.calendar.resources.settings_group_planner
import it.matteopinna.myroutines.feature.calendar.resources.settings_planner
import it.matteopinna.myroutines.feature.calendar.resources.settings_planner_keywords
import org.jetbrains.compose.resources.stringResource

/** Morning plan, score style and weights. */
internal class PlannerSettingsPage : SettingsPage {
    override val section = SettingsSection.PLANNER

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_planner),
            stringResource(Res.string.settings_group_planner),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "planner",
                stringResource(Res.string.settings_planner),
                stringResource(Res.string.settings_planner_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        PlannerSettingsSection()
    }
}

/** Conflict confirmation, shown above the Google Calendar connection, whose page names the category. */
internal class ConflictConfirmationSettingsPage : SettingsPage {
    override val section = SettingsSection.CALENDAR

    @Composable
    override fun header(): SettingsHeader? = null

    @Composable
    override fun items(): List<SettingsItem> = emptyList()

    @Composable
    override fun Content(visibleIds: Set<String>) {
        ConflictConfirmationSettingsSection()
    }
}

/** Where new events go, then the colours of the Google calendars: their labels and the classic ones. */
internal class CalendarLabelsSettingsPage : SettingsPage {
    override val section = SettingsSection.CALENDAR
    override val position = 2

    @Composable
    override fun header(): SettingsHeader? = null

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "default-calendar",
                stringResource(Res.string.default_calendar_title),
                stringResource(Res.string.default_calendar_keywords),
            ),
            SettingsItem(
                "google-labels",
                stringResource(Res.string.calendar_labels_title),
                stringResource(Res.string.calendar_labels_keywords),
            ),
            SettingsItem(
                "google-colors",
                stringResource(Res.string.google_colors_title),
                stringResource(Res.string.google_colors_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        if ("default-calendar" in visibleIds) DefaultCalendarSection()
        SettingsHeading(stringResource(Res.string.calendar_labels_title))
        if ("google-labels" in visibleIds) CalendarColorsSection()
        if ("google-colors" in visibleIds) ClassicColors()
    }
}

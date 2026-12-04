package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.feature.calendar.resources.Res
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

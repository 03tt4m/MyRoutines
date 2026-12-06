package it.matteopinna.myroutines.automation.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_keywords
import it.matteopinna.myroutines.automation.resources.automation_title
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import org.jetbrains.compose.resources.stringResource

/** The rules, in the reminders category after the reminders themselves (it gives no header of its own). */
internal class AutomationSettingsPage : SettingsPage {
    override val section = SettingsSection.REMINDERS
    override val position = 1

    @Composable
    override fun header() = null

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "automations",
                stringResource(Res.string.automation_title),
                stringResource(Res.string.automation_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        if ("automations" in visibleIds) AutomationSettingsSection()
    }
}

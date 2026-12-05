package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.settings_group_tasks
import it.matteopinna.myroutines.sync.resources.settings_tasks
import it.matteopinna.myroutines.sync.resources.settings_tasks_keywords
import org.jetbrains.compose.resources.stringResource

/** Google Tasks connection (ADR 0016). */
internal class TasksSettingsPage : SettingsPage {
    override val section = SettingsSection.GOOGLE_TASKS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_tasks),
            stringResource(Res.string.settings_group_tasks),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "google_tasks",
                stringResource(Res.string.settings_tasks),
                stringResource(Res.string.settings_tasks_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        TasksSection()
    }
}

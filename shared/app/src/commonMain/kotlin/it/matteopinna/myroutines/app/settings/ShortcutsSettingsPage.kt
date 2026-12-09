package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.platform.HomeShortcuts
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_group_shortcuts
import it.matteopinna.myroutines.app.resources.settings_shortcuts
import it.matteopinna.myroutines.app.resources.settings_shortcuts_keywords
import it.matteopinna.myroutines.app.resources.settings_shortcuts_new
import it.matteopinna.myroutines.app.resources.settings_shortcuts_text
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Without [shortcuts] (on Windows) the page has no items, so the hub does not show it. */
internal class ShortcutsSettingsPage(
    private val shortcuts: HomeShortcuts?,
) : SettingsPage {
    override val section = SettingsSection.SHORTCUTS

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_shortcuts),
            stringResource(Res.string.settings_group_shortcuts),
        )

    @Composable
    override fun items(): List<SettingsItem> =
        if (shortcuts == null) {
            emptyList()
        } else {
            listOf(
                SettingsItem(
                    "home_shortcuts",
                    stringResource(Res.string.settings_shortcuts_new),
                    stringResource(Res.string.settings_shortcuts_keywords),
                ),
            )
        }

    @Composable
    override fun Content(visibleIds: Set<String>) {
        if (shortcuts == null) return
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
            Text(
                stringResource(Res.string.settings_shortcuts_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = shortcuts::create) { Text(stringResource(Res.string.settings_shortcuts_new)) }
        }
    }
}

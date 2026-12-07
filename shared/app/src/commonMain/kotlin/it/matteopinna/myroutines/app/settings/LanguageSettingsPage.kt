package it.matteopinna.myroutines.app.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_language
import it.matteopinna.myroutines.app.resources.settings_language_keywords
import it.matteopinna.myroutines.app.resources.settings_language_restart
import it.matteopinna.myroutines.app.resources.settings_language_system
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.i18n.LanguageSwitcher
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import org.jetbrains.compose.resources.stringResource

val LocalLanguageSwitcher = staticCompositionLocalOf<LanguageSwitcher?> { null }

/** The language of this device, shown under the appearance settings. */
internal class LanguageSettingsPage(
    private val switcher: LanguageSwitcher?,
) : SettingsPage {
    override val section = SettingsSection.APPEARANCE
    override val position = 1

    @Composable
    override fun header() = null

    @Composable
    override fun items(): List<SettingsItem> =
        if (switcher == null) {
            emptyList()
        } else {
            listOf(
                SettingsItem(
                    "language",
                    stringResource(Res.string.settings_language),
                    stringResource(Res.string.settings_language_keywords),
                ),
            )
        }

    @Composable
    override fun Content(visibleIds: Set<String>) {
        if (switcher == null || "language" !in visibleIds) return
        var chosen by remember { mutableStateOf(switcher.chosen()) }
        val system = stringResource(Res.string.settings_language_system)
        SectionCard {
            ChoiceRow(
                title = stringResource(Res.string.settings_language),
                options = listOf<AppLanguage?>(null) + AppLanguage.entries,
                selected = chosen,
                label = { it?.displayName ?: system },
                onSelected = {
                    chosen = it
                    switcher.choose(it)
                },
            )
            if (switcher.needsRestart) {
                Text(
                    stringResource(Res.string.settings_language_restart),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

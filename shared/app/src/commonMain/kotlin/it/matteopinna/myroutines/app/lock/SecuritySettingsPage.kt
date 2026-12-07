package it.matteopinna.myroutines.app.lock

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.lock_setting
import it.matteopinna.myroutines.app.resources.settings_group_security
import it.matteopinna.myroutines.app.resources.settings_security
import it.matteopinna.myroutines.app.resources.settings_security_keywords
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import org.jetbrains.compose.resources.stringResource

/** Without an authenticator the page has no items, so the hub does not show it. */
internal class SecuritySettingsPage(
    private val available: Boolean,
) : SettingsPage {
    override val section = SettingsSection.SECURITY

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_security),
            stringResource(Res.string.settings_group_security),
        )

    @Composable
    override fun items(): List<SettingsItem> =
        if (available) {
            listOf(
                SettingsItem(
                    "app_lock",
                    stringResource(Res.string.lock_setting),
                    stringResource(Res.string.settings_security_keywords),
                ),
            )
        } else {
            emptyList()
        }

    @Composable
    override fun Content(visibleIds: Set<String>) = AppLockSection()
}

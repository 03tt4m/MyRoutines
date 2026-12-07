package it.matteopinna.myroutines.app.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_group_privacy
import it.matteopinna.myroutines.app.resources.settings_privacy
import it.matteopinna.myroutines.app.resources.settings_privacy_keywords
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** The Privacy Center (spec §19): one place that says what is kept and leads to where it is handled. */
internal class PrivacySettingsPage : SettingsPage {
    override val section = SettingsSection.PRIVACY

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_privacy),
            stringResource(Res.string.settings_group_privacy),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "privacy_center",
                stringResource(Res.string.settings_privacy),
                stringResource(Res.string.settings_privacy_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap)) {
            LocalDataCard()
            ServicesCard()
            StoredContentCard()
            ActionsCard()
            RetentionCard()
            ResetCard()
        }
    }
}

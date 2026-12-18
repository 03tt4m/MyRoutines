package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.features.FeaturesSection
import it.matteopinna.myroutines.app.lock.LocalDeviceAuthenticator
import it.matteopinna.myroutines.app.lock.SecuritySettingsPage
import it.matteopinna.myroutines.app.platform.LocalDevicePermissions
import it.matteopinna.myroutines.app.platform.LocalHomeShortcuts
import it.matteopinna.myroutines.app.privacy.PrivacySettingsPage
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_title
import it.matteopinna.myroutines.app.resources.diagnostics_title
import it.matteopinna.myroutines.app.resources.settings_about
import it.matteopinna.myroutines.app.resources.settings_backup_keywords
import it.matteopinna.myroutines.app.resources.settings_diagnostics_keywords
import it.matteopinna.myroutines.app.resources.settings_features
import it.matteopinna.myroutines.app.resources.settings_features_keywords
import it.matteopinna.myroutines.app.resources.settings_group_about
import it.matteopinna.myroutines.app.resources.settings_group_backup
import it.matteopinna.myroutines.app.resources.settings_group_diagnostics
import it.matteopinna.myroutines.app.resources.settings_group_features
import it.matteopinna.myroutines.app.resources.settings_group_sync
import it.matteopinna.myroutines.app.resources.settings_group_trash
import it.matteopinna.myroutines.app.resources.settings_group_windows
import it.matteopinna.myroutines.app.resources.settings_sync
import it.matteopinna.myroutines.app.resources.settings_sync_keywords
import it.matteopinna.myroutines.app.resources.settings_trash_keywords
import it.matteopinna.myroutines.app.resources.settings_version
import it.matteopinna.myroutines.app.resources.settings_windows
import it.matteopinna.myroutines.app.resources.settings_windows_keywords
import it.matteopinna.myroutines.app.resources.trash_title
import it.matteopinna.myroutines.app.resources.tray_menu
import it.matteopinna.myroutines.app.resources.where_group
import it.matteopinna.myroutines.app.resources.where_keywords
import it.matteopinna.myroutines.app.resources.where_title
import it.matteopinna.myroutines.app.resources.windows_close
import it.matteopinna.myroutines.app.resources.windows_mini
import it.matteopinna.myroutines.app.resources.windows_shortcuts
import it.matteopinna.myroutines.app.resources.windows_startup
import it.matteopinna.myroutines.app.settings.backup.BackupSection
import it.matteopinna.myroutines.app.settings.backup.TableLabels
import it.matteopinna.myroutines.app.settings.diagnostics.DiagnosticsSection
import it.matteopinna.myroutines.app.settings.trash.TrashSection
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsSection
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.presentation.SyncSection
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The pages only the app can offer: they join several modules or belong to the app itself. */
@Composable
internal fun appSettingsPages(appInfo: AppInfo, settings: AppSettings, actions: SettingsActions): List<SettingsPage> {
    val windows = LocalWindowsIntegration.current
    return listOf(
        SingleItemSettingsPage(
            SettingsSection.SYNC,
            "sync",
            Res.string.settings_sync,
            Res.string.settings_group_sync,
            Res.string.settings_sync_keywords,
        ) { SyncSection(tableLabel = TableLabels::of) },
        SingleItemSettingsPage(
            SettingsSection.WHERE_THINGS_GO,
            "where_things_go",
            Res.string.where_title,
            Res.string.where_group,
            Res.string.where_keywords,
        ) { WhereThingsGoSection() },
        AppearanceSettingsPage(settings, actions),
        LanguageSettingsPage(LocalLanguageSwitcher.current),
        HomeSettingsPage(settings, actions),
        SingleItemSettingsPage(
            SettingsSection.FEATURES,
            "features",
            Res.string.settings_features,
            Res.string.settings_group_features,
            Res.string.settings_features_keywords,
        ) { FeaturesSection() },
        WindowsSettingsPage(windows),
        ShortcutsSettingsPage(LocalHomeShortcuts.current),
        SecuritySettingsPage(LocalDeviceAuthenticator.current != null),
        PermissionsSettingsPage(LocalDevicePermissions.current),
        PrivacySettingsPage(),
        TimerSoundSettingsPage(),
        SingleItemSettingsPage(
            SettingsSection.BACKUP,
            "backup",
            Res.string.backup_title,
            Res.string.settings_group_backup,
            Res.string.settings_backup_keywords,
        ) { BackupSection() },
        SingleItemSettingsPage(
            SettingsSection.TRASH,
            "trash",
            Res.string.trash_title,
            Res.string.settings_group_trash,
            Res.string.settings_trash_keywords,
        ) { TrashSection() },
        SingleItemSettingsPage(
            SettingsSection.DIAGNOSTICS,
            "diagnostics",
            Res.string.diagnostics_title,
            Res.string.settings_group_diagnostics,
            Res.string.settings_diagnostics_keywords,
        ) { DiagnosticsSection(appInfo.versionName) },
        AboutSettingsPage(appInfo),
    )
}

/** A category with one searchable row, titled like the category itself. */
private class SingleItemSettingsPage(
    override val section: SettingsSection,
    private val id: String,
    private val title: StringResource,
    private val description: StringResource,
    private val keywords: StringResource,
    private val content: @Composable () -> Unit,
) : SettingsPage {
    @Composable
    override fun header() = SettingsHeader(stringResource(title), stringResource(description))

    @Composable
    override fun items() = listOf(SettingsItem(id, stringResource(title), stringResource(keywords)))

    @Composable
    override fun Content(visibleIds: Set<String>) = content()
}

package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.backup_title
import it.matteopinna.myroutines.app.resources.destination_planner
import it.matteopinna.myroutines.app.resources.destination_today
import it.matteopinna.myroutines.app.resources.diagnostics_title
import it.matteopinna.myroutines.app.resources.settings_about
import it.matteopinna.myroutines.app.resources.settings_accent
import it.matteopinna.myroutines.app.resources.settings_accessibility_keywords
import it.matteopinna.myroutines.app.resources.settings_advanced_hint
import it.matteopinna.myroutines.app.resources.settings_advanced_show
import it.matteopinna.myroutines.app.resources.settings_amoled
import it.matteopinna.myroutines.app.resources.settings_amoled_hint
import it.matteopinna.myroutines.app.resources.settings_appearance
import it.matteopinna.myroutines.app.resources.settings_appearance_keywords
import it.matteopinna.myroutines.app.resources.settings_back
import it.matteopinna.myroutines.app.resources.settings_backup_keywords
import it.matteopinna.myroutines.app.resources.settings_calendar
import it.matteopinna.myroutines.app.resources.settings_calendar_keywords
import it.matteopinna.myroutines.app.resources.settings_change
import it.matteopinna.myroutines.app.resources.settings_clear_search
import it.matteopinna.myroutines.app.resources.settings_density
import it.matteopinna.myroutines.app.resources.settings_density_comfortable
import it.matteopinna.myroutines.app.resources.settings_density_compact
import it.matteopinna.myroutines.app.resources.settings_density_hint
import it.matteopinna.myroutines.app.resources.settings_density_standard
import it.matteopinna.myroutines.app.resources.settings_diagnostics_keywords
import it.matteopinna.myroutines.app.resources.settings_group_about
import it.matteopinna.myroutines.app.resources.settings_group_appearance
import it.matteopinna.myroutines.app.resources.settings_group_backup
import it.matteopinna.myroutines.app.resources.settings_group_calendar
import it.matteopinna.myroutines.app.resources.settings_group_diagnostics
import it.matteopinna.myroutines.app.resources.settings_group_home
import it.matteopinna.myroutines.app.resources.settings_group_labels
import it.matteopinna.myroutines.app.resources.settings_group_planner
import it.matteopinna.myroutines.app.resources.settings_group_reminders
import it.matteopinna.myroutines.app.resources.settings_group_sync
import it.matteopinna.myroutines.app.resources.settings_group_tasks
import it.matteopinna.myroutines.app.resources.settings_group_templates
import it.matteopinna.myroutines.app.resources.settings_group_trash
import it.matteopinna.myroutines.app.resources.settings_group_windows
import it.matteopinna.myroutines.app.resources.settings_home
import it.matteopinna.myroutines.app.resources.settings_home_keywords
import it.matteopinna.myroutines.app.resources.settings_labels
import it.matteopinna.myroutines.app.resources.settings_labels_keywords
import it.matteopinna.myroutines.app.resources.settings_light_from
import it.matteopinna.myroutines.app.resources.settings_light_to
import it.matteopinna.myroutines.app.resources.settings_move_down
import it.matteopinna.myroutines.app.resources.settings_move_up
import it.matteopinna.myroutines.app.resources.settings_no_results
import it.matteopinna.myroutines.app.resources.settings_overdue
import it.matteopinna.myroutines.app.resources.settings_overdue_keywords
import it.matteopinna.myroutines.app.resources.settings_planner
import it.matteopinna.myroutines.app.resources.settings_planner_keywords
import it.matteopinna.myroutines.app.resources.settings_reduced_motion
import it.matteopinna.myroutines.app.resources.settings_reduced_motion_hint
import it.matteopinna.myroutines.app.resources.settings_reminders
import it.matteopinna.myroutines.app.resources.settings_reminders_keywords
import it.matteopinna.myroutines.app.resources.settings_reset
import it.matteopinna.myroutines.app.resources.settings_scope_device
import it.matteopinna.myroutines.app.resources.settings_scope_shared
import it.matteopinna.myroutines.app.resources.settings_search
import it.matteopinna.myroutines.app.resources.settings_start_page
import it.matteopinna.myroutines.app.resources.settings_sync
import it.matteopinna.myroutines.app.resources.settings_sync_keywords
import it.matteopinna.myroutines.app.resources.settings_templates
import it.matteopinna.myroutines.app.resources.settings_templates_keywords
import it.matteopinna.myroutines.app.resources.settings_theme
import it.matteopinna.myroutines.app.resources.settings_theme_dark
import it.matteopinna.myroutines.app.resources.settings_theme_light
import it.matteopinna.myroutines.app.resources.settings_theme_scheduled
import it.matteopinna.myroutines.app.resources.settings_theme_system
import it.matteopinna.myroutines.app.resources.settings_today_sections
import it.matteopinna.myroutines.app.resources.settings_today_sections_hint
import it.matteopinna.myroutines.app.resources.settings_trash_keywords
import it.matteopinna.myroutines.app.resources.settings_version
import it.matteopinna.myroutines.app.resources.settings_windows
import it.matteopinna.myroutines.app.resources.settings_windows_keywords
import it.matteopinna.myroutines.app.resources.today_section_agenda
import it.matteopinna.myroutines.app.resources.today_section_events
import it.matteopinna.myroutines.app.resources.today_section_goals
import it.matteopinna.myroutines.app.resources.today_section_inbox
import it.matteopinna.myroutines.app.resources.today_section_routines
import it.matteopinna.myroutines.app.resources.trash_title
import it.matteopinna.myroutines.app.resources.windows_close
import it.matteopinna.myroutines.app.resources.windows_mini
import it.matteopinna.myroutines.app.resources.windows_shortcuts
import it.matteopinna.myroutines.app.resources.windows_startup
import it.matteopinna.myroutines.app.settings.backup.BackupSection
import it.matteopinna.myroutines.app.settings.backup.TableLabels
import it.matteopinna.myroutines.app.settings.diagnostics.DiagnosticsSection
import it.matteopinna.myroutines.app.settings.trash.TrashSection
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsSection
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.designsystem.component.AccentPicker
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.Density
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import it.matteopinna.myroutines.feature.calendar.presentation.settings.ConflictConfirmationSettingsSection
import it.matteopinna.myroutines.feature.calendar.presentation.settings.PlannerSettingsSection
import it.matteopinna.myroutines.feature.tasks.presentation.labels.LabelsManager
import it.matteopinna.myroutines.feature.tasks.presentation.settings.OverdueSettingsSection
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ParentCompletionSection
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplatesManager
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodaySection
import it.matteopinna.myroutines.notifications.presentation.NotificationSettingsSection
import it.matteopinna.myroutines.sync.presentation.CalendarSection
import it.matteopinna.myroutines.sync.presentation.SyncSection
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Settings hub: a short list of categories, each opening its own page; search looks across all of them. */
@Composable
internal fun SettingsHub(appInfo: AppInfo, settings: AppSettings, actions: SettingsActions) {
    val spacing = AppTheme.spacing
    var query by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val open = openName?.let { name -> SettingsSection.entries.firstOrNull { it.name == name } }

    val windows = LocalWindowsIntegration.current
    val entries = settingsEntries(windowsAvailable = windows != null)
    val searching = query.isNotBlank()

    Column(
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        if (open != null && !searching) {
            BackButton(onBack = { openName = null })
            SectionContent(
                section = open,
                visibleIds =
                    entries
                        .filter { it.section == open && (showAdvanced || !it.advanced) }
                        .map { it.id }
                        .toSet(),
                appInfo = appInfo,
                settings = settings,
                actions = actions,
            )
            return@Column
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.settings_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.settings_clear_search))
                    }
                }
            },
        )

        if (searching) {
            val visible = filterEntries(entries, query, showAdvanced)
            if (visible.isEmpty()) {
                Text(
                    stringResource(Res.string.settings_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.sectionGap),
                )
            }
            val visibleIds = visible.map { it.id }.toSet()
            SettingsSection.entries.forEach { section ->
                if (visible.none { it.section == section }) return@forEach
                SectionContent(section, visibleIds, appInfo, settings, actions)
            }
        } else {
            SettingsSection.entries.forEach { section ->
                val hasVisible = entries.any { it.section == section && (showAdvanced || !it.advanced) }
                if (hasVisible) {
                    CategoryCard(
                        title = stringResource(section.title()),
                        description = stringResource(section.description()),
                        onClick = { openName = section.name },
                    )
                }
            }
            SwitchRow(
                title = stringResource(Res.string.settings_advanced_show),
                hint = stringResource(Res.string.settings_advanced_hint),
                checked = showAdvanced,
                onChange = { showAdvanced = it },
                modifier = Modifier.padding(top = spacing.sectionGap, bottom = spacing.sectionGap),
            )
        }
    }
}

/** The rows of one category. [visibleIds] keeps only the entries the search (or the advanced toggle) allows. */
@Composable
private fun SectionContent(
    section: SettingsSection,
    visibleIds: Set<String>,
    appInfo: AppInfo,
    settings: AppSettings,
    actions: SettingsActions,
) {
    val spacing = AppTheme.spacing
    val windows = LocalWindowsIntegration.current
    when (section) {
        SettingsSection.SYNC -> {
            SyncSection(tableLabel = TableLabels::of)
        }

        SettingsSection.CALENDAR -> {
            ConflictConfirmationSettingsSection()
            CalendarSection()
        }

        SettingsSection.APPEARANCE -> {
            SectionTitle(Res.string.settings_appearance, SettingScope.DEVICE)
            SettingsCard {
                if ("theme" in
                    visibleIds
                ) {
                    ThemeModeRow(settings.appearance.themeMode, actions::onThemeModeSelected)
                    if (settings.appearance.themeMode == ThemeMode.SCHEDULED) {
                        ScheduledTimeRows(
                            lightFrom = settings.appearance.lightFrom,
                            lightTo = settings.appearance.lightTo,
                            onLightFrom = actions::onLightFromSelected,
                            onLightTo = actions::onLightToSelected,
                        )
                    }
                }
                if ("density" in visibleIds) DensityRow(settings.appearance.density, actions::onDensitySelected)
                if ("accent" in visibleIds) {
                    val style = AppTheme.platformStyle
                    AccentPicker(
                        title = stringResource(Res.string.settings_accent),
                        choices = Accent.choices(style),
                        selected = settings.appearance.accent ?: Accent.default(style),
                        onSelected = actions::onAccentSelected,
                    )
                }
                if ("amoled" in visibleIds) {
                    SwitchRow(
                        title = stringResource(Res.string.settings_amoled),
                        hint = stringResource(Res.string.settings_amoled_hint),
                        checked = settings.appearance.amoled,
                        onChange = actions::onAmoledChanged,
                    )
                }
                if ("reduced_motion" in visibleIds) {
                    SwitchRow(
                        title = stringResource(Res.string.settings_reduced_motion),
                        hint = stringResource(Res.string.settings_reduced_motion_hint),
                        checked = settings.appearance.reducedMotion,
                        onChange = actions::onReducedMotionChanged,
                    )
                }
                ResetButton(actions::onAppearanceReset)
            }
        }

        SettingsSection.HOME -> {
            SectionTitle(Res.string.settings_home, SettingScope.SHARED)
            SettingsCard {
                if ("start_page" in
                    visibleIds
                ) {
                    StartPageRow(settings.home.startPage, actions::onStartPageSelected)
                }
                if ("today_sections" in
                    visibleIds
                ) {
                    TodaySectionsEditor(settings.home.today, actions::onTodayLayoutChanged)
                }
                ResetButton(actions::onHomeReset)
            }
        }

        SettingsSection.WINDOWS -> {
            if (windows != null) {
                SectionTitle(Res.string.settings_windows, SettingScope.DEVICE)
                WindowsSection(
                    integration = windows,
                    showShortcuts = "windows_shortcuts" in visibleIds,
                    showStartup = "windows_startup" in visibleIds,
                    showClose = "windows_close" in visibleIds,
                    showMini = "windows_mini" in visibleIds,
                )
            }
        }

        SettingsSection.TASKS -> {
            OverdueSettingsSection()
            ParentCompletionSection()
        }

        SettingsSection.PLANNER -> {
            PlannerSettingsSection()
        }

        SettingsSection.REMINDERS -> {
            NotificationSettingsSection()
        }

        SettingsSection.LABELS -> {
            LabelsManager()
        }

        SettingsSection.TEMPLATES -> {
            TemplatesManager()
        }

        SettingsSection.BACKUP -> {
            BackupSection()
        }

        SettingsSection.TRASH -> {
            TrashSection()
        }

        SettingsSection.DIAGNOSTICS -> {
            DiagnosticsSection(appInfo.versionName)
        }

        SettingsSection.ABOUT -> {
            Text(
                text = stringResource(Res.string.settings_version, appInfo.versionName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = spacing.sectionGap),
            )
        }
    }
}

@Composable
private fun CategoryCard(title: String, description: String, onClick: () -> Unit) {
    val spacing = AppTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.settings_back))
    }
}

private fun SettingsSection.title(): StringResource =
    when (this) {
        SettingsSection.SYNC -> Res.string.settings_sync
        SettingsSection.CALENDAR -> Res.string.settings_calendar
        SettingsSection.APPEARANCE -> Res.string.settings_appearance
        SettingsSection.HOME -> Res.string.settings_home
        SettingsSection.TASKS -> Res.string.settings_overdue
        SettingsSection.PLANNER -> Res.string.settings_planner
        SettingsSection.REMINDERS -> Res.string.settings_reminders
        SettingsSection.WINDOWS -> Res.string.settings_windows
        SettingsSection.LABELS -> Res.string.settings_labels
        SettingsSection.TEMPLATES -> Res.string.settings_templates
        SettingsSection.BACKUP -> Res.string.backup_title
        SettingsSection.TRASH -> Res.string.trash_title
        SettingsSection.DIAGNOSTICS -> Res.string.diagnostics_title
        SettingsSection.ABOUT -> Res.string.settings_about
    }

private fun SettingsSection.description(): StringResource =
    when (this) {
        SettingsSection.SYNC -> Res.string.settings_group_sync
        SettingsSection.CALENDAR -> Res.string.settings_group_calendar
        SettingsSection.APPEARANCE -> Res.string.settings_group_appearance
        SettingsSection.HOME -> Res.string.settings_group_home
        SettingsSection.TASKS -> Res.string.settings_group_tasks
        SettingsSection.PLANNER -> Res.string.settings_group_planner
        SettingsSection.REMINDERS -> Res.string.settings_group_reminders
        SettingsSection.WINDOWS -> Res.string.settings_group_windows
        SettingsSection.LABELS -> Res.string.settings_group_labels
        SettingsSection.TEMPLATES -> Res.string.settings_group_templates
        SettingsSection.BACKUP -> Res.string.settings_group_backup
        SettingsSection.TRASH -> Res.string.settings_group_trash
        SettingsSection.DIAGNOSTICS -> Res.string.settings_group_diagnostics
        SettingsSection.ABOUT -> Res.string.settings_group_about
    }

/** All items of the hub with their search text. Titles come from the same strings the rows show. */
@Composable
private fun settingsEntries(windowsAvailable: Boolean): List<SettingsEntry> {
    val appearance = stringResource(Res.string.settings_appearance)
    val appearanceKeywords = stringResource(Res.string.settings_appearance_keywords)
    val theme = stringResource(Res.string.settings_theme)
    val density = stringResource(Res.string.settings_density)
    val accent = stringResource(Res.string.settings_accent)
    val amoled = stringResource(Res.string.settings_amoled)
    val reducedMotion = stringResource(Res.string.settings_reduced_motion)
    val accessibilityKeywords = stringResource(Res.string.settings_accessibility_keywords)
    val home = stringResource(Res.string.settings_home)
    val homeKeywords = stringResource(Res.string.settings_home_keywords)
    val startPage = stringResource(Res.string.settings_start_page)
    val sections = stringResource(Res.string.settings_today_sections)
    val windowsKeywords = stringResource(Res.string.settings_windows_keywords)
    val windowsTitle = stringResource(Res.string.settings_windows)
    val windowsShortcuts = stringResource(Res.string.windows_shortcuts)
    val windowsStartup = stringResource(Res.string.windows_startup)
    val windowsClose = stringResource(Res.string.windows_close)
    val windowsMini = stringResource(Res.string.windows_mini)
    val labels = stringResource(Res.string.settings_labels)
    val labelsKeywords = stringResource(Res.string.settings_labels_keywords)
    val templates = stringResource(Res.string.settings_templates)
    val templatesKeywords = stringResource(Res.string.settings_templates_keywords)
    val overdue = stringResource(Res.string.settings_overdue)
    val overdueKeywords = stringResource(Res.string.settings_overdue_keywords)
    val planner = stringResource(Res.string.settings_planner)
    val plannerKeywords = stringResource(Res.string.settings_planner_keywords)
    val reminders = stringResource(Res.string.settings_reminders)
    val remindersKeywords = stringResource(Res.string.settings_reminders_keywords)
    val backup = stringResource(Res.string.backup_title)
    val backupKeywords = stringResource(Res.string.settings_backup_keywords)
    val trash = stringResource(Res.string.trash_title)
    val trashKeywords = stringResource(Res.string.settings_trash_keywords)
    val diagnostics = stringResource(Res.string.diagnostics_title)
    val diagnosticsKeywords = stringResource(Res.string.settings_diagnostics_keywords)
    val sync = stringResource(Res.string.settings_sync)
    val syncKeywords = stringResource(Res.string.settings_sync_keywords)
    val calendar = stringResource(Res.string.settings_calendar)
    val calendarKeywords = stringResource(Res.string.settings_calendar_keywords)
    return remember(
        sync,
        calendar,
        calendarKeywords,
        appearance,
        home,
        overdue,
        planner,
        reminders,
        labels,
        templates,
        backup,
        trash,
        diagnostics,
        windowsAvailable,
        windowsTitle,
    ) {
        val windowsEntries =
            if (windowsAvailable) {
                listOf(
                    SettingsEntry(
                        "windows_shortcuts",
                        SettingsSection.WINDOWS,
                        windowsShortcuts,
                        "$windowsTitle $windowsKeywords",
                    ),
                    SettingsEntry(
                        "windows_startup",
                        SettingsSection.WINDOWS,
                        windowsStartup,
                        "$windowsTitle $windowsKeywords",
                    ),
                    SettingsEntry(
                        "windows_close",
                        SettingsSection.WINDOWS,
                        windowsClose,
                        "$windowsTitle $windowsKeywords",
                    ),
                    SettingsEntry(
                        "windows_mini",
                        SettingsSection.WINDOWS,
                        windowsMini,
                        "$windowsTitle $windowsKeywords",
                        advanced = true,
                    ),
                )
            } else {
                emptyList()
            }
        listOf(
            SettingsEntry("sync", SettingsSection.SYNC, sync, syncKeywords),
            SettingsEntry("calendar", SettingsSection.CALENDAR, calendar, calendarKeywords),
            SettingsEntry("theme", SettingsSection.APPEARANCE, theme, "$appearance $appearanceKeywords"),
            SettingsEntry("density", SettingsSection.APPEARANCE, density, "$appearance $appearanceKeywords"),
            SettingsEntry("accent", SettingsSection.APPEARANCE, accent, "$appearance $appearanceKeywords"),
            SettingsEntry(
                "amoled",
                SettingsSection.APPEARANCE,
                amoled,
                "$appearance $appearanceKeywords",
            ),
            SettingsEntry(
                "reduced_motion",
                SettingsSection.APPEARANCE,
                reducedMotion,
                "$appearance $appearanceKeywords $accessibilityKeywords",
            ),
            SettingsEntry("start_page", SettingsSection.HOME, startPage, "$home $homeKeywords"),
            SettingsEntry("today_sections", SettingsSection.HOME, sections, "$home $homeKeywords", advanced = true),
            SettingsEntry("overdue", SettingsSection.TASKS, overdue, overdueKeywords),
            SettingsEntry("planner", SettingsSection.PLANNER, planner, plannerKeywords),
            SettingsEntry("reminders", SettingsSection.REMINDERS, reminders, remindersKeywords),
            SettingsEntry("labels", SettingsSection.LABELS, labels, labelsKeywords),
            SettingsEntry("templates", SettingsSection.TEMPLATES, templates, templatesKeywords),
            SettingsEntry("backup", SettingsSection.BACKUP, backup, backupKeywords),
            SettingsEntry("trash", SettingsSection.TRASH, trash, trashKeywords),
            SettingsEntry("diagnostics", SettingsSection.DIAGNOSTICS, diagnostics, diagnosticsKeywords),
            SettingsEntry("about", SettingsSection.ABOUT, "", ""),
        ) + windowsEntries
    }
}

@Composable
private fun SectionTitle(title: StringResource, scope: SettingScope) {
    val scopeLabel =
        when (scope) {
            SettingScope.DEVICE -> stringResource(Res.string.settings_scope_device)
            SettingScope.SHARED -> stringResource(Res.string.settings_scope_shared)
        }
    SectionHeader(text = stringResource(title) + " · " + scopeLabel)
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val spacing = AppTheme.spacing
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        content()
    }
}

@Composable
private fun ResetButton(onReset: () -> Unit) {
    TextButton(onClick = onReset) { Text(stringResource(Res.string.settings_reset)) }
}

@Composable
private fun SwitchRow(
    title: String,
    hint: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    hint: String? = null,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

@Composable
private fun ThemeModeRow(selected: ThemeMode, onSelected: (ThemeMode) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_theme),
        options = ThemeMode.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    ThemeMode.SYSTEM -> Res.string.settings_theme_system
                    ThemeMode.LIGHT -> Res.string.settings_theme_light
                    ThemeMode.DARK -> Res.string.settings_theme_dark
                    ThemeMode.SCHEDULED -> Res.string.settings_theme_scheduled
                },
            )
        },
        onSelected = onSelected,
    )
}

/**
 * The two time pickers of the "Programmato" theme: light from [lightFrom] to [lightTo] (minutes from
 * midnight). Outside that window the theme is dark.
 */
@Composable
private fun ScheduledTimeRows(
    lightFrom: Int,
    lightTo: Int,
    onLightFrom: (Int) -> Unit,
    onLightTo: (Int) -> Unit,
) {
    // "from" or "to": which picker is open.
    var picking by remember { mutableStateOf<String?>(null) }
    TimeRow(
        title = stringResource(Res.string.settings_light_from),
        value = minutesToLabel(lightFrom),
        onChange = { picking = "from" },
    )
    TimeRow(
        title = stringResource(Res.string.settings_light_to),
        value = minutesToLabel(lightTo),
        onChange = { picking = "to" },
    )
    picking?.let { which ->
        val isFrom = which == "from"
        TimePickDialog(
            title =
                stringResource(
                    if (isFrom) Res.string.settings_light_from else Res.string.settings_light_to,
                ),
            initial = minutesToLocalTime(if (isFrom) lightFrom else lightTo),
            onDismiss = { picking = null },
            onConfirm = { time ->
                val minutes = time.hour * 60 + time.minute
                if (isFrom) onLightFrom(minutes) else onLightTo(minutes)
                picking = null
            },
        )
    }
}

@Composable
private fun TimeRow(title: String, value: String, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onChange) { Text(stringResource(Res.string.settings_change)) }
    }
}

/** Minutes from midnight as "HH:MM". */
private fun minutesToLabel(minutes: Int): String {
    val normalized = ((minutes % 1440) + 1440) % 1440
    val hours = (normalized / 60).toString().padStart(2, '0')
    val mins = (normalized % 60).toString().padStart(2, '0')
    return "$hours:$mins"
}

/** Minutes from midnight as a [LocalTime] for the picker. */
private fun minutesToLocalTime(minutes: Int): LocalTime {
    val normalized = ((minutes % 1440) + 1440) % 1440
    return LocalTime(hour = normalized / 60, minute = normalized % 60)
}

@Composable
private fun DensityRow(selected: Density, onSelected: (Density) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_density),
        hint = stringResource(Res.string.settings_density_hint),
        options = Density.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    Density.COMPACT -> Res.string.settings_density_compact
                    Density.STANDARD -> Res.string.settings_density_standard
                    Density.COMFORTABLE -> Res.string.settings_density_comfortable
                },
            )
        },
        onSelected = onSelected,
    )
}

@Composable
private fun StartPageRow(selected: StartPage, onSelected: (StartPage) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_start_page),
        options = StartPage.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    StartPage.TODAY -> Res.string.destination_today
                    StartPage.PLANNER -> Res.string.destination_planner
                },
            )
        },
        onSelected = onSelected,
    )
}

@Composable
private fun TodaySectionsEditor(layout: TodayLayout, onChange: (TodayLayout) -> Unit) {
    Column {
        Text(stringResource(Res.string.settings_today_sections), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.settings_today_sections_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        layout.order.forEachIndexed { index, section ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(section.label()),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onChange(layout.moved(section, -1)) }, enabled = index > 0) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(Res.string.settings_move_up),
                    )
                }
                IconButton(onClick = { onChange(layout.moved(section, 1)) }, enabled = index < layout.order.lastIndex) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.settings_move_down),
                    )
                }
                Switch(checked = section !in layout.hidden, onCheckedChange = { onChange(layout.toggled(section)) })
            }
        }
    }
}

private fun TodaySection.label(): StringResource =
    when (this) {
        TodaySection.INBOX -> Res.string.today_section_inbox
        TodaySection.EVENTS -> Res.string.today_section_events
        TodaySection.ROUTINES -> Res.string.today_section_routines
        TodaySection.GOALS -> Res.string.today_section_goals
        TodaySection.AGENDA -> Res.string.today_section_agenda
    }

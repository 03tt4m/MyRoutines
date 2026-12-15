package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.hub_group_account
import it.matteopinna.myroutines.app.resources.hub_group_account_hint
import it.matteopinna.myroutines.app.resources.hub_group_appearance
import it.matteopinna.myroutines.app.resources.hub_group_appearance_hint
import it.matteopinna.myroutines.app.resources.hub_group_data
import it.matteopinna.myroutines.app.resources.hub_group_data_hint
import it.matteopinna.myroutines.app.resources.hub_group_desktop
import it.matteopinna.myroutines.app.resources.hub_group_desktop_hint
import it.matteopinna.myroutines.app.resources.hub_group_notifications
import it.matteopinna.myroutines.app.resources.hub_group_notifications_hint
import it.matteopinna.myroutines.app.resources.hub_group_planning
import it.matteopinna.myroutines.app.resources.hub_group_planning_hint
import it.matteopinna.myroutines.app.resources.hub_group_security
import it.matteopinna.myroutines.app.resources.hub_group_security_hint
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import org.jetbrains.compose.resources.StringResource

/** The seven groups the settings hub shows; each gathers the pages of its [sections] one after the other. */
internal enum class SettingsGroup(
    val title: StringResource,
    val hint: StringResource,
    val sections: List<SettingsSection>,
) {
    ACCOUNT(
        Res.string.hub_group_account,
        Res.string.hub_group_account_hint,
        listOf(
            SettingsSection.SYNC,
            SettingsSection.CALENDAR,
            SettingsSection.GOOGLE_TASKS,
            SettingsSection.WHERE_THINGS_GO,
        ),
    ),
    APPEARANCE(
        Res.string.hub_group_appearance,
        Res.string.hub_group_appearance_hint,
        listOf(SettingsSection.APPEARANCE, SettingsSection.HOME, SettingsSection.FEATURES),
    ),
    PLANNING(
        Res.string.hub_group_planning,
        Res.string.hub_group_planning_hint,
        listOf(SettingsSection.TASKS, SettingsSection.PLANNER, SettingsSection.LABELS, SettingsSection.TEMPLATES),
    ),
    NOTIFICATIONS(
        Res.string.hub_group_notifications,
        Res.string.hub_group_notifications_hint,
        listOf(SettingsSection.REMINDERS, SettingsSection.TIMER_SOUND, SettingsSection.PERMISSIONS),
    ),
    SECURITY(
        Res.string.hub_group_security,
        Res.string.hub_group_security_hint,
        listOf(SettingsSection.SECURITY, SettingsSection.PRIVACY),
    ),
    DATA(
        Res.string.hub_group_data,
        Res.string.hub_group_data_hint,
        listOf(SettingsSection.BACKUP, SettingsSection.TRASH, SettingsSection.DIAGNOSTICS),
    ),
    DESKTOP(
        Res.string.hub_group_desktop,
        Res.string.hub_group_desktop_hint,
        listOf(SettingsSection.WINDOWS, SettingsSection.SHORTCUTS, SettingsSection.ABOUT),
    ),
    ;

    companion object {
        fun of(section: SettingsSection): SettingsGroup = entries.first { section in it.sections }
    }
}

package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.destination_planner
import it.matteopinna.myroutines.app.resources.destination_today
import it.matteopinna.myroutines.app.resources.settings_group_home
import it.matteopinna.myroutines.app.resources.settings_home
import it.matteopinna.myroutines.app.resources.settings_home_keywords
import it.matteopinna.myroutines.app.resources.settings_menu_order
import it.matteopinna.myroutines.app.resources.settings_move_down
import it.matteopinna.myroutines.app.resources.settings_move_up
import it.matteopinna.myroutines.app.resources.settings_start_page
import it.matteopinna.myroutines.app.resources.settings_today_sections
import it.matteopinna.myroutines.app.resources.settings_today_sections_hint
import it.matteopinna.myroutines.app.resources.settings_today_view
import it.matteopinna.myroutines.app.resources.today_section_agenda
import it.matteopinna.myroutines.app.resources.today_section_events
import it.matteopinna.myroutines.app.resources.today_section_goals
import it.matteopinna.myroutines.app.resources.today_section_inbox
import it.matteopinna.myroutines.app.resources.today_section_routines
import it.matteopinna.myroutines.app.resources.today_view_blocks
import it.matteopinna.myroutines.app.resources.today_view_timeline
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodaySection
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal class HomeSettingsPage(
    private val settings: AppSettings,
    private val actions: SettingsActions,
) : SettingsPage {
    override val section = SettingsSection.HOME

    @Composable
    override fun header() =
        SettingsHeader(stringResource(Res.string.settings_home), stringResource(Res.string.settings_group_home))

    @Composable
    override fun items(): List<SettingsItem> {
        val keywords =
            stringResource(Res.string.settings_home) + " " + stringResource(Res.string.settings_home_keywords)
        return listOf(
            SettingsItem("menu_order", stringResource(Res.string.settings_menu_order), keywords),
            SettingsItem("start_page", stringResource(Res.string.settings_start_page), keywords),
            SettingsItem("today_view", stringResource(Res.string.settings_today_view), keywords),
            SettingsItem(
                "today_sections",
                stringResource(Res.string.settings_today_sections),
                keywords,
                advanced = true,
            ),
        )
    }

    @Composable
    override fun Content(visibleIds: Set<String>) {
        SectionTitle(Res.string.settings_home, SettingScope.SHARED)
        SectionCard {
            if ("start_page" in
                visibleIds
            ) {
                StartPageRow(settings.home.startPage, actions::onStartPageSelected)
            }
            if ("today_view" in visibleIds) TodayViewRow(settings.home.todayView, actions::onTodayViewSelected)
            if ("today_sections" in
                visibleIds
            ) {
                TodaySectionsEditor(settings.home.today, actions::onTodayLayoutChanged)
            }
            ResetButton(actions::onHomeReset)
        }
        if ("menu_order" in visibleIds) SectionCard { MenuOrderEditor() }
    }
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
private fun TodayViewRow(selected: TodayView, onSelected: (TodayView) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_today_view),
        options = TodayView.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    TodayView.TIMELINE -> Res.string.today_view_timeline
                    TodayView.BLOCKS -> Res.string.today_view_blocks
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

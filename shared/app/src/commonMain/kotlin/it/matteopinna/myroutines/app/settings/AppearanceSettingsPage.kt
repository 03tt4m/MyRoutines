package it.matteopinna.myroutines.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_accent
import it.matteopinna.myroutines.app.resources.settings_accessibility_keywords
import it.matteopinna.myroutines.app.resources.settings_amoled
import it.matteopinna.myroutines.app.resources.settings_amoled_hint
import it.matteopinna.myroutines.app.resources.settings_appearance
import it.matteopinna.myroutines.app.resources.settings_appearance_keywords
import it.matteopinna.myroutines.app.resources.settings_density
import it.matteopinna.myroutines.app.resources.settings_group_appearance
import it.matteopinna.myroutines.app.resources.settings_light_from
import it.matteopinna.myroutines.app.resources.settings_light_to
import it.matteopinna.myroutines.app.resources.settings_reduced_motion
import it.matteopinna.myroutines.app.resources.settings_reduced_motion_hint
import it.matteopinna.myroutines.app.resources.settings_text_size
import it.matteopinna.myroutines.app.resources.settings_theme
import it.matteopinna.myroutines.app.resources.settings_theme_dark
import it.matteopinna.myroutines.app.resources.settings_theme_light
import it.matteopinna.myroutines.app.resources.settings_theme_scheduled
import it.matteopinna.myroutines.app.resources.settings_theme_system
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.designsystem.component.AccentPicker
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

internal class AppearanceSettingsPage(
    private val settings: AppSettings,
    private val actions: SettingsActions,
) : SettingsPage {
    override val section = SettingsSection.APPEARANCE

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_appearance),
            stringResource(Res.string.settings_group_appearance),
        )

    @Composable
    override fun items(): List<SettingsItem> {
        val appearance = stringResource(Res.string.settings_appearance)
        val keywords = appearance + " " + stringResource(Res.string.settings_appearance_keywords)
        val accessibility = stringResource(Res.string.settings_accessibility_keywords)
        return listOf(
            SettingsItem("theme", stringResource(Res.string.settings_theme), keywords),
            SettingsItem("density", stringResource(Res.string.settings_density), keywords),
            SettingsItem("text_size", stringResource(Res.string.settings_text_size), "$keywords $accessibility"),
            SettingsItem("accent", stringResource(Res.string.settings_accent), keywords),
            SettingsItem("amoled", stringResource(Res.string.settings_amoled), keywords),
            SettingsItem(
                "reduced_motion",
                stringResource(Res.string.settings_reduced_motion),
                "$keywords $accessibility",
            ),
        )
    }

    @Composable
    override fun Content(visibleIds: Set<String>) {
        SectionTitle(Res.string.settings_appearance, SettingScope.DEVICE)
        SectionCard {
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
            if ("text_size" in visibleIds) TextSizeRow(settings.appearance.textSize, actions::onTextSizeSelected)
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

package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_amoled
import it.matteopinna.myroutines.app.resources.settings_amoled_hint
import it.matteopinna.myroutines.app.resources.settings_appearance
import it.matteopinna.myroutines.app.resources.settings_theme
import it.matteopinna.myroutines.app.resources.settings_theme_dark
import it.matteopinna.myroutines.app.resources.settings_theme_light
import it.matteopinna.myroutines.app.resources.settings_theme_system
import it.matteopinna.myroutines.app.resources.settings_version
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsScreen(
    appInfo: AppInfo,
    appearance: AppearanceSettings,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAmoledChanged: (Boolean) -> Unit,
) {
    val spacing = AppTheme.spacing
    Column(modifier = Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(spacing.cardGap)) {
        Text(
            text = stringResource(Res.string.settings_appearance),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            ThemeModeRow(appearance.themeMode, onThemeModeSelected)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.settings_amoled), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(Res.string.settings_amoled_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = appearance.amoled, onCheckedChange = onAmoledChanged)
            }
        }
        Text(
            text = stringResource(Res.string.settings_version, appInfo.versionName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = spacing.sectionGap),
        )
    }
}

@Composable
private fun ThemeModeRow(selected: ThemeMode, onSelected: (ThemeMode) -> Unit) {
    val labels =
        mapOf(
            ThemeMode.SYSTEM to stringResource(Res.string.settings_theme_system),
            ThemeMode.LIGHT to stringResource(Res.string.settings_theme_light),
            ThemeMode.DARK to stringResource(Res.string.settings_theme_dark),
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.settings_theme), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = mode == selected,
                    onClick = { onSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                    label = { Text(labels.getValue(mode)) },
                )
            }
        }
    }
}

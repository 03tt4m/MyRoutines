package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_reset
import it.matteopinna.myroutines.app.resources.windows_close
import it.matteopinna.myroutines.app.resources.windows_close_exit
import it.matteopinna.myroutines.app.resources.windows_close_hint
import it.matteopinna.myroutines.app.resources.windows_close_tray
import it.matteopinna.myroutines.app.resources.windows_mini
import it.matteopinna.myroutines.app.resources.windows_mini_hint
import it.matteopinna.myroutines.app.resources.windows_shortcut_duplicate
import it.matteopinna.myroutines.app.resources.windows_shortcut_invalid
import it.matteopinna.myroutines.app.resources.windows_shortcuts
import it.matteopinna.myroutines.app.resources.windows_shortcuts_hint
import it.matteopinna.myroutines.app.resources.windows_shortcuts_reset
import it.matteopinna.myroutines.app.resources.windows_startup
import it.matteopinna.myroutines.app.resources.windows_startup_full
import it.matteopinna.myroutines.app.resources.windows_startup_hint
import it.matteopinna.myroutines.app.resources.windows_startup_off
import it.matteopinna.myroutines.app.resources.windows_startup_tray
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Windows settings: global shortcuts, start with the system, close button, mini window. */
@Composable
internal fun WindowsSection(
    integration: WindowsIntegration,
    showShortcuts: Boolean,
    showStartup: Boolean,
    showClose: Boolean,
    showMini: Boolean,
    showTray: Boolean,
) {
    val viewModel = koinViewModel<WindowsSettingsViewModel>()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val states by integration.shortcutStates.collectAsStateWithLifecycle()
    val rejected by viewModel.rejected.collectAsStateWithLifecycle()
    val current = settings ?: return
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
        if (showShortcuts) {
            ShortcutsEditor(current.shortcuts, states, rejected, viewModel, integration)
        }
        if (showStartup) {
            ChoiceRow(
                title = stringResource(Res.string.windows_startup),
                hint = stringResource(Res.string.windows_startup_hint),
                options = StartupMode.entries,
                selected = current.startup,
                label = {
                    stringResource(
                        when (it) {
                            StartupMode.OFF -> Res.string.windows_startup_off
                            StartupMode.TRAY -> Res.string.windows_startup_tray
                            StartupMode.FULL -> Res.string.windows_startup_full
                        },
                    )
                },
                onSelected = viewModel::onStartupSelected,
            )
        }
        if (showClose) {
            ChoiceRow(
                title = stringResource(Res.string.windows_close),
                hint = stringResource(Res.string.windows_close_hint),
                options = CloseBehavior.entries,
                selected = current.closeBehavior,
                label = {
                    stringResource(
                        when (it) {
                            CloseBehavior.TRAY -> Res.string.windows_close_tray
                            CloseBehavior.EXIT -> Res.string.windows_close_exit
                        },
                    )
                },
                onSelected = viewModel::onCloseBehaviorSelected,
            )
        }
        if (showMini) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.windows_mini), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(Res.string.windows_mini_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = current.miniWindow, onCheckedChange = viewModel::onMiniWindowChanged)
            }
        }
        if (showTray) {
            TrayMenuChoices(current.trayItems, viewModel::onTrayItemChanged)
        }
        TextButton(onClick = viewModel::onReset) { Text(stringResource(Res.string.settings_reset)) }
    }
}

@Composable
private fun ShortcutsEditor(
    bindings: ShortcutBindings,
    states: Map<ShortcutAction, ShortcutState>,
    rejected: ShortcutChange?,
    viewModel: WindowsSettingsViewModel,
    integration: WindowsIntegration,
) {
    var recording by remember { mutableStateOf<ShortcutAction?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.windows_shortcuts), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.windows_shortcuts_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ShortcutAction.entries.forEach { action ->
            ShortcutRow(
                action = action,
                chord = bindings.chordFor(action),
                state = states[action],
                onChange = {
                    viewModel.onRecordingStarted()
                    recording = action
                },
            )
        }
        recording?.let { action ->
            ShortcutRecorderDialog(
                action = action,
                integration = integration,
                onRecorded = { chord ->
                    viewModel.onShortcutRecorded(action, chord)
                    recording = null
                },
                onCancel = { recording = null },
            )
        }
        when (val problem = rejected) {
            is ShortcutChange.Duplicate -> {
                FeedbackText(
                    stringResource(Res.string.windows_shortcut_duplicate, stringResource(problem.other.label())),
                )
            }

            ShortcutChange.Invalid -> {
                FeedbackText(stringResource(Res.string.windows_shortcut_invalid))
            }

            else -> {}
        }
        TextButton(onClick = viewModel::onShortcutsReset) { Text(stringResource(Res.string.windows_shortcuts_reset)) }
    }
}

@Composable
internal fun FeedbackText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

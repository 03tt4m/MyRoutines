package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_reset
import it.matteopinna.myroutines.app.resources.windows_close
import it.matteopinna.myroutines.app.resources.windows_close_exit
import it.matteopinna.myroutines.app.resources.windows_close_hint
import it.matteopinna.myroutines.app.resources.windows_close_tray
import it.matteopinna.myroutines.app.resources.windows_mini
import it.matteopinna.myroutines.app.resources.windows_mini_hint
import it.matteopinna.myroutines.app.resources.windows_shortcut_capture
import it.matteopinna.myroutines.app.resources.windows_shortcut_duplicate
import it.matteopinna.myroutines.app.resources.windows_shortcut_focus
import it.matteopinna.myroutines.app.resources.windows_shortcut_invalid
import it.matteopinna.myroutines.app.resources.windows_shortcut_palette
import it.matteopinna.myroutines.app.resources.windows_shortcut_planner
import it.matteopinna.myroutines.app.resources.windows_shortcut_press
import it.matteopinna.myroutines.app.resources.windows_shortcut_taken
import it.matteopinna.myroutines.app.resources.windows_shortcut_timer
import it.matteopinna.myroutines.app.resources.windows_shortcut_today
import it.matteopinna.myroutines.app.resources.windows_shortcut_unavailable
import it.matteopinna.myroutines.app.resources.windows_shortcuts
import it.matteopinna.myroutines.app.resources.windows_shortcuts_hint
import it.matteopinna.myroutines.app.resources.windows_shortcuts_reset
import it.matteopinna.myroutines.app.resources.windows_startup
import it.matteopinna.myroutines.app.resources.windows_startup_full
import it.matteopinna.myroutines.app.resources.windows_startup_hint
import it.matteopinna.myroutines.app.resources.windows_startup_off
import it.matteopinna.myroutines.app.resources.windows_startup_tray
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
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
            ShortcutsEditor(current.shortcuts, states, rejected, viewModel)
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
        TextButton(onClick = viewModel::onReset) { Text(stringResource(Res.string.settings_reset)) }
    }
}

@Composable
private fun ShortcutsEditor(
    bindings: ShortcutBindings,
    states: Map<ShortcutAction, ShortcutState>,
    rejected: ShortcutChange?,
    viewModel: WindowsSettingsViewModel,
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
                recording = recording == action,
                onStartRecording = {
                    viewModel.onRecordingStarted()
                    recording = action
                },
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
private fun FeedbackText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ShortcutRow(
    action: ShortcutAction,
    chord: KeyChord,
    state: ShortcutState?,
    recording: Boolean,
    onStartRecording: () -> Unit,
    onRecorded: (KeyChord) -> Unit,
    onCancel: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(recording) { if (recording) focus.requestFocus() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(action.label()), style = MaterialTheme.typography.bodyMedium)
            val problem =
                when (state) {
                    ShortcutState.TAKEN -> Res.string.windows_shortcut_taken
                    ShortcutState.UNAVAILABLE -> Res.string.windows_shortcut_unavailable
                    else -> null
                }
            if (problem != null) FeedbackText(stringResource(problem))
        }
        OutlinedButton(
            onClick = if (recording) onCancel else onStartRecording,
            modifier =
                Modifier
                    .focusRequester(focus)
                    .onFocusChanged { if (!it.isFocused && recording) onCancel() }
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (!recording) return@onPreviewKeyEvent false
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent true
                        if (event.key == Key.Escape) {
                            onCancel()
                        } else {
                            event.key.toChordKey()?.let { key ->
                                onRecorded(
                                    KeyChord(
                                        ctrl = event.isCtrlPressed,
                                        alt = event.isAltPressed,
                                        shift = event.isShiftPressed,
                                        win = event.isMetaPressed,
                                        key = key,
                                    ),
                                )
                            }
                        }
                        true
                    },
        ) {
            Text(
                if (recording) {
                    stringResource(Res.string.windows_shortcut_press)
                } else {
                    chord.format()
                },
            )
        }
    }
}

internal fun ShortcutAction.label(): StringResource =
    when (this) {
        ShortcutAction.CAPTURE -> Res.string.windows_shortcut_capture
        ShortcutAction.TIMER -> Res.string.windows_shortcut_timer
        ShortcutAction.FOCUS -> Res.string.windows_shortcut_focus
        ShortcutAction.TODAY -> Res.string.windows_shortcut_today
        ShortcutAction.PLANNER -> Res.string.windows_shortcut_planner
        ShortcutAction.PALETTE -> Res.string.windows_shortcut_palette
    }

/** Compose key to the neutral key name; null for keys a global shortcut cannot use (modifiers, arrows...). */
internal fun Key.toChordKey(): String? = CHORD_KEYS[this]

private val CHORD_KEYS: Map<Key, String> =
    buildMap {
        val letters =
            listOf(
                Key.A,
                Key.B,
                Key.C,
                Key.D,
                Key.E,
                Key.F,
                Key.G,
                Key.H,
                Key.I,
                Key.J,
                Key.K,
                Key.L,
                Key.M,
                Key.N,
                Key.O,
                Key.P,
                Key.Q,
                Key.R,
                Key.S,
                Key.T,
                Key.U,
                Key.V,
                Key.W,
                Key.X,
                Key.Y,
                Key.Z,
            )
        letters.forEachIndexed { i, key -> put(key, ('A' + i).toString()) }
        listOf(
            Key.Zero,
            Key.One,
            Key.Two,
            Key.Three,
            Key.Four,
            Key.Five,
            Key.Six,
            Key.Seven,
            Key.Eight,
            Key.Nine,
        ).forEachIndexed { i, key -> put(key, i.toString()) }
        listOf(
            Key.F1,
            Key.F2,
            Key.F3,
            Key.F4,
            Key.F5,
            Key.F6,
            Key.F7,
            Key.F8,
            Key.F9,
            Key.F10,
            Key.F11,
            Key.F12,
        ).forEachIndexed { i, key -> put(key, "F${i + 1}") }
        put(Key.Spacebar, "Space")
    }

@Composable
private fun <T> ChoiceRow(
    title: String,
    hint: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

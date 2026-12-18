package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.windows_shortcut_capture
import it.matteopinna.myroutines.app.resources.windows_shortcut_focus
import it.matteopinna.myroutines.app.resources.windows_shortcut_palette
import it.matteopinna.myroutines.app.resources.windows_shortcut_planner
import it.matteopinna.myroutines.app.resources.windows_shortcut_taken
import it.matteopinna.myroutines.app.resources.windows_shortcut_timer
import it.matteopinna.myroutines.app.resources.windows_shortcut_today
import it.matteopinna.myroutines.app.resources.windows_shortcut_unavailable
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShortcutRow(
    action: ShortcutAction,
    chord: KeyChord,
    state: ShortcutState?,
    onChange: () -> Unit,
) {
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
        OutlinedButton(onClick = onChange) { Text(chord.format()) }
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

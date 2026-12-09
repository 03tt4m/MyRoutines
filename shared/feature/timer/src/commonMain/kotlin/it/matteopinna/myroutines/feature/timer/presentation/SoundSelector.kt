package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.sound_label
import it.matteopinna.myroutines.feature.timer.resources.sound_silent
import it.matteopinna.myroutines.feature.timer.resources.sound_soft
import it.matteopinna.myroutines.feature.timer.resources.sound_standard
import it.matteopinna.myroutines.feature.timer.resources.sound_strong
import it.matteopinna.myroutines.feature.timer.resources.sound_vibration
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun SoundProfile.label(): StringResource =
    when (this) {
        SoundProfile.STANDARD -> Res.string.sound_standard
        SoundProfile.SOFT -> Res.string.sound_soft
        SoundProfile.STRONG -> Res.string.sound_strong
        SoundProfile.VIBRATION -> Res.string.sound_vibration
        SoundProfile.SILENT -> Res.string.sound_silent
    }

/** How the timer alerts at a change of phase and at the end (spec §6 Sounds). */
@Composable
internal fun SoundSelector(selected: SoundProfile, onSelected: (SoundProfile) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "${stringResource(Res.string.sound_label)}: ${stringResource(selected.label())}",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SoundProfile.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label())) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_group_timer_sound
import it.matteopinna.myroutines.app.resources.settings_timer_sound
import it.matteopinna.myroutines.app.resources.settings_timer_sound_keywords
import it.matteopinna.myroutines.app.resources.timer_sound_choose
import it.matteopinna.myroutines.app.resources.timer_sound_custom
import it.matteopinna.myroutines.app.resources.timer_sound_default
import it.matteopinna.myroutines.app.resources.timer_sound_rejected
import it.matteopinna.myroutines.app.resources.timer_sound_remove
import it.matteopinna.myroutines.app.resources.timer_sound_try
import it.matteopinna.myroutines.app.resources.timer_sound_volume
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.settings.SettingsHeader
import it.matteopinna.myroutines.designsystem.settings.SettingsItem
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

internal class TimerSoundSettingsPage : SettingsPage {
    override val section = SettingsSection.TIMER_SOUND

    @Composable
    override fun header() =
        SettingsHeader(
            stringResource(Res.string.settings_timer_sound),
            stringResource(Res.string.settings_group_timer_sound),
        )

    @Composable
    override fun items() =
        listOf(
            SettingsItem(
                "timer_sound",
                stringResource(Res.string.settings_timer_sound),
                stringResource(Res.string.settings_timer_sound_keywords),
            ),
        )

    @Composable
    override fun Content(visibleIds: Set<String>) {
        SectionCard {
            VolumeSlider()
            SoundFileRow()
            AmbientSoundSection()
        }
    }
}

@Composable
private fun VolumeSlider() {
    val volume = koinInject<TimerVolume>()
    val saved by remember { volume.observe() }.collectAsStateWithLifecycle(TimerVolume.MAX)
    var dragged by remember { mutableStateOf<Float?>(null) }
    val scope = rememberCoroutineScope()
    val shown = dragged?.roundToInt() ?: saved
    val label = stringResource(Res.string.timer_sound_volume, shown)
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Slider(
        value = shown.toFloat(),
        onValueChange = { dragged = it },
        onValueChangeFinished = {
            val chosen = shown
            scope.launch {
                volume.set(chosen)
                dragged = null
            }
        },
        valueRange = TimerVolume.MIN.toFloat()..TimerVolume.MAX.toFloat(),
        modifier = Modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun SoundFileRow() {
    val player = koinInject<TimerSoundPlayer>()
    val volume = koinInject<TimerVolume>()
    val transfer = LocalFileTransfer.current
    val scope = rememberCoroutineScope()
    var custom by remember { mutableStateOf(false) }
    var rejected by remember { mutableStateOf(false) }
    LaunchedEffect(player) { custom = player.hasCustom() }

    Text(
        stringResource(if (custom) Res.string.timer_sound_custom else Res.string.timer_sound_default),
        style = MaterialTheme.typography.bodyMedium,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Button(onClick = {
            scope.launch {
                val bytes = transfer.openAudio() ?: return@launch
                rejected = !player.import(bytes)
                custom = player.hasCustom()
            }
        }) { Text(stringResource(Res.string.timer_sound_choose)) }
        OutlinedButton(onClick = { scope.launch { player.play(SoundProfile.STANDARD, volume.current()) } }) {
            Text(stringResource(Res.string.timer_sound_try))
        }
        if (custom) {
            TextButton(onClick = {
                scope.launch {
                    player.removeCustom()
                    custom = false
                }
            }) { Text(stringResource(Res.string.timer_sound_remove)) }
        }
    }
    if (rejected) {
        Text(
            stringResource(Res.string.timer_sound_rejected),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

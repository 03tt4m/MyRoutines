package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.ambient_brown
import it.matteopinna.myroutines.app.resources.ambient_hint
import it.matteopinna.myroutines.app.resources.ambient_off
import it.matteopinna.myroutines.app.resources.ambient_rain
import it.matteopinna.myroutines.app.resources.ambient_title
import it.matteopinna.myroutines.app.resources.ambient_volume
import it.matteopinna.myroutines.app.resources.ambient_white
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.AmbientChoice
import it.matteopinna.myroutines.feature.timer.domain.AmbientSettings
import it.matteopinna.myroutines.feature.timer.domain.AmbientSound
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Composable
internal fun AmbientSoundSection() {
    val settings = koinInject<AmbientSettings>()
    val choice by remember { settings.observe() }.collectAsStateWithLifecycle(AmbientChoice())
    val scope = rememberCoroutineScope()

    Text(stringResource(Res.string.ambient_title), style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(Res.string.ambient_hint), style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        AmbientSound.entries.forEach { sound ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = choice.sound == sound,
                onClick = { scope.launch { settings.setSound(sound) } },
                label = { Text(stringResource(sound.label)) },
            )
        }
    }
    if (choice.sound != AmbientSound.OFF) {
        var dragged by remember { mutableStateOf<Float?>(null) }
        val shown = dragged?.roundToInt() ?: choice.volumePercent
        val label = stringResource(Res.string.ambient_volume, shown)
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = shown.toFloat(),
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                val chosen = shown
                scope.launch {
                    settings.setVolume(chosen)
                    dragged = null
                }
            },
            valueRange = AmbientSettings.MIN_VOLUME.toFloat()..AmbientSettings.MAX_VOLUME.toFloat(),
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

private val AmbientSound.label
    get() =
        when (this) {
            AmbientSound.OFF -> Res.string.ambient_off
            AmbientSound.WHITE -> Res.string.ambient_white
            AmbientSound.BROWN -> Res.string.ambient_brown
            AmbientSound.RAIN -> Res.string.ambient_rain
        }

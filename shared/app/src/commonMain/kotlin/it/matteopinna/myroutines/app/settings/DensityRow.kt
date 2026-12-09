package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.settings_change
import it.matteopinna.myroutines.app.resources.settings_density
import it.matteopinna.myroutines.app.resources.settings_density_comfortable
import it.matteopinna.myroutines.app.resources.settings_density_compact
import it.matteopinna.myroutines.app.resources.settings_density_hint
import it.matteopinna.myroutines.app.resources.settings_density_standard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.Density
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TimeRow(title: String, value: String, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onChange) { Text(stringResource(Res.string.settings_change)) }
    }
}

/** Minutes from midnight as "HH:MM". */
internal fun minutesToLabel(minutes: Int): String {
    val normalized = ((minutes % 1440) + 1440) % 1440
    val hours = (normalized / 60).toString().padStart(2, '0')
    val mins = (normalized % 60).toString().padStart(2, '0')
    return "$hours:$mins"
}

/** Minutes from midnight as a [LocalTime] for the picker. */
internal fun minutesToLocalTime(minutes: Int): LocalTime {
    val normalized = ((minutes % 1440) + 1440) % 1440
    return LocalTime(hour = normalized / 60, minute = normalized % 60)
}

@Composable
internal fun DensityRow(selected: Density, onSelected: (Density) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.settings_density),
        hint = stringResource(Res.string.settings_density_hint),
        options = Density.entries,
        selected = selected,
        label = {
            stringResource(
                when (it) {
                    Density.COMPACT -> Res.string.settings_density_compact
                    Density.STANDARD -> Res.string.settings_density_standard
                    Density.COMFORTABLE -> Res.string.settings_density_comfortable
                },
            )
        },
        onSelected = onSelected,
    )
}

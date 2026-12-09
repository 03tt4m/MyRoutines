package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.delete
import it.matteopinna.myroutines.feature.timer.resources.error_details
import it.matteopinna.myroutines.feature.timer.resources.error_end_before_start
import it.matteopinna.myroutines.feature.timer.resources.error_pause_too_long
import it.matteopinna.myroutines.feature.timer.resources.error_title
import it.matteopinna.myroutines.feature.timer.resources.error_weights
import it.matteopinna.myroutines.feature.timer.resources.field_duration
import it.matteopinna.myroutines.feature.timer.resources.field_end
import it.matteopinna.myroutines.feature.timer.resources.field_pause
import it.matteopinna.myroutines.feature.timer.resources.field_start
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant

@Composable
internal fun activityErrorText(field: String?): String? =
    when (field) {
        null -> null
        "title" -> stringResource(Res.string.error_title)
        "endedAt" -> stringResource(Res.string.error_end_before_start)
        "details" -> stringResource(Res.string.error_details)
        "attributions" -> stringResource(Res.string.error_weights)
        else -> stringResource(Res.string.error_pause_too_long)
    }

@Composable
internal fun ActivityTextField(
    label: StringResource,
    value: String,
    singleLine: Boolean = false,
    minLines: Int = 1,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = singleLine,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun ActivityTimeRow(
    startedAt: Instant,
    endedAt: Instant,
    timeZone: TimeZone,
    onStart: (LocalTime) -> Unit,
    onEnd: (LocalTime) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TimeField(Res.string.field_start, startedAt, timeZone, Modifier.weight(1f), onStart)
        TimeField(Res.string.field_end, endedAt, timeZone, Modifier.weight(1f), onEnd)
    }
}

@Composable
internal fun PauseField(
    text: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.field_pause)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The duration, or what is wrong with the draft. */
@Composable
internal fun DurationLine(
    errorText: String?,
    duration: Duration,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        errorText ?: stringResource(Res.string.field_duration, durationText(duration)),
        style = MaterialTheme.typography.bodyMedium,
        color = if (errorText != null) colors.error else colors.onSurfaceVariant,
    )
}

@Composable
internal fun ActivityDismissButtons(
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    Row {
        if (onDelete != null) {
            TextButton(onClick = onDelete) {
                Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
            }
        }
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
    }
}

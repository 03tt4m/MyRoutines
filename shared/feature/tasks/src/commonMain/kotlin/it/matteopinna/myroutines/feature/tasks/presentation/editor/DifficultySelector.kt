package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_difficulty
import it.matteopinna.myroutines.feature.tasks.resources.editor_difficulty_hint
import org.jetbrains.compose.resources.stringResource

private const val ESTIMATE_DIGITS = 4

/** 1 to 5; a second tap on the chosen value removes it. */
@Composable
internal fun DifficultySelector(difficulty: Int?, onSelected: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_difficulty), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val values = DIFFICULTY_RANGE.toList()
            values.forEachIndexed { index, value ->
                SegmentedButton(
                    selected = value == difficulty,
                    onClick = { onSelected(value.takeIf { it != difficulty }) },
                    shape = SegmentedButtonDefaults.itemShape(index, values.size),
                    icon = {},
                    label = { Text(value.toString()) },
                )
            }
        }
        HintText(stringResource(Res.string.editor_difficulty_hint))
    }
}

@Composable
internal fun MinutesField(
    label: String,
    minutes: Int?,
    onMinutes: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = minutes?.toString().orEmpty(),
        onValueChange = { text -> onMinutes(text.filter(Char::isDigit).take(ESTIMATE_DIGITS).toIntOrNull()) },
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
internal fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

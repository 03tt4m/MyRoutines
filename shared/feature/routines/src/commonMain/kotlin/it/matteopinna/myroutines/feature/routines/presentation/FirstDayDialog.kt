package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.first_day_text
import it.matteopinna.myroutines.feature.routines.resources.first_day_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Asks which day a changed frequency starts from. */
@Composable
internal fun FirstDayDialog(
    options: List<LocalDate>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.first_day_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Top) {
                Text(stringResource(Res.string.first_day_text))
                options.forEach { day -> TextButton(onClick = { onPick(day) }) { Text(shortDateLabel(day, today)) } }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

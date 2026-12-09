package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.template_create
import it.matteopinna.myroutines.feature.tasks.resources.template_repeat_end
import it.matteopinna.myroutines.feature.tasks.resources.template_use_task
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private const val DAYS_AHEAD = 6

/** The end proposed for repetitions that begin on [start]: one week of them. */
internal fun defaultRepeatEnd(start: LocalDate): LocalDate = start.plus(DAYS_AHEAD, DateTimeUnit.DAY)

/** Asked before creating a task from a template that repeats. */
@Composable
internal fun RepeatEndDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onCreate: (until: LocalDate) -> Unit,
) {
    var until by rememberSaveable { mutableStateOf(defaultRepeatEnd(today).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.template_use_task)) },
        text = {
            DateRow(stringResource(Res.string.template_repeat_end), LocalDate.parse(until), today) { date ->
                until = (date ?: defaultRepeatEnd(today)).toString()
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(LocalDate.parse(until)) }) {
                Text(stringResource(Res.string.template_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TimeRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.done_when_day
import it.matteopinna.myroutines.feature.tasks.resources.done_when_text
import it.matteopinna.myroutines.feature.tasks.resources.done_when_time
import it.matteopinna.myroutines.feature.tasks.resources.done_when_title
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60

/** When a task was done: asked when it was planned for later, and from its page to correct it. */
@Composable
internal fun DoneWhenDialog(actions: TaskActions) {
    val request by actions.doneEarly.collectAsStateWithLifecycle()
    val current = request ?: return
    var day by remember(current) { mutableStateOf(current.at.date) }
    var minute by remember(current) {
        mutableStateOf<Int?>(current.at.hour * MINUTES_PER_HOUR + current.at.minute)
    }
    AlertDialog(
        onDismissRequest = actions::dismissDone,
        title = { Text(stringResource(Res.string.done_when_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.done_when_text, current.task.title))
                DateRow(
                    label = stringResource(Res.string.done_when_day),
                    date = day,
                    today = current.at.date,
                    onDateChange = { picked -> picked?.let { day = it } },
                )
                TimeRow(stringResource(Res.string.done_when_time), minute) { minute = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { actions.confirmDone(day, minute) }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = actions::dismissDone) { Text(stringResource(Res.string.cancel)) } },
    )
}

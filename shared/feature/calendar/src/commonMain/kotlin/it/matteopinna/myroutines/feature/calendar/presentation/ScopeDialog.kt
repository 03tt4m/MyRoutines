package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.Frequency
import it.matteopinna.myroutines.feature.calendar.domain.Recurrence
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_1
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_2
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_3
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_4
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_5
import it.matteopinna.myroutines.feature.calendar.resources.event_repeat_ordinal_last
import it.matteopinna.myroutines.feature.calendar.resources.interval_days
import it.matteopinna.myroutines.feature.calendar.resources.interval_months
import it.matteopinna.myroutines.feature.calendar.resources.interval_weeks
import it.matteopinna.myroutines.feature.calendar.resources.interval_years
import it.matteopinna.myroutines.feature.calendar.resources.scope_all
import it.matteopinna.myroutines.feature.calendar.resources.scope_following
import it.matteopinna.myroutines.feature.calendar.resources.scope_this
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal val MONTHLY_ORDINALS =
    listOf(
        1 to Res.string.event_repeat_ordinal_1,
        2 to Res.string.event_repeat_ordinal_2,
        3 to Res.string.event_repeat_ordinal_3,
        4 to Res.string.event_repeat_ordinal_4,
        5 to Res.string.event_repeat_ordinal_5,
        -1 to Res.string.event_repeat_ordinal_last,
    )

@Composable
internal fun intervalText(recurrence: Recurrence): String {
    val plural =
        when (recurrence.frequency) {
            Frequency.WEEKLY -> Res.plurals.interval_weeks
            Frequency.MONTHLY -> Res.plurals.interval_months
            Frequency.YEARLY -> Res.plurals.interval_years
            else -> Res.plurals.interval_days
        }
    return pluralStringResource(plural, recurrence.interval, recurrence.interval)
}

/**
 * Which events of a series a change goes to. [scopes] are the choices; with none, [noChoice] explains why.
 * [followingNote] warns what choosing "this and following" costs.
 */
@Composable
internal fun ScopeDialog(
    title: String,
    onDismiss: () -> Unit,
    scopes: List<EditScope> = EditScope.entries,
    noChoice: String? = null,
    followingNote: String? = null,
    onScope: (EditScope) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (scopes.isEmpty() && noChoice != null) Text(noChoice)
                scopes.forEach { scope ->
                    TextButton(onClick = { onScope(scope) }) { Text(stringResource(scope.label())) }
                }
                if (EditScope.FOLLOWING in scopes && followingNote != null) Text(followingNote)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

private fun EditScope.label(): StringResource =
    when (this) {
        EditScope.THIS -> Res.string.scope_this
        EditScope.FOLLOWING -> Res.string.scope_following
        EditScope.ALL -> Res.string.scope_all
    }

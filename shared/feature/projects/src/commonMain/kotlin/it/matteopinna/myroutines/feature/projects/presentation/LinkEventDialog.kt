package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.project.ProjectCalendarEvent
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.calendar_all_day
import it.matteopinna.myroutines.feature.projects.resources.calendar_events_link
import it.matteopinna.myroutines.feature.projects.resources.calendar_events_none
import it.matteopinna.myroutines.feature.projects.resources.close
import org.jetbrains.compose.resources.stringResource

/** Picks one of the month's events to link to the project. */
@Composable
internal fun LinkEventDialog(
    candidates: List<ProjectCalendarEvent>,
    onLink: (ProjectCalendarEventReference) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.calendar_events_link)) },
        text = {
            if (candidates.isEmpty()) {
                Text(stringResource(Res.string.calendar_events_none))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                    candidates.forEach { event ->
                        TextButton(
                            onClick = {
                                onLink(event.reference)
                                onDismiss()
                            },
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(event.title)
                                val detail =
                                    if (event.allDay) {
                                        "${event.start.date} · ${stringResource(Res.string.calendar_all_day)}"
                                    } else {
                                        "${event.start.date} · ${
                                            event.start.hour.toString().padStart(2, '0')
                                        }:${event.start.minute.toString().padStart(2, '0')}"
                                    }
                                Text(detail, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        },
    )
}

package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_delete
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_save
import it.matteopinna.myroutines.feature.calendar.resources.google_guests_title
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal enum class GuestAction { SAVE, DELETE }

/** Google writes to the guests when an event changes: say so before it happens. */
@Composable
internal fun GuestsDialog(
    action: GuestAction,
    guests: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pluralStringResource(Res.plurals.google_guests_title, guests, guests)) },
        text = {
            Text(
                stringResource(
                    if (action ==
                        GuestAction.SAVE
                    ) {
                        Res.string.google_guests_save
                    } else {
                        Res.string.google_guests_delete
                    },
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(
                        if (action ==
                            GuestAction.SAVE
                        ) {
                            Res.string.save
                        } else {
                            Res.string.delete
                        },
                    ),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

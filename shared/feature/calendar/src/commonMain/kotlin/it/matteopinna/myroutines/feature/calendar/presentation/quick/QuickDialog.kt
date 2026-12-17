package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.quick_more
import it.matteopinna.myroutines.feature.calendar.resources.quick_trip_after
import it.matteopinna.myroutines.feature.calendar.resources.quick_unschedule
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.stringResource

/** The quick card on a narrow window, where there is no room beside the grid. */
@Composable
internal fun QuickDialog(card: QuickCardState, fields: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = card.onClose,
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            ) { fields() }
        },
        confirmButton = {
            Button(onClick = card.onSave, enabled = card.draft.canSave()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = card.onMore, enabled = card.draft.canOpenPage(card.creating)) {
                Text(stringResource(Res.string.quick_more))
            }
            card.onTripAfter?.let {
                TextButton(onClick = it) { Text(stringResource(Res.string.quick_trip_after)) }
            }
            card.onUnschedule?.let {
                TextButton(onClick = it) { Text(stringResource(Res.string.quick_unschedule)) }
            }
            card.onDelete?.let {
                TextButton(onClick = it) { Text(stringResource(Res.string.delete)) }
            }
            TextButton(onClick = card.onClose) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

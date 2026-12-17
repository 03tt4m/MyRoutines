package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.quick_more
import it.matteopinna.myroutines.feature.calendar.resources.quick_new
import it.matteopinna.myroutines.feature.calendar.resources.quick_trip_after
import it.matteopinna.myroutines.feature.calendar.resources.quick_unschedule
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.stringResource

/**
 * The quick card beside the grid, laid out as the side form of the mockup: back and "Salva" on top, the few
 * fields, and the button to the full page at the bottom.
 */
@Composable
internal fun QuickPanel(card: QuickCardState, modifier: Modifier, fields: @Composable () -> Unit) {
    val spacing = AppTheme.spacing
    OutlinedCard(modifier.padding(top = spacing.pageTop, end = spacing.item, bottom = spacing.item)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(spacing.item),
            verticalArrangement = Arrangement.spacedBy(spacing.item),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = card.onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
                }
                Text(
                    if (card.creating) stringResource(Res.string.quick_new) else "",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = card.onSave, enabled = card.draft.canSave()) {
                    Text(stringResource(Res.string.save))
                }
            }
            fields()
            OutlinedButton(
                onClick = card.onMore,
                enabled = card.draft.canOpenPage(card.creating),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(Res.string.quick_more)) }
            card.onTripAfter?.let {
                OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.quick_trip_after))
                }
            }
            card.onUnschedule?.let {
                OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.quick_unschedule))
                }
            }
            card.onDelete?.let {
                OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.delete))
                }
            }
        }
    }
}

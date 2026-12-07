package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.core.travel.TravelTimes
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.travel_address_missing
import it.matteopinna.myroutines.feature.tasks.resources.travel_bike
import it.matteopinna.myroutines.feature.tasks.resources.travel_calculate
import it.matteopinna.myroutines.feature.tasks.resources.travel_car
import it.matteopinna.myroutines.feature.tasks.resources.travel_foot
import it.matteopinna.myroutines.feature.tasks.resources.travel_found
import it.matteopinna.myroutines.feature.tasks.resources.travel_key
import it.matteopinna.myroutines.feature.tasks.resources.travel_key_hint
import it.matteopinna.myroutines.feature.tasks.resources.travel_key_remove
import it.matteopinna.myroutines.feature.tasks.resources.travel_key_save
import it.matteopinna.myroutines.feature.tasks.resources.travel_not_found
import it.matteopinna.myroutines.feature.tasks.resources.travel_refused
import it.matteopinna.myroutines.feature.tasks.resources.travel_unavailable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private fun TravelMode.label() =
    when (this) {
        TravelMode.CAR -> Res.string.travel_car
        TravelMode.BIKE -> Res.string.travel_bike
        TravelMode.FOOT -> Res.string.travel_foot
    }

/** Asks for the time between two places, or for the key when there is none yet (ADR 0041). */
@Composable
internal fun TravelSection(from: Place?, to: Place?, onMinutes: (Int) -> Unit) {
    val travel = koinInject<TravelTimes>()
    var hasKey by remember { mutableStateOf(travel.hasKey()) }
    if (!hasKey) {
        TravelKeyField {
            travel.setKey(it)
            hasKey = travel.hasKey()
        }
        return
    }
    TravelCalculator(travel, from, to, onMinutes)
    if (travel.hasBuiltInKey) return
    TextButton(onClick = {
        travel.setKey("")
        hasKey = false
    }) { Text(stringResource(Res.string.travel_key_remove)) }
}

@Composable
private fun TravelKeyField(onSave: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    Hint(stringResource(Res.string.travel_key_hint))
    OutlinedTextField(
        value = key,
        onValueChange = { key = it },
        label = { Text(stringResource(Res.string.travel_key)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(onClick = { onSave(key) }, enabled = key.isNotBlank()) {
        Text(stringResource(Res.string.travel_key_save))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelCalculator(
    travel: TravelTimes,
    from: Place?,
    to: Place?,
    onMinutes: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(TravelMode.CAR) }
    var busy by remember { mutableStateOf(false) }
    var result by remember(from?.id, to?.id, mode) { mutableStateOf<TravelResult?>(null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TravelMode.entries.forEach {
            FilterChip(selected = mode == it, onClick = { mode = it }, label = { Text(stringResource(it.label())) })
        }
    }
    val ready = from != null && to != null && from.address.isNotBlank() && to.address.isNotBlank()
    if (!ready) Hint(stringResource(Res.string.travel_address_missing))
    OutlinedButton(
        enabled = ready && !busy,
        onClick = {
            if (from != null && to != null) {
                busy = true
                scope.launch {
                    val found = travel.between(from.address, to.address, mode)
                    busy = false
                    result = found
                    if (found is TravelResult.Found) onMinutes(found.minutes)
                }
            }
        },
    ) { Text(stringResource(Res.string.travel_calculate)) }
    result?.let { Hint(it.message()) }
}

@Composable
private fun TravelResult.message(): String =
    when (this) {
        is TravelResult.Found -> stringResource(Res.string.travel_found, minutes, from, to)
        TravelResult.AddressNotFound -> stringResource(Res.string.travel_not_found)
        TravelResult.Refused, TravelResult.NoKey -> stringResource(Res.string.travel_refused)
        TravelResult.Unavailable -> stringResource(Res.string.travel_unavailable)
    }

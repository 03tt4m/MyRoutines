package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.start
import it.matteopinna.myroutines.feature.routines.resources.start_variant
import it.matteopinna.myroutines.feature.routines.resources.today_abandoned
import it.matteopinna.myroutines.feature.routines.resources.today_completed
import it.matteopinna.myroutines.feature.routines.resources.today_in_progress
import it.matteopinna.myroutines.feature.routines.resources.today_partial
import it.matteopinna.myroutines.feature.routines.resources.today_planned
import it.matteopinna.myroutines.feature.routines.resources.today_skipped
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StartButton(routine: Routine, onStart: (Variant) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    Button(onClick = { onStart(routine.defaultVariant) }) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(Res.string.start), Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
    if (!routine.hasVariantChoice) return
    Box {
        TextButton(onClick = { choosing = true }) {
            Text(stringResource(Res.string.start_variant))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
            routine.variants.forEach { variant ->
                val minutes = routine.minutesFor(variant)
                DropdownMenuItem(
                    text = {
                        Text(
                            variantName(variant, routine) + (minutes?.let { " · ${minutesText(it)}" } ?: ""),
                        )
                    },
                    onClick = {
                        choosing = false
                        onStart(variant)
                    },
                )
            }
        }
    }
}

@Composable
internal fun statusText(item: RoutineItem): String? =
    when {
        item.active != null -> {
            stringResource(
                Res.string.today_in_progress,
                item.active.doneCount,
                item.active.stepCount,
            )
        }

        item.todayState == RunState.COMPLETED -> {
            stringResource(Res.string.today_completed)
        }

        item.todayState == RunState.PARTIAL -> {
            stringResource(Res.string.today_partial)
        }

        item.todayState == RunState.SKIPPED -> {
            stringResource(Res.string.today_skipped)
        }

        item.todayState == RunState.ABANDONED -> {
            stringResource(Res.string.today_abandoned)
        }

        item.plannedToday -> {
            stringResource(Res.string.today_planned)
        }

        else -> {
            null
        }
    }

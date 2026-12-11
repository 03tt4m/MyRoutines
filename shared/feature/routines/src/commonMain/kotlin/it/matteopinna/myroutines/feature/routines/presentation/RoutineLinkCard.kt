package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.LinkMode
import it.matteopinna.myroutines.feature.routines.domain.LinkedSteps
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineLink
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.link_changed
import it.matteopinna.myroutines.feature.routines.resources.link_create
import it.matteopinna.myroutines.feature.routines.resources.link_create_hint
import it.matteopinna.myroutines.feature.routines.resources.link_following
import it.matteopinna.myroutines.feature.routines.resources.link_hint
import it.matteopinna.myroutines.feature.routines.resources.link_keep
import it.matteopinna.myroutines.feature.routines.resources.link_mode_ask
import it.matteopinna.myroutines.feature.routines.resources.link_mode_auto
import it.matteopinna.myroutines.feature.routines.resources.link_source_gone
import it.matteopinna.myroutines.feature.routines.resources.link_unlink
import it.matteopinna.myroutines.feature.routines.resources.link_update
import org.jetbrains.compose.resources.stringResource

/**
 * The tie between routines (ADR 0022): a routine can start a linked copy; a linked copy says what it
 * follows. Choices change the draft and are kept by "Salva".
 */
@Composable
internal fun RoutineLinkCard(
    routine: Routine,
    source: Routine?,
    onUpdate: ((Routine) -> Routine) -> Unit,
    onCreateCopy: () -> Unit,
) {
    EditorCard {
        routine.link?.let { LinkSettings(routine, it, source, onUpdate) }
        OutlinedButton(onClick = onCreateCopy) { Text(stringResource(Res.string.link_create)) }
        Hint(stringResource(Res.string.link_create_hint))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkSettings(
    routine: Routine,
    link: RoutineLink,
    source: Routine?,
    onUpdate: ((Routine) -> Routine) -> Unit,
) {
    if (source == null) {
        Hint(stringResource(Res.string.link_source_gone))
    } else {
        Text(stringResource(Res.string.link_following, source.title), style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            LinkMode.entries.forEach { mode ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = mode == link.mode,
                    onClick = { onUpdate { it.copy(link = it.link?.copy(mode = mode)) } },
                    label = {
                        val text = if (mode == LinkMode.ASK) Res.string.link_mode_ask else Res.string.link_mode_auto
                        Text(stringResource(text))
                    },
                )
            }
        }
        Hint(stringResource(Res.string.link_hint))
        if (LinkedSteps.isPending(source, routine)) PendingUpdate(source, onUpdate)
    }
    TextButton(onClick = { onUpdate { it.copy(link = null) } }) { Text(stringResource(Res.string.link_unlink)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingUpdate(source: Routine, onUpdate: ((Routine) -> Routine) -> Unit) {
    Text(
        stringResource(Res.string.link_changed),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Button(onClick = { onUpdate { LinkedSteps.update(source, it) } }) {
            Text(stringResource(Res.string.link_update))
        }
        TextButton(onClick = { onUpdate { LinkedSteps.keep(source, it) } }) {
            Text(stringResource(Res.string.link_keep))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

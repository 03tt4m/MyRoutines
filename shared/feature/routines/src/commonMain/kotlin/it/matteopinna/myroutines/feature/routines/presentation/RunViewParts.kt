package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.routines.domain.Variant
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.abandon_text
import it.matteopinna.myroutines.feature.routines.resources.abandon_title
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.run_save_template
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_text
import it.matteopinna.myroutines.feature.routines.resources.run_save_template_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** Back, title with the version (changeable while the run is active) and the time spent. */
@Composable
internal fun RunHeader(
    state: RunUiState,
    now: Instant,
    onClose: () -> Unit,
    onChangeVariant: (Variant) -> Unit,
) {
    val run = state.run
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Column(Modifier.weight(1f)) {
            Text(run.title, style = MaterialTheme.typography.titleLarge)
            if (run.state.isActive && state.routine != null) {
                VariantMenu(run.variant, state.routine, onSelected = onChangeVariant)
            } else {
                Text(
                    variantName(run.variant, state.routine) + " · " + stringResource(run.state.label()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(clockText(run.activeTimeAt(now)), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
internal fun AbandonRunDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Res.string.abandon_title),
        text = stringResource(Res.string.abandon_text),
        confirm = stringResource(Res.string.abandon),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
internal fun SaveTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(Res.string.run_save_template_title),
        text = stringResource(Res.string.run_save_template_text),
        confirm = stringResource(Res.string.run_save_template),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

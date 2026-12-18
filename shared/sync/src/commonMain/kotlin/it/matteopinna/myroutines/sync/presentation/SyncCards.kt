package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.sync.SyncConflict
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_conflicts_hint
import it.matteopinna.myroutines.sync.resources.sync_conflicts_title
import it.matteopinna.myroutines.sync.resources.sync_dismiss_all
import it.matteopinna.myroutines.sync.resources.sync_not_configured
import it.matteopinna.myroutines.sync.resources.sync_session_expired
import it.matteopinna.myroutines.sync.resources.sync_sign_in
import it.matteopinna.myroutines.sync.resources.sync_signed_in_as
import it.matteopinna.myroutines.sync.resources.sync_signed_out_hint
import it.matteopinna.myroutines.sync.resources.sync_signing_in
import org.jetbrains.compose.resources.stringResource

/** Sign-in, state of the synchronisation and the Wi-Fi only choice on phones. */
@Composable
internal fun SyncAccountCard(
    status: SyncStatus,
    pending: Long,
    signingIn: Boolean,
    wifiOnly: Boolean,
    viewModel: SyncViewModel,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    SectionCard {
        val account = status.account
        when {
            !status.configured -> {
                Hint(stringResource(Res.string.sync_not_configured))
            }

            account == null -> {
                if (status.problem == SyncProblem.SIGNED_OUT) {
                    Problem(stringResource(Res.string.sync_session_expired))
                } else {
                    Hint(stringResource(Res.string.sync_signed_out_hint))
                }
                Button(onClick = onSignIn, enabled = !signingIn) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (signingIn) Res.string.sync_signing_in else Res.string.sync_sign_in))
                }
            }

            else -> {
                Text(
                    stringResource(Res.string.sync_signed_in_as, account.email),
                    style = MaterialTheme.typography.bodyLarge,
                )
                StatusLines(status, pending, viewModel.rejected.collectAsStateWithLifecycle().value)
                ActionRow(
                    running = status.running,
                    onSync = viewModel::syncNow,
                    onSignOut = onSignOut,
                )
            }
        }
        if (AppTheme.platformStyle == PlatformStyle.MOBILE) {
            WifiOnlyRow(checked = wifiOnly, onChange = viewModel::setWifiOnly)
        }
    }
}

/** The versions set aside by the synchronisation, to restore or dismiss. */
@Composable
internal fun SyncConflictsCard(
    conflicts: List<SyncConflict>,
    tableLabel: (String) -> String,
    viewModel: SyncViewModel,
) {
    SettingsHeading(stringResource(Res.string.sync_conflicts_title))
    SectionCard {
        Hint(stringResource(Res.string.sync_conflicts_hint))
        conflicts.forEach { conflict ->
            ConflictRow(
                conflict = conflict,
                tableLabel = tableLabel(conflict.table),
                onRestore = { viewModel.restore(conflict) },
                onDismiss = { viewModel.dismiss(conflict) },
            )
        }
        if (conflicts.size > 1) {
            TextButton(onClick = viewModel::dismissAll) { Text(stringResource(Res.string.sync_dismiss_all)) }
        }
    }
}

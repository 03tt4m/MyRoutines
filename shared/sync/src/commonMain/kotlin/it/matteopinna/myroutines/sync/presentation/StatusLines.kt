package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.sync.ConflictReason
import it.matteopinna.myroutines.database.sync.ConflictSide
import it.matteopinna.myroutines.database.sync.SyncConflict
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.sync_all_sent
import it.matteopinna.myroutines.sync.resources.sync_conflict_constraint
import it.matteopinna.myroutines.sync.resources.sync_conflict_local
import it.matteopinna.myroutines.sync.resources.sync_conflict_parent
import it.matteopinna.myroutines.sync.resources.sync_conflict_remote
import it.matteopinna.myroutines.sync.resources.sync_dismiss
import it.matteopinna.myroutines.sync.resources.sync_last
import it.matteopinna.myroutines.sync.resources.sync_never
import it.matteopinna.myroutines.sync.resources.sync_now
import it.matteopinna.myroutines.sync.resources.sync_pending
import it.matteopinna.myroutines.sync.resources.sync_problem_local
import it.matteopinna.myroutines.sync.resources.sync_problem_offline
import it.matteopinna.myroutines.sync.resources.sync_problem_quota
import it.matteopinna.myroutines.sync.resources.sync_problem_reset
import it.matteopinna.myroutines.sync.resources.sync_problem_server
import it.matteopinna.myroutines.sync.resources.sync_rejected
import it.matteopinna.myroutines.sync.resources.sync_restore
import it.matteopinna.myroutines.sync.resources.sync_running
import it.matteopinna.myroutines.sync.resources.sync_sign_out
import it.matteopinna.myroutines.sync.resources.sync_untitled
import it.matteopinna.myroutines.sync.resources.sync_wifi_only
import it.matteopinna.myroutines.sync.resources.sync_wifi_only_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StatusLines(status: SyncStatus, pending: Long, rejected: Long = 0) {
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val last = status.lastSuccessAt
        Hint(
            when {
                status.running -> stringResource(Res.string.sync_running)
                last == null -> stringResource(Res.string.sync_never)
                else -> stringResource(Res.string.sync_last, dateTime(last))
            },
        )
        Hint(
            if (pending >
                0
            ) {
                stringResource(Res.string.sync_pending, pending.toInt())
            } else {
                stringResource(Res.string.sync_all_sent)
            },
        )
        if (rejected > 0) Problem(stringResource(Res.string.sync_rejected, rejected.toInt()))
        when (status.problem) {
            SyncProblem.OFFLINE -> {
                Problem(stringResource(Res.string.sync_problem_offline))
            }

            SyncProblem.QUOTA -> {
                Problem(
                    stringResource(Res.string.sync_problem_quota, status.pausedUntil?.let { dateTime(it) }.orEmpty()),
                )
            }

            SyncProblem.SERVER -> {
                Problem(stringResource(Res.string.sync_problem_server))
            }

            SyncProblem.LOCAL -> {
                Problem(stringResource(Res.string.sync_problem_local))
            }

            SyncProblem.CLOUD_RESET -> {
                Problem(stringResource(Res.string.sync_problem_reset))
            }

            SyncProblem.SIGNED_OUT, null -> {
                Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionRow(running: Boolean, onSync: () -> Unit, onSignOut: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Button(onClick = onSync, enabled = !running) {
            if (running) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.sync_now))
        }
        OutlinedButton(onClick = onSignOut) {
            Icon(Icons.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.sync_sign_out))
        }
    }
}

@Composable
internal fun WifiOnlyRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.sync_wifi_only), style = MaterialTheme.typography.bodyLarge)
            Hint(stringResource(Res.string.sync_wifi_only_hint))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun ConflictRow(conflict: SyncConflict, tableLabel: String, onRestore: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(conflict.title ?: stringResource(Res.string.sync_untitled), style = MaterialTheme.typography.bodyLarge)
        val origin =
            when (conflict.reason) {
                ConflictReason.CONSTRAINT -> {
                    stringResource(Res.string.sync_conflict_constraint)
                }

                ConflictReason.MISSING_PARENT -> {
                    stringResource(Res.string.sync_conflict_parent)
                }

                ConflictReason.CONCURRENT_EDIT -> {
                    stringResource(
                        if (conflict.loser ==
                            ConflictSide.LOCAL
                        ) {
                            Res.string.sync_conflict_local
                        } else {
                            Res.string.sync_conflict_remote
                        },
                    )
                }
            }
        Hint("$tableLabel · $origin · ${dateTime(conflict.createdAt)}")
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            if (conflict.reason == ConflictReason.CONCURRENT_EDIT) {
                TextButton(onClick = onRestore) { Text(stringResource(Res.string.sync_restore)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.sync_dismiss)) }
        }
    }
}

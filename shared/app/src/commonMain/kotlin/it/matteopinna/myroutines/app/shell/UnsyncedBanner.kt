package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.sync_banner_offline
import it.matteopinna.myroutines.app.resources.sync_banner_offline_pending
import it.matteopinna.myroutines.app.resources.sync_banner_waiting
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncStatus
import org.jetbrains.compose.resources.stringResource

/** Why the data on this device may be ahead of the cloud, and how many changes wait to be sent. */
internal sealed interface Unsynced {
    data class Offline(
        val pending: Long,
    ) : Unsynced

    /** The cloud cannot be reached for another reason (server, free quota) and changes are waiting. */
    data class Waiting(
        val pending: Long,
    ) : Unsynced
}

/**
 * Null while everything is fine or the problem is another one (an expired session has its own banner, an app
 * that is not linked to the cloud has nothing to send).
 */
internal fun unsynced(status: SyncStatus, pending: Long): Unsynced? =
    when {
        !status.configured || status.account == null -> {
            null
        }

        status.problem == SyncProblem.OFFLINE -> {
            Unsynced.Offline(pending)
        }

        pending > 0 && (status.problem == SyncProblem.SERVER || status.problem == SyncProblem.QUOTA) -> {
            Unsynced.Waiting(pending)
        }

        else -> {
            null
        }
    }

/** Shown above every page while changes cannot reach the cloud; a tap leads to Settings. */
@Composable
internal fun UnsyncedBanner(state: Unsynced, onClick: () -> Unit) {
    val text =
        when (state) {
            is Unsynced.Offline -> {
                if (state.pending > 0) {
                    stringResource(Res.string.sync_banner_offline_pending, state.pending.toInt())
                } else {
                    stringResource(Res.string.sync_banner_offline)
                }
            }

            is Unsynced.Waiting -> {
                stringResource(Res.string.sync_banner_waiting, state.pending.toInt())
            }
        }
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.statusBarsPadding().padding(AppTheme.spacing.item),
        )
    }
}

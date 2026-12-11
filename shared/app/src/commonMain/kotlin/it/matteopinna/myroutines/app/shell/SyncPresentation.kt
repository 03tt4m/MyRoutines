package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.sync_quick
import it.matteopinna.myroutines.app.resources.sync_quick_done
import it.matteopinna.myroutines.app.resources.sync_quick_local
import it.matteopinna.myroutines.app.resources.sync_quick_offline
import it.matteopinna.myroutines.app.resources.sync_quick_quota
import it.matteopinna.myroutines.app.resources.sync_quick_running
import it.matteopinna.myroutines.app.resources.sync_quick_server
import it.matteopinna.myroutines.app.resources.sync_quick_signed_out
import it.matteopinna.myroutines.app.windows.SyncQuickAction
import it.matteopinna.myroutines.app.windows.SyncQuickStatus
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val STATUS_OK = 0xFF7BE0B0
private const val STATUS_WAITING = 0xFFFFD36B
private const val STATUS_ACTION = 0xFFFFAA6B
private const val STATUS_ERROR = 0xFFFFB4AB

/** Icon, label and colour of the quick sync button for each state. */
internal fun syncPresentation(status: SyncQuickStatus): Triple<ImageVector, StringResource, Color?> =
    when (status) {
        SyncQuickStatus.IDLE -> {
            Triple(Icons.Rounded.Refresh, Res.string.sync_quick, null)
        }

        SyncQuickStatus.RUNNING -> {
            Triple(Icons.Rounded.Refresh, Res.string.sync_quick_running, null)
        }

        SyncQuickStatus.DONE -> {
            Triple(Icons.Rounded.CheckCircle, Res.string.sync_quick_done, Color(STATUS_OK))
        }

        SyncQuickStatus.OFFLINE -> {
            Triple(Icons.Rounded.Warning, Res.string.sync_quick_offline, Color(STATUS_WAITING))
        }

        SyncQuickStatus.QUOTA -> {
            Triple(Icons.Rounded.Warning, Res.string.sync_quick_quota, Color(STATUS_WAITING))
        }

        SyncQuickStatus.SIGNED_OUT -> {
            Triple(Icons.Rounded.Warning, Res.string.sync_quick_signed_out, Color(STATUS_ACTION))
        }

        SyncQuickStatus.SERVER -> {
            Triple(Icons.Rounded.Warning, Res.string.sync_quick_server, Color(STATUS_ACTION))
        }

        SyncQuickStatus.LOCAL -> {
            Triple(Icons.Rounded.Warning, Res.string.sync_quick_local, Color(STATUS_ERROR))
        }
    }

@Composable
internal fun SidebarItem(destination: Destination, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (selected) colors.primary else colors.onSurfaceVariant
    val label = stringResource(destination.label)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(0.dp))
                .background(if (selected) colors.surfaceContainerHigh else Color.Transparent)
                .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Icon(
            destination.icon,
            contentDescription = if (compact) label else null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        if (!compact) {
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        when (destination) {
            Destination.NOTIFICATIONS -> UnreadBadge(unreadNotifications())
            Destination.INBOX -> UnreadBadge(inboxToSort())
            else -> Unit
        }
    }
}

/** Toolbar "sync now": the icon spins while a pass runs, then the outcome stays visible for a few seconds. */
@Composable
internal fun SyncQuickRow(action: SyncQuickAction, compact: Boolean) {
    val status by action.status.collectAsState()
    val colors = MaterialTheme.colorScheme
    val (icon, label, tint) = syncPresentation(status)
    val description = stringResource(label)
    val iconTint = tint ?: colors.onSurface
    if (compact) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconButton(onClick = action::request) {
                Icon(icon, contentDescription = description, tint = iconTint)
            }
        }
    } else {
        OutlinedButton(onClick = action::request, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = iconTint)
            Spacer(Modifier.width(8.dp))
            Text(
                description,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                color = iconTint,
            )
        }
    }
}

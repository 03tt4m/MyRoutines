package it.matteopinna.myroutines.app.shell

import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

private const val MOST_SHOWN = 99

/** How many entries of the notification centre have not been read yet. */
@Composable
internal fun unreadNotifications(): Long {
    val center = koinInject<NotificationCenter>()
    val count by remember(center) { center.observeUnreadCount() }.collectAsStateWithLifecycle(0L)
    return count
}

/** How many captures wait in the Inbox to be sorted. */
@Composable
internal fun inboxToSort(): Long {
    val inbox = koinInject<InboxRepository>()
    val count by remember(inbox) { inbox.observeOpen().map { it.size.toLong() } }.collectAsStateWithLifecycle(0L)
    return count
}

/** Nothing when everything has been read. */
@Composable
internal fun UnreadBadge(count: Long) {
    if (count > 0) Badge { Text(if (count > MOST_SHOWN) "$MOST_SHOWN+" else count.toString()) }
}

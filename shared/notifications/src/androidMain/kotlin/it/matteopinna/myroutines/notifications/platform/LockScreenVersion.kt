package it.matteopinna.myroutines.notifications.platform

import android.app.Notification
import android.content.Context
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.hidden_notification
import org.jetbrains.compose.resources.getString

/**
 * With the screen locked the system shows the generic version, if the person asked it to hide sensitive content;
 * with the screen unlocked it shows the notification as it is.
 */
suspend fun Notification.Builder.hideOnLockScreen(context: Context, channel: String, smallIcon: Int) {
    setVisibility(Notification.VISIBILITY_PRIVATE)
    setPublicVersion(
        Notification
            .Builder(context, channel)
            .setSmallIcon(smallIcon)
            .setContentTitle(getString(Res.string.hidden_notification))
            .build(),
    )
}

package it.matteopinna.myroutines.notifications.presentation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import it.matteopinna.myroutines.notifications.platform.AndroidNotificationPoster
import it.matteopinna.myroutines.notifications.platform.TimerDoNotDisturb
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.battery_free
import it.matteopinna.myroutines.notifications.resources.battery_limited
import it.matteopinna.myroutines.notifications.resources.battery_open
import it.matteopinna.myroutines.notifications.resources.channel_timer
import it.matteopinna.myroutines.notifications.resources.dnd_grant
import it.matteopinna.myroutines.notifications.resources.dnd_hint
import it.matteopinna.myroutines.notifications.resources.dnd_switch
import it.matteopinna.myroutines.notifications.resources.notifications_allow
import it.matteopinna.myroutines.notifications.resources.notifications_blocked
import it.matteopinna.myroutines.notifications.resources.sound_hint
import it.matteopinna.myroutines.notifications.resources.sound_reminders
import it.matteopinna.myroutines.notifications.resources.sound_timer
import it.matteopinna.myroutines.notifications.resources.system_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private fun Context.notificationsAllowed() = getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun Context.batteryUnrestricted() =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

@Composable
internal actual fun SystemRestrictionsCard() {
    val context = LocalContext.current
    val dnd = koinInject<TimerDoNotDisturb>()
    var unrestricted by remember { mutableStateOf(context.batteryUnrestricted()) }
    var allowed by remember { mutableStateOf(context.notificationsAllowed()) }
    var access by remember { mutableStateOf(dnd.hasAccess) }
    var enabled by remember { mutableStateOf(dnd.enabled) }
    // Both are changed in the system settings, so they are read again on the way back.
    LifecycleResumeEffect(Unit) {
        unrestricted = context.batteryUnrestricted()
        allowed = context.notificationsAllowed()
        access = dnd.hasAccess
        onPauseOrDispose {}
    }
    val open = { action: String -> context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    SectionCard {
        Text(stringResource(Res.string.system_title))
        if (!allowed) {
            Hint(stringResource(Res.string.notifications_blocked))
            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            ) { Text(stringResource(Res.string.notifications_allow)) }
        }
        if (unrestricted) {
            Hint(stringResource(Res.string.battery_free))
        } else {
            Hint(stringResource(Res.string.battery_limited))
            OutlinedButton(onClick = { open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }) {
                Text(stringResource(Res.string.battery_open))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.dnd_switch), Modifier.weight(1f))
            Switch(
                checked = enabled && access,
                enabled = access,
                onCheckedChange = {
                    dnd.enabled = it
                    enabled = it
                },
            )
        }
        Hint(stringResource(Res.string.dnd_hint))
        ChannelSoundButtons(context)
        if (!access) {
            OutlinedButton(onClick = { open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) }) {
                Text(stringResource(Res.string.dnd_grant))
            }
        }
    }
}

/** The sound of a channel is chosen in the system settings: one button for the reminders, one for the timer. */
@Composable
private fun ChannelSoundButtons(context: Context) {
    val poster = koinInject<NotificationPoster>() as? AndroidNotificationPoster
    val scope = rememberCoroutineScope()
    val timerName = stringResource(Res.string.channel_timer)
    Hint(stringResource(Res.string.sound_hint))
    OutlinedButton(onClick = {
        scope.launch {
            poster?.ensureChannels()
            context.openChannelSettings(AndroidNotificationPoster.CHANNEL)
        }
    }) { Text(stringResource(Res.string.sound_reminders)) }
    OutlinedButton(onClick = {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(TIMER_CHANNEL) == null) {
            val channel = NotificationChannel(TIMER_CHANNEL, timerName, NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel.apply { enableVibration(true) })
        }
        context.openChannelSettings(TIMER_CHANNEL)
    }) { Text(stringResource(Res.string.sound_timer)) }
}

private fun Context.openChannelSettings(channelId: String) {
    val intent =
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

/** The id the timer module gives to its standard alert channel (ADR 0027). */
private const val TIMER_CHANNEL = "timer_alerts"

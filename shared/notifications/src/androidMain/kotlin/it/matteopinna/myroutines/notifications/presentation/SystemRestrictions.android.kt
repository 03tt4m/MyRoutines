package it.matteopinna.myroutines.notifications.presentation

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.notifications.platform.TimerDoNotDisturb
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.battery_free
import it.matteopinna.myroutines.notifications.resources.battery_limited
import it.matteopinna.myroutines.notifications.resources.battery_open
import it.matteopinna.myroutines.notifications.resources.dnd_grant
import it.matteopinna.myroutines.notifications.resources.dnd_hint
import it.matteopinna.myroutines.notifications.resources.dnd_switch
import it.matteopinna.myroutines.notifications.resources.system_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private fun Context.batteryUnrestricted() =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

@Composable
internal actual fun SystemRestrictionsCard() {
    val context = LocalContext.current
    val dnd = koinInject<TimerDoNotDisturb>()
    var unrestricted by remember { mutableStateOf(context.batteryUnrestricted()) }
    var access by remember { mutableStateOf(dnd.hasAccess) }
    var enabled by remember { mutableStateOf(dnd.enabled) }
    // Both are changed in the system settings, so they are read again on the way back.
    LifecycleResumeEffect(Unit) {
        unrestricted = context.batteryUnrestricted()
        access = dnd.hasAccess
        onPauseOrDispose {}
    }
    val open = { action: String -> context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    SectionCard {
        Text(stringResource(Res.string.system_title))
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
        if (!access) {
            OutlinedButton(onClick = { open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) }) {
                Text(stringResource(Res.string.dnd_grant))
            }
        }
    }
}

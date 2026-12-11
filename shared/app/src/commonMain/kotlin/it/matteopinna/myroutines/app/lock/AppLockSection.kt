package it.matteopinna.myroutines.app.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.lock_delay
import it.matteopinna.myroutines.app.resources.lock_delay_minutes
import it.matteopinna.myroutines.app.resources.lock_failed
import it.matteopinna.myroutines.app.resources.lock_no_protection
import it.matteopinna.myroutines.app.resources.lock_reason_change
import it.matteopinna.myroutines.app.resources.lock_setting
import it.matteopinna.myroutines.app.resources.lock_setting_hint
import it.matteopinna.myroutines.core.lock.AppLockController
import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.core.lock.AppLockSettings
import it.matteopinna.myroutines.core.lock.AuthResult
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun AppLockSection() {
    val authenticator = LocalDeviceAuthenticator.current ?: return
    val repository = koinInject<AppLockRepository>()
    val controller = koinInject<AppLockController>()
    val settings by remember { repository.observe() }.collectAsStateWithLifecycle(AppLockSettings())
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf<AuthResult?>(null) }
    val reason = stringResource(Res.string.lock_reason_change)

    // Turning it on and off both ask who you are: nobody else can remove the lock from an open app.
    fun change(enabled: Boolean) {
        scope.launch {
            val result = authenticator.authenticate(reason)
            problem = result
            val allowed = result == AuthResult.SUCCESS || (!enabled && result == AuthResult.UNAVAILABLE)
            if (!allowed) return@launch
            controller.unlock()
            repository.setEnabled(enabled)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        LockSwitch(settings.enabled, ::change)
        when (problem) {
            AuthResult.UNAVAILABLE -> Problem(stringResource(Res.string.lock_no_protection))
            AuthResult.ERROR -> Problem(stringResource(Res.string.lock_failed))
            else -> Unit
        }
        if (settings.enabled) {
            DelayChoices(settings.delayMinutes) { scope.launch { repository.setDelayMinutes(it) } }
        }
    }
}

@Composable
private fun LockSwitch(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.lock_setting), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(Res.string.lock_setting_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun DelayChoices(selected: Int, onSelect: (Int) -> Unit) {
    Text(stringResource(Res.string.lock_delay), style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        AppLockSettings.DELAY_CHOICES.forEach { minutes ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == minutes,
                onClick = { onSelect(minutes) },
                label = { Text(stringResource(Res.string.lock_delay_minutes, minutes)) },
            )
        }
    }
}

@Composable
private fun Problem(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

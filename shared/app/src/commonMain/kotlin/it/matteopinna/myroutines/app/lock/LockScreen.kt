package it.matteopinna.myroutines.app.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.lock_failed
import it.matteopinna.myroutines.app.resources.lock_reason
import it.matteopinna.myroutines.app.resources.lock_title
import it.matteopinna.myroutines.app.resources.lock_unlock
import it.matteopinna.myroutines.core.lock.AuthResult
import it.matteopinna.myroutines.core.lock.DeviceAuthenticator
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LockScreen(authenticator: DeviceAuthenticator, promptAtOnce: Boolean, onUnlocked: () -> Unit) {
    val reason = stringResource(Res.string.lock_reason)
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    suspend fun ask() {
        if (asking) return
        asking = true
        failed = false
        when (authenticator.authenticate(reason)) {
            // Without a device protection there is nothing to ask: the lock cannot keep anyone out.
            AuthResult.SUCCESS, AuthResult.UNAVAILABLE -> onUnlocked()

            AuthResult.ERROR -> failed = true

            AuthResult.CANCELLED -> Unit
        }
        asking = false
    }

    LaunchedEffect(Unit) { if (promptAtOnce) ask() }
    Column(
        modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.lock_title), style = MaterialTheme.typography.titleLarge)
        if (failed) {
            Text(
                stringResource(Res.string.lock_failed),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        Button(onClick = { scope.launch { ask() } }, enabled = !asking) {
            Text(stringResource(Res.string.lock_unlock))
        }
    }
}

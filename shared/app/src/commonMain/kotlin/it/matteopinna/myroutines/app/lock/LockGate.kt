package it.matteopinna.myroutines.app.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.lock.AppLockController
import it.matteopinna.myroutines.core.lock.AppLockRepository
import org.koin.compose.koinInject

/**
 * Shows [content] only when the lock is off or already passed. The saveable state of [content] survives a lock,
 * so unlocking goes back to the same screen. [promptAtOnce] opens the system prompt without waiting for a tap.
 */
@Composable
internal fun LockGate(promptAtOnce: Boolean, content: @Composable () -> Unit) {
    val authenticator = LocalDeviceAuthenticator.current
    val repository = koinInject<AppLockRepository>()
    val controller = koinInject<AppLockController>()
    val settings by remember { repository.observe() }.collectAsStateWithLifecycle(null)
    val unlocked by controller.unlocked.collectAsStateWithLifecycle()
    val holder = rememberSaveableStateHolder()

    // Nothing is drawn until the choice of this device has been read.
    val current = settings ?: return
    SideEffect { controller.delay = current.delay }
    if (authenticator != null && current.enabled && !unlocked) {
        LockScreen(authenticator, promptAtOnce, onUnlocked = controller::unlock)
    } else {
        holder.SaveableStateProvider("app") { content() }
    }
}

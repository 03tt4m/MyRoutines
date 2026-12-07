package it.matteopinna.myroutines.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.windows.MiniMode
import it.matteopinna.myroutines.core.lock.AppLockController
import it.matteopinna.myroutines.core.lock.AppLockRepository
import kotlinx.coroutines.delay
import org.koin.core.Koin
import kotlin.time.Duration.Companion.seconds

private val SESSION_CHECK = 5.seconds

/** Tells the lock when the main window is out of sight: hidden, minimised or behind a locked Windows session. */
@Composable
internal fun FollowAbsence(lock: AppLockController, windowHidden: Boolean) {
    var sessionLocked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            sessionLocked = WindowsSession.isLocked()
            delay(SESSION_CHECK)
        }
    }
    val away = windowHidden || sessionLocked
    LaunchedEffect(away) { if (away) lock.left() else lock.returned() }
}

/**
 * The mini window shows tasks without passing the lock screen, so while the app is locked only the capture box
 * opens there; the rest goes through the main window.
 */
internal suspend fun miniAllowed(koin: Koin, mode: MiniMode): Boolean {
    if (mode == MiniMode.CAPTURE || !koin.get<AppLockRepository>().current().enabled) return true
    val lock = koin.get<AppLockController>()
    lock.lockIfExpired()
    return lock.unlocked.value
}

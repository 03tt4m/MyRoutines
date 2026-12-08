package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/** What Ctrl+A selects on the screen in view, for when no focused control has used the key. */
class SelectAllTarget {
    private var action: (() -> Unit)? = null

    fun selectAll(): Boolean {
        action?.invoke() ?: return false
        return true
    }

    fun register(onSelectAll: () -> Unit) {
        action = onSelectAll
    }

    fun unregister(onSelectAll: () -> Unit) {
        if (action === onSelectAll) action = null
    }
}

val LocalSelectAll = staticCompositionLocalOf { SelectAllTarget() }

/** Offers [onSelectAll] to the window while this part of the screen is shown. */
@Composable
fun SelectAllShortcut(onSelectAll: () -> Unit) {
    val target = LocalSelectAll.current
    val latest by rememberUpdatedState(onSelectAll)
    DisposableEffect(target) {
        val action = { latest() }
        target.register(action)
        onDispose { target.unregister(action) }
    }
}

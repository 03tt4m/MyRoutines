package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The form that is open, if any. Whoever moves to another section asks it first, so that unsaved changes are
 * confirmed and a new element nobody saved does not stay behind.
 */
class LeaveGuard {
    private val open = mutableListOf<(() -> Unit) -> Unit>()

    /** [ask] receives what to do once the form may be left. Returns how to withdraw it. */
    fun register(ask: (() -> Unit) -> Unit): () -> Unit {
        open += ask
        return { open -= ask }
    }

    fun leave(proceed: () -> Unit) {
        val ask = open.lastOrNull() ?: return proceed()
        ask(proceed)
    }
}

val LocalLeaveGuard = staticCompositionLocalOf { LeaveGuard() }

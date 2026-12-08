package it.matteopinna.myroutines.designsystem.component

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Whether what a form holds ([current]) differs from what was loaded into it ([mark]). */
class EditTracker<T : Any>(
    current: Flow<T?>,
    scope: CoroutineScope,
) {
    private val original = MutableStateFlow<T?>(null)

    val dirty: StateFlow<Boolean> =
        combine(current, original) { now, start -> now != null && start != null && now != start }
            .stateIn(scope, SharingStarted.Eagerly, false)

    fun mark(value: T?) {
        original.value = value
    }
}

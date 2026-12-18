package it.matteopinna.myroutines.app.windows

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** The operating system side of global shortcuts. The real one calls Win32; tests use a fake. */
interface HotkeyBackend {
    val isSupported: Boolean

    /** Called with the id given to [register] each time the combination is pressed. */
    var onPressed: (Int) -> Unit

    /** False when another program already owns the combination. */
    fun register(id: Int, chord: KeyChord): Boolean

    fun unregister(id: Int)
}

/** Keeps the registered shortcuts equal to the user's bindings and reports which ones Windows accepted. */
class HotkeyManager(
    private val backend: HotkeyBackend,
    private val scope: CoroutineScope,
) {
    private val mutableStates = MutableStateFlow<Map<ShortcutAction, ShortcutState>>(emptyMap())
    val states: StateFlow<Map<ShortcutAction, ShortcutState>> = mutableStates

    private val mutableTriggers = MutableSharedFlow<ShortcutAction>(extraBufferCapacity = TRIGGER_BUFFER)
    val triggers: Flow<ShortcutAction> = mutableTriggers

    init {
        backend.onPressed = { id -> ShortcutAction.entries.getOrNull(id)?.let(mutableTriggers::tryEmit) }
    }

    fun start(bindings: Flow<ShortcutBindings>): Job =
        scope.launch { bindings.distinctUntilChanged().collect(::apply) }

    private var latest: ShortcutBindings? = null
    private var paused = false

    /**
     * While the user records a new combination the registered shortcuts are released: Windows would
     * otherwise deliver the pressed keys to the old action and the recorder would never see them.
     */
    @Synchronized
    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        if (!backend.isSupported) return
        if (value) {
            ShortcutAction.entries.forEach { backend.unregister(it.ordinal) }
        } else {
            latest?.let(::apply)
        }
    }

    @Synchronized
    private fun apply(bindings: ShortcutBindings) {
        latest = bindings
        if (!backend.isSupported) {
            mutableStates.value = ShortcutAction.entries.associateWith { ShortcutState.UNAVAILABLE }
            return
        }
        ShortcutAction.entries.forEach { backend.unregister(it.ordinal) }
        if (paused) return
        mutableStates.value =
            ShortcutAction.entries.associateWith { action ->
                if (backend.register(action.ordinal, bindings.chordFor(action))) {
                    ShortcutState.ACTIVE
                } else {
                    ShortcutState.TAKEN
                }
            }
    }

    private companion object {
        const val TRIGGER_BUFFER = 8
    }
}

/** Used where global shortcuts do not exist (not Windows, or the native layer failed to load). */
object UnsupportedHotkeyBackend : HotkeyBackend {
    override val isSupported = false
    override var onPressed: (Int) -> Unit = {}

    override fun register(id: Int, chord: KeyChord) = false

    override fun unregister(id: Int) = Unit
}

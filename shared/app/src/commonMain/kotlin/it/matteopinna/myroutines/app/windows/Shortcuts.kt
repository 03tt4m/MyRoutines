package it.matteopinna.myroutines.app.windows

/** What a global shortcut (or a tray entry) asks the app to do. */
enum class ShortcutAction(
    val default: KeyChord,
) {
    CAPTURE(KeyChord(ctrl = true, alt = true, key = "Space")),
    TIMER(KeyChord(ctrl = true, alt = true, key = "T")),
    FOCUS(KeyChord(ctrl = true, alt = true, key = "F")),
    TODAY(KeyChord(ctrl = true, alt = true, key = "D")),
    PLANNER(KeyChord(ctrl = true, alt = true, key = "P")),
    PALETTE(KeyChord(ctrl = true, alt = true, key = "K")),
}

/**
 * A key combination in a neutral form: the key is a name ("A", "5", "F3", "Space"), so the model has no
 * dependency on Compose or on Windows virtual-key codes.
 */
data class KeyChord(
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
    val win: Boolean = false,
    val key: String,
) {
    /** Global shortcuts need Ctrl, Alt or Win: Shift alone would steal normal typing. */
    val isValid: Boolean get() = (ctrl || alt || win) && key in KEYS

    fun format(): String =
        buildList {
            if (ctrl) add("Ctrl")
            if (alt) add("Alt")
            if (shift) add("Shift")
            if (win) add("Win")
            add(key)
        }.joinToString("+")

    companion object {
        val KEYS: Set<String> =
            (('A'..'Z') + ('0'..'9')).map { it.toString() }.toSet() +
                (1..12).map { "F$it" } + "Space"

        /** Inverse of [format]; null when the text is not a valid chord. */
        fun parse(text: String): KeyChord? {
            val parts = text.split('+').map { it.trim() }
            if (parts.size < 2) return null
            val mods = parts.dropLast(1)
            if (mods.any { it !in MODIFIERS } || mods.distinct().size != mods.size) return null
            val chord =
                KeyChord(
                    ctrl = "Ctrl" in mods,
                    alt = "Alt" in mods,
                    shift = "Shift" in mods,
                    win = "Win" in mods,
                    key = parts.last(),
                )
            return chord.takeIf { it.isValid }
        }

        private val MODIFIERS = setOf("Ctrl", "Alt", "Shift", "Win")
    }
}

/** Result of trying to assign a chord to an action. */
sealed interface ShortcutChange {
    data class Applied(
        val bindings: ShortcutBindings,
    ) : ShortcutChange

    data object Invalid : ShortcutChange

    /** [other] already uses the chord inside MyRoutines. */
    data class Duplicate(
        val other: ShortcutAction,
    ) : ShortcutChange
}

/** The shortcuts in force: the defaults plus the user's overrides. */
data class ShortcutBindings(
    private val overrides: Map<ShortcutAction, KeyChord> = emptyMap(),
) {
    fun chordFor(action: ShortcutAction): KeyChord = overrides[action] ?: action.default

    fun all(): Map<ShortcutAction, KeyChord> = ShortcutAction.entries.associateWith(::chordFor)

    fun isCustom(action: ShortcutAction): Boolean = action in overrides

    fun assign(action: ShortcutAction, chord: KeyChord): ShortcutChange {
        if (!chord.isValid) return ShortcutChange.Invalid
        val other = ShortcutAction.entries.firstOrNull { it != action && chordFor(it) == chord }
        if (other != null) return ShortcutChange.Duplicate(other)
        val next = if (chord == action.default) overrides - action else overrides + (action to chord)
        return ShortcutChange.Applied(ShortcutBindings(next))
    }

    internal fun encode(): String = overrides.entries.joinToString(";") { "${it.key.name}=${it.value.format()}" }

    internal companion object {
        /** Unknown actions, malformed chords and duplicates are dropped: the defaults take over. */
        fun decode(text: String?): ShortcutBindings {
            var bindings = ShortcutBindings()
            text?.split(';')?.filter { it.isNotBlank() }?.forEach { entry ->
                val (name, chordText) = entry.split('=', limit = 2).let { it.first() to it.getOrNull(1) }
                val action = ShortcutAction.entries.firstOrNull { it.name == name }
                val chord = chordText?.let(KeyChord::parse)
                if (action != null && chord != null) {
                    (bindings.assign(action, chord) as? ShortcutChange.Applied)?.let { bindings = it.bindings }
                }
            }
            return bindings
        }
    }
}

/** Whether Windows accepted a shortcut. */
enum class ShortcutState {
    ACTIVE,

    /** Another program already owns the combination. */
    TAKEN,

    /** The platform cannot register global shortcuts. */
    UNAVAILABLE,
}

package it.matteopinna.myroutines.app.windows

private const val LAST_FUNCTION_KEY = 12

private const val MOD_ALT = 0x0001
private const val MOD_CONTROL = 0x0002
private const val MOD_SHIFT = 0x0004
private const val MOD_WIN = 0x0008

/** Stops Windows from repeating the shortcut while the keys are held down. */
private const val MOD_NOREPEAT = 0x4000

private const val VK_SPACE = 0x20
private const val VK_0 = 0x30
private const val VK_A = 0x41
private const val VK_F1 = 0x70

/** Win32 `fsModifiers` flags for RegisterHotKey. */
fun KeyChord.windowsModifiers(): Int =
    (if (alt) MOD_ALT else 0) or
        (if (ctrl) MOD_CONTROL else 0) or
        (if (shift) MOD_SHIFT else 0) or
        (if (win) MOD_WIN else 0) or
        MOD_NOREPEAT

/** Win32 virtual-key code of [KeyChord.key]; null for a name the model does not allow. */
fun KeyChord.windowsVirtualKey(): Int? =
    when {
        key == "Space" -> {
            VK_SPACE
        }

        key.length == 1 && key[0] in 'A'..'Z' -> {
            VK_A + (key[0] - 'A')
        }

        key.length == 1 && key[0] in '0'..'9' -> {
            VK_0 + (key[0] - '0')
        }

        key.startsWith("F") -> {
            key
                .drop(1)
                .toIntOrNull()
                ?.takeIf { it in 1..LAST_FUNCTION_KEY }
                ?.let { VK_F1 + it - 1 }
        }

        else -> {
            null
        }
    }

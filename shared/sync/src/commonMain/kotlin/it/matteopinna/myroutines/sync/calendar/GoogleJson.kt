package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonObject

private const val HEX_RADIX = 16
private const val OPAQUE = 0xFF000000

internal fun JsonObject.string(name: String): String? =
    (this[name] as? kotlinx.serialization.json.JsonPrimitive)?.content

/** Google's "#rrggbb" as an opaque ARGB color; 0 (theme default) when missing. */
internal fun parseColor(value: String?): Int {
    val hex = value?.removePrefix("#")?.takeIf { it.length == 6 } ?: return 0
    return hex.toLongOrNull(HEX_RADIX)?.let { (OPAQUE or it).toInt() } ?: 0
}

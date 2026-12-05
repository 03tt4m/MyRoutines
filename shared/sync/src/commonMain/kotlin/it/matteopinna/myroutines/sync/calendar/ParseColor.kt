package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonObject

internal fun JsonObject.string(name: String): String? =
    (this[name] as? kotlinx.serialization.json.JsonPrimitive)?.content

/** Google's "#rrggbb" as an opaque ARGB color; 0 (theme default) when missing. */
internal fun parseColor(value: String?): Int {
    val hex = value?.removePrefix("#")?.takeIf { it.length == 6 } ?: return 0
    return hex.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() } ?: 0
}

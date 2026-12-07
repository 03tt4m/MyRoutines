package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.serialization.json.Json

/** The names of the custom variants of a routine, as stored: a JSON object, empty text for none. */
internal object VariantNames {
    fun encode(names: Map<Variant, String>): String =
        if (names.isEmpty()) {
            ""
        } else {
            Json.encodeToString(names.entries.associate { it.key.name to it.value.trim() })
        }

    /** Unreadable text and unknown variants are left out rather than breaking the routine. */
    fun decode(raw: String): Map<Variant, String> {
        if (raw.isBlank()) return emptyMap()
        val stored = runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
        return Variant.CUSTOM.mapNotNull { variant -> stored[variant.name]?.let { variant to it } }.toMap()
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.runtime.saveable.listSaver

/**
 * The boxes of the place form. They are kept in the one address text of the place, as
 * "Via Romagna, 24, 60037 Monte San Vito (AN), Italia", so what was typed before still opens in the right boxes.
 */
internal data class PostalAddress(
    val street: String = "",
    val number: String = "",
    val postcode: String = "",
    val town: String = "",
    val province: String = "",
    val country: String = "",
) {
    fun joined(): String {
        val area = province.trim().let { if (it.isEmpty()) "" else "($it)" }
        val locality = listOf(postcode, town, area).filled(" ")
        return listOf(street, number, locality, country).filled(", ")
    }

    private fun List<String>.filled(separator: String): String =
        map { it.trim() }.filter { it.isNotEmpty() }.joinToString(separator)

    companion object {
        // A house number: up to four digits with an optional letter or bar, or "snc". A postcode has five.
        private val NUMBER = Regex("""(\d{1,4}(\s?[/-]?\s?[A-Za-z0-9]{1,3})?|snc)""", RegexOption.IGNORE_CASE)

        private val STARTS_WITH_POSTCODE = Regex("""\d{5}\b.*""")

        // "60035 Jesi (AN)", also in parts; the province may follow without brackets, as in "Ancona AN".
        private val LOCALITY = Regex("""(\d{5})?\s*(.*?)\s*(?:\(([^)]*)\)|(?<=\s)([A-Z]{2}))?""")

        fun parse(text: String): PostalAddress {
            val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val first = parts.firstOrNull() ?: return PostalAddress()
            if (isLocality(first)) return locality(first, parts.drop(1))
            val number = parts.getOrNull(1)?.takeIf { NUMBER.matches(it) }.orEmpty()
            val rest = parts.drop(if (number.isEmpty()) 1 else 2)
            val found = rest.firstOrNull()?.let { locality(it, rest.drop(1)) } ?: PostalAddress()
            return found.copy(street = first, number = number)
        }

        private fun isLocality(text: String): Boolean = STARTS_WITH_POSTCODE.matches(text) || text.endsWith(")")

        private fun locality(text: String, after: List<String>): PostalAddress {
            val found = LOCALITY.matchEntire(text)?.groupValues ?: return PostalAddress(town = text)
            return PostalAddress(
                postcode = found[1],
                town = found[2],
                province = found[3].ifEmpty { found.last() },
                country = after.joinToString(", "),
            )
        }
    }
}

/** Keeps the boxes across a rotation of the screen. */
internal val AddressSaver =
    listSaver<PostalAddress, String>(
        save = { listOf(it.street, it.number, it.postcode, it.town, it.province, it.country) },
        restore = { boxes -> boxes.iterator().run { PostalAddress(next(), next(), next(), next(), next(), next()) } },
    )

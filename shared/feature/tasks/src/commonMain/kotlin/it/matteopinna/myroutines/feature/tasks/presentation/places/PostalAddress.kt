package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.runtime.saveable.listSaver

/**
 * The three boxes of the place form. They are kept in the one address text of the place, as
 * "Via Romagna, 24, 60037 Monte San Vito", so what was typed before still opens in the right boxes.
 */
internal data class PostalAddress(
    val street: String = "",
    val number: String = "",
    val town: String = "",
) {
    fun joined(): String = listOf(street, number, town).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

    companion object {
        // A house number: up to four digits with an optional letter or bar, or "snc". A postcode has five.
        private val NUMBER = Regex("""(\d{1,4}(\s?[/-]?\s?[A-Za-z0-9]{1,3})?|snc)""", RegexOption.IGNORE_CASE)
        private val POSTCODE = Regex("""\d{5}\b.*""")

        fun parse(text: String): PostalAddress {
            val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val first = parts.firstOrNull() ?: return PostalAddress()
            if (parts.size == 1 && POSTCODE.matches(first)) return PostalAddress(town = first)
            val number = parts.getOrNull(1)?.takeIf { NUMBER.matches(it) }.orEmpty()
            val town = parts.drop(if (number.isEmpty()) 1 else 2).joinToString(", ")
            return PostalAddress(first, number, town)
        }
    }
}

/** Keeps the boxes across a rotation of the screen. */
internal val AddressSaver =
    listSaver<PostalAddress, String>(
        save = { listOf(it.street, it.number, it.town) },
        restore = { PostalAddress(it[0], it[1], it[2]) },
    )

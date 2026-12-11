package it.matteopinna.myroutines.core.travel

private val SPACES = Regex("\\s+")
private val NOT_WORDS = Regex("[^\\p{L}\\p{N}]+")
private const val WORD_LENGTH = 3

/** Words too common to say that two texts name the same street or business. */
private val COMMON =
    setOf("via", "viale", "piazza", "piazzale", "corso", "largo", "strada", "vicolo", "san", "santa", "del", "della") +
        setOf("dei", "delle", "italia", "italy")

/** The same location text however it was spaced or capitalised. */
fun placeKey(location: String): String = location.trim().lowercase().replace(SPACES, " ")

/** Two addresses written with different punctuation, with or without the country, give the same key. */
fun addressKey(address: String): String =
    address
        .lowercase()
        .split(NOT_WORDS)
        .filter { it.isNotEmpty() && it != "italia" && it != "italy" }
        .joinToString(" ")

/** A link to a call or a page is written where a place goes, but it is not one. */
fun canBePlace(location: String): Boolean {
    val text = placeKey(location)
    return text.length >= WORD_LENGTH && "://" !in text && !text.startsWith("www.")
}

/**
 * Whether [location], as a commitment wrote it, is this place: its name or its address, which is what the
 * app writes on Google, also with more around it ("Palestra, Via Roma 1", "Via Roma 1, 60035 Jesi").
 */
fun isSamePlace(location: String, title: String, address: String): Boolean {
    val text = location.trim().lowercase()
    val name = title.trim().lowercase()
    val street = address.trim().lowercase()
    if (text.isEmpty()) return false
    return text == name || (name.isNotEmpty() && text.startsWith("$name,")) ||
        (street.isNotEmpty() && street in text)
}

private fun words(text: String): Set<String> =
    text
        .lowercase()
        .split(NOT_WORDS)
        .filterTo(mutableSetOf()) { it.length >= WORD_LENGTH && it !in COMMON }

/**
 * The result that is surely the place written in [location], or null when it has to be chosen by hand: it
 * needs a street and a town, and the text must name that street, or that business without leaving doubts
 * about which of its seats.
 */
fun surePlace(location: String, hits: List<PlaceHit>): PlaceHit? {
    val asked = words(location)
    val full = hits.filter { it.street.isNotBlank() && it.town.isNotBlank() }

    fun named(part: String) = words(part).let { it.isNotEmpty() && asked.containsAll(it) }

    val onStreet = full.filter { named(it.street) }
    if (onStreet.isNotEmpty()) {
        return onStreet.firstOrNull { named(it.town) }
            ?: onStreet.first().takeIf { onStreet.map { hit -> hit.town.lowercase() }.distinct().size == 1 }
    }
    val byName =
        full.filter { hit ->
            named(hit.name) || (asked.isNotEmpty() && words(hit.name).containsAll(asked))
        }
    return byName.firstOrNull { named(it.town) } ?: byName.singleOrNull()?.takeIf { hits.size == 1 }
}

/** The business name when the text starts with it ("Palestra X, Via Roma 1"), otherwise the whole text. */
fun placeTitle(location: String, hit: PlaceHit): String {
    val first = location.substringBefore(',').trim()
    val business = hit.street.isBlank() || !hit.name.startsWith(hit.street, ignoreCase = true)
    return if (business && first.equals(hit.name.trim(), ignoreCase = true)) first else location.trim()
}

package it.matteopinna.myroutines.core.travel

/** A place found by name or address, already divided in the boxes of the form. */
data class PlaceHit(
    val name: String,
    val street: String,
    val number: String,
    val postcode: String,
    val town: String,
    val province: String = "",
    val country: String = "",
)

/** The one line a place keeps as its address, as "Via Romagna, 24, 60037 Monte San Vito (AN), Italia". */
fun joinAddress(
    street: String,
    number: String,
    postcode: String,
    town: String,
    province: String,
    country: String,
): String {
    val area = province.trim().let { if (it.isEmpty()) "" else "($it)" }
    val locality = listOf(postcode, town, area).filled(" ")
    return listOf(street, number, locality, country).filled(", ")
}

private fun List<String>.filled(separator: String): String =
    map { it.trim() }.filter { it.isNotEmpty() }.joinToString(separator)

/** The name Google Maps gives to a business; null for a plain address, which has no name of its own. */
fun PlaceHit.businessName(): String? =
    name.trim().takeIf { it.isNotEmpty() && (street.isBlank() || !name.startsWith(street, ignoreCase = true)) }

fun PlaceHit.addressLine(): String = joinAddress(street, number, postcode, town, province, country)

/** Who answered: each one asks to be named next to its results. */
enum class PlaceSource { GOOGLE, OPENSTREETMAP }

sealed interface PlaceSearchResult {
    data class Found(
        val hits: List<PlaceHit>,
        val source: PlaceSource,
    ) : PlaceSearchResult

    data object NoKey : PlaceSearchResult

    data object Refused : PlaceSearchResult

    data object Unavailable : PlaceSearchResult
}

/** Looks for an address or a business by its name, asked to an outside service (ADR 0050). */
interface PlaceSearch {
    /** There is at least one key to search with. */
    val available: Boolean

    suspend fun find(text: String): PlaceSearchResult
}

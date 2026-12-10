package it.matteopinna.myroutines.core.travel

/** A place found by name or address, already divided in the boxes of the form. */
data class PlaceHit(
    val name: String,
    val street: String,
    val number: String,
    val postcode: String,
    val town: String,
) {
    val townWithPostcode: String get() = listOf(postcode, town).filter { it.isNotBlank() }.joinToString(" ")

    val address: String
        get() = listOf(street, number, townWithPostcode).filter { it.isNotBlank() }.joinToString(", ")
}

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

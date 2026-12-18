package it.matteopinna.myroutines.feature.tasks.presentation.places

import it.matteopinna.myroutines.database.Place

/** The places of one town. A blank name stands for "not written in the address". */
internal data class TownGroup(
    val town: String,
    val places: List<Place>,
)

internal data class ProvinceGroup(
    val province: String,
    val towns: List<TownGroup>,
)

internal data class CountryGroup(
    val country: String,
    val provinces: List<ProvinceGroup>,
)

/**
 * The places that match [query] (in the name or in the address), organised as country, province, town and
 * ordered by name at every level; what the address does not say goes last.
 */
internal fun groupPlaces(places: List<Place>, query: String): List<CountryGroup> {
    val asked = query.trim().lowercase()
    val shown =
        places.filter { place ->
            asked.isEmpty() || place.title.lowercase().contains(asked) || place.address.lowercase().contains(asked)
        }
    val located = shown.map { it to PostalAddress.parse(it.address) }
    return located
        .groupBy { (_, address) -> address.country.trim() }
        .entries
        .sortedWith(compareBy({ it.key.isEmpty() }, { it.key.lowercase() }))
        .map { (country, inCountry) ->
            CountryGroup(
                country,
                inCountry
                    .groupBy { (_, address) -> address.province.trim().uppercase() }
                    .entries
                    .sortedWith(compareBy({ it.key.isEmpty() }, { it.key }))
                    .map { (province, inProvince) -> ProvinceGroup(province, towns(inProvince)) },
            )
        }
}

private fun towns(inProvince: List<Pair<Place, PostalAddress>>): List<TownGroup> =
    inProvince
        .groupBy { (_, address) -> address.town.trim() }
        .entries
        .sortedWith(compareBy({ it.key.isEmpty() }, { it.key.lowercase() }))
        .map { (town, inTown) ->
            TownGroup(town, inTown.map { it.first }.sortedBy { it.title.lowercase() })
        }

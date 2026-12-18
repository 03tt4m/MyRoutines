package it.matteopinna.myroutines.feature.tasks.presentation.places

import it.matteopinna.myroutines.database.Place
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceGroupsTest {
    private fun place(title: String, address: String) = Place(title, title, address, 0, 0, null, 0)

    private val places =
        listOf(
            place("Palestra", "Via Roma, 1, 60035 Jesi (AN), Italia"),
            place("Studio", "Via Mamiani, 88, 60125 Ancona (AN), Italia"),
            place("Bar", "Via Gallodoro, 84, 60035 Jesi (AN), Italia"),
            place("Lavoro", "Via Po, 3, 20100 Milano (MI), Italia"),
            place("Hotel", "Rue de Rivoli, 1, 75001 Paris, France"),
            place("Casa", ""),
        )

    @Test
    fun placesAreOrderedByCountryProvinceAndTown() {
        val groups = groupPlaces(places, "")

        assertEquals(listOf("France", "Italia", ""), groups.map { it.country })
        val italy = groups.first { it.country == "Italia" }
        assertEquals(listOf("AN", "MI"), italy.provinces.map { it.province })
        val ancona = italy.provinces.first().towns
        assertEquals(listOf("Ancona", "Jesi"), ancona.map { it.town })
        assertEquals(listOf("Bar", "Palestra"), ancona.last().places.map { it.title })
    }

    @Test
    fun aPlaceWithoutAnAddressGoesLastWithBlankLevels() {
        val last = groupPlaces(places, "").last()

        assertEquals("", last.country)
        assertEquals(
            listOf("Casa"),
            last.provinces
                .single()
                .towns
                .single()
                .places
                .map { it.title },
        )
    }

    @Test
    fun theSearchLooksInNameAndAddressIgnoringCase() {
        assertEquals(
            listOf("Palestra"),
            groupPlaces(
                places,
                " palestra ",
            ).flatMap { it.provinces }.flatMap { it.towns }.flatMap { it.places }.map { it.title },
        )
        assertEquals(
            setOf("Palestra", "Bar"),
            groupPlaces(places, "JESI")
                .flatMap {
                    it.provinces
                }.flatMap { it.towns }
                .flatMap { it.places }
                .map { it.title }
                .toSet(),
        )
        assertEquals(emptyList(), groupPlaces(places, "zzz"))
    }

    @Test
    fun noPlacesGiveNoGroups() {
        assertEquals(emptyList(), groupPlaces(emptyList(), ""))
    }
}

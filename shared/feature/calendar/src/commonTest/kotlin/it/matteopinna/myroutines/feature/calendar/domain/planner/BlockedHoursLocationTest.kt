package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlin.test.Test
import kotlin.test.assertEquals

class BlockedHoursLocationTest {
    private val lunch = 720..840
    private val night = 1380..1440

    @Test
    fun nameAndPlaceSurviveEncoding() {
        val value = BlockedHours.encode(listOf(lunch, night), mapOf(lunch to "Pranzo"), mapOf(lunch to "Casa"))
        assertEquals(listOf(ReservedTime(lunch, "Pranzo", "Casa"), ReservedTime(night)), BlockedHours.decodeAll(value))
        assertEquals(listOf(lunch, night), BlockedHours.decode(value))
    }

    @Test
    fun placeWithoutNameIsKept() {
        val value = BlockedHours.encode(listOf(lunch), locations = mapOf(lunch to "Palestra"))
        assertEquals(mapOf(lunch to "Palestra"), BlockedHours.decodeLocations(value))
        assertEquals(emptyMap(), BlockedHours.decodeNames(value))
    }

    @Test
    fun oldValuesWithoutPlaceStillRead() {
        assertEquals(mapOf(lunch to "Pausa"), BlockedHours.decodeNames("720-840~Pausa,1380-1440"))
    }

    @Test
    fun separatorsInTextAreCleaned() {
        val value = BlockedHours.encode(listOf(lunch), mapOf(lunch to "a,b~c@d"))
        assertEquals(listOf(ReservedTime(lunch, "a b c d")), BlockedHours.decodeAll(value))
    }
}

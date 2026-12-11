package it.matteopinna.myroutines.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PillRowsTest {
    private fun rows(minimums: List<Int>, available: Int, stretch: Boolean = false) =
        pillRows(minimums, padding = 20, gap = 4, available = available, stretch = stretch)

    @Test
    fun withRoomEachOptionKeepsItsOwnWidth() {
        assertEquals(listOf(listOf(60, 80)), rows(listOf(40, 60), available = 300))
    }

    @Test
    fun aNarrowScreenShrinksTheRoomAroundTheLabelsBeforeCuttingAny() {
        val row = rows(listOf(40, 60, 50), available = 188).single()

        assertEquals(listOf(50, 70, 60), row)
        assertEquals(188, row.sum() + 8)
    }

    @Test
    fun labelsThatDoNotFitGoToASecondRowThatIsFilled() {
        val result = rows(listOf(80, 80, 80), available = 180)

        assertEquals(listOf(listOf(88, 88), listOf(180)), result)
    }

    @Test
    fun stretchSharesTheWholeWidthWhenEveryLabelFits() {
        assertEquals(listOf(listOf(98, 98)), rows(listOf(40, 60), available = 200, stretch = true))
    }

    @Test
    fun stretchNeverCutsALongLabelToKeepEqualWidths() {
        val row = rows(listOf(20, 140), available = 200, stretch = true).single()

        assertTrue(row[1] >= 140)
        assertEquals(196, row.sum())
    }

    @Test
    fun aLabelWiderThanTheScreenIsHeldToIt() {
        assertEquals(listOf(listOf(100)), rows(listOf(300), available = 100))
        assertEquals(emptyList(), rows(emptyList(), available = 100))
    }
}

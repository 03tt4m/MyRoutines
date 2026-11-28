package it.matteopinna.myroutines.feature.calendar.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConflictConfirmationPolicyTest {
    @Test
    fun missingOrUnknownValuesKeepTheCurrentSeriousOnlyBehavior() {
        assertEquals(ConflictConfirmationPolicy.SERIOUS, ConflictConfirmationPolicy.fromStorage(null))
        assertEquals(ConflictConfirmationPolicy.SERIOUS, ConflictConfirmationPolicy.fromStorage("unknown"))
        assertEquals(ConflictConfirmationPolicy.ALL, ConflictConfirmationPolicy.fromStorage("ALL"))
        assertEquals(ConflictConfirmationPolicy.NONE, ConflictConfirmationPolicy.fromStorage("NONE"))
    }

    @Test
    fun eachPolicySelectsTheConflictsThatNeedConfirmation() {
        val light = TimeConflict("Blocco", ItemType.BLOCK, ConflictSeverity.LIGHT)
        val serious = TimeConflict("Riunione", ItemType.EVENT, ConflictSeverity.SERIOUS)
        val check = ConflictCheck(listOf(serious, light), emptyList())
        val lightOnly = ConflictCheck(listOf(light), emptyList())

        assertEquals(listOf(serious), ConflictConfirmationPolicy.SERIOUS.confirmedConflicts(check))
        assertTrue(ConflictConfirmationPolicy.SERIOUS.requiresConfirmation(check))
        assertFalse(ConflictConfirmationPolicy.SERIOUS.requiresConfirmation(lightOnly))

        assertEquals(listOf(serious, light), ConflictConfirmationPolicy.ALL.confirmedConflicts(check))
        assertTrue(ConflictConfirmationPolicy.ALL.requiresConfirmation(lightOnly))
        assertFalse(ConflictConfirmationPolicy.ALL.requiresConfirmation(ConflictCheck.NONE))

        assertTrue(ConflictConfirmationPolicy.NONE.confirmedConflicts(check).isEmpty())
        assertFalse(ConflictConfirmationPolicy.NONE.requiresConfirmation(check))
    }
}

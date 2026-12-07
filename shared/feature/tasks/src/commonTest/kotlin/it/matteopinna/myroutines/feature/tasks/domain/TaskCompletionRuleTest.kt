package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TaskCompletionRuleTest {
    @Test
    fun storageRoundTripsAndOneCanBeEnough() {
        val any = TaskCompletionRule(setOf(TaskCriterion.CHECKLIST, TaskCriterion.TIME), anyOf = true)
        assertEquals("ANY:CHECKLIST+TIME", any.storage)
        assertEquals(any, TaskCompletionRule.fromStorage(any.storage))
        assertEquals(TaskCompletionRule(), TaskCompletionRule.fromStorage(""))
        assertEquals(emptySet(), any.unmet(setOf(TaskCriterion.TIME)))
        assertEquals(any.criteria, any.unmet(emptySet()))
        assertEquals(setOf(TaskCriterion.CHECKLIST), any.copy(anyOf = false).unmet(setOf(TaskCriterion.TIME)))
    }
}

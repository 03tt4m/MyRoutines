package it.matteopinna.myroutines.core.rule

import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleEvaluatorTest {
    private val day = LocalDate(2026, 11, 2)
    private val context =
        RuleContext(
            now = LocalTime(10, 0),
            today = day,
            profile = "RECOVERY",
            energy = Energy.LOW,
            places = setOf("HOME"),
            states = mapOf("t1" to "COMPLETED"),
            fields = { id, field -> if (id == "t1" && field == "priority") "HIGH" else null },
            completed = setOf("r1"),
            calendarDays = setOf(day),
        )

    private fun holds(condition: RuleCondition): Boolean = RuleEvaluator.isSatisfied(RuleNode.leaf(condition), context)

    @Test
    fun everyConditionFamilyReadsTheContext() {
        assertTrue(holds(RuleCondition.StateIs("t1", "COMPLETED")))
        assertFalse(holds(RuleCondition.StateIs("t1", "TODO")))
        assertTrue(holds(RuleCondition.FieldIs("t1", "priority", setOf("HIGH", "MEDIUM"))))
        assertFalse(holds(RuleCondition.FieldIs("t1", "priority", setOf("LOW"))))
        assertTrue(holds(RuleCondition.ProfileIs(setOf("RECOVERY"))))
        assertFalse(holds(RuleCondition.ProfileIs(setOf("NORMAL"))))
        assertTrue(holds(RuleCondition.EnergyIs(Energy.LOW)))
        assertTrue(holds(RuleCondition.AfterTime(LocalTime(9, 0))))
        assertFalse(holds(RuleCondition.AfterTime(LocalTime(11, 0))))
        assertTrue(holds(RuleCondition.Completed("r1")))
        assertTrue(holds(RuleCondition.PlaceIs(setOf("HOME", "GYM"))))
        assertTrue(holds(RuleCondition.CalendarEventOn(day)))
    }

    @Test
    fun groupsCombineAndNest() {
        val all =
            RuleNode.Group(
                RuleOperator.AND,
                listOf(RuleNode.leaf(RuleCondition.Completed("r1")), RuleNode.leaf(RuleCondition.EnergyIs(Energy.LOW))),
            )
        assertTrue(RuleEvaluator.isSatisfied(all, context))
        val any =
            RuleNode.Group(
                RuleOperator.OR,
                listOf(
                    RuleNode.leaf(RuleCondition.Completed("nope")),
                    RuleNode.leaf(RuleCondition.EnergyIs(Energy.HIGH)),
                ),
            )
        assertFalse(RuleEvaluator.isSatisfied(any, context))
        // A nested group: (r1 completed) AND (energy LOW OR place HOME).
        val nested =
            RuleNode.Group(
                RuleOperator.AND,
                listOf(
                    RuleNode.leaf(RuleCondition.Completed("r1")),
                    RuleNode.Group(
                        RuleOperator.OR,
                        listOf(
                            RuleNode.leaf(RuleCondition.PlaceIs(setOf("HOME"))),
                            RuleNode.leaf(RuleCondition.EnergyIs(Energy.HIGH)),
                        ),
                    ),
                ),
            )
        assertTrue(RuleEvaluator.isSatisfied(nested, context))
    }

    @Test
    fun emptyGroupsFollowTheirOperator() {
        assertTrue(RuleEvaluator.isSatisfied(RuleNode.Group(RuleOperator.AND, emptyList()), context))
        assertFalse(RuleEvaluator.isSatisfied(RuleNode.Group(RuleOperator.OR, emptyList()), context))
    }

    @Test
    fun ofBuildsLeafOrNull() {
        assertNull(RuleNode.of(emptyList(), RuleOperator.AND))
        assertEquals(
            RuleNode.leaf(RuleCondition.Completed("a")),
            RuleNode.of(listOf(RuleCondition.Completed("a")), RuleOperator.OR),
        )
    }

    @Test
    fun graphDetectsCompletionCycles() {
        val rules =
            mapOf(
                "a" to RuleNode.leaf(RuleCondition.Completed("b")),
                "b" to RuleNode.leaf(RuleCondition.Completed("a")),
                "c" to RuleNode.leaf(RuleCondition.EnergyIs(Energy.HIGH)),
            )
        assertTrue(RuleGraph.hasCycle(rules))
        assertEquals(setOf("a", "b"), RuleGraph.cyclicIds(rules))
        assertNull(
            RuleGraph.findCycle(
                mapOf(
                    "a" to RuleNode.leaf(RuleCondition.Completed("b")),
                    "b" to RuleNode.leaf(RuleCondition.EnergyIs(Energy.HIGH)),
                ),
            ),
        )
    }

    @Test
    fun codecRoundTripsNestedNodes() {
        val node =
            RuleNode.Group(
                RuleOperator.AND,
                listOf(
                    RuleNode.Leaf(RuleCondition.Completed("a")),
                    RuleNode.Not(RuleNode.Leaf(RuleCondition.FieldIs("t", "f", setOf("X", "Y")))),
                    RuleNode.Leaf(RuleCondition.AfterTime(LocalTime(8, 30))),
                ),
            )
        assertEquals(node, RuleNodeCodec.decode(RuleNodeCodec.encode(node)))
        assertNull(RuleNodeCodec.decode(""))
        assertNull(RuleNodeCodec.decode("garbage"))
    }
}

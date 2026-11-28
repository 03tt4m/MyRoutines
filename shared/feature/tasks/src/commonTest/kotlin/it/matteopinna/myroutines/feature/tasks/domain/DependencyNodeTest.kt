package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.rule.RuleContextProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DependencyNodeTest {
    private fun state(vararg closed: String): (String) -> TaskState {
        val done = closed.toSet()
        return { id -> if (id in done) TaskState.COMPLETED else TaskState.TODO }
    }

    @Test
    fun singleLeafFollowsItsKind() {
        val open = DependencyNode.leaf("a")
        assertFalse(DependencyEvaluator.isSatisfied(open, state()))
        assertTrue(DependencyEvaluator.isBlocked(open, state()))
        assertTrue(DependencyEvaluator.needsConfirmation(open, state()))

        val closed = DependencyNode.leaf("a")
        assertTrue(DependencyEvaluator.isSatisfied(closed, state("a")))
        assertFalse(DependencyEvaluator.isBlocked(closed, state("a")))
    }

    @Test
    fun andGroupNeedsEveryChildWhileOrNeedsOne() {
        val and =
            DependencyNode.Group(
                DependencyOperator.AND,
                listOf(DependencyNode.leaf("a"), DependencyNode.leaf("b")),
            )
        assertFalse(DependencyEvaluator.isSatisfied(and, state("a")))
        assertTrue(DependencyEvaluator.isBlocked(and, state("a")))
        assertTrue(DependencyEvaluator.isSatisfied(and, state("a", "b")))

        val or = DependencyNode.Group(DependencyOperator.OR, listOf(DependencyNode.leaf("a"), DependencyNode.leaf("b")))
        assertTrue(DependencyEvaluator.isSatisfied(or, state("a")))
        assertFalse(DependencyEvaluator.isBlocked(or, state("a")))
        assertFalse(DependencyEvaluator.isSatisfied(or, state()))
    }

    @Test
    fun nestedGroupsCombineBothWays() {
        // OR( AND(a, b), c ): c closed satisfies the whole tree even if b is open.
        val tree =
            DependencyNode.Group(
                DependencyOperator.OR,
                listOf(
                    DependencyNode.Group(
                        DependencyOperator.AND,
                        listOf(DependencyNode.leaf("a"), DependencyNode.leaf("b")),
                    ),
                    DependencyNode.leaf("c"),
                ),
            )
        assertTrue(DependencyEvaluator.isSatisfied(tree, state("a", "c")))
        assertFalse(DependencyEvaluator.isBlocked(tree, state("a", "c")))
        // With c open and b open the AND branch fails and c fails: blocked.
        assertTrue(DependencyEvaluator.isBlocked(tree, state("a")))
    }

    @Test
    fun recommendedAlwaysWarnsEvenWhenNotBlocking() {
        val tree =
            DependencyNode.Group(
                DependencyOperator.AND,
                listOf(DependencyNode.leaf("a"), DependencyNode.leaf("b", DependencyKind.RECOMMENDED)),
            )
        val states = state("a") // strict satisfied, recommended open
        assertFalse(DependencyEvaluator.isBlocked(tree, states))
        assertTrue(DependencyEvaluator.needsConfirmation(tree, states))
    }

    @Test
    fun emptyGroupsFollowTheirOperator() {
        val emptyAnd = DependencyNode.Group(DependencyOperator.AND, emptyList())
        val emptyOr = DependencyNode.Group(DependencyOperator.OR, emptyList())
        assertTrue(DependencyEvaluator.isSatisfied(emptyAnd, state()))
        assertFalse(DependencyEvaluator.isSatisfied(emptyOr, state()))
    }

    @Test
    fun flatListBuildsALeafOrAGroup() {
        assertNull(DependencyNode.of(emptyList(), DependencyOperator.AND))
        val single =
            DependencyNode.of(
                listOf(DependencyLink("id", DependencyKind.STRICT, "a", "A", TaskState.TODO)),
                DependencyOperator.OR,
            )
        assertEquals(DependencyNode.leaf("a"), single)
        val pair =
            DependencyNode.of(
                listOf(
                    DependencyLink("id1", DependencyKind.STRICT, "a", "A", TaskState.TODO),
                    DependencyLink("id2", DependencyKind.STRICT, "b", "B", TaskState.TODO),
                ),
                DependencyOperator.OR,
            )
        assertEquals(
            DependencyNode.Group(DependencyOperator.OR, listOf(DependencyNode.leaf("a"), DependencyNode.leaf("b"))),
            pair,
        )
    }

    @Test
    fun codecRoundTripsThroughJson() {
        val tree =
            DependencyNode.Group(
                DependencyOperator.OR,
                listOf(
                    DependencyNode.leaf("a"),
                    DependencyNode.Group(
                        DependencyOperator.AND,
                        listOf(DependencyNode.leaf("b"), DependencyNode.leaf("c", DependencyKind.RECOMMENDED)),
                    ),
                ),
            )
        assertEquals(tree, DependencyTreeRuleCodec.decode(DependencyTreeRuleCodec.encode(tree)))
        assertNull(DependencyTreeRuleCodec.decode(""))
        assertNull(DependencyTreeRuleCodec.decode(null))
    }

    @Test
    fun whenConditionGatesTheSubtree() {
        val tree =
            DependencyNode.When(
                DependencyCondition.StateIs("gate", TaskState.IN_PROGRESS),
                DependencyNode.leaf("a"),
            )
        // The gate is not in progress: the condition does not apply, so the tree is satisfied.
        assertTrue(DependencyEvaluator.isSatisfied(tree, { _ -> TaskState.TODO }))
        // The gate is in progress and "a" is open: the subtree applies and blocks.
        val states = { id: String -> if (id == "gate") TaskState.IN_PROGRESS else TaskState.TODO }
        assertFalse(DependencyEvaluator.isSatisfied(tree, states))
        assertTrue(DependencyEvaluator.isBlocked(tree, states))
    }

    @Test
    fun fieldConditionGatesTheSubtree() {
        val tree =
            DependencyNode.When(
                DependencyCondition.FieldIs("t", "priority", setOf("HIGH")),
                DependencyNode.leaf("a"),
            )
        val states = { _: String -> TaskState.TODO }
        // The field is not HIGH: the condition does not apply, so the tree is satisfied.
        assertTrue(DependencyEvaluator.isSatisfied(tree, states, { _, _ -> "LOW" }))
        // The field is HIGH and "a" is open: the subtree applies and blocks.
        val fields = { _: String, _: String -> "HIGH" }
        assertFalse(DependencyEvaluator.isSatisfied(tree, states, fields))
        assertTrue(DependencyEvaluator.isBlocked(tree, states, fields))
    }

    @Test
    fun placeConditionGatesTheSubtree() {
        val tree =
            DependencyNode.When(
                DependencyCondition.PlaceIs(setOf("HOME")),
                DependencyNode.leaf("a"),
            )
        val states = { _: String -> TaskState.TODO }
        // No place in the context: the condition does not apply, so the tree is satisfied.
        assertTrue(DependencyEvaluator.isSatisfied(tree, states, signals = object : RuleContextProvider {}))
        // HOME and "a" open: the subtree applies and blocks.
        val home =
            object : RuleContextProvider {
                override fun places(): Set<String> = setOf("HOME")
            }
        assertFalse(DependencyEvaluator.isSatisfied(tree, states, signals = home))
        assertTrue(DependencyEvaluator.isBlocked(tree, states, signals = home))
    }

    @Test
    fun ruleCodecRoundTripsKindAndWhen() {
        val tree =
            DependencyNode.Group(
                DependencyOperator.AND,
                listOf(
                    DependencyNode.Task("a", DependencyKind.STRICT),
                    DependencyNode.When(
                        DependencyCondition.PlaceIs(setOf("HOME")),
                        DependencyNode.Task("b", DependencyKind.RECOMMENDED),
                    ),
                ),
            )
        assertEquals(tree, DependencyTreeRuleCodec.decode(DependencyTreeRuleCodec.encode(tree)))
        assertNull(DependencyTreeRuleCodec.decode(""))
    }
}

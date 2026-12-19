package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A value the user types in a conditional dependency survives the round trip, whatever it contains (E-A9-2). */
class DependencyTreeRuleCodecTest {
    private fun guarded(vararg values: String): DependencyNode =
        DependencyNode.When(
            DependencyCondition.FieldIs("a", "priority", values.toSet()),
            DependencyNode.leaf("pre"),
        )

    @Test
    fun valuesWithReservedCharactersComeBackUnchanged() {
        listOf("Alta (1)", "a;b", "#1", "50%", "x,y", "%2C").forEach { value ->
            val tree = guarded(value, "Bassa")
            assertEquals(tree, DependencyTreeRuleCodec.decode(DependencyTreeRuleCodec.encode(tree)), value)
        }
    }

    @Test
    fun treesSavedBeforeReadTheSame() {
        assertEquals(
            guarded("HIGH", "LOW"),
            DependencyTreeRuleCodec.decode("GOR(N(LFa:priority:HIGH,LOW);LXpre#STRICT)"),
        )
    }

    @Test
    fun aTreeThatDoesNotParseWhollyIsNoTreeRatherThanAnError() {
        // What «Alta (1)» became before the fix: the value closed the Not and the group too early.
        assertNull(DependencyTreeRuleCodec.decode("GOR(N(LFa:priority:Alta (1));LXpre#STRICT)"))
        assertNull(DependencyTreeRuleCodec.decode("GOR(N(LFa:priority:a;b));LXpre#STRICT)"))
    }
}

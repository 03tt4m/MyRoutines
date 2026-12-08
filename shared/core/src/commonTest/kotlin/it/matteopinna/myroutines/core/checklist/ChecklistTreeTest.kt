package it.matteopinna.myroutines.core.checklist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChecklistTreeTest {
    private fun place(id: String, parent: String? = null, section: String = "") = ChecklistPlace(id, parent, section)

    private fun ChecklistTree.shape() = rows.map { "${it.place.id}:${it.depth}" }

    private fun List<ChecklistPlace>.shape() = ChecklistTree(this).shape()

    private val tree = ChecklistTree(listOf(place("a"), place("b"), place("c", "a"), place("d", "c")))

    @Test
    fun childrenFollowTheirParent() {
        assertEquals(listOf("a:0", "c:1", "d:2", "b:0"), tree.shape())
        assertEquals(listOf("c", "d"), tree.descendants("a"))
        assertEquals(emptyList(), ChecklistTree(emptyList()).shape())
    }

    @Test
    fun brokenParentsBecomeFirstLevel() {
        val broken =
            ChecklistTree(
                listOf(place("a", "gone"), place("b", "c"), place("c", "b"), place("d", "a", "other")),
            )
        assertEquals(listOf("a:0", "b:0", "c:0", "d:0"), broken.shape())
    }

    @Test
    fun entriesWithoutSectionComeFirst() {
        val sections = ChecklistTree(listOf(place("a", section = "Casa"), place("b")))
        assertEquals(listOf("", "Casa"), sections.sections)
        assertEquals(listOf("b:0", "a:0"), sections.shape())
    }

    @Test
    fun indentAndOutdentKeepTheBranch() {
        assertEquals(listOf("a:0", "c:1", "d:2", "b:1"), tree.indent("b")!!.shape())
        assertNull(tree.indent("a"))
        assertEquals(listOf("a:0", "c:0", "d:1", "b:0"), tree.outdent("c")!!.shape())
        assertNull(tree.outdent("a"))
    }

    @Test
    fun dropMovesTheWholeBranch() {
        assertEquals(listOf("b:0", "a:0", "c:1", "d:2"), tree.drop("a", "b")!!.shape())
        assertEquals(listOf("b:0", "a:0", "c:1", "d:2"), tree.shift("b", -1)!!.shape())
        assertNull(tree.drop("a", "d"))
        assertNull(tree.drop("a", "a"))
        assertNull(tree.shift("b", 1))
    }

    @Test
    fun sectionsMoveAndRename() {
        val moved = tree.moveToSection("c", " Spesa ")!!
        assertEquals(listOf("a:0", "b:0", "c:0", "d:1"), moved.shape())
        assertEquals(listOf("", "Spesa"), ChecklistTree(moved).sections)
        assertEquals(listOf("", "Cibo"), ChecklistTree(ChecklistTree(moved).renameSection("Spesa", "Cibo")).sections)
    }
}

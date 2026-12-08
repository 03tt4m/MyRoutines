package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SelectedTaskTest {
    private var trail = listOf("parent")

    private fun selection() = SelectedTask(trail, { trail = it }, {})

    @Test
    fun backFromASubtaskReturnsToItsParentAndThenToTheList() {
        selection().openSubtask("child")
        assertEquals("child", selection().id)

        selection().back()
        assertEquals("parent", selection().id)

        selection().back()
        assertNull(selection().id)
        selection().back()
        assertNull(selection().id)
    }
}

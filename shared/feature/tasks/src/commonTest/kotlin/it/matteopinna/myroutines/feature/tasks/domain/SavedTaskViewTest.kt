package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class SavedTaskViewTest {
    private var next = 0

    private fun newId() = "id${next++}"

    private val board = ListSetup(grouping = TaskGrouping.PROJECT, layout = TaskLayout.BOARD)
    private val ready =
        ListSetup(
            view = TaskView.READY,
            tagId = "t1",
            fit = FitFilter(WorkContext.HOME, Energy.LOW),
            customFieldFilters = CustomFieldFilters(mapOf("field-1" to "Ready")),
            grouping = TaskGrouping.CUSTOM_FIELD,
            customFieldGroupingId = "field-1",
        )

    @Test
    fun savingAddsAtTheEndWithATrimmedName() {
        val views = emptyList<SavedTaskView>().save("  Studio  ", board, ::newId).save("Casa", ready, ::newId)
        assertEquals(listOf("Studio", "Casa"), views.map { it.name })
        assertEquals(listOf("id0", "id1"), views.map { it.id })
    }

    @Test
    fun savingWithAnExistingNameReplacesItsSetupInPlace() {
        val views = emptyList<SavedTaskView>().save("Studio", board, ::newId).save("Casa", ready, ::newId)
        val updated = views.save("studio", ready, ::newId)
        assertEquals(listOf("id0", "id1"), updated.map { it.id })
        assertEquals(ready, updated.first().setup)
        assertEquals("studio", updated.first().name)
    }

    @Test
    fun aBlankNameChangesNothing() {
        val views = emptyList<SavedTaskView>().save("Studio", board, ::newId)
        assertSame(views, views.save("   ", ready, ::newId))
    }

    @Test
    fun longNamesAreCut() {
        val views = emptyList<SavedTaskView>().save("x".repeat(80), board, ::newId)
        assertEquals(SAVED_VIEW_NAME_MAX, views.single().name.length)
    }

    @Test
    fun removeAndRestorePutTheViewBackInItsPlace() {
        val views =
            emptyList<SavedTaskView>()
                .save("A", board, ::newId)
                .save("B", ready, ::newId)
                .save("C", ListSetup(), ::newId)
        val b = views[1]
        val removed = views.remove(b.id)
        assertEquals(listOf("A", "C"), removed.map { it.name })
        assertEquals(views, removed.restore(b, 1))
        assertEquals(views, views.restore(b, 0))
    }

    @Test
    fun matchingFindsTheViewWhoseSetupIsOnScreen() {
        val views = emptyList<SavedTaskView>().save("Studio", board, ::newId).save("Casa", ready, ::newId)
        assertEquals("Casa", views.matching(ready)?.name)
        assertNull(views.matching(ListSetup()))
    }

    @Test
    fun storedViewsComeBackTheSame() {
        val views = emptyList<SavedTaskView>().save("Studio", board, ::newId).save("Casa", ready, ::newId)
        assertEquals(views, SavedViewStore.decode(SavedViewStore.encode(views)))
    }

    @Test
    fun unreadableOrUnknownValuesFallBackSafely() {
        assertEquals(emptyList(), SavedViewStore.decode(null))
        assertEquals(emptyList(), SavedViewStore.decode("not json"))
        val decoded =
            SavedViewStore.decode(
                """[{"id":"a","name":"Vecchia","view":"GONE","grouping":"GONE","layout":"GONE","context":"MOON",""" +
                    """"projectId":"p","tagId":"t","extra":1},{"id":"","name":"senza id"}]""",
            )
        assertEquals(
            listOf(SavedTaskView("a", "Vecchia", ListSetup(projectId = "p"))),
            decoded,
        )
    }

    @Test
    fun scheduleFiltersSurviveStorageAndOldViewsHaveNone() {
        val views = listOf(SavedTaskView("a", "Extra", ListSetup(schedule = ScheduleFilter(true, true, 3))))
        assertEquals(views, SavedViewStore.decode(SavedViewStore.encode(views)))

        val old = SavedViewStore.decode("""[{"id":"a","name":"Casa","view":"READY"}]""")
        assertEquals(ScheduleFilter(), old.single().setup.schedule)
        val broken = SavedViewStore.decode("""[{"id":"a","name":"Casa","difficulty":9}]""")
        assertNull(
            broken
                .single()
                .setup.schedule.difficulty,
        )
    }
}

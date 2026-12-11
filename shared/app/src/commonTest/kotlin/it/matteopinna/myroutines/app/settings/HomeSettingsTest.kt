package it.matteopinna.myroutines.app.settings

import app.cash.turbine.test
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodaySection
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeSettingsTest {
    @Test
    fun defaultsShowEverythingOnToday() =
        runTest {
            HomeSettingsRepository(InMemoryStore()).observe().test {
                val settings = awaitItem()
                assertEquals(StartPage.TODAY, settings.startPage)
                assertEquals(TodayView.TIMELINE, settings.todayView)
                assertEquals(TodaySection.entries, settings.today.visible)
            }
        }

    @Test
    fun persistsStartPageOrderAndVisibility() =
        runTest {
            val repository = HomeSettingsRepository(InMemoryStore())
            val layout = TodayLayout().moved(TodaySection.AGENDA, -4).toggled(TodaySection.GOALS)
            repository.setStartPage(StartPage.PLANNER)
            repository.setTodayLayout(layout)
            repository.observe().test {
                val settings = awaitItem()
                assertEquals(StartPage.PLANNER, settings.startPage)
                assertEquals(TodaySection.AGENDA, settings.today.order.first())
                assertEquals(setOf(TodaySection.GOALS), settings.today.hidden)
            }
        }

    @Test
    fun persistsTheTodayView() =
        runTest {
            val repository = HomeSettingsRepository(InMemoryStore())
            repository.setTodayView(TodayView.BLOCKS)
            repository.observe().test { assertEquals(TodayView.BLOCKS, awaitItem().todayView) }
        }

    @Test
    fun unknownStoredTodayViewFallsBackToTimeline() =
        runTest {
            val store = InMemoryStore()
            store.put(SettingKeys.todayView.key, "ALTRO")
            HomeSettingsRepository(store).observe().test { assertEquals(TodayView.TIMELINE, awaitItem().todayView) }
        }

    @Test
    fun resetRestoresDefaults() =
        runTest {
            val repository = HomeSettingsRepository(InMemoryStore())
            repository.setTodayView(TodayView.BLOCKS)
            repository.setStartPage(StartPage.PLANNER)
            repository.setTodayLayout(TodayLayout().toggled(TodaySection.INBOX))
            repository.reset()
            repository.observe().test { assertEquals(HomeSettings(), awaitItem()) }
        }

    @Test
    fun movingStopsAtTheEdges() {
        val layout = TodayLayout()
        assertEquals(layout, layout.moved(layout.order.first(), -1))
        assertEquals(layout, layout.moved(layout.order.last(), 1))
        val down = layout.moved(TodaySection.INBOX, 1)
        assertEquals(TodaySection.EVENTS, down.order[0])
        assertEquals(TodaySection.INBOX, down.order[1])
    }

    @Test
    fun decodeIgnoresUnknownNamesAndAppendsMissingSections() {
        val layout = TodayLayout.decode(order = "GOALS,BOGUS,GOALS,INBOX", hidden = "BOGUS,EVENTS")
        assertEquals(listOf(TodaySection.GOALS, TodaySection.INBOX), layout.order.take(2))
        assertEquals(TodaySection.entries.toSet(), layout.order.toSet())
        assertEquals(TodaySection.entries.size, layout.order.size)
        assertEquals(setOf(TodaySection.EVENTS), layout.hidden)
    }

    @Test
    fun homeAndAppearanceKeysAreShared() {
        assertTrue(SettingKeys.all.filter { it.key.startsWith("home.") }.all { it.scope == SettingScope.SHARED })
        val appearance = SettingKeys.all.filter { it.key.startsWith("appearance.") && it != SettingKeys.language }
        assertTrue(appearance.all { it.scope == SettingScope.SHARED })
    }
}

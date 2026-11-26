package it.matteopinna.myroutines.feature.search.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import it.matteopinna.myroutines.feature.search.presentation.Command
import it.matteopinna.myroutines.feature.search.presentation.filterCommands
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchTest {
    @Test
    fun patternsEscapeLikeWildcards() {
        assertEquals("%100\\% a\\_b\\\\c%", containsPattern(" 100% a_b\\c "))
        assertEquals("ab\\_%", prefixPattern("ab_"))
    }

    @Test
    fun filterTogglesKinds() {
        val filter = SearchFilter()
        assertEquals(true, filter.covers(SearchKind.GOAL))
        val tasks = filter.toggle(SearchKind.TASK)
        assertEquals(true, tasks.covers(SearchKind.TASK))
        assertEquals(false, tasks.covers(SearchKind.GOAL))
        assertEquals(SearchFilter(), tasks.toggle(SearchKind.TASK))
    }

    private fun command(id: String, title: String, vararg keywords: String) =
        Command(id, title, Icons.Rounded.Add, keywords.toList()) {}

    private val commands =
        listOf(
            command("capture", "Annota al volo", "nuova", "attività"),
            command("tasks", "Attività"),
            command("timer", "Timer", "cronometro"),
        )

    @Test
    fun blankQueryKeepsEveryCommand() {
        assertEquals(commands, filterCommands(commands, "  "))
    }

    @Test
    fun everyWordMustMatchInAnyOrderAndCase() {
        assertEquals(listOf("capture"), filterCommands(commands, "ATTIVITÀ nuova").map { it.id })
        assertEquals(listOf("capture", "tasks"), filterCommands(commands, "attiv").map { it.id })
        assertEquals(listOf("timer"), filterCommands(commands, "crono").map { it.id })
        assertEquals(emptyList(), filterCommands(commands, "timer attività"))
    }
}

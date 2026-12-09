@file:Suppress("ktlint:standard:max-line-length")

package it.matteopinna.myroutines.feature.search.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.search.domain.SearchFilter
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlSearchSourceTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val source = SqlSearchSource(database, dispatchers) { TimeZone.UTC }

    private fun sql(statement: String) = driver.execute(null, statement, 0)

    private fun task(id: String, title: String, state: String = "TODO", notes: String = "", due: String? = null, deleted: Boolean = false) =
        sql(
            "INSERT INTO task(id, title, notes, state, due_date, created_at, updated_at, deleted_at) VALUES ('$id', '$title', '$notes', '$state', ${due?.let {
                "'$it'"
            }}, 0, 0, ${if (deleted) 1 else "NULL"})",
        )

    private suspend fun ids(query: String, filter: SearchFilter = SearchFilter()) =
        source.search(query, filter, perKind = 10).map { it.id }

    @Test
    fun findsEveryKindByTitleOrNotes() =
        runTest {
            task("t1", "Studiare analisi", due = "2026-12-01")
            database.projectQueries.insert("p1", "Analisi dati", "", "", "ACTIVE", 0, null, null, null, 0, 0, 0, 0)
            database.routineQueries.insert(
                "r1",
                "Ripasso analisi",
                "STUDY",
                "",
                0,
                null,
                "STANDARD",
                0,
                0,
                0,
                "WEEK",
                1,
                null,
                "",
                "STEPS",
                null,
                null,
                0,
                "ALL",
                "",
                null,
                "",
                "",
                "",
                "",
            )
            sql(
                "INSERT INTO calendar_event(id, title, location, start_date, end_date, time_zone, created_at, updated_at) VALUES ('e1', 'Esame', 'Aula analisi', '2026-12-10', '2026-12-10', 'UTC', 0, 0)",
            )
            sql(
                "INSERT INTO goal(id, title, kind, start_date, target_value, original_target, created_at, updated_at) VALUES ('g1', 'Passare analisi', 'TIME', '2026-11-01', 10, 10, 0, 0)",
            )
            sql(
                "INSERT INTO activity_entry(id, source, title, started_at, ended_at, duration_ms, outcome, device_id, created_at, updated_at) VALUES ('a1', 'TIMER', 'Analisi 1', 86400000, 90000000, 3600000, 'COMPLETED', 'd', 0, 0)",
            )
            sql(
                "INSERT INTO inbox_item(id, raw_text, source, created_at, updated_at) VALUES ('i1', 'chiedere analisi al prof', 'APP', 0, 0)",
            )
            sql(
                "INSERT INTO note_item(id, kind, title, body, url, created_at, updated_at) VALUES ('n1', 'NOTE', 'Appunti', 'sulla analisi', '', 0, 0)",
            )

            val results = source.search("ANALISI", SearchFilter(), perKind = 10)

            assertEquals(SearchKind.entries, results.map { it.kind })
            assertEquals(LocalDate(2026, 12, 1), results.first { it.id == "t1" }.date)
            assertEquals(LocalDate(1970, 1, 2), results.first { it.id == "a1" }.date)
            assertEquals("Aula analisi", results.first { it.id == "e1" }.location)
        }

    @Test
    fun checklistStepsOfATaskAreFound() =
        runTest {
            task("t1", "Preparare la cena")
            sql(
                "INSERT INTO checklist_item(id, task_id, title, position, created_at, updated_at) VALUES ('c1', 't1', 'comprare zafferano', 0, 0, 0)",
            )

            assertEquals(listOf("t1"), ids("zafferano"))
        }

    @Test
    fun kindFilterLimitsTheSearch() =
        runTest {
            task("t1", "Analisi")
            database.projectQueries.insert("p1", "Analisi", "", "", "ACTIVE", 0, null, null, null, 0, 0, 0, 0)

            assertEquals(listOf("p1"), ids("analisi", SearchFilter(kinds = setOf(SearchKind.PROJECT))))
        }

    @Test
    fun archiveAndDeletedAreHiddenUnlessAsked() =
        runTest {
            task("open", "Relazione")
            task("old", "Relazione vecchia", state = "ARCHIVED")
            task("gone", "Relazione cancellata", deleted = true)

            assertEquals(listOf("open"), ids("relazione"))
            val withArchive = source.search("relazione", SearchFilter(includeArchived = true), perKind = 10)
            assertEquals(setOf("open", "old"), withArchive.map { it.id }.toSet())
            assertTrue(withArchive.first { it.id == "old" }.archived)
        }

    @Test
    fun matchesNotesAndTags() =
        runTest {
            task("t1", "Chiamare", notes = "numero del dentista")
            task("t2", "Prenotare")
            sql("INSERT INTO tag(id, name, created_at, updated_at) VALUES ('g1', 'salute', 0, 0)")
            sql("INSERT INTO task_tag(id, task_id, tag_id, created_at, updated_at) VALUES ('x', 't2', 'g1', 0, 0)")

            assertEquals(listOf("t1"), ids("dentista"))
            assertEquals(listOf("t2"), ids("salute"))
        }

    @Test
    fun titleStartingWithTheQueryComesFirst() =
        runTest {
            task("later", "Rivedere esame")
            task("first", "Esame di analisi")

            assertEquals(listOf("first", "later"), ids("esame"))
        }

    @Test
    fun wildcardsAreTakenLiterally() =
        runTest {
            task("t1", "Completare 100% del corso")
            task("t2", "Altra cosa")

            assertEquals(listOf("t1"), ids("100%"))
            assertTrue(ids("_").isEmpty()) // below the minimum length
            assertTrue(ids("a_").isEmpty()) // no title contains a literal underscore
        }

    @Test
    fun processedInboxItemsAreNotListed() =
        runTest {
            sql(
                "INSERT INTO inbox_item(id, raw_text, source, created_at, updated_at, processed_at) VALUES ('i1', 'comprare latte', 'APP', 0, 0, 5)",
            )

            assertTrue(ids("latte").isEmpty())
        }

    @Test
    fun shortQueryFindsNothing() =
        runTest {
            task("t1", "A")

            assertTrue(ids("a").isEmpty())
            assertTrue(ids("   ").isEmpty())
        }
}

package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.database.Project_event
import it.matteopinna.myroutines.database.Project_link
import it.matteopinna.myroutines.database.Project_milestone
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import kotlin.test.Test
import kotlin.test.assertEquals
import it.matteopinna.myroutines.database.Project as ProjectRow

/**
 * The exact text sent to the sync for the tables of the projects. Other devices and older versions
 * read it: it must not change when the code that writes it moves.
 */
class ProjectPayloadsTest {
    @Test
    fun aProjectKeepsItsFieldsAndWritesEmptyOnesToo() {
        val row =
            ProjectRow(
                id = "p",
                name = "Tesi",
                objective = "Consegna",
                notes = "",
                state = "ACTIVE",
                priority = 2,
                start_date = "2027-01-15",
                due_date = null,
                category_id = null,
                color = 3,
                position = 1,
                created_at = 10,
                updated_at = 20,
                deleted_at = null,
                version = 4,
                parent_id = null,
            )

        assertEquals(
            """{"id":"p","name":"Tesi","objective":"Consegna","notes":"","state":"ACTIVE","priority":2,""" +
                """"startDate":"2027-01-15","dueDate":null,"categoryId":null,"color":3,"position":1,""" +
                """"createdAt":10,"updatedAt":20,"deletedAt":null,"version":4,"parentId":null}""",
            ProjectPayloads.project(row),
        )
    }

    @Test
    fun aMilestoneALinkAndAnEventKeepTheirFields() {
        val milestone = Project_milestone("m", "p", "Bozza", "", "2027-02-01", null, 0, 10, 20, null, 1)
        val link = Project_link("l", "p", "URL", "Fonte", "https://example.org", null, 0, 10, 20, 30, 2)
        val event = Project_event("e", "p", "CREATED", null, "Tesi", 10, 5, 20, null, 1)

        assertEquals(
            """{"id":"m","projectId":"p","title":"Bozza","notes":"","dueDate":"2027-02-01","reachedAt":null,""" +
                """"position":0,"createdAt":10,"updatedAt":20,"deletedAt":null,"version":1}""",
            ProjectPayloads.milestone(milestone),
        )
        assertEquals(
            """{"id":"l","projectId":"p","kind":"URL","title":"Fonte","url":"https://example.org",""" +
                """"targetId":null,"position":0,"createdAt":10,"updatedAt":20,"deletedAt":30,"version":2}""",
            ProjectPayloads.link(link),
        )
        assertEquals(
            """{"id":"e","projectId":"p","kind":"CREATED","oldValue":null,"newValue":"Tesi","happenedAt":10,""" +
                """"updatedAt":20,"deletedAt":null,"version":1}""",
            ProjectPayloads.projectEvent(event),
        )
        assertEquals(8, SyncPayloads.VERSION)
    }
}

package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TemplatesAndFieldsTest : TemplatesAndFieldsFixture() {
    @Test
    fun theChosenPlacesAreSavedReadBackAndCleared() =
        runTest {
            val home = place("Casa")
            val room = place("Aula")
            val id = ok(tasks.create(TaskDetails(title = "Lezione", placeId = home, nextPlaceId = room)))
            assertEquals(home to room, stored(id).let { it.placeId to it.nextPlaceId })

            ok(tasks.updateDetails(id, stored(id).details().copy(placeId = room, nextPlaceId = null)))

            assertEquals(room, stored(id).placeId)
            assertNull(stored(id).nextPlaceId)
        }

    @Test
    fun deletingAPlaceClearsItsTasksAndMovementsAndSyncsThem() =
        runTest {
            val home = place("Casa")
            val room = place("Aula")
            val route = ok(places.saveMovement(movement(home, room, 15)))
            val id = ok(tasks.create(TaskDetails(title = "Lezione", placeId = room, nextPlaceId = home)))
            val before =
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .version

            ok(places.deletePlace(home))

            assertEquals(room, stored(id).placeId)
            assertNull(stored(id).nextPlaceId)
            assertEquals(
                before + 1,
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .version,
            )
            assertTrue(places.observeMovements().first().isEmpty())
            assertTrue(route in queued("movement"))
            assertTrue(id in queued("task"))
        }

    @Test
    fun aDeletedPlaceInAnOldDraftIsNotSavedAgain() =
        runTest {
            val home = place("Casa")
            val id = ok(tasks.create(TaskDetails(title = "Lezione")))
            ok(places.deletePlace(home))

            ok(tasks.updateDetails(id, stored(id).details().copy(placeId = home)))

            assertNull(stored(id).placeId)
        }

    @Test
    fun movementsAndPlacesAreValidated() =
        runTest {
            val home = place("Casa")
            val room = place("Aula")

            assertEquals("title", validationField(places.savePlace(newPlace("  "))))
            assertEquals("movement", validationField(places.saveMovement(movement(home, home, 10))))
            assertEquals("movement", validationField(places.saveMovement(movement(home, room, 0))))
            assertEquals("movement", validationField(places.saveMovement(movement(home, "missing", 10))))
        }

    @Test
    fun templatesAndRepeatsKeepThePlaces() =
        runTest {
            val home = place("Casa")
            val id = ok(tasks.create(TaskDetails(title = "Pulizie", dueDate = today, placeId = home)))
            val template = ok(templates.saveTask(id, "Pulizie"))
            assertEquals(home, stored(ok(templates.createTask(template))).placeId)

            ok(series.setRule(id, RecurrenceRule(RepeatFrequency.WEEKLY)))
            ok(tasks.setState(id, TaskState.COMPLETED))

            val next = tasks.observeTopLevel().first().single { it.id != id && it.recurrenceId != null }
            assertEquals(home, next.placeId)
        }

    @Test
    fun valuesAreSetReplacedClearedAndSynced() =
        runTest {
            val hours = ok(fields.saveField(CustomField("", FieldScope.TASK, "Ore", FieldKind.NUMBER)))
            val taskId = ok(tasks.create(TaskDetails(title = "Relazione")))

            ok(fields.setValue(hours, taskId, "3"))
            ok(fields.setValue(hours, taskId, "4.5"))
            assertEquals(mapOf(hours to "4.5"), fields.observeValues(taskId).first())
            assertEquals(
                1,
                database.customFieldQueries
                    .selectValueRows(hours, taskId)
                    .executeAsList()
                    .size,
            )

            ok(fields.setValue(hours, taskId, ""))
            assertEquals(emptyMap(), fields.observeValues(taskId).first())
            assertTrue(hours in queued(SyncPayloads.CUSTOM_FIELD))
            assertEquals(1, queued(SyncPayloads.CUSTOM_FIELD_VALUE).size)
        }

    @Test
    fun taskValuesIncludeOnlyLiveTopLevelTasksAndTaskFields() =
        runTest {
            val taskField = ok(fields.saveField(CustomField("", FieldScope.TASK, "Fase", FieldKind.TEXT)))
            val projectField = ok(fields.saveField(CustomField("", FieldScope.PROJECT, "Cliente", FieldKind.TEXT)))
            val root = ok(tasks.create(TaskDetails(title = "Relazione")))
            val child = ok(tasks.create(TaskDetails(title = "Fonti"), parentId = root))
            val project = ok(projects.save(Project(id = "", name = "Tesi")))

            ok(fields.setValue(taskField, root, "bozza"))
            ok(fields.setValue(taskField, child, "fonti"))
            ok(fields.setValue(projectField, project, "Università"))

            assertEquals(
                mapOf(root to mapOf(taskField to "bozza")),
                fields.observeTaskValues().first(),
            )
        }

    @Test
    fun aDuplicateValueFromAnotherDeviceGivesWayToTheNewest() =
        runTest {
            val stage = ok(fields.saveField(CustomField("", FieldScope.TASK, "Fase", FieldKind.TEXT)))
            database.customFieldQueries.insertValue("old", stage, "t1", "bozza", 1, 1)
            database.customFieldQueries.insertValue("new", stage, "t1", "revisione", 2, 2)

            assertEquals("revisione", fields.observeValues("t1").first()[stage])
            ok(fields.setValue(stage, "t1", "finale"))

            val live = database.customFieldQueries.selectValueRows(stage, "t1").executeAsList()
            assertEquals(listOf("new" to "finale"), live.map { it.id to it.value_ })
        }

    @Test
    fun fieldsKeepTheirKindAndDeletingOneRemovesItsValues() =
        runTest {
            val id = ok(fields.saveField(CustomField("", FieldScope.PROJECT, "Cliente", FieldKind.TEXT)))
            ok(fields.setValue(id, "p1", "Comune"))
            val duplicate = fields.saveField(CustomField("", FieldScope.PROJECT, "cliente", FieldKind.TEXT))
            assertEquals(CustomField.FIELD_DUPLICATE, validationField(duplicate))

            ok(fields.saveField(CustomField(id, FieldScope.PROJECT, "Committente", FieldKind.NUMBER)))
            val saved = fields.observeFields(FieldScope.PROJECT).first().single()
            assertEquals("Committente" to FieldKind.TEXT, saved.name to saved.kind)

            ok(fields.deleteField(id))
            assertEquals(emptyList(), fields.observeFields(FieldScope.PROJECT).first())
            assertEquals(emptyList(), database.customFieldQueries.selectValueRows(id, "p1").executeAsList())
        }
}

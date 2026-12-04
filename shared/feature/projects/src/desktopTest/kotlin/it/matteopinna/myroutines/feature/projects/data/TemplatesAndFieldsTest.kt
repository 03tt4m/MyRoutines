package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.data.TemplateParts
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class TemplatesAndFieldsTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = Clock.System
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val reminders = MemoryReminders()
    private val copier = RepositoryReminderCopier(reminders)
    private val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)
    private val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)
    private val events = ProjectEvents(database, outbox, ids)
    private val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, clock, dispatchers)
    private val projects = SqlProjectRepository(database, outbox, tasks, details, events, ids, clock, dispatchers)
    private val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)
    private val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)
    private val series =
        SqlRecurrenceRepository(database, recurrences, tasks, copier, clock, SystemZoneProvider, dispatchers)
    private val templates =
        SqlTemplateRepository(
            database,
            outbox,
            TemplateParts(tasks, projects, projects, labels, fields, recurrences, reminders, copier),
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
        )
    private val today = clock.today(TimeZone.currentSystemDefault())

    private fun <T> ok(outcome: Outcome<T>): T = assertIs<Outcome.Success<T>>(outcome).value

    private fun validationField(outcome: Outcome<*>): String? =
        (assertIs<Outcome.Failure>(outcome).error as? AppError.Validation)?.field

    private fun queued(entity: String): Set<String> =
        database.syncOutboxQueries
            .selectSendable(1_000)
            .executeAsList()
            .filter { it.entity_type == entity }
            .mapTo(mutableSetOf()) { it.entity_id }

    private fun day(offset: Int): LocalDate = today.plus(offset, DateTimeUnit.DAY)

    private fun target(taskId: String) = ReminderTarget(ReminderTargetType.TASK, taskId)

    private val places = placeRepository(database, outbox, ids, dispatchers, clock)

    private fun newPlace(title: String) = Place("", title, "", 0, 0, null, 0)

    private suspend fun place(title: String): String = ok(places.savePlace(newPlace(title)))

    private fun movement(from: String, to: String, minutes: Long) = Movement("", from, to, minutes, 0, 0, null, 0)

    private suspend fun stored(taskId: String) = tasks.observeTask(taskId).first()!!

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

    @Test
    fun projectsNestWithoutLoopsAndChildrenMoveUpWhenTheParentGoes() =
        runTest {
            val root = ok(projects.save(Project(id = "", name = "Università")))
            val middle = ok(projects.save(Project(id = "", name = "Tesi", parentId = root)))
            val leaf = ok(projects.save(Project(id = "", name = "Capitolo", parentId = middle)))

            val loop = projects.save(projects.observe(root).first()!!.copy(parentId = leaf))
            assertEquals(FIELD_PARENT, validationField(loop))

            ok(projects.delete(middle))
            assertEquals(root, projects.observe(leaf).first()?.parentId)
            val moved = details.observeHistory(leaf, 10).first().first()
            assertEquals(ProjectEventKind.PARENT, moved.kind)
            assertEquals("Tesi" to "Università", moved.oldValue to moved.newValue)
        }

    @Test
    fun projectTagsAreSetLikeTaskTags() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Casa")))
            val tag = ok(labels.tagNamed("famiglia"))
            ok(labels.setProjectTags(projectId, setOf(tag, "missing")))

            assertEquals(
                listOf("famiglia"),
                projects
                    .observe(projectId)
                    .first()
                    ?.tags
                    ?.map { it.name },
            )
            ok(labels.setProjectTags(projectId, emptySet()))
            assertEquals(emptyList(), projects.observe(projectId).first()?.tags)
            assertEquals(1, queued(SyncPayloads.PROJECT_TAG).size)
        }

    @Test
    fun historyRecordsChangesMilestonesAndCompletedTasks() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Trasloco")))
            val project = projects.observe(projectId).first()!!
            ok(projects.save(project.copy(name = "Trasloco a Bologna", state = ProjectState.ON_HOLD)))
            val milestone = ok(details.saveMilestone(ProjectMilestone("", projectId, "Scatoloni")))
            ok(details.setReached(milestone, true))
            val taskId = ok(tasks.create(TaskDetails(title = "Disdire il gas", projectId = projectId)))
            ok(tasks.setState(taskId, TaskState.COMPLETED))

            val kinds =
                details
                    .observeHistory(projectId, 50)
                    .first()
                    .map { it.kind }
                    .toSet()

            assertEquals(
                setOf(
                    ProjectEventKind.CREATED,
                    ProjectEventKind.RENAMED,
                    ProjectEventKind.STATE,
                    ProjectEventKind.MILESTONE_ADDED,
                    ProjectEventKind.MILESTONE_REACHED,
                    ProjectEventKind.TASK_COMPLETED,
                ),
                kinds,
            )
            assertEquals(5, queued(ProjectPayloads.PROJECT_EVENT).size)
        }

    @Test
    fun aTaskTemplateRebuildsTheTaskWithDatesFromToday() =
        runTest {
            val hours = ok(fields.saveField(CustomField("", FieldScope.TASK, "Ore", FieldKind.NUMBER)))
            val tag = ok(labels.tagNamed("studio"))
            val details =
                TaskDetails(title = "Ripasso", priority = Priority.HIGH, estimateMinutes = 45, dueDate = day(2))
            val source = ok(tasks.create(details))
            ok(tasks.addChecklistItem(source, "Appunti"))
            ok(tasks.create(TaskDetails(title = "Esercizi"), parentId = source))
            ok(labels.setTaskTags(source, setOf(tag)))
            ok(fields.setValue(hours, source, "2"))
            ok(series.setRule(source, RecurrenceRule(frequency = RepeatFrequency.WEEKLY)))
            reminders.replace(target(source), listOf(ReminderSpec(ReminderAnchor.DUE, 60)))

            val templateId = ok(templates.saveTask(source, "Ripasso settimanale"))
            val template = templates.observe(TemplateKind.TASK).first().single()
            assertEquals("Ripasso settimanale", template.name)
            assertEquals(1 to 1, template.summary.checklist to template.summary.subtasks)
            assertTrue(template.summary.repeats)

            val created = ok(templates.createTask(templateId))
            val task = tasks.observeTask(created).first()!!
            assertEquals("Ripasso" to Priority.HIGH, task.title to task.priority)
            assertEquals(45, task.estimateMinutes)
            assertEquals(day(2), task.dueDate)
            assertEquals(listOf("studio"), task.tags.map { it.name })
            assertEquals(listOf("Appunti"), tasks.observeChecklist(created).first().map { it.title })
            assertEquals(listOf("Esercizi"), tasks.observeSubtasks(created).first().map { it.title })
            assertEquals(mapOf(hours to "2"), fields.observeValues(created).first())
            assertEquals(RepeatFrequency.WEEKLY, series.observeRule(created).first()?.frequency)
            assertEquals(listOf(ReminderSpec(ReminderAnchor.DUE, 60)), reminders.observe(target(created)).first())
            assertTrue(templateId in queued(SyncPayloads.ITEM_TEMPLATE))
        }

    @Test
    fun blankTemplatesCanBeCreatedAndUsedWithoutSourceItems() =
        runTest {
            val taskTemplate =
                ok(templates.createBlank(TemplateKind.TASK, "Ripasso", "Da usare prima dell'esame"))
            val projectTemplate =
                ok(templates.createBlank(TemplateKind.PROJECT, "Esame", "Organizza lo studio"))

            val task = ok(templates.createTask(taskTemplate))
            val project = ok(templates.createProject(projectTemplate, "Esame di fisica", today))

            assertEquals("Ripasso", tasks.observeTask(task).first()?.title)
            assertEquals(
                "Da usare prima dell'esame",
                templates
                    .observe(TemplateKind.TASK)
                    .first()
                    .single()
                    .description,
            )
            assertEquals("Esame di fisica" to "", projects.observe(project).first()?.let { it.name to it.objective })
            assertEquals(2, queued(SyncPayloads.ITEM_TEMPLATE).size)
            assertEquals("name", validationField(templates.createBlank(TemplateKind.TASK, "  ")))
        }

    @Test
    fun taskTemplatesCanBeBuiltFromScratchWithRelativeDatesAndTaskDetails() =
        runTest {
            val templateId =
                ok(
                    templates.createTaskFromScratch(
                        name = "Ripasso",
                        description = "Prima dell'esame",
                        content =
                            TaskTemplateContent(
                                title = "Ripassare gli appunti",
                                notes = "Parti dai capitoli segnati",
                                priority = Priority.HIGH,
                                asap = true,
                                tier = Tier.ESSENTIAL,
                                estimateMinutes = 45,
                                context = WorkContext.UNIVERSITY,
                                energy = Energy.MEDIUM,
                                dueOffsetDays = 3,
                                hardDeadline = true,
                                plannedOffsetDays = 1,
                                checklist = listOf("Capitolo 1", "Capitolo 2"),
                                subtasks = listOf("Preparare gli appunti", "Fare gli esercizi"),
                            ),
                    ),
                )

            val template = templates.observe(TemplateKind.TASK).first().single()
            assertEquals("Ripasso" to "Prima dell'esame", template.name to template.description)
            assertEquals(2 to 2, template.summary.checklist to template.summary.subtasks)

            val taskId = ok(templates.createTask(templateId))
            val task = tasks.observeTask(taskId).first()!!
            assertEquals("Ripassare gli appunti" to "Parti dai capitoli segnati", task.title to task.notes)
            assertEquals(Priority.HIGH to Tier.ESSENTIAL, task.priority to task.tier)
            assertEquals(true to 45, task.asap to task.estimateMinutes)
            assertEquals(WorkContext.UNIVERSITY to Energy.MEDIUM, task.context to task.energy)
            assertEquals(day(3) to day(1), task.dueDate to task.plannedDate)
            assertTrue(task.hardDeadline)
            assertEquals(listOf("Capitolo 1", "Capitolo 2"), tasks.observeChecklist(taskId).first().map { it.title })
            assertEquals(
                listOf("Preparare gli appunti", "Fare gli esercizi"),
                tasks.observeSubtasks(taskId).first().map { it.title },
            )
            assertTrue(templateId in queued(SyncPayloads.ITEM_TEMPLATE))
        }

    @Test
    fun taskTemplatesFromScratchCopyCustomValuesAndRecalculateDerivedFields() =
        runTest {
            val pagesField = ok(fields.saveField(CustomField("", FieldScope.TASK, "Pagine", FieldKind.NUMBER)))
            val stageField =
                ok(
                    fields.saveField(
                        CustomField(
                            "",
                            FieldScope.TASK,
                            "Fase",
                            FieldKind.SELECT,
                            options = listOf("Bozza", "Revisione"),
                        ),
                    ),
                )
            val doubledPagesField =
                ok(
                    fields.saveField(
                        CustomField(
                            "",
                            FieldScope.TASK,
                            "Pagine doppie",
                            FieldKind.CALCULATED,
                            formula = "{Pagine} * 2",
                        ),
                    ),
                )
            val templateId =
                ok(
                    templates.createTaskFromScratch(
                        name = "Relazione",
                        content =
                            TaskTemplateContent(
                                title = "Scrivere la relazione",
                                fields = mapOf(pagesField to "12", stageField to "Bozza"),
                            ),
                    ),
                )

            val template = templates.observe(TemplateKind.TASK).first().single()
            assertEquals(2, template.summary.fields)

            val taskId = ok(templates.createTask(templateId))
            val values = fields.observeValues(taskId).first()
            assertEquals(mapOf(pagesField to "12", stageField to "Bozza"), values)
            assertEquals(
                24.0,
                FieldValues.calculated(fields.observeFields(FieldScope.TASK).first(), values)[doubledPagesField],
            )
            assertEquals(2, queued(SyncPayloads.CUSTOM_FIELD_VALUE).size)
        }

    @Test
    fun taskTemplateFromScratchRejectsBlankTitleAndNegativeOffsets() =
        runTest {
            val blankTitle =
                templates.createTaskFromScratch(
                    name = "Modello",
                    content = TaskTemplateContent(title = " "),
                )
            assertEquals("title", validationField(blankTitle))

            val negativeOffset =
                templates.createTaskFromScratch(
                    name = "Modello",
                    content = TaskTemplateContent(title = "Attività", dueOffsetDays = -1),
                )
            assertEquals("dateOffset", validationField(negativeOffset))
            assertTrue(templates.observe(TemplateKind.TASK).first().isEmpty())
        }

    @Test
    fun projectTemplatesCanBeBuiltFromScratchWithRelativeDeadlineMilestonesAndTasks() =
        runTest {
            val budgetField = ok(fields.saveField(CustomField("", FieldScope.PROJECT, "Budget", FieldKind.NUMBER)))
            val stageField =
                ok(
                    fields.saveField(
                        CustomField(
                            "",
                            FieldScope.PROJECT,
                            "Fase",
                            FieldKind.SELECT,
                            options = listOf("Pianificazione", "In corso"),
                        ),
                    ),
                )
            val annualField =
                ok(
                    fields.saveField(
                        CustomField(
                            "",
                            FieldScope.PROJECT,
                            "Budget annuo",
                            FieldKind.CALCULATED,
                            formula = "{Budget} * 12",
                        ),
                    ),
                )
            val templateId =
                ok(
                    templates.createProjectFromScratch(
                        name = "Esame",
                        description = "Preparazione completa",
                        content =
                            ProjectTemplateContent(
                                objective = "Superare l'esame",
                                notes = "Partire dal programma",
                                priority = Priority.HIGH,
                                fields = mapOf(budgetField to "25.5", stageField to "Pianificazione"),
                                dueOffsetDays = 30,
                                milestones = listOf("Raccogliere il materiale", "Completare il ripasso"),
                                taskTitles = listOf("Scaricare il programma", "Studiare il primo capitolo"),
                            ),
                    ),
                )

            val template = templates.observe(TemplateKind.PROJECT).first().single()
            assertEquals("Esame" to "Preparazione completa", template.name to template.description)
            assertEquals(2 to 2, template.summary.milestones to template.summary.tasks)
            assertEquals(2, template.summary.fields)

            val start = LocalDate(2026, 6, 1)
            val projectId = ok(templates.createProject(templateId, "Esame di fisica", start))
            val project = projects.observe(projectId).first()!!
            assertEquals("Esame di fisica", project.name)
            assertEquals("Superare l'esame" to "Partire dal programma", project.objective to project.notes)
            assertEquals(Priority.HIGH to LocalDate(2026, 7, 1), project.priority to project.dueDate)
            val projectFields = fields.observeFields(FieldScope.PROJECT).first()
            val projectValues = fields.observeValues(projectId).first()
            assertEquals(
                mapOf(budgetField to "25.5", stageField to "Pianificazione"),
                projectValues,
            )
            assertEquals(306.0, FieldValues.calculated(projectFields, projectValues)[annualField])
            assertEquals(
                listOf("Raccogliere il materiale", "Completare il ripasso"),
                details.observeMilestones(projectId).first().map { it.title },
            )
            assertEquals(
                listOf("Scaricare il programma", "Studiare il primo capitolo"),
                projects.observeTasks(projectId).first().map { it.title },
            )
            assertTrue(templateId in queued(SyncPayloads.ITEM_TEMPLATE))
            assertEquals(2, queued(SyncPayloads.CUSTOM_FIELD_VALUE).size)
        }

    @Test
    fun projectTemplateFromScratchRejectsNegativeDeadlineOffset() =
        runTest {
            val result =
                templates.createProjectFromScratch(
                    name = "Progetto",
                    content = ProjectTemplateContent(dueOffsetDays = -1),
                )

            assertEquals("dateOffset", validationField(result))
            assertTrue(templates.observe(TemplateKind.PROJECT).first().isEmpty())
        }

    @Test
    fun aProjectTemplateRebuildsMilestonesTasksAndLinksFromTheStart() =
        runTest {
            val budget = ok(fields.saveField(CustomField("", FieldScope.PROJECT, "Budget", FieldKind.NUMBER)))
            val start = LocalDate(2026, 1, 10)
            val projectId =
                ok(projects.save(Project(id = "", name = "Esame", startDate = start, dueDate = LocalDate(2026, 2, 9))))
            ok(fields.setValue(budget, projectId, "100"))
            val milestone =
                ok(details.saveMilestone(ProjectMilestone("", projectId, "Studio", dueDate = LocalDate(2026, 1, 20))))
            ok(tasks.create(TaskDetails(title = "Leggere il libro", projectId = projectId, milestoneId = milestone)))
            val done = ok(tasks.create(TaskDetails(title = "Iscrizione", projectId = projectId)))
            ok(tasks.setState(done, TaskState.COMPLETED))
            ok(details.addUrl(projectId, "Programma", "https://example.org/programma"))

            val templateId = ok(templates.saveProject(projectId, "Esame universitario"))
            val newStart = LocalDate(2026, 6, 1)
            val created = ok(templates.createProject(templateId, "Esame di fisica", newStart))

            val project = projects.observe(created).first()!!
            assertEquals("Esame di fisica", project.name)
            assertEquals(newStart, project.startDate)
            assertEquals(LocalDate(2026, 7, 1), project.dueDate)
            assertEquals(mapOf(budget to "100"), fields.observeValues(created).first())
            val milestones = details.observeMilestones(created).first()
            assertEquals(listOf("Studio" to LocalDate(2026, 6, 11)), milestones.map { it.title to it.dueDate })
            val projectTasks = projects.observeTasks(created).first()
            assertEquals(listOf("Leggere il libro"), projectTasks.map { it.title }, "only open tasks are copied")
            assertEquals(milestones.single().id, projectTasks.single().milestoneId)
            assertEquals(listOf("Programma"), details.observeLinks(created).first().map { it.title })
            val createdEvent =
                details
                    .observeHistory(
                        created,
                        10,
                    ).first()
                    .single { it.kind == ProjectEventKind.CREATED }
            assertEquals("Esame universitario", createdEvent.newValue)
        }

    @Test
    fun aTemplateSkipsWhatWasDeletedMeanwhile() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Palestra")))
            val source = ok(tasks.create(TaskDetails(title = "Scheda", projectId = projectId)))
            val templateId = ok(templates.saveTask(source, "Scheda nuova"))
            ok(projects.delete(projectId))

            val created = ok(templates.createTask(templateId))

            assertNull(tasks.observeTask(created).first()?.projectId)
            ok(templates.delete(templateId))
            assertEquals(emptyList(), templates.observe(TemplateKind.TASK).first())
        }
}

/** Reminders kept in memory, enough for templates and the occurrence copier. */
private class MemoryReminders : ReminderRepository {
    private val specs = MutableStateFlow<Map<ReminderTarget, List<ReminderSpec>>>(emptyMap())

    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = specs.map { it[target].orEmpty() }

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> {
        this.specs.value += (target to specs)
        return Outcome.Success(Unit)
    }
}

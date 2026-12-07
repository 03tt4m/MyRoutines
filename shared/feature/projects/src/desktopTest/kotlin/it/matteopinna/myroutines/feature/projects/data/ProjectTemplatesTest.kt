package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProjectTemplatesTest : TemplatesAndFieldsFixture() {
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
            // The tasks remember where they come from (ADR 0037).
            projects.observeTasks(projectId).first().forEach {
                val row = database.taskQueries.selectById(it.id).executeAsOne()
                assertEquals(templateId, row.template_id)
            }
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

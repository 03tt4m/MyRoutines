package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TaskTemplatesFromScratchTest : TemplatesAndFieldsFixture() {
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
}

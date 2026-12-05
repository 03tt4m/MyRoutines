package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProjectHierarchyAndTemplatesTest : TemplatesAndFieldsFixture() {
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
}

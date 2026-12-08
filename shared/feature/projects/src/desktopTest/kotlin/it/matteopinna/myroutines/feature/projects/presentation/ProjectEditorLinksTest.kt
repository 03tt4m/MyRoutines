package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_error_url
import it.matteopinna.myroutines.feature.projects.resources.docs_open_error
import it.matteopinna.myroutines.feature.projects.resources.template_error_name
import it.matteopinna.myroutines.feature.projects.resources.template_saved
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectEditorLinksTest : ProjectViewModelsFixture() {
    @Test
    fun linksAreCheckedNamedChangedAndRemoved() =
        runTest {
            val viewModel = editor(project("Tesi"))

            assertFalse(viewModel.addLink("", "non un indirizzo"))
            assertEquals(Res.string.docs_error_url, viewModel.messages.first().text)

            assertTrue(viewModel.addLink(" ", "www.example.org/pagina"))
            val link = viewModel.links.await { it.isNotEmpty() }.single()
            assertEquals("example.org" to "https://www.example.org/pagina", link.title to link.url)

            assertFalse(viewModel.updateLink(link, "Nuovo", "ftp://example.org"))
            assertEquals(Res.string.docs_error_url, viewModel.messages.first().text)

            assertTrue(viewModel.updateLink(link, "Nuovo", null))
            val renamed = viewModel.links.await { it.single().title == "Nuovo" }.single()
            assertEquals(link.url, renamed.url)

            assertTrue(viewModel.updateLink(renamed, " ", "docs.google.com/x"))
            viewModel.links.await { it.single().title == "docs.google.com" }

            viewModel.removeLink(link)
            assertTrue(viewModel.links.await { it.isEmpty() }.isEmpty())

            viewModel.reportOpenFailure()
            assertEquals(Res.string.docs_open_error, viewModel.messages.first().text)
        }

    @Test
    fun calendarEventsAreLinkedAndUnlinked() =
        runTest {
            val id = project("Tesi")
            val viewModel = editor(id)
            val reference = ProjectCalendarEventReference.internal("event")

            viewModel.linkCalendarEvent(reference)
            assertEquals(
                reference,
                viewModel.calendarEventLinks
                    .await { it.isNotEmpty() }
                    .single()
                    .reference,
            )

            viewModel.unlinkCalendarEvent(reference)
            assertTrue(viewModel.calendarEventLinks.await { it.isEmpty() }.isEmpty())
        }

    @Test
    fun tagsAndCategoriesAreCreatedFromTheirNames() =
        runTest {
            val viewModel = editor(project("Tesi"))
            viewModel.draft.await { it != null }

            viewModel.addTag("studio")
            viewModel.addTag("urgente")
            val studio =
                viewModel.draft
                    .await { it!!.tags.size == 2 }!!
                    .tags
                    .first { it.name == "studio" }
            viewModel.toggleTag(studio)
            assertTrue(viewModel.dirty.await { it })
            assertTrue(
                viewModel.stored
                    .await { it != null }!!
                    .tags
                    .isEmpty(),
            )
            viewModel.save {}

            assertEquals(
                listOf("urgente"),
                viewModel.stored
                    .await { it!!.tags.isNotEmpty() }!!
                    .tags
                    .map { it.name },
            )

            viewModel.addCategory("Lavoro")
            viewModel.addCategory(" ")
            assertEquals(listOf("Lavoro"), viewModel.categories.await { it.isNotEmpty() }.map { it.name })
            assertEquals(2, viewModel.tags.await { it.size == 2 }.size)
        }

    @Test
    fun aNewProjectCreatesACategoryAndPicksIt() =
        runTest {
            val viewModel = editor("")
            viewModel.draft.await { it != null }

            viewModel.addCategory("Casa")

            val category = viewModel.categories.await { it.isNotEmpty() }.single()
            assertEquals(category.id, viewModel.draft.await { it?.categoryId != null }!!.categoryId)
        }

    @Test
    fun theSavedProjectBecomesATemplateOnlyWithAName() =
        runTest {
            val viewModel = editor(project("Tesi"))

            viewModel.saveAsTemplate(" ", "")
            assertEquals(Res.string.template_error_name, viewModel.messages.first().text)

            viewModel.saveAsTemplate("Modello", "")
            assertEquals(Res.string.template_saved, viewModel.messages.first().text)
        }
}

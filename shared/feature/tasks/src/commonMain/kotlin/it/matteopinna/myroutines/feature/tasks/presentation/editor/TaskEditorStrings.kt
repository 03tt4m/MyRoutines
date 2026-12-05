package it.matteopinna.myroutines.feature.tasks.presentation.editor

import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.ResourceContentHash
import org.jetbrains.compose.resources.ResourceItem
import org.jetbrains.compose.resources.StringResource
import kotlin.collections.emptySet

/**
 * String resources for the task editor, defined manually because Compose resources
 * plugin doesn't correctly propagate generated StringResource objects to the desktop target.
 */
@OptIn(InternalResourceApi::class)
internal object TaskEditorStrings {
    @delegate:ResourceContentHash(0)
    val labelNewCategoryAction: StringResource by lazy {
        StringResource(
            "string:label_new_category_action",
            "label_new_category_action",
            setOf(ResourceItem(setOf(), "", 0, 0)),
        )
    }

    @delegate:ResourceContentHash(0)
    val labelNewCategory: StringResource by lazy {
        StringResource(
            "string:label_new_category",
            "label_new_category",
            setOf(ResourceItem(setOf(), "", 0, 0)),
        )
    }
}

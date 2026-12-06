package it.matteopinna.myroutines.sync.tasks

/** The user's choices for one Google list. */
internal data class ListBinding(
    val listId: String,
    val enabled: Boolean,
    val projectId: String? = null,
    val categoryId: String? = null,
    val isDefault: Boolean = false,
)

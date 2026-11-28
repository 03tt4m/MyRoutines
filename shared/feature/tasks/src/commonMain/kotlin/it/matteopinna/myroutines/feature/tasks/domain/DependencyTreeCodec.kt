package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.serialization.json.Json

/**
 * Serializes a [DependencyNode] tree to the `task.dependency_tree` column (spec §3, ADR 0006). JSON keeps
 * the nesting; an empty string means the task uses the flat `task_dependency` edges instead.
 */
object DependencyTreeCodec {
    private val json = Json { encodeDefaults = true }

    fun encode(node: DependencyNode?): String =
        node
            ?.let {
                json.encodeToString(
                    DependencyNode.serializer(),
                    it,
                )
            }.orEmpty()

    fun decode(raw: String?): DependencyNode? =
        raw
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString(DependencyNode.serializer(), it) }.getOrNull() }
}

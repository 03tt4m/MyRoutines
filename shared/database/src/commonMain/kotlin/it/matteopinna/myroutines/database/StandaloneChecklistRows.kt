package it.matteopinna.myroutines.database

/** Converts a database row to the domain model. */
internal fun it.matteopinna.myroutines.database.Standalone_checklist.toDomain(): StandaloneChecklist =
    StandaloneChecklist(
        id = id,
        title = title,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        version = version,
        context = context,
        notes = notes,
        resetEvery = ChecklistReset.entries.firstOrNull { it.name == reset_every } ?: ChecklistReset.MANUAL,
        lastResetDay = last_reset_day,
    )

/** Converts a database row to the domain model. */
internal fun it.matteopinna.myroutines.database.Standalone_checklist_item.toItemDomain(): StandaloneChecklistItem =
    StandaloneChecklistItem(
        id = id,
        checklistId = checklist_id,
        title = title,
        done = done != 0L,
        position = position.toInt(),
        parentId = parent_id,
        section = section,
        createdAt = created_at,
        updatedAt = updated_at,
        deletedAt = deleted_at,
        version = version,
    )

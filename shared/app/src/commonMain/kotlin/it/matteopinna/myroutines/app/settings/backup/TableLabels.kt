package it.matteopinna.myroutines.app.settings.backup

/** Spoken-Italian names for the tables people may export. Tables added later show their own name until listed. */
internal object TableLabels {
    private val labels =
        mapOf(
            "inbox_item" to "Inbox",
            "task" to "Attività",
            "checklist_item" to "Voci delle checklist",
            "task_state_change" to "Storico degli stati delle attività",
            "task_recurrence" to "Ripetizioni delle attività",
            "task_dependency" to "Dipendenze tra attività",
            "project" to "Progetti",
            "project_milestone" to "Tappe dei progetti",
            "project_link" to "Documenti e collegamenti dei progetti",
            "project_tag" to "Tag assegnati ai progetti",
            "project_event" to "Storico dei progetti",
            "custom_field" to "Campi personalizzati",
            "custom_field_value" to "Valori dei campi personalizzati",
            "item_template" to "Modelli di attività e progetti",
            "category" to "Categorie",
            "tag" to "Tag",
            "task_tag" to "Tag assegnati alle attività",
            "calendar_event" to "Eventi del calendario",
            "plan_review" to "Revisioni",
            "timer_session" to "Sessioni del timer",
            "timer_event" to "Eventi del timer",
            "timer_interruption" to "Interruzioni",
            "timer_preset" to "Preset del timer",
            "activity_entry" to "Registro delle attività",
            "activity_correction" to "Correzioni del registro",
            "activity_attribution" to "Ripartizioni del registro",
            "routine" to "Routine",
            "routine_step" to "Passi delle routine",
            "routine_run" to "Esecuzioni delle routine",
            "routine_run_step" to "Passi eseguiti",
            "note_item" to "Appunti",
            "reminder" to "Promemoria",
            "quiet_period" to "Ore di silenzio",
            "notification_entry" to "Storico delle notifiche",
            "automation_rule" to "Regole di automazione",
            "automation_run" to "Esecuzioni delle automazioni",
            "app_setting" to "Impostazioni",
            "google_task_binding" to "Liste di Google Tasks",
            "google_task_link" to "Collegamenti con Google Tasks",
            "purged_row" to "Elementi eliminati definitivamente",
        )

    fun of(table: String): String = labels[table] ?: table.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

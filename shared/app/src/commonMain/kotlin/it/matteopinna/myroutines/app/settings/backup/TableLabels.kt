package it.matteopinna.myroutines.app.settings.backup

import it.matteopinna.myroutines.core.i18n.AppLanguage

/** Spoken names, in the app's language, for the tables people may export. Tables added later show their own name until listed. */
internal object TableLabels {
    private val labels =
        mapOf(
            "inbox_item" to listOf("Inbox", "Inbox", "Bandeja de entrada"),
            "task" to listOf("Attività", "Tasks", "Tareas"),
            "checklist_item" to listOf("Voci delle checklist", "Checklist items", "Elementos de las listas"),
            "task_state_change" to
                listOf(
                    "Storico degli stati delle attività",
                    "Task state history",
                    "Historial de estados de las tareas",
                ),
            "task_recurrence" to listOf("Ripetizioni delle attività", "Task repetitions", "Repeticiones de las tareas"),
            "task_dependency" to listOf("Dipendenze tra attività", "Task dependencies", "Dependencias entre tareas"),
            "project" to listOf("Progetti", "Projects", "Proyectos"),
            "project_milestone" to listOf("Tappe dei progetti", "Project milestones", "Hitos de los proyectos"),
            "project_link" to
                listOf(
                    "Documenti e collegamenti dei progetti",
                    "Project documents and links",
                    "Documentos y enlaces de los proyectos",
                ),
            "project_tag" to listOf("Tag assegnati ai progetti", "Project tags", "Etiquetas de los proyectos"),
            "project_event" to listOf("Storico dei progetti", "Project history", "Historial de los proyectos"),
            "custom_field" to listOf("Campi personalizzati", "Custom fields", "Campos personalizados"),
            "custom_field_value" to
                listOf(
                    "Valori dei campi personalizzati",
                    "Custom field values",
                    "Valores de los campos personalizados",
                ),
            "item_template" to
                listOf(
                    "Modelli di attività e progetti",
                    "Task and project templates",
                    "Plantillas de tareas y proyectos",
                ),
            "category" to listOf("Categorie", "Categories", "Categorías"),
            "tag" to listOf("Tag", "Tags", "Etiquetas"),
            "task_tag" to listOf("Tag assegnati alle attività", "Task tags", "Etiquetas de las tareas"),
            "calendar_event" to listOf("Eventi del calendario", "Calendar events", "Eventos del calendario"),
            "plan_review" to listOf("Revisioni", "Reviews", "Revisiones"),
            "timer_session" to listOf("Sessioni del timer", "Timer sessions", "Sesiones del temporizador"),
            "timer_event" to listOf("Eventi del timer", "Timer events", "Eventos del temporizador"),
            "timer_interruption" to listOf("Interruzioni", "Interruptions", "Interrupciones"),
            "timer_preset" to listOf("Preset del timer", "Timer presets", "Ajustes del temporizador"),
            "activity_entry" to listOf("Registro delle attività", "Activity log", "Registro de actividades"),
            "activity_correction" to listOf("Correzioni del registro", "Log corrections", "Correcciones del registro"),
            "activity_attribution" to listOf("Ripartizioni del registro", "Log breakdowns", "Repartos del registro"),
            "routine" to listOf("Routine", "Routines", "Rutinas"),
            "routine_step" to listOf("Passi delle routine", "Routine steps", "Pasos de las rutinas"),
            "routine_run" to listOf("Esecuzioni delle routine", "Routine runs", "Ejecuciones de las rutinas"),
            "routine_run_step" to listOf("Passi eseguiti", "Completed steps", "Pasos realizados"),
            "note_item" to listOf("Appunti", "Notes", "Notas"),
            "reminder" to listOf("Promemoria", "Reminders", "Recordatorios"),
            "quiet_period" to listOf("Ore di silenzio", "Quiet hours", "Horas de silencio"),
            "notification_entry" to
                listOf("Storico delle notifiche", "Notification history", "Historial de notificaciones"),
            "automation_rule" to listOf("Regole di automazione", "Automation rules", "Reglas de automatización"),
            "automation_run" to
                listOf("Esecuzioni delle automazioni", "Automation runs", "Ejecuciones de las automatizaciones"),
            "app_setting" to listOf("Impostazioni", "Settings", "Ajustes"),
            "google_task_binding" to listOf("Liste di Google Tasks", "Google Tasks lists", "Listas de Google Tasks"),
            "google_task_link" to
                listOf("Collegamenti con Google Tasks", "Google Tasks links", "Enlaces con Google Tasks"),
            "purged_row" to
                listOf(
                    "Elementi eliminati definitivamente",
                    "Permanently deleted items",
                    "Elementos eliminados definitivamente",
                ),
        )

    fun of(table: String): String =
        labels[table]?.let { (italian, english, spanish) -> AppLanguage.current().pick(italian, english, spanish) }
            ?: table.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

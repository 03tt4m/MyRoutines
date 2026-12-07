package it.matteopinna.myroutines.database.backup

/** The parts of the data a person can bring back one by one (ADR 0031). */
enum class RestoreArea(
    val tables: List<String>,
) {
    TASKS(
        listOf(
            "task",
            "checklist_item",
            "task_recurrence",
            "task_dependency",
            "task_state_change",
            "category",
            "tag",
            "task_tag",
            "custom_field",
            "custom_field_value",
        ),
    ),
    PROJECTS(
        listOf(
            "project",
            "project_milestone",
            "project_link",
            "project_event",
            "project_tag",
            "category",
            "tag",
            "custom_field",
            "custom_field_value",
        ),
    ),
    CALENDAR(listOf("calendar_event", "plan_review")),
    ROUTINES(listOf("routine", "routine_step", "routine_run", "routine_run_step")),
    GOALS(listOf("goal", "goal_entry", "goal_event", "goal_link", "goal_milestone")),
    TIME(
        listOf(
            "timer_session",
            "timer_event",
            "timer_interruption",
            "timer_preset",
            "activity_entry",
            "activity_correction",
            "activity_attribution",
        ),
    ),
    INBOX(listOf("inbox_item", "note_item")),
    CHECKLISTS(listOf("standalone_checklist", "standalone_checklist_item")),
    PLACES(listOf("place", "movement")),
    REMINDERS(listOf("reminder", "quiet_period", "automation_rule")),
    TEMPLATES(listOf("item_template")),
    SETTINGS(listOf("app_setting")),
    ;

    /** How many rows of [preview] belong to this area. */
    fun rowsIn(preview: BackupPreview): Long = preview.tables.filter { it.table in tables }.sumOf { it.rows }
}

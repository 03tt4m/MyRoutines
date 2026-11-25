# Personal Productivity Ecosystem — Master Specification v0.2 Expanded

**Status:** Expanded reconstruction of the detailed requirements interview. This is the authoritative working baseline; technical decisions remain subject to Phase 0 validation.

**Principle:** Maximum useful functionality, minimum unnecessary complexity. No mandatory tutorials, intrusive onboarding, decorative features, or needless complexity.

## 1. Product principles and constraints

- Personal use; private distribution; Android and Windows.
- Free-only: no paid APIs/services, subscriptions, billing account, or future costs. Quota exhaustion suspends cloud capability safely while local use continues and queued changes remain.
- Local-first/offline-first: local saves are immediate; cloud is secondary.
- Optional Google account; local-only mode is fully usable and account connection later must not lose data.
- Google Calendar is the dominant external calendar.
- Shared domain/Core/data/sync and UI where practical; platform-native services and adaptations where necessary.
- Maintainable, modular, testable, documented, efficient, and pragmatic. Avoid abstraction for its own sake.
- Advanced features remain available but progressively disclosed. Default experience is clean.
- No telemetry/tracking. Diagnostics are local and voluntarily exportable.
- User remains in control of planning and automation. Explainable recommendations, reversible actions where possible.
- Data must be portable, exportable, recoverable, and protected across updates/migrations.
- Requirements use MUST/SHOULD/COULD/FUTURE/VALIDATE. Roadmap labels MVP/MVP+/1.x/ADVANCED/FUTURE are provisional and can change after validation.

## 2. Universal capture and Inbox

### Inbox
Universal intake for Task, Idea, Note, Project, Event, Routine, Goal, Link, Reference, and future entity types. Capture immediately, classify later. Preserve raw capture text and source.

### Quick Capture
Accessible from in-app navigation and, where practical, Android widget/shortcut/Quick Settings/notification/share intent/voice and Windows global shortcut/tray/mini-window/Command Palette. Capture must save locally before network or parsing.

### Classification
Local rules or optional local natural-language parsing may suggest entity type, title, date/time, deadline, priority, category, tag, project, context, or duration. Suggestions are reversible; raw input remains preserved; capture cannot be delayed by parser failure.

## 3. Tasks, To-do, and Projects — detailed requirements

### Task model
Task fields are optional unless required by a rule or task type: stable ID; title/description; state; manual priority; separate calculated Planner score; created/modified; start/earliest/preferred/due dates; hard/flexible deadline; ASAP; scheduled blocks; estimates/min/max/actual/remaining; sessions; progress/quantity/unit; completion criteria; checklist; nested subtasks; recurrence; dependencies; project/goal/milestone/routine/activity/calendar links; category/tags; context/energy/focus/location/availability; notes/links/files; custom fields; source/provenance; history/version/sync metadata.

### Task complexity and hierarchy
Simple, detailed, complex, multi-step, checklist, project-linked, independent, recurring, opportunistic, ASAP, scheduled, time/quantity-targeted. Nested subtasks are supported; convert subtask to independent task and vice versa while preserving identity/history where feasible. Parent completion behavior is configurable: require all children, allow incomplete children, prompt, or apply a rule. Progress can derive from subtasks, checklist, quantity, time, percentage, or manual.

### Checklist
Reorderable, reusable templates, optional/required items, completion contribution configurable, item-level history where useful.

### Completion/progress
Manual, subtasks, checklist, time, quantity, percentage, compound criteria, AND/OR. Partial progress is allowed and does not require completing the task.

### States
Default workflow: Inbox → Unorganized → To Do → Planned → In Progress → Waiting → Blocked → Delegated → Completed; plus Cancelled, Suspended, Archived and user-defined states/transitions. Preserve state history/timestamps.

### Priority and ASAP
Manual priority and Planner-computed score are separate. Scoring factors can include urgency, importance, deadline, overdue, project importance, goal contribution, dependencies, duration, availability, context, energy, preference, ASAP, consequence, and Essential/Target/Optional tier. Explain scores/recommendations. ASAP enters priority queue but does not automatically calendar-block unless configured.

### Dates/scheduling
Distinguish created, start, earliest, preferred, due/deadline, hard/flexible, scheduled block, calendar event, actual start/end, recurrence. Deadline does not imply block. Moving a block does not automatically change deadline.

### Duration/time
Fixed, estimate, min/max, subtask-derived, adaptive/historical, actual, remaining, multiple sessions, manual correction. Tracking is optional.

### Recurrence
Daily, selected weekdays, weekly, every N weeks, monthly, annual, interval, after completion, conditional, custom. Each occurrence has independent state/history. Recurrence may anchor to planned or actual completion. Generation horizon, skipped/missed handling, and retention configurable.

### Overdue
Configurable marking, notification, priority queue, replanning proposal, or approved automatic rescheduling. Preserve original deadline/history.

### Dependencies
Multiple strict/optional/recommended/conditional dependencies. Planner respects them. Manual bypass warns and may log reason. Detect dependency cycles.

### Context/energy
Optional context (home, university, gym, library, computer, phone, online/offline), energy, focus, difficulty, preference, consequence, location, availability. Planner only uses configured/available data.

### Views
Inbox, Today, Upcoming, Overdue, Next Actions, Waiting, Blocked, By Project, Priority, Context, Energy, Duration, Calendar, List, Kanban, Timeline. Custom saved views later.

### Templates/custom fields
Templates can define fields, checklist/subtasks, recurrence, duration, context, priority, completion criteria, links, notifications, rules, and custom fields. Custom fields: text, number, boolean, date/time, select, rating, duration, percentage, calculated, entity link.

### Projects
Lightweight containers: name, description/objective, state, priority, dates, tasks, milestones, goals, routines, progress, time/activity, notes, links/files, categories/tags, custom fields, template/history. Views: overview, tasks, Kanban, timeline, calendar, milestones, activity, docs, analytics. Nested projects optional, not mandatory.

### Notes/files
Descriptions, structured notes, checklists, links, external Drive documents/folders. Files remain in Drive when linked; avoid unnecessary duplication.

### Bulk and lifecycle
Multi-select/batch changes, preview impact, confirm risky actions, undo when feasible, log. Tasks/projects can cancel, abandon, suspend, archive, trash, permanently delete; optional reason; preserve history and allow reactivation when appropriate.

### Opportunistic work
Tag/identify opportunistic tasks. Planner may suggest them when time/context/energy match without interrupting essential commitments.

## 4. Routine Engine — detailed requirements

Routines are reusable workflows, not just habit checklists. A routine can contain phases/subphases, steps, tasks, checklist, timers, conditions, triggers, variants, completion criteria, durations, mandatory/optional status, and links to goals/projects/milestones/categories/activity.

### Types and templates
Use flexible types: morning/evening, study, workout, preparation, review, work process, habit, checklist, procedure, custom. Support master templates, reference-linked instances, independent copies, and versions.

### Reference/copy behavior
Reference-linked routines can receive template changes according to propagation rules. Independent copies preserve their own structure/version. Completed history is never rewritten. In-progress instances have configurable behavior on template change: retain current version, prompt, or safely update selected unfinished parts.

### Scheduling/triggers
Selected weekdays, daily, weekly, intervals, calendar, custom, exceptions, conditional/trigger-based. Triggers can be time, date, calendar event, task state, profile, context, location (if supported), another completion, or user action. Conditions can be nested AND/OR; prevent loops and explain rules.

### Mandatory steps
Phase/step status configurable: mandatory, optional, conditional, recommended. Completion criteria may be manual, steps/checklist, time, quantity, result, or compound.

### Variants
Minimal/short, standard, full, custom. Variants may change steps, durations, targets, and criteria. User can select at start or during execution. Planner may suggest based on time, energy, context, profile, or history.

### Execution
Guided/free/checklist/timer-assisted/manual/adaptive. During execution, pause, resume, interrupt, reorder, skip optional steps, edit instance, add/remove steps, change variant, correct progress. Default edits current instance; saving to template requires explicit choice.

### Instance/history
Separate instance state/history from template. Record start/end, state, variant, completed/skipped steps, pauses, actual time, progress, notes, source, activity/session links, template version.

### Duration
Fixed, estimated, min/max, sum of steps, variable, unspecified, or adaptive from history.

### Frequency/streaks
Flexible recurrence. Multiple independently configured streak metrics (consecutive, weekly frequency, target occurrences, minimum/ideal, grace, skip/recovery). Skipping does not necessarily erase history. Routine metrics configurable: completion, frequency, duration, variant, consistency, progress, quality, streak, interruptions, context.

### Spontaneous routine
Spontaneous execution is logged in Activity Ledger and contributes to metrics without requiring a planned occurrence.

## 5. Activity Ledger — detailed requirements

Central factual record of actual activity, from Task, subtask, Routine/step, Focus, Timer, Planner, Calendar, manual, spontaneous, import/integration.

Activity fields may include ID/type/title, start/end/duration, source/provenance/device, task/project/routine/goal/milestone/category links, context/location/mode/tags, notes, quantity/unit/progress, quality/result, difficulty/energy/optional mood, interruptions, planned reference, original/modified plan reference, session references, correction history, sync metadata.

Preserve individual sessions and aggregate by day/week/month/year, category, project, task, routine, goal, context, and type.

Planned and actual remain distinct: original plan, revised plan, actual execution, deviation/reason if known. Do not overwrite plan with actual.

### Overlap and attribution
Configurable handling of overlapping activities: real elapsed time, primary activity, secondary activity, attributed time. Analytics must avoid accidental double-counting. One activity may contribute to multiple tasks/projects/goals/milestones/routines/categories with explicit attribution/weight rules.

### Spontaneous activity
Can contribute to goals, milestones, projects, routine metrics, statistics, and Planner learning without retroactively changing the original plan.

### Progress/corrections
Partial progress by time, quantity, units, quality, checkpoints, custom criteria. Retroactive correction preserves original values and records corrected values, timestamp/device, optional reason. Corrections propagate consistently to task time, routine progress, goals, analytics, Planner actuals, Focus, and sync.

### Import/integration
CSV/JSON import: mapping, validation, preview, dedup, conflict, source identification, rollback/undo where possible. External activity: source identity, selective enablement, permission-aware, dedup and sync rules.

### Views
Timeline, calendar, list, aggregation, filters, drill-down/custom views.

## 6. Timer, Focus, and Pomodoro — detailed requirements

### Timer engine
Timestamp/persisted-state based, never dependent on UI tick count. Persist start, pause/resume, stop/end, state, session ID, type, links, source device, version, events, correction.

### Timer types
Countdown, stopwatch, Pomodoro, intervals, progressive, time/quantity target, generic/custom. May link to task/subtask/project/routine/step/goal/milestone/Focus/activity or be unlinked.

### Primary timer
Initially normally one primary active timer. Starting incompatible timer warns and offers cancel, stop, pause, replace, or allowed coexistence. Secondary timers are future/optional.

### Multi-device
Fundamental: start on one device, view/control on another. Sync commands/state with command IDs, timestamps, device, versions and idempotency. Offline local operation, later reconciliation, simultaneous-command conflict handling.

### Offline
Persist session and pauses, queue changes, reconcile later, preserve conflicts.

### Recovery
Recover after process/device restart. Android UI closure must not invalidate logical timer. Windows close normally minimizes to tray; full exit persists. Detect forgotten/anomalous sessions; do not invent time when uncertain.

### Corrections
Universal for timer types and linked sessions: start/end, total duration, pauses, pause length, productive time, state, interruption, reason. Preserve original/corrected values, timestamp, device, optional reason. Propagate to Ledger, task time, routine progress, goals, analytics, Planner actual, Focus, sync.

### Android
Validate foreground service requirements, notifications, controls, AlarmManager for appropriate alarms, WorkManager for non-exact sync/maintenance—not timer engine, battery/Doze, restart/recovery, force-stop limitations. Selective service, efficiency.

### Windows
Tray, timer controls, notifications, optional mini-window, startup, close/minimize/exit behavior, persistence/recovery.

### Pomodoro
Fully configurable work/break/long break/cycles/intervals/skip/extend/presets/active edit. Default: work target may continue overtime until break is started; starting break finalizes work and starts break; break may end automatically, next work waits for user. Configurable.

### Focus distinction
Focus can have timer or none and link to task/project/routine/goal/activity or be free. Pomodoro can be independent or linked. Overlap/mutual exclusion configurable.

### Focus UI
Minimal/full: activity, timer, progress, checklist, notes, controls, interruptions, current goal. Reduce distractions.

### Interruptions
Categories, duration, optional reason, impact/frequency. Distinguish short/long interruption, pause, unexpected stop, abandoned, resumed, early completion.

### Modes
Study, programming, reading, writing, work, gym, routine, generic/custom; configure timer, breaks, UI, sound, goals, notifications.

### Sounds
Profiles, custom audio import, per preset/mode, volume/vibration/silence; ambient sound optional/future.

### Session summary
Configurable actual duration, productive time, interruptions, progress, links, notes, completion, correction.

### Early finish
Completed/partial/interrupted/abandoned, actual duration, optional reason.

## 7. Planner — detailed requirements

Planner coordinates Calendar, tasks, projects, routines, goals, availability, priorities, dependencies, context/energy, actual activity.

### Automation
Manual, assisted, semi-auto, automatic; global/category/project/task. Explicit approval limits.

### Inputs
Manual priority, urgency, importance, deadline, overdue, project importance, goal contribution, dependency, duration/uncertainty, availability, calendar commitments, routine constraints, context, energy/focus, location/travel, preference, consequence, ASAP, Essential/Target/Optional, buffers/recovery.

### Scoring
Manual priority separate from calculated score. Configurable weights and explainability. User can inspect why a task is recommended.

### Capacity/realism
Configurable occupancy/capacity, breaks, recovery, free time, buffers, availability, duration uncertainty. Do not schedule every minute. Quantify overload.

### Buffer/free/recovery
Buffer protects transitions, preparation, travel, delays/overrun. Free time is intentionally unplanned relaxation/hobby/social/spontaneous. Recovery is rest. Distinct and configurable.

### Daily profiles
Normal, study-intensive, workout, free, recovery, low-time, travel, custom. Affect availability, capacity, routine variants, goals, notifications, Home, Focus and scheduling. Manual or suggested from calendar/context. Change during day; preserve completed activity, replan future, warn, reversible.

### Daily UI
Hybrid calendar/timeline + task list + priorities panel. Show external/internal events, tasks, routines, blocks, goals, availability, buffers, free time, actual activity and replanning controls. Drag/drop changes internal plan and Calendar according to sync rules.

### Daily review
Important, optional/skippable, data-assisted/user-controlled. Planned/completed/spontaneous, time, routines, focus, goals, missed items, estimate accuracy, interruptions, realism, replanning, tomorrow preparation.

### Weekly planning
Optional/configurable but desired: review commitments, distribute goals/tasks, balance workload, constraints, routines, overload, targets and replan.

### Overload
Quantify deficit, identify affected work, explain infeasibility, propose priority changes, moves, reduced targets, short variants, defer/sacrifice optional work; protect essential. Approval according to mode.

### Replanning triggers
Calendar changes, missed tasks, actual durations, spontaneous activity, new items, availability, profile, interruptions, goals/context/energy.

### Replanning
Preserve completed work and original/revised plans, identify affected future items, protect essential commitments, respect dependencies/constraints, quantify impact, offer alternatives, explain, remain controllable; avoid silent destructive changes.

### Tiers
Essential, Target, Optional; essential protected, optional sacrificed first. Goal modifications proposed.

### Learning
Local, transparent, editable, disableable: actual duration, completion, productive hours, delays, interruptions, context, energy, patterns. Improve estimates/recommendations without unexplained changes.

### Locations/travel
Named places, address, optional coordinates, typical duration, mode, recurrence/context. Manual/learned estimates and buffers; dynamic routing only if free/privacy/utility justified.

### Opportunistic
Suggest when time/context/energy match; do not disrupt essentials.

### Replanning mode
Manual, silent recalculation, assisted proposal, configurable auto.

## 8. Calendar / Google Calendar — detailed requirements

Google Calendar dominant for external commitments; internal calendar coordinates internal tasks/routines/blocks/activity.

Distinguish external event, internal event, task deadline, scheduled task block, routine occurrence, focus, actual activity, travel, buffer.

Selective calendar sync:
- Select calendars individually.
- Configure direction/read/write.
- Display/import/use for Planner.
- Rules by entity/category/project.
- Incremental, cache, debounce, batch, dedup, loop prevention.

External event edit rules: read-only, editable, confirmation, protected/sensitive, free-busy-only, excluded. Shared/sensitive events should not be automatically modified without authorization.

Internal event can be local, Google-synced, or selective.

Task deadline/block/session/actual time are separate; task may have multiple blocks. Moving block does not automatically change deadline.

Routine occurrence display/planning/sync configurable.

Detect conflicts, classify severity, propose alternatives, configurable handling/confirmation.

Incremental sync, quota-conscious, event-driven where possible.

Deletion: distinguish local/external, tombstone/recovery, avoid accidental propagation.

Conflict resolution uses source/timestamp/version/origin/manual, preserve data.

Offline cached calendar remains usable; local changes queue.

Timezone/DST/date-only/local event/travel/original timezone handled correctly.

Views: day/week/month/agenda/timeline/multi-day/custom.

Shared calendars according to permissions.

Privacy: full/title/freebusy/excluded.

Places and travel estimates/modes/buffers.

Availability = calendar + recurring rules + exceptions + profile + buffers + user constraints.

## 9. Goals and Milestones — detailed requirements

Types: time, quantity, frequency, consistency, completion, outcome, percentage, compound/custom.

Flexible hierarchy: Goal → Milestone → Subgoal → Task/Activity; nesting optional.

Criteria: manual/automatic/quantitative/AND-OR/nested/compound.

Targets: minimum, target, ideal, bonus, maximum.

Deadlines/periods: fixed/flexible/daily/weekly/monthly/yearly/custom/recurring/none.

Progress: automatic Ledger/links, manual correction, history.

Links: category/project/task/routine/tag/template/activity/milestone, manual or rules.

Milestones: manual/automatic/conditional.

Forecast: pace, elapsed/remaining, averages, capacity, expected completion/confidence.

Risk: detect, explain, propose schedule/target/variant/task changes; no unauthorized target changes.

Lifecycle: pause/suspend/modify/resize/abandon/complete/archive/reactivate; preserve original targets/history.

Periods: reset/continuity/history configurable.

Dashboard: progress, milestones, pace, forecast, risk, trend, links/custom widgets.

Integration: Planner/tasks/routines/projects/Ledger/Focus/Analytics.

Adaptive proposals from actual data; user controls changes.

Archive/abandon optional reason; historical metrics preserved and reactivation possible.

## 10. Analytics — detailed requirements

Scope: tasks/projects/routines/focus/time/goals/calendar/planning/habits/spontaneous activity/estimates/interruptions.

Hierarchical drill-down Category → Project → Task → Activity → Session.

Periods day/week/month/quarter/year/custom/project/goal/routine.

Comparisons: prior periods, goals, personal baseline, category/project/context, trends.

Pattern analysis distinguishes fact, hypothesis, suggestion and confidence.

Reports daily/weekly/monthly/yearly/project/goal/routine/custom.

Visualizations: charts, heatmaps, timeline, distribution, comparisons, progress, calendar, streaks/trends.

Gamification optional, moderate, disableable.

Dashboard modular/widgets/layout/filters/presets.

Export CSV/Excel/PDF/JSON/full/selective.

Metric versioning when historical interpretation changes.

Use mean/median/trend/distribution/variability/personal comparisons appropriately.

Planned vs actual, estimate accuracy, delays, overload, replanning, causes.

Interruptions frequency/duration/cause/context/impact/trend.

Insights explainable, confidence-aware, dismissible/disableable.

Local analytics/no telemetry.

## 11. UI/UX — detailed requirements

Adaptive Android bottom nav and Windows sidebar, shared modules/mental model, Command Palette.

Home customizable widgets/sections/order/size/filters/layout/presets, default Today/Planner.

Today: timeline, current activity, priorities, tasks, routines, Focus, goals, activity, quick capture, calendar, review.

Calendar all views and filters.

Personalization: themes, colors, density, layout, widgets, shortcuts, presets.

Interactions: drag/drop, swipe, long press, context menus, multi-select, batch, undo, shortcuts.

Universal search over entities/content/history/archive/integrations with filters/actions.

Command Palette: Windows commands/search/navigation/actions. Android quick-action equivalent.

Accessibility: contrast, scaling, keyboard, screen reader, focus order, reduced motion, touch targets.

Density compact/standard/comfortable by platform/module.

Progressive disclosure, advanced on demand.

Multi-select/bulk where appropriate.

Undo/redo when feasible, protect irreversible actions.

Common design system, platform-native adaptation.

States: loading/empty/offline/sync/error/conflict/success/permission/recovery.

Style: clean, modern, premium/function, hierarchy, selective cards.

Themes: light/dark/system/scheduled/custom/AMOLED black.

Typography/iconography consistent and scalable.

Animations purposeful/light/reduced-motion.

Feedback toast/snackbar/context/progress/undo.

Responsive layouts for Android sizes and Windows resizing/multi-window.

## 12. Settings — detailed requirements

Searchable modular hub, basic/advanced, contextual.

Precedence global→platform/device→module→category→project→entity; explain override/reset.

Profiles/presets manual/automatic.

Shared settings versus device/platform-specific.

Selective reset/defaults/recovery.

Deep configuration optional, not mandatory.

Feature flags global/platform/module/environment/experimental.

Lifecycle planned/in development/experimental/available/disabled/deprecated.

Config backup/export/versioning.

Transferable presets, validation, no paid dependencies.

Initial languages Italian, English, Spanish (Spain); localization-ready.

Regional default Italian/European: dd/MM/yyyy, 24h, Monday, metric; separate from UI language.

Themes light/dark/system/automatic/custom/AMOLED.

Automatic/manual/scheduled/pre-migration backups with retention.

Local diagnostics/log/status/export.

Privacy Center data/export/backup/restore/delete/retention/archive.

Optional PIN/biometrics/Windows Hello/timeout/auto-lock.

Sync controls Wi-Fi/data/frequency/low-power/modules/realtime/manual.

Local-only/no account, optional Google, devices, connect/disconnect/recovery.

Usage-based suggestions but no setting changes without approval.

## 13. Notifications and Automation

Internal Notification Center: history, category, status, priority, actions, filters.

Types timer/task/routine/planner/goal/sync/anomaly/automation.

Config hierarchy global→module→category→project→entity.

Multiple reminders, advance/repeat/escalation/snooze/sound/vibration/silence/overrides.

Quiet hours multiple ranges/days/profiles/exceptions/priority.

Priority levels and exceptions.

Actions complete/snooze/pause/stop/start/reschedule/open context where supported.

Rule engine Trigger→Conditions→Actions, AND/OR, priority, loop prevention, logs, permissions.

Triggers time/event/state/location if supported/calendar/task/routine/profile/timer/conditions.

Actions create/update/schedule/start timer/change profile/notify/sync/modify within authorization.

Internal quiet hours plus optional OS DND/Focus integration, permissions and fallback.

## 14. Integrations — detailed requirements

Adapter architecture, independently enableable, explicit contracts/status/permissions/diagnostics/failure isolation.

Assess cost, quota, privacy, reliability, maintenance, API compatibility, scopes, fallback, value, replaceability.

Google Tasks selective bidirectional: lists, mapping, hierarchy, dedup, conflicts, deletions, history, internal DB primary, rules by entity.

Drive links/folders/files/docs; external files remain in Drive, avoid duplication.

Docs initially links; later API creation/templates subject to quota/feasibility.

Keep future; Inbox internal primary.

Google account/service selection, tokens, revocation.

GitHub possible repos/issues/PR/milestones/commits/activity; initially read-only/selective; cache/rate limits.

Notion links/selected pages/databases; permissions/sync complexity evaluation.

Health Connect opt-in/granular/revocable/relevant data/local-first.

Samsung Health future; SDK/approval/maintenance/fallback assessment.

AI local rules initially. Future generative AI only free, optional, privacy-conscious, feasible.

MCP future adapter, granular read/create/edit/delete/planning/category permissions.

No paid API/service/subscription/billing.

Quota: suspend cloud, retain local/queue, notify.

Integration failure isolated, retry/fallback/diagnostics.

Integration Hub: status, permissions, connect, sync, errors, config, test, disconnect.

Least privilege, selected data, revocation, transparency.

Roadmap based on feasibility/free/privacy/benefit/risk.

Selective incremental cached retry/rate-limit-aware sync.

Disconnect: revoke credentials, retain local data, manage remote copies/removal.

## 15. Data model — detailed design guidelines

Entities likely include user/device/config; task/occurrence/subtask/checklist; project; routine/template/version/instance/step/variant; goal/milestone/period; calendar event/block; timer/session/event; focus; activity ledger/session; category/tag; custom field/value; notification; automation; integration/account/credential metadata; sync queue/change log; backup metadata; link/attachment; audit/history; saved view/preset.

Stable global UUID.

Typed relationships: parent/child, linked, depends, contributes, scheduled-as, created-from, reference-template, copy-of, session-of, source-of, related-to.

Common metadata only where sensible: created/modified, state, version, provenance, device, sync revision, tombstone, custom metadata. Keep domain models distinct.

History for relevant changes/state transitions/corrections/critical operations. Avoid indiscriminate event sourcing.

Independent versioning app/DB/sync/backup/config/entities as needed.

Soft delete/tombstones, retention, restore/permanent deletion.

SQLite/SQLDelight modular schema, migration, indexes, constraints, integrity.

Cache only where justified; explicit invalidation/source.

Separate domain model, sync DTO, local schema with explicit mapping/version conversion.

Selective domain events for Activity/Timer/Sync/critical operations.

Validation at domain/database/integrity levels.

Versioned migrations, tests, backup, validation, rollback/recovery/log.

Profiling, indexes, caching, pagination, query efficiency, large history/archive.

Checksums where useful, relationships, backup verification/recovery.

Modular ownership, controlled dependencies/API compatibility.

Typed, validated, versioned central configuration with safe defaults.

Central error model for domain/infrastructure/integration/recovery/user feedback.

Extensible without premature implementation.

## 16. Architecture and stack

Baseline direction: Kotlin Multiplatform, Compose Multiplatform, shared Core/UI where sensible, platform-native services, pragmatic Clean Architecture, SQLDelight/SQLite, MVVM/StateFlow/Coroutines, Koin, Ktor, Kotlin Serialization, modular monorepo. Validate.

Typical flow UI→ViewModel→Use Case→Repository/Interface→DB/Sync/Adapter.

Shared domain/business/data/sync/planner/tasks/projects/routines/goals/calendar/timer/focus/ledger/analytics. Platform Android widgets/services/notifications/shortcuts/health; Windows tray/startup/shortcuts/notifications/window.

Suggested modules: core/common, design-system, database, domain, activity-ledger, tasks, projects, routines, goals, calendar, planner, timer, focus, analytics, notifications, automation, integrations, sync, backup, settings, search. Platform modules for native capabilities. Do not split trivial components excessively.

Domain/data/presentation layers where useful, not mechanically.

MVVM immutable state, explicit events, structured concurrency.

Koin pragmatically, no service locator in domain.

SQLDelight shared SQL/type-safe generation; validate driver/migrations/performance/Windows.

Ktor shared networking/adapters; secrets not hardcoded.

Kotlin Serialization, versioned DTOs, explicit mapping.

Coroutines/Flow, cancellation, dispatchers, thread safety.

Repository boundaries; adapters for DB/cloud/integrations.

Use cases for meaningful operations, not every trivial getter.

Typed selective events; no uncontrolled global bus.

Shared design system/domain UI, platform composition.

Separate dev/test/release config and secrets.

Adapter interfaces per integration.

Sync protocol/backend independent from Firebase.

Structured local logging, levels/correlation/redaction.

Typed expected errors, central unexpected error/recovery.

Documentation and ADRs.

Suggested repo:
```text
apps/android
apps/desktop
shared/core
shared/common
shared/design-system
shared/database
shared/domain
shared/activity-ledger
shared/tasks
shared/projects
shared/routines
shared/goals
shared/calendar
shared/planner
shared/timer
shared/focus
shared/analytics
shared/notifications
shared/automation
shared/integrations
shared/sync
shared/backup
shared/settings
shared/search
platform/android/services
platform/android/widgets
platform/android/notifications
platform/android/shortcuts
platform/android/health
platform/windows/tray
platform/windows/shortcuts
platform/windows/notifications
platform/windows/startup
platform/windows/windows-services
build-logic
docs/architecture
docs/adr
docs/requirements
docs/integrations
docs/sync
docs/database
docs/testing
docs/releases
docs/user-guide
tools
```
Structure is a proposal, to be adjusted through validation.

## 17. Sync Engine

Local DB updates immediately; persistent queue records change. Incremental upload/download, batches, checkpoints, stable IDs, idempotency, dedup, priority, selective modules/entities; avoid whole DB sync.

Triggers event-driven, debounced, background catch-up, startup/foreground, reconnect, manual, periodic where OS permits.

Realtime selectively timer, Focus/current activity, important task/planning/device state. Batch history/analytics/archive/nonurgent.

Merge by entity:
- Ledger append/merge/dedup.
- Timer event reconciliation.
- Task field-aware.
- Notes merge/preserve variants.
- Checklist item-level where possible.
- Routine structure explicit conflicts.
- Config versioned.
- Delete tombstones.
- Critical conflicts preserve both/review.

Queue persistent: operation, payload/version, time, device, priority, state, retries, error, idempotency, checkpoint.

Offline fully usable; queue/reconcile.

Retry/backoff, limits, loop prevention.

Status global/module/entity, last sync, queue, errors, diagnostics.

Device registry, last activity/status, session/revoke.

Timer events timestamps/version/device/idempotency.

Concurrent modifications merge or preserve conflict.

Progressive initial sync essential-first/resumable.

New device auth, recovery, integrity, local backup.

Revocation blocks sync, configurable local behavior.

Cloud unavailable: local/queue/retry/status.

Quota: suspend cloud, local/queue preserved.

Protocol backend independent.

## 18. Firebase and cloud

Firebase Authentication + Firestore candidate. Existing MyBudget repo is a proof of concept for KMP/shared Core/SQLDelight/Ktor/Firebase Auth REST/Firestore REST/local-first/custom sync. Evaluate and reuse patterns, not domain models.

Prototype auth/token refresh/revocation, REST, security rules, batching, incremental sync, quota, platform compatibility, offline, conflicts, recovery.

Free-only: no billing account/card, Blaze/paid services. Quota exhaustion suspends cloud safely.

## 19. Security and Privacy

Optional Google auth, local mode. Connecting later reconciles without data loss.

Tokens in platform-protected storage (Android Keystore, Windows DPAPI/OS protection). No secrets hardcoded.

TLS; protect sensitive local data and backups. Assess DB encryption and cross-platform practicality; E2EE future evaluation.

No telemetry/tracking/ads; local voluntary diagnostic export.

Least-privilege, contextual permissions, explanations, fallback, revocation.

Optional PIN/biometric/Windows Hello/timeout.

Privacy Center for account/device/data/sync/permissions/backup/export/restore/delete/retention/archive/diagnostics.

## 20. Backup, recovery, portability

Separate backup from sync.

Automatic local, optional cloud, manual, pre-release, pre-migration; full/selective.

Scheduling/retention/rotation/size.

Restore full/selective by module/category/period/project/entity/config.

Integrity checks, schema/content/relationship validation, verified/tested restore.

Corruption isolation; never overwrite known-good backup.

Trash/retention/tombstone/selective/permanent deletion.

Exports: versioned complete backup, JSON, CSV, Excel, PDF/report, selective.

Privacy Center.

Error/audit/log/diagnostics/recovery.

## 21. Edge cases and resilience

- Interrupted operations: atomic/persistent where possible, validate/recover.
- Inconsistency: detect/isolate/safe recovery/diagnostics; no silent discard.
- Duplicates: stable IDs/source keys/rules/preview.
- Project deletion: archive/keep/unlink/transfer/selective delete, preview.
- Bulk actions: preview/impact/confirm/undo/log.
- Forgotten timer: anomaly/warning/correction/audit.
- Multi-device timer: versioned/idempotent commands.
- Timezone/clock: UTC/local/timezone references, detect anomaly.
- Offline timer: persist/reconcile.
- Overlap: primary/secondary/elapsed/attribution configurable.
- Unplannable task: constraints/reasons/alternatives.
- Overdue: configurable and replanning.
- External calendar change: impact/conflict/replan.
- Unrealistic plan: quantified deficit/alternatives/compromises.
- Unexpected event: preserve completed/essential, replan.
- Sync conflict: preserve versions/review.
- Google revoked: local works/reauth/queue.
- Quota: suspend cloud/retain queue.
- Stale sync: catch-up/checkpoint/status.
- Corrupt cloud: isolate/reconcile/restore.
- Permission denied: explain/fallback/request later.
- Severe error: recovery/saved state/ID/diagnostics.
- Irreversible action: confirmation/preview/undo/log.
- Background: persistence/jobs/resources/battery/recovery.
- Repeated errors: backoff/limits/circuit breaker/diagnostics.

## 22. Android

Target versions validate. Avoid Samsung-only dependency.

Widgets staged: Today/task/timer/Focus/routine/calendar/capture, configurable, interactive where supported.

Quick Settings configurable tiles: timer, Focus, capture, sync, tasks.

Static/dynamic/custom shortcuts.

Interactive notifications.

Background service only when necessary; jobs for maintenance/sync; timer engine timestamp-based.

Battery/Doze restrictions detection, guidance, fallback; don't assume unrestricted permissions.

Share intent for supported text/links/files.

Voice via OS dictation/local processing where possible, fallback.

Lifecycle persistence/recovery.

## 23. Windows

Tray timer/status/actions/notifications/configurable menu.

Optional mini-dashboard widgets/presets Timer/Today/Full.

Global shortcuts default:
- Ctrl+Alt+Space Quick Capture.
- Ctrl+Alt+T Timer.
- Ctrl+Alt+F Focus.
- Ctrl+Alt+D Today.
- Ctrl+Alt+P Planner.
- Ctrl+Alt+K Command Palette.
Custom/conflict detection.

Command Palette search/commands/navigation/actions.

Startup full/tray/background/off.

Close behavior configurable: tray/background/exit.

Multi-window where useful.

OS notifications actions/deep links.

Quick Capture global shortcut/mini-window/tray/Palette.

Focus UI and optional DND.

Native tray/startup/shortcuts/notifications/protocol handlers when useful.

Cross-platform mental model, native adaptations/fallback documented.

## 24. Quality, testing, maintenance

Unit/domain/database/migration/integration/sync/timer/planner/UI/platform/regression/recovery/performance/compatibility.

CI via GitHub Actions, mindful free limits.

Kotlin standards, pragmatic SOLID, naming/module boundaries, coroutine/Flow, errors, tests, lint, review checklist.

Documentation README, architecture, modules, diagrams, ADR, setup, coding, Git, tests, releases, DB, sync, integrations, troubleshooting, user guide.

ADRs context/options/decision/consequences/status/validation/links.

Dependency review: necessity/license/maintenance/vulnerabilities/transitives/KMP Windows/cost/replaceability.

Feature flags and lifecycle.

Backup/recovery pre-risk, retention, integrity, selective restore, encryption, independent cloud.

AI workflow: read docs, plan, inspect, approval for architecture/deps, test, docs, diff review, honest report.

Technical debt register and continuous maintenance.

## 25. Development strategy and roadmap

Vertical slices end-to-end. PoCs before broad implementation. Daily-driver MVP, then rapid expansion.

Tasks small/verifiable with objective/scope/dependencies/acceptance/tests/docs/DoD.

Prioritize value/dependency/risk/effort/technical cost/impact/validation.

Milestones technical and functional. Acceptance criteria testable, edge cases. Continuous diff/security/regression review. Releases alpha/beta/RC/stable. Feature flags. Personal daily use/friction/bugs/iteration. AI autonomy for implementation details; approval for architecture/security/data-loss/scope/dependencies.

### Phase 0 — Technical validation
- KMP Android/Windows.
- Compose shared Core/UI.
- SQLDelight drivers/migrations.
- Firebase Auth REST/token.
- Firestore REST/rules/batch/quota.
- Sync queue/merge/conflict/offline.
- Multi-device timer.
- Android background timer.
- Windows tray/startup/shortcut.
- Google Calendar OAuth/sync.
- Backup/restore.
- Notifications/widgets/Quick Settings.
- Installer/upgrade.
- Performance with realistic/large data.
- Device compatibility.
- Findings/ADRs/scope revision.

### Phase 1 — Foundation
Monorepo/build, architecture, design system, DB/migrations, local-first, settings/config, errors/logs, backup foundation, feature flags, CI/docs/tests.

### Phase 2 — Core productivity
Inbox/capture, task/subtask/checklist, projects, categories/tags, internal calendar, Google Calendar, Activity Ledger core, daily Planner, basic scheduling/replanning, Android↔Windows sync, optional account, backup/restore, notifications/settings.

### Phase 3 — Routines & Time
Routine templates/instances/checklist/variants/guided/free; timer types; Pomodoro; Focus; multi-device timer; sessions/activity; interruptions; recovery/correction; metrics.

### Phase 4 — Goals
Goals/milestones/criteria/progress/links/forecast/risk/Planner integration.

### Phase 5 — Analytics
Dashboard/reports/trends/planned-actual/estimate accuracy/interruption analysis/insights.

### Phase 6 — Advanced experience
Widgets/Quick Settings/Windows mini dashboard/Command Palette/customization/automation/Google Tasks/adaptive Planner/advanced notifications/custom views.

### Phase 7 — Future integrations
GitHub, Notion, Docs, Keep, Health Connect, Samsung Health, local AI, MCP and others after assessment.

## 26. MVP scope

### Must-have daily-driver
Android and Windows; shared architecture; DB/migrations; local-first/offline; universal Inbox/Quick Capture; tasks/subtasks/checklist/priority/date/duration; projects; categories/tags; calendar; Google Calendar; Activity Ledger; basic routines/execution; timer/stopwatch/countdown/Pomodoro; basic Focus; persistent/recoverable timer; multi-device timer; daily Planner; essential scheduling/replanning; availability/calendar constraints; sync; optional Google account; backup/export/restore; essential settings; notifications; diagnostics/recovery; private APK; Windows installer/upgrade; documentation/tests.

### MVP+ if safe
Basic goals/milestones; analytics; weekly planning; Google Tasks; widgets; Quick Settings; Windows tray; shortcuts; Home customization.

### 1.x
Advanced recurrence/routines/variants, goals/milestones, weekly Planner, Analytics, Google Tasks, adaptive Planner, widgets/tiles, Windows dashboard, Command Palette, customization, advanced notifications/automation.

### Advanced
Adaptive Planner/learning, forecasts, analytics, automations, custom views, additional integrations, health, advanced sync/configuration.

### Future
GitHub, Notion, Docs creation, Keep, Health Connect, Samsung Health, local AI, MCP, other integrations.

## 27. Distribution and updates

SemVer MAJOR.MINOR.PATCH with alpha/beta/rc.

Release: version, changelog, notes, build, tests, migrations, backup, known issues, tag, artifact, recovery plan.

Android private signed APK, manual install/update, preserve data/config.

Windows installer and optional portable, in-place update preserves data.

Manual controlled updates, user can defer.

Recovery for problematic release, backup/rollback where possible.

Channels alpha/beta/RC/stable, isolate experimental data if needed.

Secure persistent signing keys, signed artifacts and verification.

Guided install/prerequisites/recovery.

Uninstall choices: app-only, keep data, export, delete all.

Supported OS documented/tested.

Release docs include changelog, install, migration, known issues, recovery.

## 28. Definition of Done

Universal:
- Acceptance criteria satisfied.
- Appropriate tests pass.
- Edge/error behavior.
- Offline/local considered.
- Sync considered.
- Migration/recovery considered.
- UI states/accessibility.
- Docs/ADR updated.
- Feature lifecycle/flags.
- No unintended regression.
- Diff reviewed.
- Limitations reported.

Additional acceptance criteria for Timer, Planner, Sync, Calendar, Backup, Integrations, data migrations.

## 29. Success criteria

The product is successful if it:
1. Is useful every day.
2. Works offline.
3. Syncs Android/Windows reliably.
4. Has no paid infrastructure.
5. Coherently links tasks/projects/routines/goals/calendar/timer/focus/actual activity.
6. Planner helps without controlling.
7. Captures spontaneous activity without distorting plan.
8. Handles overload realistically.
9. Data is portable/recoverable.
10. Updates/migrations safe.
11. Core flows fast.
12. Default UI clean.
13. Advanced capabilities optional.
14. Codebase maintainable/documented/testable.
15. Can evolve without implementing future features prematurely.

## 30. Implementation agent instructions

This is the product baseline, not proof of implementation.

Before coding:
1. Read spec and ADRs.
2. Inspect repository/current state.
3. Identify module/dependencies.
4. Propose a vertical slice with acceptance criteria.
5. Respect local-first/free-only/privacy/modularity/recovery.
6. Validate technical assumptions with PoCs.
7. No paid services, telemetry, mandatory AI, or unapproved architecture changes.
8. Keep UI simple by default.
9. Preserve data and test migrations/recovery.
10. Run tests.
11. Review diff.
12. Update docs/ADRs.
13. Report completed/tested/untested/uncertain/deferred honestly.

Do not implement everything at once. Use roadmap, dependencies, feature lifecycle, validation, and vertical slices.

## Appendix — Decision coverage

This expanded edition reconstructs the decision areas from the interview: product principles; routine engine; tasks/projects; timer/focus; Planner; goals; analytics; UI; privacy/security/sync/backup; integrations; stack; roadmap; navigation; task details; routine details; Activity Ledger; Timer/Focus; Planner; Calendar; Goals; Analytics; settings; notifications/automation; integrations; data model; Sync Engine; security/backup; quality; development strategy; distribution; edge cases; detailed data model; architecture; design system; screen flows; platform-specific features; validation; MVP; roadmap.

## Appendix — Technical validation register

Technical validation—not unresolved product intent:
- Minimum Android/Windows versions.
- Compose Multiplatform capabilities.
- SQLDelight drivers/migrations/performance.
- Firebase REST/Auth/token lifecycle.
- Firestore schema/rules/quotas.
- Sync strategy/conflicts.
- Multi-device timer.
- Android background restrictions.
- Windows tray/startup/notifications/shortcuts.
- Google Calendar OAuth/scopes/quota/incremental sync.
- Google Tasks feasibility/mapping.
- Backup encryption/cross-platform restore.
- Installer/upgrade.
- Widgets/Quick Settings support.
- Global shortcuts/Command Palette.
- DB encryption practicality.
- Large dataset performance.
- Integration costs/privacy/maintenance/permissions.

Every validation should document objective, prototype, test scenarios, results, limitations, decision, ADR, and follow-up.


# Appendix C — Detailed decision register from the requirements interview

This register deliberately records concrete decisions and behavioral rules that should not be lost when the document is summarized. Where the exact original question phrasing is unavailable, this is a consolidated decision record rather than a verbatim transcript.

## C1. Product and architecture foundations
- Consolidate productivity tools/workflows into one personal ecosystem.
- Android and Windows are primary target platforms.
- Private personal use; public distribution is not a design requirement.
- Shared Core and data model; platform-specific UI/services where useful.
- Google Calendar remains the dominant external calendar.
- Local-first; local database is immediately usable and saves before network.
- Offline use is a first-class requirement.
- Optional Google account; local-only mode must work and connection later must not cause data loss.
- No paid service/API/subscription/billing account; no future charges.
- Quota exhaustion may suspend cloud functionality but must not suspend local application use or discard queued changes.
- Maintainable, modular, testable, documented, efficient, pragmatic architecture.
- Future MCP integration is considered architecturally but is not MVP.
- Requirements are divided into MVP, MVP+, 1.x, Advanced, Future and may be reprioritized after technical validation.
- Use configurable workflows rather than imposing a rigid productivity methodology.
- Keep default UI simple, expose advanced capabilities progressively.
- Avoid mandatory tutorial, intrusive onboarding, gratuitous gamification, decorative features, or features without clear utility.

## C2. Routine Engine decisions
- Routine structures may be flexible and hierarchical.
- Nested phases, subphases, steps, tasks, checklists, timers, conditions, variants, and completion criteria are supported.
- Reusable routines and templates are fundamental.
- Master/reference-linked routines and independent copies both exist.
- Reference-linked changes may propagate according to rules; independent copies preserve their version.
- Completed instances/history must never be retroactively rewritten by template edits.
- In-progress instances have a configurable policy when the template changes.
- Routine completion criteria can combine manual completion, steps, checklist, time, quantity, outcome, and logical AND/OR conditions.
- Mandatory/optional status of phases and steps is configurable.
- Routines may use triggers and nested AND/OR conditions.
- Frequency is flexible: days, intervals, calendar, custom, conditions, exceptions.
- Routine variants: short/minimal, standard, full, custom.
- Variant can be selected per occurrence and changed during execution.
- Planner may suggest variant based on time, energy, profile, context, and historical execution.
- Guided and free execution modes both exist.
- During execution, pause, resume, interrupt, reorder, skip optional steps, edit, add/remove steps, and correct progress.
- Default changes affect the current instance; saving to the master requires explicit choice.
- Each execution is a separate instance with state/history/version.
- Duration can be fixed, estimated, min/max, calculated from steps, variable, unspecified, or adaptive from history.
- Skipped routines have configurable handling.
- Multiple independent streak definitions may be configured.
- Spontaneous routine execution must be recorded and contribute to metrics without requiring a planned occurrence.
- Routine metrics are configurable and may include completion, frequency, duration, variant, consistency, progress, quality, streak, interruptions, and context.
- Routines link to tasks, projects, goals, milestones, Planner, Calendar, Focus, Activity Ledger, and Analytics.

## C3. Tasks, To-do, and Projects decisions
- Universal Inbox accepts tasks, ideas, notes, projects, events, routines, goals, links, references, and future types.
- Quick capture saves immediately; classification can happen later.
- Simple, detailed, complex, nested, checklist, recurring, project-linked, independent, opportunistic, ASAP, scheduled, and target-based tasks are supported.
- Nested subtasks; convert subtask to independent task and vice versa, preserving history/identity where feasible.
- Parent completion policy configurable: require children, allow incomplete, prompt, or apply rule.
- Task completion can be manual, checklist, subtasks, time, quantity, percentage, or compound.
- Partial progress is allowed.
- Manual priority and Planner-computed score are distinct.
- ASAP is distinct from deadline and priority; it enters a priority queue but does not necessarily block calendar time.
- Dates are distinct: creation, start, earliest, preferred, deadline, hard/flexible, scheduled block, actual session.
- Moving a scheduled block does not automatically change the deadline.
- Time estimates may be fixed, approximate, min/max, derived from subtasks, adaptive, or historical.
- Actual duration, remaining estimate, multiple sessions, and manual correction are supported.
- Recurrence supports daily, selected weekdays, weekly, every N weeks, monthly, annual, interval, after completion, conditional/custom.
- Each recurrence occurrence has independent state/history.
- Recurrence anchor (planned vs actual completion), generation horizon, missed/skipped behavior are configurable.
- Overdue handling is configurable: mark, notify, priority, suggest replanning, or auto-reschedule under authorized rules.
- Dependencies may be strict, optional, recommended, or conditional; multiple dependencies allowed.
- Planner respects dependencies; manual bypass warns and may record reason.
- Context/energy/focus/location/availability are optional.
- Task templates include fields, checklist/subtasks, recurrence, duration, context, priority, criteria, links, notifications, rules, custom fields.
- Views include Inbox, Today, Upcoming, Overdue, Next Actions, Waiting, Blocked, Project, Priority, Context, Energy, Duration, Calendar, List, Kanban, Timeline.
- Custom/saved views are later expansion.
- Projects are lightweight containers with name, objective, description, state, priority, dates, tasks, milestones, goals, routines, progress, time/activity, notes, links/files, category/tag, custom fields, template/history.
- Project dashboard has overview, tasks, Kanban, timeline, calendar, milestones, activity, docs, analytics.
- Nested projects are optional, not mandatory complexity.
- Notes and links can attach to tasks/projects/routines/goals/sessions/activity.
- Drive files remain external when linked; avoid needless local duplication.
- Bulk operations require preview/impact, confirmation for risky actions, undo where feasible, audit.
- Tasks/projects can cancel, abandon, suspend, archive, trash, permanently delete, and reactivate where appropriate.
- Optional reason; history retained.
- Opportunistic tasks can be recommended when time/context/energy matches, without disrupting essential work.

## C4. Timer, Focus, and Pomodoro decisions
- Timer engine uses timestamps and persisted state, never UI tick count.
- Persist start, pause/resume, stop/end, state, session ID, timer type, linked entity, source device, version, events, correction.
- Timer types: countdown, stopwatch, Pomodoro, intervals, progressive, time/quantity target, generic/custom.
- Timer can link to task/subtask/project/routine/step/goal/milestone/Focus/activity or be unlinked.
- Unlinked sessions still go to Activity Ledger and may be linked later.
- Normally one primary active timer initially; incompatible start warns and offers cancel, stop, pause, replace, or allowed coexistence.
- Multi-device timer is fundamental: start/control/view from Android or Windows.
- Commands use IDs/timestamps/device/version/idempotency; offline operation and reconciliation are required.
- Offline sessions persist and queue; preserve conflicts rather than silently discard.
- App/process/device restart recovery required.
- Android logical timer continues when UI closes; Windows close usually minimizes to tray, full exit persists.
- Forgotten/anomalous timers detected; do not invent time where state uncertain.
- Manual correction universally supports start/end, total, pauses, pause duration, productive time, state, interruption, reason.
- Preserve original and corrected values, timestamp, device, optional reason; propagate to Ledger, task, routine, goals, analytics, Planner, Focus, and sync.
- Android foreground service only when needed; AlarmManager for appropriate alert; WorkManager for non-exact sync/maintenance, not timer engine.
- Battery/Doze/restart/force-stop limitations require testing and fallback.
- Windows tray, controls, notifications, mini-window, startup, close/exit config, recovery.
- Pomodoro presets/cycles/breaks/long breaks/intervals/skip/extend/active editing configurable.
- Default work timer reaches target but may continue overtime until break is started. Starting break finalizes work and starts break. Break may end automatically; next work waits for user. Configurable.
- Focus is distinct from Pomodoro. Focus may have timer or not; Pomodoro may be independent or linked. Overlap/mutual exclusion configurable.
- Focus links task/project/routine/goal/activity or is free.
- Focus UI minimal/full, activity, timer, progress, checklist, notes, controls, interruption, goal.
- Interruption categories, duration, reason, impact and frequency.
- Modes: study, programming, reading, writing, work, gym, routine, generic/custom.
- Presets may configure timers, breaks, UI, sounds, goals, notifications.
- Sound profile, custom audio, per mode/preset, volume/vibration/silence; ambient audio optional/future.
- Session summary configurable.
- Early finish configurable as completed/partial/interrupted/abandoned, actual time and optional reason.

## C5. Planner decisions
- Planner is central coordinator for Calendar, tasks, projects, routines, goals, availability, priorities, dependencies, context, energy, actual activity.
- Automation levels: manual, assisted, semi-automatic, automatic; global/category/project/task settings and approval limits.
- Scheduling considers manual priority, urgency, importance, deadlines, overdue, project importance, goal contribution, dependencies, duration uncertainty, availability, Calendar, routine constraints, context, energy, focus, location/travel, preferences, consequence, ASAP, tiers, buffers/recovery.
- Manual priority and algorithmic suitability are separate.
- Score factors configurable and explainable.
- Realistic capacity, occupancy, breaks, recovery, free time, buffers, availability, and duration uncertainty; don't fill every minute.
- Buffer is transition/delay/preparation/travel protection. Free time is intentionally unplanned leisure/social/hobby/spontaneous. Recovery is rest. Distinct.
- Profiles: normal, study-intensive, workout, free, recovery, low-time, travel, custom.
- Profiles affect availability, capacity, routines/variants, goals, notifications, Home, Focus, scheduling.
- Profiles manual or suggested/automatic from Calendar/context. Changing profile preserves completed work, replans future, warns, and is reversible.
- Daily Planner hybrid timeline/calendar + task list + priority panel; events, tasks, routines, blocks, goals, availability, buffers, free time, actual activity and replanning controls.
- Drag/drop schedules internally and syncs Calendar according to rules.
- Daily review important but optional/skippable; planned/completed/spontaneous, time, routines, Focus, goals, misses, estimate accuracy, interruptions, realism, replanning, tomorrow preparation.
- Weekly planning optional/configurable but desired; commitments, goals/tasks distribution, workload balance, constraints, routines, overload, targets, replanning.
- Overload quantifies deficit and affected items, explains infeasibility, proposes prioritization, moves, target reduction, short variants, defer/sacrifice optional, protects essentials.
- Replanning triggers: Calendar changes, missed tasks, actual duration, spontaneous activity, new items, availability, profile, interruptions, goals, context/energy.
- Preserve completed work and original/revised plans; identify affected future; protect essentials; respect dependencies/constraints; quantify impact; offer alternatives; explain; avoid silent destructive changes.
- Tiers Essential/Target/Optional. Essential protected, Optional sacrificed first; goal change proposed.
- Local transparent/editable/disableable learning from actual duration, completion, productive hours, delays, interruptions, context, energy, patterns; improve estimates but no unexplained changes.
- Locations with name/address/optional coordinates/typical duration/modes/recurrence/context. Travel estimates manual/learned, buffers; dynamic routing only if free/privacy/utility justified.
- Opportunistic recommendations only when context/time/energy match, without disrupting essentials.
- Replanning modes manual, silent recalculation, assisted, configurable auto.

## C6. Calendar and Google Calendar decisions
- Google Calendar dominates external commitments; internal Calendar coordinates tasks/routines/blocks/activity.
- Distinguish external/internal event, task deadline, scheduled block, routine, Focus, actual activity, travel, buffer.
- Select calendars individually; sync direction and display/import/Planner use configurable.
- Rules by entity/category/project.
- Incremental sync, cache, debounce, batch, dedup, loop prevention; quota-aware.
- External event rules: read-only, editable, confirmation, protected/sensitive, freebusy, excluded.
- Shared/sensitive external event changes not automatic without authorization.
- Internal event may be local, synced, or selective.
- Deadline, block, session, actual time remain distinct; task may have multiple blocks.
- Routine occurrence display/planning/sync configurable.
- Detect conflicts, severity, alternatives, confirmation/configurable handling.
- Incremental/event-driven, selective and efficient.
- Deletion distinguishes local/external, tombstone/recovery, no accidental propagation.
- Conflict uses source/timestamp/version/origin/manual and preserves data.
- Offline cached Calendar usable; local changes queue.
- Timezone/DST/date-only/local/travel/original timezone handled.
- Day/week/month/agenda/timeline/multi-day/custom views.
- Shared calendars according to permissions.
- Privacy level full/title/freebusy/excluded.
- Places/travel/buffers.
- Availability from Calendar, recurring availability, exceptions, profile, buffers, constraints.

## C7. Goals and Milestones decisions
- Goal types: time, quantity, frequency, consistency, completion, outcome, percentage, compound/custom.
- Flexible Goal→Milestone→Subgoal→Task/Activity hierarchy.
- Criteria manual/automatic/quantitative/AND-OR/nested/compound.
- Targets minimum/target/ideal/bonus/maximum.
- Deadline fixed/flexible/daily/weekly/monthly/yearly/custom/recurring/none.
- Progress from Ledger/links, manual correction and history.
- Link manually or rules to category/project/task/routine/tag/template/activity/milestone.
- Milestones manual/automatic/conditional.
- Forecast pace, elapsed/remaining, averages, capacity, completion/confidence.
- Risk detection and proposal, no unauthorized target modification.
- Pause/suspend/modify/resize/abandon/complete/archive/reactivate; preserve original targets/history.
- Period reset/continuity configurable.
- Dashboard progress/milestones/pace/forecast/risk/trend/links/custom widgets.
- Integrate Planner/tasks/routines/projects/Ledger/Focus/Analytics.
- Adaptive proposals from actual data, user-controlled.
- Archive/abandon reason optional, preserve metrics/reactivate.

## C8. Analytics decisions
- Broad analytics but simple by default, deeper on demand.
- Domains: tasks/projects/routines/focus/time/goals/calendar/planning/habits/spontaneous/estimates/interruptions.
- Hierarchical drilldown Category→Project→Task→Activity→Session.
- Periods day/week/month/quarter/year/custom/project/goal/routine.
- Compare periods, goals, personal baseline, category/project/context/trends.
- Distinguish fact, hypothesis, suggestion; confidence where useful.
- Daily/weekly/monthly/yearly/project/goal/routine/custom reports.
- Charts, heatmaps, timelines, distributions, comparisons, progress, calendars, streaks/trends.
- Optional moderate gamification, disableable.
- Modular dashboard/widgets/layout/filters/presets.
- CSV/Excel/PDF/JSON/full/selective export.
- Metric versioning when definitions change.
- Mean/median/trend/distribution/variability/personal comparison appropriately.
- Planned vs actual, estimate accuracy, delays, overload, replanning, causes.
- Interruptions frequency/duration/cause/context/impact/trends.
- Insights explainable, confidence-aware, dismissible/disableable.
- Local/no telemetry.

## C9. UI/UX decisions
- Android adaptive bottom nav; Windows sidebar; shared conceptual modules.
- Command Palette on Windows and quick-action/search equivalent on Android.
- Home fully modular: widgets/sections/order/size/filter/layout/presets. Default Today/Planner.
- Today dashboard timeline/current activity/priorities/tasks/routines/Focus/goals/activity/capture/calendar/review.
- Calendar all views/filters/layouts.
- Themes/colors/density/layout/widgets/shortcuts/presets per platform.
- Drag/drop/swipe/long-press/context menus/multiselect/batch/undo/shortcuts.
- Universal search entities/content/history/archive/integrations, advanced filters and actions.
- Accessibility: contrast, scaling, keyboard, screen reader, focus order, reduced motion, touch targets.
- Compact/standard/comfortable density configurable.
- Progressive disclosure; simple by default.
- Multi-select and bulk where appropriate.
- Undo/redo where possible, protect irreversible operations.
- Shared design system, platform-native adaptation.
- UI states loading/empty/offline/sync/error/conflict/success/permission/recovery.
- Modern, clean, premium/function, hierarchy; selective cards.
- Light/dark/system/scheduled/custom/AMOLED.
- Consistent typography/iconography, scalable.
- Purposeful lightweight animations, reduced-motion.
- Toast/snackbar/context/progress/undo feedback.
- Responsive Android sizes and Windows resize/multi-window.
- No mandatory tutorial, no long onboarding, no intrusive popups; only minimal optional setup and on-demand help.

## C10. Settings decisions
- Modular searchable hub, categories, basic/advanced and contextual settings.
- Precedence global→platform/device→module→category→project→entity, explain/reset.
- Presets/profiles manual/automatic.
- Shared vs device/platform settings separated.
- Selective reset/defaults/recovery.
- Deep configuration optional.
- Feature flags global/platform/module/environment/experimental.
- Lifecycle Planned/In Development/Experimental/Available/Disabled/Deprecated.
- Configuration backup/export/versioning.
- Presets transferable/import/export/validate, free-only.
- Languages initially Italian, English, Spanish (Spain); localization-ready, no hardcoded strings.
- Regional default Italian/European: dd/MM/yyyy, 24h, Monday, metric; independent of UI language.
- Themes light/dark/system/automatic/custom/AMOLED black.
- Automatic/manual/scheduled/pre-migration backup and retention.
- Local diagnostics/log/status/export.
- Privacy Center data/export/backup/restore/delete/retention/archive.
- Optional PIN/biometrics/Windows Hello/timeout/auto-lock.
- Sync controls Wi-Fi/data/frequency/low-power/modules/realtime/manual.
- Local-only/no account, optional Google, devices, connect/disconnect/recovery.
- Usage suggestions but no automatic settings change without approval.

## C11. Notifications and Automation decisions
- Internal Notification Center with history/category/status/priority/actions/filters.
- Timer/task/routine/Planner/goal/sync/anomaly/automation notifications.
- Global→module→category→project→entity configuration.
- Multiple reminders, advance/repeat/escalation/snooze/sound/vibration/silence/overrides.
- Quiet hours multiple ranges/days/profiles/exceptions/priority.
- Priority classes and exceptions.
- Actions complete/snooze/pause/stop/start/reschedule/open context where supported.
- Rule engine Trigger→Conditions→Actions; AND/OR; priority; loop prevention; logs; permissions.
- Triggers time/event/state/location where supported/Calendar/task/routine/profile/timer/conditions.
- Actions create/update/schedule/start/change profile/notify/sync/modify only within authorization.
- Internal quiet hours and optional OS DND/Focus integration, permissions/fallback.

## C12. Integrations decisions
- Modular adapter/plugin architecture, independently enableable, contracts/status/permissions/diagnostics.
- Every integration assessed for cost/quota/privacy/reliability/maintenance/API compatibility/scopes/fallback/value/replaceability.
- Google Tasks selective bidirectional: lists/mapping/hierarchy/dedup/conflict/deletion/history; internal DB primary; rules by entity.
- Drive links/folders/files/docs; external files stay external, avoid duplication.
- Docs initially links, future creation/templates subject to API quota.
- Keep future; Inbox primary.
- Google accounts/services granular; token handling/revocation.
- GitHub possible repos/issues/PR/milestones/commits/activity; initially read-only/selective; cache/rate limits.
- Notion links/selected pages/databases; assess permissions/sync.
- Health Connect opt-in/granular/revocable/relevant/local-first.
- Samsung Health future, assess SDK/approval/maintenance/fallback.
- AI local algorithms initially; future only free, optional, privacy-conscious.
- MCP future adapter with granular read/create/edit/delete/planning/category permissions.
- No paid services/APIs/billing.
- Quota suspends cloud safely, local/queue preserved, notify.
- Failures isolated/retry/fallback/diagnostics.
- Integration Hub status/permissions/connect/sync/errors/config/test/disconnect.
- Least privilege, selected data, revocation/transparency.
- Roadmap feasibility/free/privacy/benefit/risk.
- Selective incremental cached rate-limit-aware sync.
- Disconnect revokes credentials, retains local data, manages cloud copies/removal.

## C13. Data model decisions
- Stable global UUIDs.
- Flexible typed relationships/hierarchies/multiple links and referential integrity.
- History/audit/events where relevant.
- Independent versions app, DB, sync, backup, config, entities as needed.
- Soft delete/tombstones/retention/restore/permanent delete.
- Modular SQLite, migrations, indexes, constraints, integrity.
- Cache/materialized data only when useful, explicit invalidation/source.
- Domain models, sync DTOs, local schema distinct, explicit mapping.
- Selective domain events for Ledger/Timer/Sync/critical operations, not full event sourcing by default.
- Multi-level validation and invariants.
- Migrations tested, backup, validation, rollback/recovery/log.
- Profiling/indexes/cache/pagination/query optimization.
- Large history archive/retention/efficient query.
- Integrity/checksum where useful, backup verification/recovery.
- Modular repo and controlled dependency/API boundaries.
- Dependency evaluation license/maintenance/security/KMP Windows/transitive/cost/replaceability.
- Explicit module contracts/compatibility/ownership.
- Central typed/validated/versioned configuration with safe defaults.
- Central error model.
- Extensible without premature feature implementation.

## C14. Sync Engine decisions
- Local DB immediate authority.
- Incremental persistent queue/change log/batches/version/checkpoints.
- Event-driven + debounce + background catch-up + manual.
- Realtime selectively timer/Focus/urgent; batch history/analytics.
- Per-entity merge/version, automatic or manual.
- Full offline with queue.
- Persistent retry/backoff/priority/dedup/error/status/recovery.
- Global/module/entity sync status, last sync, queue, errors, retry, diagnostics.
- Device registry/IDs/sessions/last access/revocation.
- Central timer state timestamps/events/version/offline conflict.
- Simultaneous changes specific merge/conflict preservation.
- Idempotency keys/stable IDs/dedup/idempotent operations.
- Recovery/checkpoint/retry/reconciliation/integrity.
- Selective module/category/device/data/priority.
- Progressive initial sync, essential first, status.
- New-device authentication, cloud recovery, integrity, local backup.
- Revoke device credentials/block sync/manage local/remote.
- Cloud unavailable: local, persistent queue, retry/status.
- Quota: Spark/no billing, suspend cloud, local preserved.
- Protocol backend-independent/replaceable.

## C15. Security/Privacy/Backup decisions
- Local/no account + optional Google auth/session/revoke.
- Android Keystore, Windows DPAPI/OS-protection; tokens secure.
- TLS, sensitive local protection, encrypted backup; E2EE future assessment.
- No telemetry/tracking/external collection; local voluntary diagnostics.
- Least privilege, contextual permissions, revoke/fallback.
- Optional PIN/biometric/Hello/auto lock.
- Local + optional cloud backup + manual; independent from sync.
- Automatic/manual/scheduled/pre-release/pre-migration.
- Retention/version rotation/space limits.
- Full/selective restore modules/categories/period/projects/entities/config.
- Integrity/checksum/content validation/test restore.
- Corrupt backup detection/isolation/recovery alternatives.
- Trash/retention/selective/permanent deletion/tombstones.
- JSON complete, CSV/Excel/PDF/report, dedicated backup format.
- Privacy Center.
- Error/audit/recovery/diagnostics/manual export.

## C16. Quality/maintenance decisions
- Full tests: unit/integration/database/sync/timer/planner/UI/regression/platform.
- CI builds/tests/lint/checks mindful of free limits.
- Rigorous Kotlin, pragmatic SOLID, lint/review checklist.
- Complete documentation.
- ADRs.
- Error registry.
- Feature lifecycle.
- Deprecation/compatibility/migration.
- SemVer alpha/beta/rc, changelog/release/build/tag/checklist.
- GitHub Issues templates/labels/milestones/priority/reproduction.
- Compatibility data/protocol/backup/migration/update.
- Universal and feature-specific DoD.
- AI workflow reads docs, plans, analyzes, approvals for architecture/deps, tests/docs/diff review.
- Continuous maintenance/security/performance/backup/bugs/compatibility/technical debt.

## C17. Development strategy decisions
- Vertical slices end-to-end.
- PoCs for risky components before broad development.
- Daily-driver MVP, core architecture, essential features, then expand rapidly.
- Roadmap phases/milestones/epics/tasks/dependencies/acceptance/progress.
- Small verifiable tasks.
- Dynamic priority by value/risk/dependency/technical cost/impact.
- Technical debt register.
- Technical and functional milestone deliverables.
- Testable acceptance criteria and edge cases.
- Continuous architecture/security/regression/diff review.
- Planned release milestones/checklists.
- Feature flags/lifecycle/experimental disable.
- Prioritize dependencies, vertical slices, daily utility.
- Real daily use, friction, bug tracking, iteration.
- AI autonomy for implementation details; approval for architecture/scope/security/data loss/dependencies.

## C18. Distribution decisions
- Private Android APK, manual install/update, preserve data/config.
- Windows installer and optional portable; in-place upgrade.
- Manual controlled updates with changelog, backup, defer.
- Recovery for bad release; backup/rollback where possible.
- Alpha/beta/RC/stable, experimental data/config isolation if needed.
- Persistent secure signing keys and signed releases.
- Guided install/config/prerequisites/recovery.
- Uninstall choices: app-only, keep data, export, delete all.
- Supported OS targets documented/tested/fallback.
- Release docs changelog/notes/install/migrations/known issues/recovery.

## C19. Edge-case decisions
- Atomic/persistent operations and recovery after interruption.
- Detect inconsistency, isolate and safely recover, diagnostics.
- Duplicate detection, rules, preview/review.
- Project deletion with linked entities: configurable archive/keep/unlink/transfer/selective delete.
- Bulk preview/impact/confirm/undo/log.
- Forgotten timer warning/anomaly/correction.
- Multi-device timer versioning/idempotent commands/conflicts.
- Timezone/DST/clock-change robust timestamps/anomaly.
- Offline timer continues locally and reconciles.
- Overlap configurable.
- Unschedulable task: reasons, constraints, conflict, alternatives.
- Overdue: configurable proposal/replanning/impact.
- External Calendar change: detect/impact/replan/conflict.
- Unrealistic plan: alternatives, quantified deficit, compromises.
- Sudden event: intelligent replanning, protect completed/essential/constraints.
- Sync conflict: preserve both versions/quarantine/proposal/manual.
- Google revocation: local works/warn/reauth.
- Quota: cloud suspended/local queue retained.
- Stale sync: progressive catch-up/priority/checkpoint/status.
- Corrupt cloud data: isolate/backup/restore/reconcile valid local.
- Permission denial: explain/fallback/request later.
- Severe error: recovery/saved state/readable message/ID/diagnostics.
- Irreversible operation: contextual confirmation/preview/undo/log.
- Background: persistence/selective jobs/resources/battery/recovery.
- Repeated errors: backoff/circuit breaker/retry limits/diagnostics/fallback.

## C20. Screen/flow decisions
- Adaptive Android bottom navigation, Windows sidebar; shared modules and mental model.
- Home configurable, Today/Planner default.
- Today sections configurable: current activity, priorities, timeline, routines, goals, capture, etc.
- Calendar day/week/month/agenda/timeline/multi-day/custom.
- Integrated Calendar/Planner: Calendar external/internal events; Planner adds task/routine/priorities/scheduling.
- Home advanced customization: widgets/sections/order/size/layout/filter/preset.
- Daily profiles influence Planner, availability, routines, goals, notifications, Home; configurable/manual/automatic/reversible, avoid hiding critical data.
- Inbox universal with capture/classification/conversion.
- Task editor quick + full.
- Project dashboard overview/progress/tasks/milestones/timeline/activity/docs/analytics.
- Routine editor structure/variants/triggers/preview/history.
- Routine execution guided/free/timer/checklist/progress/pause/changes.
- Focus adaptive with activity/timer/progress/checklist/notes/controls.
- Planner timeline/calendar + task list/priorities/replanning.
- Goal dashboard progress/target/milestone/forecast/risk.
- Ledger timeline/calendar/list/filters/aggregation.
- Analytics dashboard/reports/drill-down.
- Calendar unified filters.
- Universal Search.
- Settings hub.
- Integration Hub.
- Backup/Restore Center.
- Privacy Center.
- Notification Center.
- Device management.
- Error screen actionable/retry/ID/diagnostics.
- Empty states contextual, not tutorial-heavy.
- Onboarding short, optional, skip, setup only when necessary.
- On-demand help.
- Deep links/navigation from task→project→goal→activity→session→calendar.
- Back/history/breadcrumbs/context restoration.

## C21. Platform feature decisions
### Android
- Widgets staged, configurable for Today/task/timer/Focus/routine/calendar/capture.
- Interactive where OS supports.
- Quick Settings tiles configurable for Timer/Focus/Capture/Sync/tasks.
- App shortcuts static/dynamic/configurable.
- Interactive notification controls.
- Background services/jobs only when justified; timer timestamp engine.
- Battery restrictions detection/guidance/fallback, don't assume unrestricted permission.
- Share intent captures text/link/files supported.
- Voice via OS dictation/local parser when feasible.
- Lifecycle state persistence/recovery.

### Windows
- Tray with timer/status/actions/notifications/configurable menu.
- Optional mini-dashboard, configurable, Timer/Today/Full presets.
- Default global shortcuts: Ctrl+Alt+Space capture; Ctrl+Alt+T timer; Ctrl+Alt+F Focus; Ctrl+Alt+D Today; Ctrl+Alt+P Planner; Ctrl+Alt+K Command Palette. Custom and conflict detection.
- Command Palette for search/commands/navigation/actions.
- Startup full/tray/background/off.
- Close behavior configurable minimize/tray/background/exit.
- Multi-window where useful.
- OS notifications with actions/deep links.
- Quick Capture global shortcut/mini-window/tray/Palette.
- Focus UI and optional OS DND.
- Native tray/startup/shortcuts/notifications/protocol handlers where practical.
- Same cross-platform mental model, native adaptation and documented fallbacks.

## C22. MVP and roadmap decisions
### MVP
- Daily-driver, not a demo.
- Android/Windows.
- Shared architecture and DB.
- Local-first/offline.
- Inbox/Quick Capture.
- Tasks/subtasks/checklists/priorities/dates/durations.
- Projects.
- Categories/tags.
- Calendar and Google Calendar.
- Activity Ledger.
- Basic routines/execution.
- Timer/stopwatch/countdown/Pomodoro.
- Basic Focus.
- Persistent/recoverable timer.
- Multi-device timer.
- Daily Planner.
- Essential scheduling/replanning.
- Availability/Calendar constraints.
- Sync Android↔Windows.
- Optional Google account.
- Backup/export/restore.
- Essential settings/customization.
- Notifications/diagnostics/recovery.
- Private APK and Windows installer/update.
- Docs/tests.

### MVP+ (if feasible safely)
Basic goals/milestones, analytics, weekly planning, Google Tasks, widgets, Quick Settings, Windows tray, capture shortcuts, Home customization.

### 1.x
Advanced recurrence/routines/variants; goals/milestones; weekly planning; Analytics; Google Tasks; adaptive Planner; widgets/Quick Settings; mini dashboard; Command Palette; customization; notifications/automation.

### Advanced
Adaptive Planner/learning, forecasts, advanced Analytics, automation, custom views, more integrations, health, advanced sync/config.

### Future
GitHub, Notion, Docs creation, Keep, Health Connect, Samsung Health, local AI, MCP, other integrations after evaluation.

## C23. Roadmap/acceptance
- Phase 0 technical validation before broad implementation.
- Phase 1 Foundation: repo/build/architecture/design system/database/migrations/local-first/config/errors/logs/backup/flags/CI/docs/tests.
- Phase 2 Core Productivity: Inbox/task/project/category/calendar/Google Calendar/Ledger/Planner/scheduling/replanning/sync/account/backup/notifications/settings.
- Phase 3 Routines & Time: templates/instances/checklists/variants/execution/timers/Pomodoro/Focus/multi-device/activity/interruption/recovery.
- Phase 4 Goals.
- Phase 5 Analytics.
- Phase 6 Advanced experience.
- Phase 7 Future integrations.
- Vertical slices, small tasks, acceptance criteria, tests, dependencies, DoD.
- Dynamic priority by value/risk/dependency/effort/technical cost/impact.
- Review milestone deliverables and technical debt.
- Personal daily-use feedback loop.

## C24. Technical validation register
Validate minimum OS versions, KMP/Compose platform capability, SQLDelight drivers/migrations/performance, Firebase Auth REST/token lifecycle, Firestore schema/rules/quota, sync conflict/offline, multi-device timer, Android background restrictions, Windows tray/startup/notification/shortcuts, Calendar OAuth/scopes/quota/incremental sync, Tasks mapping, backup encryption/cross-platform restore, installer/upgrade, widgets/Quick Settings, Command Palette/global shortcuts, DB encryption, large data performance, integration costs/privacy/maintenance/permissions.

Each PoC should record objective, branch/artifact, test scenarios, results, limitations, decision, ADR, and follow-up tasks.

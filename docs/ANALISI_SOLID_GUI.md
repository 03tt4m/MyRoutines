# Analisi SOLID / codice morto / GUI

Data: 28/11/2026, branch `feat/step-7b-planner-routine-variants`.

## 1. Codice morto rimosso (incremento 9l)
- `DependencyTreeCodec` (JSON di `DependencyNode`): non più usato per la persistenza (ora `DependencyTreeRuleCodec` via `RuleNode`). File eliminato; test migrato.
- `TriggerMode.fromStorage`: non più usato (la persistenza trigger è `RuleNode`). Rimosso; test rimosso.
- Annotazioni `@Serializable`/`@SerialName` su `DependencyNode`/`DependencyCondition`: eliminate (nessuna serializzazione residua).

## 2. Violazioni SOLID / problemi strutturali (da rifattorizzare)
Priorità alta (file "dio" > 600 righe, UI + logica miste):
- `feature/goals/presentation/GoalDetail.kt` (~955): composable + sezioni + logica di presentazione. → Scomporre in sezioni (`GoalHeader`, `GoalProgress`, `GoalNotes`, `GoalTasks`, `GoalHistory`) + `GoalDetailViewModel` più sottile.
- `feature/analytics/presentation/StatisticsScreen.kt` (~801): screen + grafici + filtri. → Estrarre `StatisticsFilters`, `StatisticsChart`, `StatisticsSummary`.
- `feature/tasks/presentation/tasks/TasksScreen.kt` (~705) e `TaskBoard.kt` (~498): board + card + swipe. → `TaskCard`, `TaskRow`, `TaskBoardState`.
- `feature/calendar/presentation/EventEditor.kt` (~677) e `GoogleEventEditor.kt` (~506): editor + validazione + picker. → Estrarre `EventFormFields`, `EventDateTimePickers`, validazione in `EventValidator`.
- `feature/routines/presentation/RunView.kt` (~660): run + step + timer. → `RunStep`, `RunTimer`, `RunHeader`.
- `feature/tasks/presentation/editor/RecurrenceEditor.kt` (~622): editor + regole + anteprima. → `RecurrenceRuleFields`, `RecurrencePreview`.

Violazioni OCP/SRP nei ViewModel:
- `PlannerViewModel` (~526): costruisce contesto regole + combina molti flussi. → Estrarre `PlannerContextFactory` (costruzione `RoutineTriggerContext`/`RuleContext`) e `PlannerQuery` (combine).
- `TasksViewModel` (~583): CRUD + filtri + selezione + batch. → Separare `TaskFilterState`, `TaskSelection`, `TaskBatchActions`.

DIP/interfacce:
- I composable ricevono i ViewModel concreti (es. `GoalDetailContent(vm: GoalDetailViewModel)`): accoppiamento forte. → Dipendere da interfacce/handler o da stato immutabile + lambda ( unidirectional data flow ), così i composable sono testabili senza ViewModel.

## 3. GUI (Compose) — criticità
- File > 600 righe: difficile manutenzione e merge; splitting come sopra.
- `remember`/`rememberSaveable` su stati locali: verificare che gli stati di UI (dialog aperti, filtri) siano `rememberSaveable` dove serve (es. `RoutineTriggerEditor` `picking` è `remember`, non sopravvive alla rotazione → usare `rememberSaveable`).
- Stringhe hardcoded: alcune UI mostrano testo non in `strings.xml` (es. `Text(place.name)`, `Text(day.toString())`): accettabile per valori dinamici, ma le etichette statiche vanno in `strings.xml`.
- `when` esaustivi: coperti dal compilatore (nessun `else` mancante); nessun `TODO`/`FIXME` reale nel codice.

## 4. Piano consigliato (incrementi successivi)
1. `rememberSaveable` per gli stati UI dei dialog (fix a basso rischio).
2. Split di `GoalDetail.kt` e `StatisticsScreen.kt` (le più grandi).
3. Estrazione `PlannerContextFactory` da `PlannerViewModel`.
4. Introduzione di handler/lambda nei composable per ridurre l'accoppiamento ai ViewModel.
5. Rimozione eventuali duplicazioni (es. picker data/ora condivisi tra editor).

## 5. Verifiche
- `spotlessKotlinCheck`, `:shared:core:desktopTest`, `:shared:feature:tasks:desktopTest`, `:shared:feature:routines:desktopTest`, `:apps:android:compileDebugKotlin`: verdi dopo la pulizia.

## 6. Esito (29/11/2026, blocchi 3–6 del piano)
- Fatto: split di `GoalDetail`, `StatisticsScreen`, `TasksScreen`, `EventEditor`, `RunView`, `RecurrenceEditor`, `ProjectsScreen`; `PlannerContextFactory` (PR #108); picker condivisi (PR #110–#114); SQL fuori dai ViewModel della sync (`GoogleCalendarSettingsStore`); token di spaziatura e `LayoutWidths`/`TwoColumnForm` (blocco 5); `KoinGraphTest` per il grafo delle dipendenze.
- Ancora aperto: `TasksViewModel` (filtri, selezione e azioni in blocco insieme), composable che ricevono il ViewModel concreto, test dei ViewModel di Attività e Timer.


# ADR 0012: Motore di regole unificato (condizioni e trigger)

Stato: accettato (2026-11-29)

## Contesto

Spec §3 (dipendenze e ricorrenze) e §4 (routine) chiedono condizioni e trigger esprimibili e combinabili: stato di un'attività, campi personalizzati, evento del calendario, posizione, completamento di un'altra routine, tempo/data, con AND/OR (anche annidati) e prevenzione dei cicli. Oggi esistono due contratti affini ma separati: `RoutineTrigger`/`RoutineCondition` in `shared/core/routine` (ADR 0011) e `DependencyNode`/`DependencyCondition` in `feature/tasks/domain` (ADR 0006). Entrambi usano un contesto con segnali del giorno; nessuno copre campi, calendario, posizione o ricorrenze condizionali. L'ADR 0006 rimanda esplicitamente a un motore unico da progettare insieme.

## Decisione

1. **Motore unico, contratti in `shared/core`.** Un solo modello di condizione/trigger in `shared/core` (pacchetto `core.rule`), riusato da routine (trigger), dipendenze (condizioni) e ricorrenze (condizioni di generazione). Ogni modulo fornisce il proprio `RuleContext` (segnale per tipo di condizione) senza dipendere dagli altri (ADR 0002).
2. **Famiglie di condizioni (phased).**
   - **Stato** (`StateIs`): una task/routine è in un certo stato. Fatto per le dipendenze (ADR 0006, incremento 6).
   - **Campi personalizzati** (`FieldIs`): il valore di un campo (di una task/progetto) è uno tra i valori attesi. Incremento 7 (questo ADR).
   - **Calendario** (`CalendarEventIs`): esiste un evento (interno o Google) che soddisfa un vincolo (giorno/orario/titolo). Rinviato: richiede accesso al calendario nel contesto.
   - **Posizione** (`PlaceIs`): l'utente è in un luogo (spec §3 Context/energy). Rinviato: richiede il segnale di posizione del Planner.
   - **Completamento routine** (`RoutineCompleted`): un'altra routine è stata completata. Già presente nei trigger routine; da unificare.
   - **Tempo/data** (`AfterTime`, `DateIs`): già presenti nei trigger.
3. **Combinazione e cicli.** `ALL`/`ANY` annidabili (già in `DependencyNode`), `RoutineTriggerGraph.cyclicIds` per i cicli di completamento; un motore unico riusa lo stesso rilevatore.
4. **Ricorrenze condizionali.** Una serie `COMPLETION`/`SCHEDULE` può avere una condizione: l'occorrenza si genera solo se la condizione è vera al momento della generazione ( riusa `RuleContext`). Rinviato all'incremento che introduce il contesto unificato per le ricorrenze.
5. **Retrocompatibilità.** I contratti attuali restano; l'unificazione è incrementale (prima `shared/core`, poi i moduli migrano). Nessuna migrazione finché non si introduce il contesto unificato.

## Compatibilità

- Modulo `shared/core` più estensioni ai contratti esistenti; nessuna migrazione in questo incremento. I dati e i payload attuali restano validi.
- La migrazione dei consumatori (routine, dipendenze, ricorrenze) al motore unico è per passi, con ADR e test dedicati.

## Stato implementazione (incremento 8)

- Modello unificato in `shared/core/rule`: `RuleCondition` (StateIs, FieldIs, ProfileIs, EnergyIs, AfterTime, Completed, PlaceIs, CalendarEventOn), `RuleNode` (Leaf/Group annidabili), `RuleContext` (tutti i segnali) e `RuleEvaluator` puro; `RuleGraph.findCycle/hasCycle/cyclicIds` per i cicli di completamento. Solo `shared/core`, nessuna migrazione, nessun consumer migrato.
- I consumer attuali migrano per passi: **incremento 9a** — `RoutineTrigger.matches` e `DependencyEvaluator.isSatisfied` ora delegano a `RuleEvaluator` (convertitori `toRuleNode`, `IsClosed`/`Not` per la semantica "prerequisito chiuso" e "quando"); `hasOpen`/blocked/confirm restano per la distinzione STRICT/RECOMMENDED. La migrazione completa dei tipi e la UI dei campi restano da fare.

## Calendario e posizione (incremento 9c)

- `RoutineCondition.PlaceIs(places)` e `CalendarEventOn(day)`; `RoutineTriggerContext` porta `today`, `places` e `calendarDays`; `RoutineTrigger.matches` li passa a `RuleEvaluator`. Il Planner riempie il contesto con i luoghi (`DaySituation.contexts`) e i giorni con eventi. La UI dell'editor mostra queste condizioni in sola lettura (creazione da dati). Le ricorrenze/dipendenze non hanno ancora questo contesto (seguono l'incremento di wiring dedicato).

## UI dei campi (incremento 9d)

- `TaskEditorViewModel.customFields` espone i campi personalizzati delle attività; `DependencyTreeEditor` riceve `fieldNames` e, per una condizione `FieldIs`, mostra il nome del campo e un campo di testo per i valori (separati da virgola). Così le condizioni su campi sono configurabili dall'editor. La creazione di condizioni luogo/calendario resta in sola lettura (derivano dai dati).

## Wiring del contesto (incremento 9e)

- `shared/core` aggiunge `RuleContextProvider` (`places()`/`calendarDays()`, default vuoto) e `EmptyRuleContextProvider`. `DependencyEvaluator.isSatisfied/isBlocked/needsConfirmation` e `TaskRecurrences` (costruttore) accettano il provider e lo fondono nel `RuleContext`. Così `PlaceIs`/`CalendarEventOn` sono valutabili anche da ricorrenze/dipendenze: restano false finché non c'è una fonte reale (il Planner ha la sua; i consumer data-layer usano il default vuoto). Test `RecurrenceAndDependencyTest.recurrenceWithPlaceConditionFollowsTheContextProvider`.
- Fonte reale: `SqlRuleContextProvider` (tasks/data) legge i giorni con evento da `calendar_event` (`selectInRange`, finestra ±90g) e i luoghi dallo snapshot di `planner.contexts.<oggi>` (raccolto in un `@Volatile` da un collector su `AppDispatchers.io`); è cablato in DI come `RuleContextProvider` per `TaskRecurrences`. Ora `CalendarEventOn` e `PlaceIs` funzionano per le ricorrenze. Limite: lo snapshot luoghi segue il giorno corrente e si aggiorna ai cambi dello store; un cambio data a mezzanotte è raccolto alla sottoscrizione successiva. Test `sqlContextProviderReadsEventDaysFromTheCalendar`, `sqlContextProviderReadsPlacesFromThePlannerSituation`.

## UI condizioni luogo/calendario (incremento 9h)

- `RoutineTriggerEditor` rende modificabili `PlaceIs` (chips `WorkContext`, multi-selezione) e `CalendarEventOn` (pulsante data con `DatePicker`); prima erano in sola lettura. Completa l'authoring delle condizioni del motore unificato.

## Migrazione persistenza trigger routine (incremento 9i)

- `RoutineTrigger` mantiene l'API pubblica `mode` + `conditions` (UI/test invariati) ma la **persistenza** in `routine.trigger_conditions` ora è un `RuleNode` (JSON via `RuleNodeCodec`) invece del codec testuale `P/E/R/T/H/D`. `fromStorage` decodifica e appiattisce (Leaf o Group AND/OR); `storedConditions` codifica. Il DB è vuoto (prima installazione), quindi nessuna migrazione dati. Test `RoutineTriggerTest.storedConditionsRoundTripThroughRuleNode`.

## Condizioni dipendenze unificate (incremento 9j)

- `DependencyCondition` aggiunge `PlaceIs(places)` e `CalendarEventOn(day)` (mappate a `RuleCondition` e valutate con il `RuleContextProvider`); `hasOpen`/`conditionHolds` threadano il provider. Così le dipendenze condizionali usano lo stesso vocabolario di routine/ricorrenze (luoghi/eventi inclusi). UI: `summary` mostra i nuovi tipi. Test `DependencyNodeTest.placeConditionGatesTheSubtree`.

## Migrazione persistenza dipendenze (incremento 9k)

- `task.dependency_tree` ora è un `RuleNode` (JSON `RuleNodeCodec`) invece del JSON di `DependencyNode`; `kind` STRICT/RECOMMENDED è portato nel `tag` generico del `Leaf`. `DependencyTreeRuleCodec` (encode/decode) fa da ponte; `SqlDependencyRepository`, `SqlTaskRepository` e `SqlDependencyBlocker` usano il nuovo codec. `DependencyNode` resta il tipo in memoria/editor (convertito avanti/indietro). Estensione core: `RuleNode.Leaf.tag` + codec (backward-compatible). Test `DependencyNodeTest.ruleCodecRoundTripsKindAndWhen`.

## Completamento (2026-11-29, blocco 3 del piano)

- **Un solo vocabolario di condizioni.** `RoutineCondition`, `RoutineTriggerContext` e `RoutineTriggerGraph` sono rimossi: `RoutineTrigger` contiene direttamente `RuleCondition` (`RoutineTrigger.isSupported` dice quali tipi valgono per una routine; `validate` rifiuta gli altri), si valuta su `RuleContext` e i cicli usano `RuleGraph` tramite `Map<String, RoutineTrigger>.asRules()`. Il formato salvato in `routine.trigger_conditions` non cambia.
- **Guardie delle dipendenze sul valutatore comune.** `DependencyEvaluator` costruisce un solo `RuleContext` per valutazione e valuta anche le guardie `When` con `RuleEvaluator`; non c'è più una seconda implementazione delle condizioni.
- **`DependencyNode` resta il modello dell'editor, per scelta.** Porta in modo tipizzato ciò che `RuleNode` codifica per convenzione (tipo STRICT/RECOMMENDED nel `tag`, `When` come `OR(Not(guardia), ramo)`, stato come `TaskState`). La persistenza e la valutazione sono già su `RuleNode`; sostituirlo nell'editor toglierebbe sicurezza di tipo senza togliere codice.
- **Contesto del giorno corretto e nel modulo giusto.** `SqlRuleContextProvider` (tasks) è sostituito da `CalendarRuleContextProvider` (calendar/data), cablato in `CalendarModule`; legge i luoghi dal `KeyValueStore` e non da `PlannerSource`, che dipende dalle attività e chiuderebbe un ciclo di dipendenze (verificato da `KoinGraphTest`). Passa al nuovo giorno a mezzanotte (prima restava sul giorno di avvio) e calcola i giorni con eventi con `EventDays`: tutte le occorrenze delle serie, gli eventi su più giorni e gli eventi Google, esclusi i blocchi del Planner. Il Planner usa lo stesso `EventDays` per i trigger (prima contava solo il primo giorno della serie). Test `CalendarRuleContextProviderTest`.
- Nessuna migrazione, nessun cambio di payload di sync.

## Rimandato

QA manuale su dispositivo. I codec precedenti sono già stati rimossi (PR #105).

## Ricorrenze condizionali (incremento 9b)

- Migrazione `28.sqm` (DB 29): `task_recurrence.condition` (JSON compatto `RuleNode` via `RuleNodeCodec`, senza dipendenze). `RecurrenceRule.condition`; `TaskRecurrences` lo serializza e, in `ensure`, genera l'occorrenza solo se `RuleEvaluator.isSatisfied(condition, RuleContext(now, today=next))`; se falsa avanza il cursore senza creare. Vuota = serie incondizionata (invariata). La UI dei campi e calendario/posizione restano differiti.
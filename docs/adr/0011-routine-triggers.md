# ADR 0011: Motore di trigger e condizioni delle routine

Stato: accettato (2026-11-29); i tipi di condizione sono stati unificati in `core.rule` dall'ADR 0012

## Contesto

Spec v0.3 §4 chiede che le routine possano essere avviate anche da trigger (tempo, data, evento del calendario, stato di un'attività, profilo, contesto, posizione, completamento di un'altra routine, azione dell'utente) e che le condizioni possano combinarsi con AND/OR annidati, prevenendo i cicli e spiegando le regole. L'ADR 0010 ha rimandato questo punto perché serve un motore di regole condiviso, da progettare insieme alle ricorrenze condizionali dell'ADR 0006. Il contratto deve restare in `shared/core` (ADR 0002) per non far dipendere `feature/routines` da `feature/calendar` o `feature/tasks`.

## Decisione

1. **Contratto condiviso in `shared/core/routine`.** `RoutineTrigger` (modi `ALL`/`ANY` più una lista di `RoutineCondition`), `RoutineCondition` sigillata e `RoutineTriggerContext` (i segnali del giorno: ora, nome del profilo, energia, routine completate). Il profilo è abbinato per nome perché l'enum `DayProfile` vive in `feature/calendar`; i tipi di condizione usano solo valori di `shared/core`.
2. **Condizioni del primo set.** `ProfileIs`, `EnergyIs`, `RoutineCompleted`, `AfterTime`. Uno trigger vuoto non scatta mai, così una routine senza trigger segue solo la programmazione settimanale/giornaliera.
3. **Valutazione pura.** `RoutineTrigger.matches(context)` combina le condizioni secondo il modo. `RoutineTriggerContext` è costruito dal chiamante (routine, calendario, Planner) a partire dai propri dati.
4. **Prevenzione dei cicli.** `RoutineTrigger.validate(selfId)` vieta l'auto-riferimento; `RoutineTriggerGraph.findCycle/hasCycle` rileva i cicli tra routine nella dipendenza "completamento di". Un gruppo in ciclo non scatterebbe mai, quindi va rifiutato in fase di salvataggio.
5. **Persistenza (incremento 2).** Migrazione `26.sqm` (DB 27): `routine.trigger_mode` (`ALL`/`ANY`) e `routine.trigger_conditions` (lista serializzata; vuota = nessun trigger). `Routine` porta il campo `trigger` e lo valida; `SqlRoutineRepository` lo legge e lo scrive; il payload di sync passa alla versione 3. La sync per righe intere (ADR 0007) porta le colonne nuove senza codice dedicato; i backup vecchi si ripristinano con i default.
6. **Wiring nel Planner (incremento 3).** `Routine.isDueOn(day, context)` unisce programmazione e trigger; `RoutineSignals.observePlannedOn(day, context)` riceve il contesto (ora, nome profilo, energia) che il Planner costruisce da `DayProfile`/`DaySituation`; `PlannerRoutineSignals` aggiunge le routine completate del giorno e sopprime i trigger delle routine in ciclo (`RoutineTriggerGraph.cyclicIds`), che ricadono sulla sola programmazione. Così una routine con trigger compare nel Planner quando la condizione è vera, senza modificare il modello.
7. **UI dell'editor (incremento 4).** Sezione **Trigger** nell'editor routine: aggiungi/togli trigger, scegli il modo `ALL`/`ANY` e le condizioni (Tipo di giornata, Energia, Orario, Completamento di un'altra routine). I nomi dei profili sono condivisi in `RoutineTriggerProfiles` (core) per non dipendere da `feature/calendar`; il selettore "completamento" usa le altre routine del repository.
8. **Wiring a calendario e promemori (incremento 5).** `SqlCalendarFeed` e `RoutineReminderSource` includono una routine quando è dovuta per programmazione o per trigger, con `now` dal clock e le routine già chiuse del giorno; profilo/energia restano al Planner (non sono disponibili in questi moduli). Così i trigger per orario e per completamento valgono anche nel Calendario e nei promemori.

## Compatibilità

- Modulo `shared/core` più la migrazione `26.sqm` (DB 27): le routine esistenti hanno `trigger_conditions` vuoto e restano invariate, seguendo solo la programmazione settimanale/giornaliera.
- La sync per righe intere (ADR 0007) porta le colonne nuove senza codice dedicato; un dispositivo con DB 26 ignora le colonne che non conosce e uno con DB 27 riceve i default dalle righe vecchie. Il cambio di `schemaVersion` fa ripartire la sync completa, come per le migrazioni precedenti.
- Il backup legge per colonne: i backup vecchi si ripristinano con i default, quelli nuovi su un'app vecchia perdono solo le colonne nuove.
- Nel Planner una routine con trigger compare quando la condizione è vera; un trigger in ciclo non scatta e la routine ricade sulla programmazione. Nel Calendario e nei promemori contano i trigger per orario e per completamento (profilo/energia restano al Planner).

## Rimandati

- AND/OR annidati su più livelli (oggi un solo livello `ALL`/`ANY`).
- Condizioni `TaskStateIs`, evento del calendario, posizione e azione dell'utente come trigger esplicito.
- Esecuzione automatica all'avvio e notifica "routine da trigger" (coerente con il divieto di Cloud Functions e con le quote gratuite).
- Progettazione congiunta con le ricorrenze condizionali dell'ADR 0006 per un unico motore di regole.
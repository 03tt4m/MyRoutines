# ADR 0011: Motore di trigger e condizioni delle routine

Stato: proposto (2026-11-28)

## Contesto

Spec v0.3 §4 chiede che le routine possano essere avviate anche da trigger (tempo, data, evento del calendario, stato di un'attività, profilo, contesto, posizione, completamento di un'altra routine, azione dell'utente) e che le condizioni possano combinarsi con AND/OR annidati, prevenendo i cicli e spiegando le regole. L'ADR 0010 ha rimandato questo punto perché serve un motore di regole condiviso, da progettare insieme alle ricorrenze condizionali dell'ADR 0006. Il contratto deve restare in `shared/core` (ADR 0002) per non far dipendere `feature/routines` da `feature/calendar` o `feature/tasks`.

## Decisione

1. **Contratto condiviso in `shared/core/routine`.** `RoutineTrigger` (modi `ALL`/`ANY` più una lista di `RoutineCondition`), `RoutineCondition` sigillata e `RoutineTriggerContext` (i segnali del giorno: ora, nome del profilo, energia, routine completate). Il profilo è abbinato per nome perché l'enum `DayProfile` vive in `feature/calendar`; i tipi di condizione usano solo valori di `shared/core`.
2. **Condizioni del primo set.** `ProfileIs`, `EnergyIs`, `RoutineCompleted`, `AfterTime`. Uno trigger vuoto non scatta mai, così una routine senza trigger segue solo la programmazione settimanale/giornaliera.
3. **Valutazione pura.** `RoutineTrigger.matches(context)` combina le condizioni secondo il modo. `RoutineTriggerContext` è costruito dal chiamante (routine, calendario, Planner) a partire dai propri dati.
4. **Prevenzione dei cicli.** `RoutineTrigger.validate(selfId)` vieta l'auto-riferimento; `RoutineTriggerGraph.findCycle/hasCycle` rileva i cicli tra routine nella dipendenza "completamento di". Un gruppo in ciclo non scatterebbe mai, quindi va rifiutato in fase di salvataggio.
5. **Nessuna migrazione in questo incremento.** Il contratto è puro e testato; la persistenza su `routine`, il collegamento alla programmazione (una routine con trigger è "in programma" quando la condizione è vera) e la UI dell'editor arrivano in incrementi successivi, con una migrazione dedicata.

## Compatibilità

- Modulo `shared/core` soltanto: nessun impatto su schema, sync, backup o UI. Le routine esistenti non hanno trigger e restano invariate.
- La lettura/scrittura dello storage e la catena di risoluzione dei trigger (con prevenzione dei cicli su più routine) sono rinviate all'incremento che introduce la migrazione.

## Rimandati

- AND/OR annidati su più livelli (oggi un solo livello `ALL`/`ANY`).
- Condizioni `TaskStateIs`, evento del calendario, posizione e azione dell'utente come trigger esplicito.
- Persistenza (`routine.trigger_*`), wiring alla programmazione, ai promemori e al Planner, e UI nell'editor.
- Esecuzione automatica all'avvio e notifica "routine da trigger" (coerente con il divieto di Cloud Functions e con le quote gratuite).
- Progettazione congiunta con le ricorrenze condizionali dell'ADR 0006 per un unico motore di regole.
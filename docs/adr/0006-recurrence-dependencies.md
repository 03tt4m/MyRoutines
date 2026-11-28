# ADR 0006: Attività ricorrenti, dipendenze e ritardo

Stato: accettato (2026-11-26)

## Decisione

- Ogni occorrenza di un'attività ricorrente è una riga `task` a sé, con stato, storia, checklist e promemoria propri (spec §3: "each occurrence has independent state/history"). La regola sta in `task_recurrence` (DB 12, `11.sqm`); la riga `task` ha `recurrence_id` e `occurrence_date`.
- La serie tiene un cursore, `next_date`: il giorno della prossima occorrenza da creare. Niente indice unico su `(recurrence_id, occurrence_date)`: un'occorrenza eliminata o ripresa non deve bloccare la data, e il cursore basta su un dispositivo. Con la sync, due dispositivi possono creare la stessa occorrenza: si risolverà nel motore di sync confrontando serie e data.
- Generazione a finestra mobile: c'è sempre una prossima occorrenza aperta; con `horizon_days` le serie a calendario creano anche quelle che cadono entro l'orizzonte. Limite di 62 per passata.
- Ancora: `SCHEDULE` segue il calendario (allineato a `start_date`), `COMPLETION` conta l'intervallo dal giorno in cui l'occorrenza si chiude (completata, annullata o saltata).
- Mensile e annuale tengono il giorno di partenza; nei mesi più corti si usa l'ultimo giorno (diverso dagli eventi, che saltano il mese: un'attività del 31 va fatta anche ad aprile).
- La nuova occorrenza copia dall'ultima: titolo, note, priorità, livello, stima, progetto, categoria, tag, checklist (non spuntata), dipendenze e promemoria. I legami copiati mantengono tipo e operatore AND/OR e puntano agli stessi prerequisiti; non copia sotto-attività. La data va dove la serie la tiene: scadenza, o giorno pianificato se la serie usa solo quello.
- Riaprire un'occorrenza (l'annulla dopo il completamento) toglie la successiva se nessuno l'ha toccata (`version = 1`, stato Da fare) e riporta indietro il cursore. Non vale con l'orizzonte attivo.
- Occorrenze perse: `KEEP` le lascia in ritardo, `SKIP` chiude le vecchie come annullate con motivo `MISSED` quando ne è dovuta una più recente, e dopo una lunga assenza crea solo l'ultima dovuta. Saltare a mano scrive `SKIPPED`. `keep_days` elimina (soft delete) le occorrenze chiuse più vecchie.
- Eliminare un'occorrenza ferma la serie (altrimenti tornerebbe il giorno dopo); ripristinarla la riattiva. "Non ripetere più" ferma la serie e lascia tutte le occorrenze.
- Dipendenze in `task_dependency` ("task_id dipende da depends_on_id"), tipi `STRICT`, `RECOMMENDED`, `OPTIONAL`. Bloccata = una prerequisita `STRICT` ancora aperta; lo stato non viene scritto, si calcola. Il Planner (`selectPlannable`) esclude le bloccate. Completare con prerequisite `STRICT` o `RECOMMENDED` aperte chiede conferma e scrive il motivo `BYPASS` nella storia. I cicli si rifiutano all'inserimento (visita del grafo in memoria: pochi archi).
- `task_state_change.reason`: motivo del cambio di stato, scritto dall'app (`SKIPPED`, `MISSED`, `BYPASS[: testo]`) o dall'utente.
- Ritardo: politica condivisa `tasks.overdue_policy` (`MARK`, `PROPOSE` predefinita, `AUTO`). `AUTO` sposta a oggi solo le scadenze flessibili, ogni giorno alla prima apertura e dopo mezzanotte. Spostare una scadenza già passata conserva la prima in `original_due_date`.
- Manutenzione giornaliera (`TaskMaintenance`) avviata da `AppViewModel`: crea le occorrenze, applica le perse e la politica `AUTO`. Su Android gira all'apertura dell'app, senza servizi in background.

## Aggiunto dopo (2026-11-27, senza migrazioni)

- Mensile per giorno della settimana: "il secondo giovedì" o "l'ultimo venerdì", presi dalla data di partenza. Niente colonna nuova: in `task_recurrence.days` i 7 bit bassi restano la maschera dei giorni, per le serie mensili il bit 0x80 vale "stesso giorno della settimana nella stessa settimana" e 0x100 "l'ultimo del mese". Le righe vecchie non li hanno mai. Un mese senza quinta occorrenza usa l'ultima. Solo per le serie a calendario.
- Riepilogo giornaliero dei ritardi: `OverdueSource` (implementato dalle attività) e `reminders.overdue_minute` (per dispositivo, spento di default). Il motore dei promemoria lo consegna una volta al giorno con chiave `overdue@data`, solo se c'è qualcosa in ritardo.
- Proposta di ripianificazione nel Planner: le attività in ritardo (scadenza passata o giorno pianificato passato) che non entrano nel giorno vanno, nell'ordine del punteggio, nel primo dei 7 giorni successivi in cui il Planner le farebbe stare senza scalzare le attività di quel giorno. Usa la disponibilità del giorno mostrato e gli impegni reali dei giorni dopo. Applicata solo su richiesta: giorno pianificato sempre, scadenza solo se flessibile (`TaskSync.reschedule`, che conserva `original_due_date`).

## Orizzonte per le serie contate dal completamento (2026-11-28, decisione Matteo)

- `horizon_days` vale anche per `COMPLETION`: la finestra mobile genera più occorrenze future e si aggiorna con la manutenzione giornaliera.
- Dopo ogni chiusura, `next_date` riparte dalla data effettiva. Si eliminano con tombstone solo le occorrenze future ancora `TODO` e non modificate (`version = 1`); quelle ritoccate e quelle già chiuse restano. Il contatore `generated` diminuisce per le righe ritirate.
- Se la data calcolata è già occupata da un'occorrenza conservata, il cursore avanza senza creare un duplicato. `max_count`, cursore, tombstone e outbox restano aggiornati nella transazione chiamante; il limite di 62 creazioni per passata non cambia.
- Nessuna migrazione o modifica al payload/schema di sync: si usano i campi e le operazioni già presenti. Un client precedente può sincronizzare queste righe ma, finché non viene aggiornato, continua a generare una sola occorrenza per volta sulle serie `COMPLETION`.

## Operatore delle dipendenze (2026-11-28, migrazione 23)

- Le dipendenze obbligatorie di un'attività si possono combinare con `AND` (tutte chiuse, comportamento predefinito e compatibile) oppure `OR` (ne basta una chiusa). L'operatore è unico per l'insieme delle dipendenze dell'attività, si sincronizza nel payload di ogni legame e viene applicato sia nel blocco del Planner sia nell'avviso al completamento.
- `RECOMMENDED` e `OPTIONAL` non partecipano all'operatore: le consigliate continuano a generare un avviso, le facoltative restano informative. In `OR`, gli avvisi delle consigliate restano attivi anche dopo aver chiuso una delle obbligatorie.
- La migrazione assegna `AND` ai legami esistenti. Il modello non supporta ancora gruppi annidati o condizioni basate su stato/campi.
- Le occorrenze ricorrenti ereditano le dipendenze dell'ultima occorrenza, compreso l'operatore scelto, mantenendo i legami sincronizzati come normali dipendenze.

## Dipendenze annidate (2026-11-28, incremento 1, senza migrazione)

- Modello ad albero `DependencyNode` in `feature/tasks/domain`: `Task(taskId, kind)` foglia e `Group(operator, children)` con `AND`/`OR`, annidabili ("A e (B o C)"). `DependencyNode.of(links, operator)` costruisce un gruppo piatto dal modello pre-annidamento (una foglia se c'è un solo prerequisito, null se nessuno).
- Valutatore puro `DependencyEvaluator`: `isSatisfied` (tutte le foglie chiuse secondo i gruppi; AND vuoto vero, OR vuoto falso), `isBlocked` (non soddisfatto e almeno un `STRICT` aperto), `needsConfirmation` (bloccato o un `RECOMMENDED` aperto, che avvisa sempre). Puro e condiviso tra Planner, avviso di completamento ed editor.
- Nessuna migrazione, nessuna UI: persistenza dell'albero, wiring al blocco del Planner/editore e condizioni basate su stato/campi restano incrementi successivi.

## Persistenza delle dipendenze annidate (2026-11-28, incremento 2, migrazione 27)

- Migrazione `27.sqm` (DB 28): `task.dependency_tree TEXT NOT NULL DEFAULT ''`. Vuota = la task usa i legami piatti `task_dependency` (comportamento pre-annidamento); non vuota = albero JSON.
- Codec `DependencyTreeCodec` (kotlinx.serialization) su `DependencyNode`; `DependencyRepository.observeTree/saveTree` e `SqlDependencyRepository` leggono/scrivono la colonna. I legami piatti restano invariati; la sync per righe intere porta la colonna nuova senza codice dedicato, i backup vecchi la ripristinano vuota.
- Nessuna UI: wiring al blocco del Planner/avviso di completamento e condizioni basate su stato/campi restano incrementi successivi.

## Wiring lato attività (2026-11-28, incremento 3)

- `SqlTaskRepository` calcola lo stato "bloccata" e l'avviso di completamento dai tre: `treeSummaries` valuta l'albero (`DependencyEvaluator.isBlocked`/`needsConfirmation`) contro lo stato di tutte le attività; `openPrerequisites` unisce i riassunti piatti con quelli dell'albero (l'albero vince per le task che ne hanno uno). Così `Task.isBlocked` e `needsBypass()` onorano l'albero.
- Resta da escludere dal Planner le task con albero bloccato: `selectPlannable` è in SQL e il valutatore è in `feature/tasks` (ADR 0002 vieta a `feature/calendar` di dipendere da tasks). Follow-up: spostare `DependencyNode`/`DependencyEvaluator` in `shared/core` (contratto condiviso) e filtrare in `SqlPlannerSource`.

## Esclusione dal Planner (2026-11-28, incremento 4)

- Contratto `DependencyBlocker` in `shared/core/task` (ADR 0002): `feature/tasks` lo implementa (`SqlDependencyBlocker`, riusa `DependencyEvaluator`+`DependencyTreeCodec` e le query `selectTreeTasks`/`selectAllStates`), `feature/calendar` lo legge. `SqlPlannerSource.observeCandidates` filtra i candidati bloccati dall'albero; i task con solo legami piatti restano gestiti da `selectPlannable`.
- `SqlPlannerSource` riceve `DependencyBlocker` dal DI (CalendarModule); i test passano un blocker finto. Nessuna migrazione.

## UI e condizioni (2026-11-28, incrementi 5 e 6)

- **UI (incremento 5):** `DependencyTreeEditor` nel task editor. Se la task ha un albero lo mostra e lo modifica (gruppi AND/OR annidabili, aggiungi/togli condizione e gruppo, scegli attività, cambia tipo); "Trasforma in gruppi" converte i legami piatti e "Semplifica" torna ai piatti. `TaskEditorViewModel.tree`/`setDependencyTree` leggono/scrivono l'albero; riusa `KindMenu`/`TaskPickerDialog`.
- **Condizioni (incremento 6):** `DependencyNode.When(condition, node)` con `DependencyCondition.StateIs(taskId, state)` (primo set). Il valutatore tratta un ramo che non si applica come soddisfatto; `hasOpen` lo considera solo quando la condizione è vera. UI minimale: la riga mostra "Se <attività> · <stato>" con il sotto-albero modificabile e un pulsante "Aggiungi regola". Il codec JSON li serializza automaticamente.

## Condizioni su campi (2026-11-28, incremento 7, ADR 0012)

- `DependencyCondition.FieldIs(taskId, fieldId, values)`: la condizione si applica quando il campo personalizzato [fieldId] della task [taskId] è uno tra [values]. Il valutatore accetta un lookup `fields: (taskId, fieldId) -> String?` (default: nessun valore, così le condizioni che lo richiedono non scattano); retrocompatibile. `WhenEditor` mostra la condizione in sola lettura (la UI di creazione campi è follow-up).
- ADR 0012 progetta il motore di regole unificato (campi, calendario, posizione, stato, completamento routine, tempo) riusato da routine/dipendenze/ricorrenze.

## Rimandato

Evento del calendario e posizione come condizioni; ricorrenze condizionali; unificazione completa dei consumatori nel motore di regole (ADR 0012); UI di creazione delle condizioni su campi.

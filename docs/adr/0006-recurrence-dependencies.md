# ADR 0006: Attività ricorrenti, dipendenze e ritardo

Stato: accettato (2026-11-26)

## Decisione

- Ogni occorrenza di un'attività ricorrente è una riga `task` a sé, con stato, storia, checklist e promemoria propri (spec §3: "each occurrence has independent state/history"). La regola sta in `task_recurrence` (DB 12, `11.sqm`); la riga `task` ha `recurrence_id` e `occurrence_date`.
- La serie tiene un cursore, `next_date`: il giorno della prossima occorrenza da creare. Niente indice unico su `(recurrence_id, occurrence_date)`: un'occorrenza eliminata o ripresa non deve bloccare la data, e il cursore basta su un dispositivo. Con la sync, due dispositivi possono creare la stessa occorrenza: si risolverà nel motore di sync confrontando serie e data.
- Generazione a finestra mobile: c'è sempre una prossima occorrenza aperta; con `horizon_days` le serie a calendario creano anche quelle che cadono entro l'orizzonte. Limite di 62 per passata.
- Ancora: `SCHEDULE` segue il calendario (allineato a `start_date`), `COMPLETION` conta l'intervallo dal giorno in cui l'occorrenza si chiude (completata, annullata o saltata).
- Mensile e annuale tengono il giorno di partenza; nei mesi più corti si usa l'ultimo giorno (diverso dagli eventi, che saltano il mese: un'attività del 31 va fatta anche ad aprile).
- La nuova occorrenza copia dall'ultima: titolo, note, priorità, livello, stima, progetto, categoria, tag, checklist (non spuntata) e promemoria. Non copia sotto-attività né dipendenze. La data va dove la serie la tiene: scadenza, o giorno pianificato se la serie usa solo quello.
- Riaprire un'occorrenza (l'annulla dopo il completamento) toglie la successiva se nessuno l'ha toccata (`version = 1`, stato Da fare) e riporta indietro il cursore. Non vale con l'orizzonte attivo.
- Occorrenze perse: `KEEP` le lascia in ritardo, `SKIP` chiude le vecchie come annullate con motivo `MISSED` quando ne è dovuta una più recente, e dopo una lunga assenza crea solo l'ultima dovuta. Saltare a mano scrive `SKIPPED`. `keep_days` elimina (soft delete) le occorrenze chiuse più vecchie.
- Eliminare un'occorrenza ferma la serie (altrimenti tornerebbe il giorno dopo); ripristinarla la riattiva. "Non ripetere più" ferma la serie e lascia tutte le occorrenze.
- Dipendenze in `task_dependency` ("task_id dipende da depends_on_id"), tipi `STRICT`, `RECOMMENDED`, `OPTIONAL`. Bloccata = una prerequisita `STRICT` ancora aperta; lo stato non viene scritto, si calcola. Il Planner (`selectPlannable`) esclude le bloccate. Completare con prerequisite `STRICT` o `RECOMMENDED` aperte chiede conferma e scrive il motivo `BYPASS` nella storia. I cicli si rifiutano all'inserimento (visita del grafo in memoria: pochi archi).
- `task_state_change.reason`: motivo del cambio di stato, scritto dall'app (`SKIPPED`, `MISSED`, `BYPASS[: testo]`) o dall'utente.
- Ritardo: politica condivisa `tasks.overdue_policy` (`MARK`, `PROPOSE` predefinita, `AUTO`). `AUTO` sposta a oggi solo le scadenze flessibili, ogni giorno alla prima apertura e dopo mezzanotte. Spostare una scadenza già passata conserva la prima in `original_due_date`.
- Manutenzione giornaliera (`TaskMaintenance`) avviata da `AppViewModel`: crea le occorrenze, applica le perse e la politica `AUTO`. Su Android gira all'apertura dell'app, senza servizi in background.

## Rimandato

Ricorrenze condizionali e personalizzate (n-esimo giorno della settimana del mese, regole composte), dipendenze condizionali, notifica dedicata alle attività in ritardo (oggi si usano i promemoria), proposta di ripianificazione dentro il Planner, occorrenze generate in anticipo per le serie dal completamento.

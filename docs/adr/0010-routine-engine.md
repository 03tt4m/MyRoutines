# ADR 0010: Motore delle routine (step 4b)

Stato: proposto (2026-11-28, in attesa dell'ok di Matteo con la PR dello step 4b)

## Contesto

Spec v0.3 §4 chiede routine come flussi riutilizzabili: programmazione flessibile con eccezioni, passi obbligatori, consigliati o condizionali, criteri di completamento, esecuzione modificabile senza toccare il modello, storico separato dal modello con la sua versione, durata adattiva, serie configurabili e metriche. Su main c'era lo step 4a (DB 5): giorni della settimana, passi obbligatori o facoltativi, tre varianti, esecuzione guidata o a lista con passi aggiunti al volo, serie sui giorni in programma. Lo schema di `routine` è letto direttamente anche da calendario e Planner (`SqlCalendarFeed`), promemoria (`RoutineReminderSource`) e copia su Google (`GoogleCopier`).

## Decisione

1. **Programmazione condivisa.** `RoutineSchedule` in `shared/core/routine` (contratto condiviso come `GoalSignals`, ADR 0002) dice se una routine è in programma in una data. Due unità: `WEEK` (giorni scelti ogni N settimane, contate dalla settimana di `anchor_day`) e `DAY` (ogni N giorni da `anchor_day`), più `excluded_dates`. Routine, calendario, Planner, promemoria, storico e copia Google usano tutti questa regola.
2. **Schema (migrazione `25.sqm`, DB 26).** `routine`: `repeat_unit`, `repeat_interval`, `anchor_day`, `excluded_dates`, `completion` (`STEPS`, `TIME`, `STEPS_AND_TIME`, `MANUAL`), `target_minutes`, `weekly_target`, `streak_grace`. `routine_run.template_version` (la versione del modello da cui l'esecuzione ha preso i passi). `routine_run_step.deleted_at` (passo tolto da quell'esecuzione: resta per sapere cosa togliere dal modello con Salva nel modello). Le colonne nuove hanno default che riproducono lo step 4a.
3. **Passi consigliati.** `Requirement.RECOMMENDED`: si mostra come consigliato, si può saltare e non blocca il completamento. I passi condizionali sono rimandati.
4. **Criterio di completamento.** Alla chiusura `RoutineRun.verdict` decide Completata o Fatta in parte secondo la regola del modello attuale; senza modello vale la regola dei passi obbligatori.
5. **Esecuzione modificabile.** Nell'esecuzione si cambiano variante, ordine e passi (aggiunti, tolti se non fatti). La storia non si riscrive mai: un passo fatto o saltato resta com'è. `RunReshaper` applica lo stesso criterio al cambio di variante e all'aggiornamento dal modello.
6. **Modello cambiato durante un'esecuzione.** Se il modello cambia (anche da un altro dispositivo) e l'aggiornamento cambierebbe qualcosa, l'esecuzione propone Aggiorna i passi da fare (solo quelli ancora da fare) o Tieni com'è. È il comportamento "prompt" della spec. La scelta aggiorna `template_version` e la proposta sparisce.
7. **Salva nel modello.** Scelta esplicita dall'esecuzione (`TemplateFromRun`). I passi dell'esecuzione prendono il loro ordine e contenuto, quelli tolti escono dal modello, quelli aggiunti entrano in tutte le varianti dopo il passo che li precede, i passi delle altre varianti restano al loro posto. I passi nuovi dell'esecuzione vengono collegati al modello, così un aggiornamento successivo non li duplica.
8. **Serie e metriche.** Tolleranza: `streak_grace` giorni in programma mancati di fila non interrompono la serie. Obiettivo settimanale: settimane di fila con almeno `weekly_target` esecuzioni contate, la settimana in corso non interrompe. Metriche dello storico negli ultimi 30 giorni: completamento nei giorni in programma, durata media, interruzioni, varianti usate. Durata abituale: mediana delle ultime 10 esecuzioni completate della variante, da almeno 3.
9. **Copie indipendenti.** Duplica crea un modello nuovo, indipendente, senza storico né promemoria.

## Compatibilità

- La sync per righe intere (ADR 0007) porta le colonne nuove senza codice dedicato; un dispositivo con DB 25 ignora le colonne che non conosce (`SqliteTables.upsert`) e uno con DB 26 riceve i valori predefiniti dalle righe vecchie. Il cambio di `schemaVersion` fa ripartire la sync completa, come per le migrazioni precedenti.
- App precedenti: una routine `DAY` salva `days = 127`, quindi compare ogni giorno; ogni N settimane compare ogni settimana; le eccezioni sono ignorate; un passo `RECOMMENDED` viene letto come obbligatorio; un passo tolto da un'esecuzione ricompare. Il criterio di completamento non vale. Come per le PR #84–#85, Android e Windows vanno aggiornati insieme.
- Il backup legge per colonne: i backup vecchi si ripristinano con i default, quelli nuovi su un'app vecchia perdono solo le colonne nuove.
- Copia su Google (ADR 0008): le routine ogni N settimane o giorni escono con `INTERVAL` e `FREQ=DAILY`, partendo dalla settimana o dal giorno di `anchor_day`; le eccezioni diventano EXDATE. Le routine settimanali semplici mantengono la stessa data di partenza fissa, quindi l'hash non cambia e non c'è una nuova scrittura.

## Rimandati

- Trigger e condizioni (evento del calendario, stato di un'attività, profilo, contesto, posizione, completamento di un'altra routine, AND/OR annidati con prevenzione dei cicli): serve un motore di regole condiviso, da progettare insieme alle ricorrenze condizionali dell'ADR 0006. Il contratto condiviso del motore è descritto in `docs/adr/0011-routine-triggers.md` (primo incremento, solo `shared/core`); persistenza su `routine`, wiring a programmazione/promemoria/Planner e UI restano da fare.
- Passi condizionali e criteri di completamento per quantità, risultato o composti.
- Varianti personalizzate oltre Breve, Standard e Completa (lo schema usa una maschera di tre bit).
- Modelli collegati con regole di propagazione alle routine derivate: oggi ogni esecuzione è una copia e Duplica crea copie indipendenti.
- ~~Suggerimento della variante dal Planner in base a tempo, energia o contesto~~: implementato nello step 7b tramite il contratto `RoutineSignals` in `shared/core/routine` (ADR 0002), `RoutineVariantAdvisor` e scelte per giorno sul dispositivo in `KeyValueStore` (nessuna migrazione; il modello della routine resta invariato). Resta da valutare in futuro il suggerimento basato anche sul contesto/luogo della routine.

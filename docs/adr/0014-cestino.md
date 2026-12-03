# ADR 0014: Cestino ed eliminazione definitiva

Stato: accettato (2026-12-03, coerente con il codice su main dalla PR #146)

## Contesto

Le eliminazioni sono già soft delete: la riga resta con `deleted_at` e la sync la porta agli altri dispositivi come tombstone (ADR 0007). Mancano una vista per ritrovare gli elementi eliminati, il ripristino fuori dall'Annulla immediato e un'eliminazione definitiva (spec §3 "Bulk and lifecycle", §20, Appendice E5). Matteo l'ha chiesta come necessaria (S10, la mappa di implementazione (`docs/requirements/implementation-map-v0.3.md`)).

Il problema è la sync: le righe viaggiano come istantanee intere e una riga assente in locale viene reinserita al download. Se un dispositivo cancellasse fisicamente una riga, la copia nel cloud la farebbe ricomparire, anche su un dispositivo nuovo.

## Decisione

- **Cestino** in Impostazioni: attività (solo quelle principali; le sottoattività seguono il padre), progetti, eventi del calendario (non i blocchi rigenerati dal Planner), routine, obiettivi, voci dell'Inbox. Mostra tipo, titolo e data di eliminazione.
- **Ripristina** passa dal repository di ogni feature, che conosce i propri effetti (ricorrenze riprese, sottoattività, sync). Progetti e routine guadagnano un `restore`.
- **Elimina definitivamente** e **Svuota cestino** cancellano fisicamente la riga e quelle che dipendono da lei. La regola segue le chiavi esterne dichiarate:
  - figlio con chiave esterna obbligatoria: eliminato a sua volta (checklist, storico degli stati, tappe, passi…);
  - figlio con chiave esterna facoltativa: se è già nel cestino viene eliminato (sottoattività), altrimenti il collegamento si svuota. Così il Registro attività resta intatto: le voci perdono solo il legame con l'attività cancellata.
- **Marcatore `purged_row`** (tabella nuova, `32.sqm`): una riga per ogni riga cancellata, con id `tabella/id`. Si sincronizza come le altre. Al download:
  - una riga che ha il marcatore non viene reinserita;
  - quando arriva un marcatore, il dispositivo cancella la riga e le sue dipendenze con la stessa regola;
  - una riga che punta a una riga cancellata ha il collegamento facoltativo svuotato, oppure non viene inserita se il collegamento è obbligatorio.
- **Conservazione**: all'avvio si cancellano gli elementi eliminati da più di 30 giorni (blocchi del Planner compresi). Ogni dispositivo lo fa da sé; il marcatore ha contenuto deterministico (`purged_at` = eliminazione + 30 giorni), quindi due dispositivi producono la stessa riga e la sync non vede conflitti.
- Le istantanee nel cloud restano come tombstone: Spark non permette pulizie lato server e il peso è trascurabile.

## Conseguenze

- L'eliminazione definitiva vince: un ripristino fatto in contemporanea su un altro dispositivo viene annullato quando arriva il marcatore. È coerente con E5 ("permanent deletion requires clear intent") e chiede conferma.
- I riferimenti senza chiave esterna (per esempio `task.project_id`, `calendar_event.task_id`, `reminder.target_id`, `activity_entry.routine_id`) restano come sono e puntano a un elemento che non c'è più, come già succede per gli elementi nel cestino.
- Ripristinare un progetto riporta il progetto ma non i collegamenti che la sua eliminazione aveva tolto (attività, tappe, link): comportamento già presente, ora scritto nel manuale.
- Un backup ripristinato può riportare righe cancellate dopo la sua data; alla sync successiva i marcatori del cloud le cancellano di nuovo.
- Compatibilità: le versioni precedenti saltano la tabella sconosciuta `purged_row` e tengono la riga come tombstone, invisibile; si allineano appena aggiornate. Nessun dato attivo cambia.

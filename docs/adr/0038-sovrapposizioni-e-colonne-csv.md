# ADR 0038: Tempo sovrapposto e colonne dell'importazione

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Diventa accettato con l'ok di Matteo al merge della PR.

## Tempo sovrapposto (spec §5)

- In Statistiche si sceglie se contare tutto (come prima, predefinito) o contare una volta il tempo coperto da due attività. In quel caso l'attività iniziata per prima è la principale e tiene il suo tempo; le altre contano solo per la parte che nessuna copre. Le attribuzioni si riducono nella stessa proporzione.
- La scelta riguarda solo le Statistiche: obiettivi, progetti e Planner continuano a sommare il tempo di ogni voce, perché lì conta quanto si è lavorato a quella cosa. Nel Registro non si cambia nulla.
- Si salva in `analytics.overlap.once`, condivisa tra i dispositivi come la disposizione delle Statistiche.

## Colonne dell'importazione

- Per un CSV, nell'anteprima si sceglie quale colonna è Titolo, Inizio, Fine, Note e Quantità. Si propongono le colonne con il nome previsto o un nome comune.
- Il formato di date e ore resta quello di prima (ISO 8601 con fuso): convertire formati liberi chiederebbe di indovinare giorno, mese e fuso.

## Compatibilità

Nessuna migrazione né cambio di payload.

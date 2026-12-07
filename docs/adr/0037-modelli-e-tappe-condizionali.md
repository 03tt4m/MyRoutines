# ADR 0037: Collegamenti per modello e tappe condizionali

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Diventa accettato con l'ok di Matteo al merge della PR. Completa ciò che l'[ADR 0025](0025-obiettivi-avanzati.md) aveva rimandato.

## Collegamento per modello

- `task.template_id`: il modello da cui è nata l'attività, anche dentro un progetto creato da un modello di progetto (vale l'id di quel modello). Le nuove volte di una serie lo ereditano.
- Nuovo collegamento di obiettivo `TEMPLATE`: contano quelle attività, le loro sotto-attività e il tempo registrato su di esse.
- Le attività create prima di questa versione non hanno il modello: non si può ricostruire.

## Tappe condizionali

- La condizione è "si apre dopo un'altra tappa" dello stesso obiettivo, scelta quando si crea la tappa. Finché la precedente non è raggiunta, non si spunta e non risulta raggiunta nemmeno per soglia.
- Condizioni su profilo, energia o luogo non hanno senso per un traguardo che resta nel tempo: escluse.
- Se la precedente viene eliminata, la tappa torna libera.

## Compatibilità

- `45.sqm` (database 46): `task.template_id`, `goal_milestone.after_id`. Payload attività 10; la tappa ha un campo in più.
- Un'app non aggiornata ignora la condizione e legge il collegamento per modello come un collegamento che non conta niente.

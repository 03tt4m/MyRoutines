# ADR 0043: Criteri di completamento delle attività e regole per modello

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Diventa accettato con l'ok di Matteo al merge della PR.

## Criteri (spec §3)

- Un'attività può chiedere: checklist finita, sotto-attività chiuse, tempo stimato raggiunto; tutti o uno solo. Senza criteri non cambia nulla.
- Completarla senza averli soddisfatti chiede conferma, come per le dipendenze: non si blocca e il motivo resta nella storia. Widget, notifiche e completamenti in blocco completano direttamente, come oggi.
- Un criterio senza niente da controllare (nessuna voce, nessuna sotto-attività, nessuna stima) risulta soddisfatto.
- I criteri passano ai modelli salvati da un'attività e alle volte successive di una serie.
- Quantità e percentuale non ci sono perché le attività non hanno ancora quei campi.

## Regole nei modelli

Invece di copiare regole dentro i modelli, il trigger "attività completata" di un'automazione si può restringere alle attività nate da un modello. La regola resta una sola, si modifica in un posto e vale anche per le attività già create dal modello (dall'[ADR 0037](0037-modelli-e-tappe-condizionali.md)).

## Compatibilità

`47.sqm` (database 48): `task.completion_rule`. Payload attività 11. Un'app non aggiornata ignora i criteri e **esegue una regola ristretta a un modello per qualunque attività completata**: aggiornare tutti i dispositivi prima di usarla.

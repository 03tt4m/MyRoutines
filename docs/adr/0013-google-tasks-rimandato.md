# ADR 0013: Google Tasks rimandato dopo la QA manuale

Stato: sostituito da 0016 (2026-12-05); accettato il 2026-11-29

## Contesto

La spec v0.3 elenca Google Tasks tra le direzioni accettate (sincronizzazione selettiva bidirezionale, §14) e tra le funzioni MVP+. Nel repository la mappa di implementazione lo teneva "fuori dal lavoro corrente" senza una decisione scritta, quindi spec e codice dicevano cose diverse. Il 2026-11-29 Matteo ha approvato un piano che prima completa e stabilizza le funzioni esistenti e lascia le prove manuali alla fine.

## Decisione

Google Tasks non si implementa finché non sono chiusi il piano di correzione e il giro di QA manuale sulle funzioni già presenti. L'Inbox interna resta la fonte primaria delle attività. Quando si riprende, serve un ADR proprio su mappatura delle liste, gerarchia, duplicati, cancellazioni e quote dell'API, con gli stessi vincoli di costo zero dell'ADR 0008.

## Conseguenze

- La mappa v0.3 segna Google Tasks come differito con questo ADR.
- Nessuna dipendenza, nessuno scope OAuth e nessuna tabella nuova finché la decisione non cambia.

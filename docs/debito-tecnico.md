# Registro del debito tecnico

Questa pagina raccoglie i debiti tecnici noti del progetto, cioè scelte di implementazione, codice non coperto da test o funzioni note come rotte che vanno risolte in futuro. Il file è tenuto aggiornato dalle task di manutenzione (tipo A) e viene consultato prima di pianificare nuove feature.

## Test del calendario rotti (PR #142 e #143)

I tre test seguenti non compilano su `main` a causa di parametri aggiunti ai costruttori e alle query del database (`presence`, `place_id`, `next_place_id`, `auth`…). Sono stati corretti nella task A9:

- `CalendarCoordinatorTest` — costruttore di `CalendarCoordinator` richiede ora `auth: SessionTokens`;
- `GoogleCalendarSyncTest` — `calendarEventQueries.insert` richiede ora `presence`;
- `GoogleCopierTest` — `calendarEventQueries.insert` richiede `presence`, `calendarEventQueries.update` richiede `presence` e `id`, `taskQueries.insert` richiede `place_id` e `next_place_id`.

## Codec legacy delle dipendenze

I codec di serializzazione di alcune dipendenze esterne sono obsoleti e vanno allineati alle versioni correnti delle librerie.

## Duplicato ADR 0005

Esistono due ADR con il numero 0005 (`0005-notifications` e `0005-windows-integration`). Non sono stati rinumerati per non rompere i riferimenti esistenti; vanno citati per nome intero.

## ViewModel senza test

I ViewModel di Attività e Timer non hanno ancora test automatici.

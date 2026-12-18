# ADR 0044: inneschi da evento del calendario e da luogo

Stato: accettato (2026-12-07, unito su `main` da Matteo con la #252); proposto (2026-12-07, Claude). Estende l'[ADR 0023](0023-automazioni-escalation.md).

## Decisione

- "Inizia un evento": eventi con orario (MyRoutines e Google), esclusi blocchi, margini, spostamenti e quelli segnati Non presente; filtro facoltativo su una parola del titolo. Gli istanti arrivano da `RuleContextProvider.eventStarts`, così `shared/automation` non dipende dal calendario.
- "Segno un luogo": scatta quando il luogo è tra quelli segnati per oggi nel Planner, al massimo una volta al giorno. Nessun GPS e nessun permesso di posizione.

## Alternativa rimandata

Geofencing con il GPS: gratuito con `LocationManager.addProximityAlert`, senza librerie, ma richiede la posizione in background e coordinate per i luoghi. È una scelta di privacy che aspetta Matteo.

## Compatibilità

Nessun cambio di schema. Una versione precedente legge i due nuovi inneschi come "A un orario" senza orario, quindi non esegue nulla; se salva quella regola l'innesco si perde.

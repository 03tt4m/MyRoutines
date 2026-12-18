# ADR 0042: Merge per campo e revoca anche sui segnali

Stato: accettato (2026-12-07, unito su `main` da Matteo); proposto (2026-12-07, Claude). Matteo ha chiesto di farlo (2026-12-07); diventa accettato con il suo ok al merge della PR. Aggiorna l'[ADR 0007](0007-sync.md) e chiude un limite dell'[ADR 0026](0026-revoca-dispositivi.md).

## Merge per campo

L'[ADR 0021](0021-sync-versioni-diverse.md) aveva scartato le date per colonna: cambiavano il formato nel cloud e tutte le tabelle. Si fa invece un merge a tre vie, solo sul dispositivo:

- `sync_base` (locale, fuori da sync e backup) tiene l'ultima copia di una riga che il cloud ha di sicuro.
- Se una riga è stata modificata qui (non ancora inviata) e altrove, ogni colonna va a chi l'ha cambiata. Se l'hanno cambiata entrambi, vince la regola di prima (data, versione, dispositivo) e la versione persa resta nei conflitti.
- La riga unita prende la data più recente e una versione più alta di entrambe, e viene reinviata.
- Colonne che hanno senso solo insieme si muovono insieme (per esempio stato e data di completamento).
- Vale per attività, progetti, obiettivi, appunti, voci di checklist e luoghi. Le altre tabelle (eventi, routine, timer, registro e così via) restano "vince l'ultima riga": i loro campi dipendono troppo l'uno dall'altro o hanno già regole proprie.
- Senza copia di base (prima sync dopo l'aggiornamento) si comporta come prima. Il formato nel cloud non cambia.

## Revoca sui segnali

Il Realtime Database non può leggere Firestore: alla revoca l'app scrive anche `users/{uid}/revoked/{auth_time}` nel Realtime Database, e `firebase/database.rules.json` nega lettura e scrittura dei segnali a quell'accesso. È un passo in più, non essenziale: se fallisce, il blocco dei dati su Firestore resta. Le regole vanno pubblicate da Matteo e le revoche fatte prima di questa versione non hanno la copia.

## Compatibilità

`46.sqm` (database 47): solo la tabella locale `sync_base`.

# ADR 0004: Backup, ripristino ed export

Stato: accettato (2026-11-26)

## Decisione

- Il backup è un file JSON versionato (`format`, `formatVersion`, `schemaVersion`) con lo schema SQL e tutte le righe di ogni tabella. Un checksum CRC-32 scopre file troncati o modificati.
- Le tabelle si scoprono da `sqlite_master`, non da un elenco nel codice: una tabella aggiunta da uno step futuro entra nel backup e nell'export CSV senza modifiche. Restano fuori solo `sync_outbox` e `device_info`, che sono locali al dispositivo.
- Prima di ripristinare, il file viene controllato e il ripristino viene provato in una transazione che si annulla sempre: colonne, tipi, chiavi esterne. Un backup di schema più vecchio passa prima dalle migrazioni dell'app in un database temporaneo. Un backup di schema più nuovo si rifiuta.
- Il ripristino vero parte solo dopo aver salvato i dati attuali come copia `PRE_RESTORE`, e dopo il ripristino la coda di sync viene svuotata e `sync.full_resync_required` segnala che la sync dovrà ricaricare tutto.
- Un backup buono non si sovrascrive mai: ogni copia ha un nome nuovo, si scrive in un file `.part`, si rilegge e si verifica, poi si rinomina in modo atomico. La rotazione parte solo dopo una copia riuscita e tiene le ultime di ogni tipo più una automatica a settimana.
- Copie automatiche: una al giorno all'avvio. Prima di una migrazione dello schema le piattaforme salvano i dati con lo schema vecchio (`PRE_MIGRATION`); se la copia fallisce, la migrazione prosegue e l'errore resta nel log.
- Export CSV: una tabella dà un CSV, più tabelle uno ZIP. UTF-8 con BOM e `;` come separatore (Excel italiano), righe eliminate escluse, testi che iniziano con `= + - @` neutralizzati.
- Percorsi: cartella `backups` privata dell'app (Android: `filesDir`, Windows: `%APPDATA%\MyRoutines\backups`). Per salvare o leggere file l'utente sceglie il posto: Storage Access Framework su Android, finestra nativa su Windows, tramite l'interfaccia `FileTransfer`.

## Non incluso

Backup cloud opzionale (dipende dalla sync), PDF, Excel nativo, ripristino selettivo per modulo o periodo.

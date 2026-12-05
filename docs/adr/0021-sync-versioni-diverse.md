# ADR 0021: Sync tra versioni diverse dell'app

Stato: proposto (2026-12-06). Nessun codice finché Matteo non approva.

## Problema

La sync manda righe intere e vince l'ultima scritta (ADR 0007). Una versione che non conosce una colonna la ignora quando riceve la riga e non la rimanda quando la scrive.

Riprodotto il 2026-12-06 con un test temporaneo sui campi di B5 (`difficulty`), con due dispositivi e il cloud finto:

| Caso | Cosa succede | Dove si perde il valore |
|---|---|---|
| 1. Il telefono riceve la riga con la versione vecchia, poi si aggiorna e sincronizza | A pari data e versione può vincere la sua copia, con il valore predefinito, e la ricarica | Cloud e tutti i dispositivi, senza conflitto. Dipende da quale ID dispositivo è più alto |
| 2. Il telefono, dopo l'aggiornamento, modifica la riga prima di sincronizzare | La sua riga è più recente e vince per intero | Cloud e tutti i dispositivi, senza conflitto |
| 3. Un dispositivo ancora vecchio modifica la riga | La carica senza la colonna | Cloud e nuove installazioni; chi aveva già il valore lo conserva in locale |

Vale per ogni colonna aggiunta a una tabella sincronizzata. I valori già persi non si recuperano dal cloud.

## Alternative

### A. Bloccare i dispositivi vecchi

Nelle regole Firestore si rifiuta una scrittura con `schema` minore di quello del documento.

- A favore: è l'unica strada che ferma anche le versioni già installate (caso 3), senza toccare i dati.
- Contro: le scritture sono in blocco, quindi il dispositivo vecchio smette del tutto di inviare finché non si aggiorna, con un errore generico; le regole le deve pubblicare Matteo; non serve nei casi 1 e 2, dove chi scrive è già aggiornato.

### B. Conservare i campi sconosciuti (consigliata)

- Nuova tabella locale `sync_extra` (tabella, id, colonne sconosciute in JSON): migrazione `36.sqm`, database 37. Resta fuori da sync e backup.
- A ogni riga scaricata si salvano le colonne che questa versione non conosce, chiunque vinca il merge: per quelle colonne vale l'ultima copia vista nel cloud.
- All'invio le colonne salvate si aggiungono alla riga. Dopo un aggiornamento, quelle diventate note si scrivono nella riga senza cambiarne data e versione (casi 2 e 3).
- Nella passata completa dovuta a un cambio di schema, a pari data e versione e senza modifiche in coda vince il cloud (caso 1).
- Il formato nel cloud non cambia: convivono le versioni vecchie e nuove.

Limiti: protegge dai dispositivi che hanno almeno questa versione. Le versioni già installate possono ancora produrre il caso 3 finché non si aggiornano. Per il passaggio a questa versione il caso 1 è coperto; il caso 2 no, perché la versione vecchia non ha salvato nulla: conviene sincronizzare subito dopo l'aggiornamento, prima di modificare.

### C. Merge per campo

Ogni colonna con la sua data. Risolve anche le modifiche concorrenti a campi diversi, ma cambia formato nel cloud, schema di tutte le tabelle e conflitti: sproporzionato per un utente con due dispositivi.

## Proposta

B, senza A. Il blocco ferma la sync di un dispositivo per un rischio che sparisce aggiornandolo una volta.

## Verifiche previste

I tre casi come test del motore di sync, migrazione, backup e ripristino, due aggiornamenti di schema di seguito, riga eliminata definitivamente (l'extra si cancella con lei).

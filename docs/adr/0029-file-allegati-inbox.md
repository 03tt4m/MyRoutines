# ADR 0029: File non di testo condivisi verso l'Inbox

Stato: proposto (2026-12-07). Nessun codice finché Matteo non sceglie.

## Contesto

I file di testo condivisi diventano una voce dell'Inbox con il loro contenuto (fino a 2000 caratteri): non serve conservare nessun file. Foto, PDF, audio e documenti invece vanno conservati da qualche parte, e l'app oggi non ha allegati. La spec dice che i file collegati restano in Drive e che le copie inutili vanno evitate; l'app deve restare a costo zero e local-first.

## Alternative

### A. Caricare il file su Drive e salvare il collegamento (consigliata)

La voce dell'Inbox contiene nome e collegamento Drive.

- A favore: segue la spec; il file si apre da tutti i dispositivi; il database e la sync non cambiano formato.
- Contro: serve un account Google collegato e il permesso `drive.file` (il backup su Drive va verificato per capire se il consenso attuale basta); offline il file va tenuto in una coda finché non parte; usa lo spazio Drive dell'utente.

### B. Copiare il file nella memoria privata dell'app

- A favore: funziona offline e senza account.
- Contro: serve una tabella degli allegati (schema), il file non arriva sugli altri dispositivi (Firestore non è adatto ai file e Firebase Storage richiede il piano a pagamento), backup da estendere, spazio del telefono.

### C. Non conservare i file

L'app accetta solo testo, link e file di testo.

- A favore: nessun lavoro e nessun dato in più. È quello che c'è dopo questa PR.
- Contro: una foto o un PDF non si possono mettere nell'Inbox.

## Proposta

A, se i file servono davvero nell'uso quotidiano; altrimenti C.

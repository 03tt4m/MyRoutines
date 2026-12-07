# ADR 0029: File non di testo condivisi verso l'Inbox

Stato: accettato (2026-12-07): Matteo ha scelto la strada A, Google Drive con una cartella dedicata ("Assolutamente Google Drive. Magari una cartella dedicata").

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

## Decisione

A.

## Come è fatta

- Cartella "MyRoutines Inbox" nel Drive dell'utente, separata da quella dei backup. Stesso accesso del backup (`drive.file`): si collega da Impostazioni > Backup, nessuno scope nuovo.
- La voce dell'Inbox nasce subito, con il nome del file e "In attesa di caricamento"; il file si copia nella memoria privata dell'app (`inbox-uploads`, fuori da sync e backup).
- La coda (`InboxUploads`) carica, scrive nell'Inbox nome e collegamento e cancella la copia. Parte alla condivisione, all'avvio, quando si collega Drive e con WorkManager quando torna la rete. Se la voce è stata cambiata o usata nel frattempo, il collegamento entra come voce nuova.
- Caricamento "resumable" in due richieste; l'indirizzo di caricamento è accettato solo se è di Google. Limite 25 MB.
- I file di testo restano come prima: il testo entra nell'Inbox e non va su Drive.
- Si accettano solo indirizzi `content:` di altre app.

## Limiti

Solo Android. Su due telefoni ogni file parte da quello che lo ha condiviso. Se l'app viene disinstallata prima del caricamento la copia si perde, e resta la voce "In attesa". Il caricamento può usare la rete mobile.

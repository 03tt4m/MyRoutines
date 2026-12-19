# ADR 0026: Revoca vera di un dispositivo

Stato: accettato (2026-12-06): la strada (regole Firestore, piano Spark, nessun server) è stata indicata da Matteo; i dettagli sotto li ha scelti Claude e restano da confermare con la prova di QA-manuale §10.

## Problema

"Rimuovi dalla lista" toglie solo la voce dall'elenco (ADR 0007): il dispositivo continua a sincronizzare. Per un telefono perso serve che non possa più leggere né scrivere su Firestore, senza Cloud Functions, senza billing e senza un server.

Tutti i dispositivi entrano con lo stesso account Google, quindi `request.auth.uid` è lo stesso ovunque e le regole non sanno chi sta chiedendo. Le richieste REST non possono portare altro che il token: le regole non leggono né gli header né il corpo della lettura.

## Alternative

### A. Un'identità Firebase per dispositivo

Ogni installazione ha un proprio utente (anonimo o con custom token) e le regole controllano un elenco di UID ammessi.

- A favore: l'identità è netta.
- Contro: i custom token si firmano con una chiave di servizio, che non può stare nell'app. Con gli utenti anonimi un nuovo dispositivo non può dimostrare di essere del proprietario senza un'approvazione da un altro dispositivo; serve un passo di abbinamento, nuove schermate e il modello dei dati cambia (`users/{uid}` non sarebbe più l'account). Sproporzionato.

### B. Elenco dei dispositivi ammessi

Le regole ammettono solo gli ID presenti in un elenco. L'ID dispositivo è un dato dell'app, non del token: nelle regole non c'è modo di leggerlo. Non fattibile così com'è.

### C. Elenco degli accessi revocati, per `auth_time` (scelta)

Il token Firebase di ogni accesso porta `auth_time`, l'istante (secondi) in cui l'utente ha fatto l'accesso. Non cambia quando il token si rinnova e differisce tra i dispositivi, perché ognuno ha fatto il suo accesso Google. Le regole rifiutano la richiesta se esiste `users/{uid}/revoked/{auth_time}`.

- A favore: nessun server, nessuna chiave nell'app, nessun nuovo servizio; formato dei dati invariato; i dispositivi già installati continuano a funzionare finché non si revoca qualcuno.
- Contro: vedi limiti.

## Decisione

C. Gli altri aspetti, che le regole da sole non coprono:

- **Come un dispositivo conosce il suo accesso.** Legge `auth_time` dal proprio ID token (`authTimeOf`, solo lettura del payload, la firma la controlla il server) e lo scrive come `session` nella sua voce `users/{uid}/devices/{id}`, a ogni registrazione periodica (all'avvio e ogni 6 ore).
- **Revocare.** Da un altro dispositivo, "Revoca accesso" scrive `users/{uid}/revoked/{session}` (con ID dispositivo, nome e ora) e cancella la voce del dispositivo, nello stesso `commit`: o succede tutto o niente. Una voce senza `session` (scritta da una versione precedente) si può solo togliere dalla lista, e l'app lo dice.
- **Cosa succede al dispositivo revocato.** Firestore risponde 403 `PERMISSION_DENIED` ("Missing or insufficient permissions"). `FirestoreCloudStore` lo traduce in `CloudException.AccessDenied` (un 403 per API disattivata, `SERVICE_DISABLED`, resta un errore del server). Il coordinatore chiude la sessione come se fosse scaduta: cancella il refresh token, azzera il cursore e mostra "sessione scaduta o dispositivo revocato, accedi di nuovo". I dati locali restano. Niente tentativi ripetuti.
- **Tornare dentro.** Un nuovo accesso Google ha un nuovo `auth_time`, quindi non è bloccato: la revoca vale per quell'accesso, non per l'installazione. È voluto: l'utente che rientra con le sue credenziali Google è il proprietario.
- **Regole difensive.** `request.auth.token.get('auth_time', 0)`: se il token non portasse la claim, il valore è 0 e nessuno viene chiuso fuori per errore (la revoca semplicemente non funzionerebbe, e la prova di QA lo mostra).
- **Ordine di rilascio.** Con le regole nuove ma senza voci in `revoked`, nulla cambia per nessuno; con le voci ma senza le regole, la revoca non blocca. Non c'è un ordine pericoloso.

## Limiti

- Chi ha rubato il telefono e può rifare l'accesso Google (telefono sbloccato, credenziali Google note) rientra con un nuovo accesso. Il rimedio per un account compromesso è cambiare la password Google e uscire da tutte le sessioni, fuori da questa app.
- Due dispositivi con l'accesso fatto nello stesso secondo hanno lo stesso `auth_time`: revocarne uno bloccherebbe anche l'altro, che dovrebbe accedere di nuovo. Caso quasi impossibile, non gestito.
- Il Realtime Database (solo segnali, nessun dato) non controlla l'elenco: un dispositivo revocato potrebbe ancora leggere o scrivere il segnale che dice "scarica". Non porta dati e un dispositivo senza Firestore non scarica nulla.
- Il blocco richiede che Matteo pubblichi le regole (`docs/setup-account.md` §2.4). L'app non può verificare che lo siano.
- Le voci in `revoked` restano: sono poche e minuscole. Non c'è un'interfaccia per elencarle; si leggono dalla console.
- Dal 2026-12-19 (E-A11-1) un dispositivo che scopre di essere stato revocato toglie anche i propri accessi Google a Calendar, Tasks e Drive, la prima volta che prova a sincronizzare. Se resta spento o senza rete non lo scopre: gli accessi Google restano validi finché non si tolgono dall'account Google (Sicurezza > App di terze parti), che è il rimedio per un telefono rubato.

## Quote Spark

Ogni richiesta valutata dalle regole con `exists()` costa una lettura in più (la chiamata è memorizzata dentro la richiesta). Una passata fa 3 o 4 richieste: circa +4 letture a passata; con 48 passate al giorno su Android e 144 su PC sono circa 800 letture in più al giorno, contro le 50.000 di Spark. Il limite di 10 chiamate di accesso per richiesta non è toccato (ne serve una).

## Compatibilità

Nessuna migrazione e nessun cambio del formato delle righe. La voce `devices/{id}` ha un campo in più (`session`): le versioni precedenti lo ignorano e, riscrivendo la voce, lo cancellano finché non si aggiornano. Backup invariato.

## Verifiche

`SyncDeviceRevocationTest` (sessione registrata, revoca che blocca solo quella sessione, revoca ripetuta, voce senza sessione, dispositivo revocato che non si registra più, sessione chiusa con i dati locali intatti), `FirestoreDeviceDirectoryTest` (commit unico, 403 `PERMISSION_DENIED` contro `SERVICE_DISABLED`, indirizzi dell'API), `SessionClaimsTest`. Da provare con due dispositivi e le regole pubblicate: [QA-manuale.md](../QA-manuale.md) §10.

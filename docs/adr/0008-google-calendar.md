# ADR 0008: Google Calendar

Stato: accettato (2026-11-27)

## Contesto

Spec §8 e C6: Google Calendar è il calendario esterno dominante; calendari scelti uno per uno, direzione e uso nel Planner configurabili, sync incrementale e attenta alle quote, eventi condivisi o sensibili mai cambiati senza conferma, cache offline con coda delle modifiche, conflitti che conservano i dati, livelli di privacy (tutto, titolo, occupato, escluso). Vincoli del progetto: costo zero, niente backend, local-first. Il client OAuth e gli scope (`calendar.calendarlist.readonly`, `calendar.events`) sono quelli di `docs/setup-account.md` §3.

## Decisione

### Accesso, per dispositivo

- Indipendente dall'account Firebase (ADR 0007): Calendar funziona anche senza sync cloud, e la sync cloud non trasporta gli eventi Google. Ogni dispositivo li prende da Google: niente doppioni, niente quote Firestore.
- Android: Google Identity Services `AuthorizationClient` (`play-services-auth`). Il consenso apre la schermata di Google una volta; dopo, Play services dà access token senza UI. Nessun refresh token sul dispositivo (come raccomanda Google). Revoca con `revokeAccess`.
- Windows: stesso flusso loopback con PKCE del login (RFC 8252), con `access_type=offline`. Il refresh token sta in `calendar.bin` cifrato con DPAPI; gli access token solo in memoria. Revoca con l'endpoint `oauth2.googleapis.com/revoke`.
- L'account collegato (indirizzo del calendario principale) è un'impostazione del dispositivo, `google_calendar.account`.

### Dati

- Migrazione `14.sqm`: `google_calendar` (calendari dell'account con le scelte dell'utente e il sync token) e `google_event` (eventi). Sono una cache locale: fuori dalla sync cloud e dai backup (`SqliteTables.LOCAL_ONLY_TABLES`), Google resta la fonte di verità.
- Eventi espansi in singole occorrenze (`singleEvents=true`): una serie Google si mostra e si modifica per occorrenza, l'app non interpreta le RRULE.
- Orari in istanti UTC (ms); eventi di tutto il giorno come date ISO con fine esclusiva come Google, più gli istanti a mezzanotte UTC per le query per intervallo.
- Una modifica locale cambia la riga e la segna `pending` (`CREATE`, `UPDATE`, `DELETE`) nella stessa transazione: è la coda. Gli eventi interni di MyRoutines restano in `calendar_event` e non vanno su Google.

### Passata

1. Elenco dei calendari (`calendarList`). Calendari nuovi: mostrati se lo sono su Google o se principali; nessuno scrivibile finché l'utente non lo abilita (spec v0.3 E2-E3: Google resta autorevole, default prudente per le modifiche visibili fuori dall'app). Calendari spariti: tolti con i loro eventi.
2. Invio della coda per i calendari scrivibili: insert, patch con `If-Match` sull'etag, delete. `sendUpdates=all` solo se ci sono invitati (l'editor chiede conferma prima).
3. Download per ogni calendario mostrato: incrementale con `syncToken`; completo (finestra da 90 giorni fa a 400 giorni avanti) alla prima volta, con token scaduto (HTTP 410) o quando restano meno di 300 giorni di finestra davanti. Il completo toglie gli eventi spariti.

Quando: all'avvio, 3 secondi dopo una modifica locale, ogni 10 minuti finché il processo vive, al ritorno in primo piano su Android, a mano. Errori: nuovo tentativo con attesa crescente da 1 a 30 minuti. Accesso scaduto o revocato: si ferma e chiede di ricollegare. Niente WorkManager per Calendar: la sync in background dell'ADR 0007 resta per Firebase.

### Conflitti

Vince Google; la versione locale non persa:

- Etag cambiato (HTTP 412) o evento cambiato su Google mentre la modifica aspettava: la versione locale va in `google_event.conflict` (JSON), la riga prende quella di Google.
- Evento eliminato su Google mentre la modifica aspettava: la riga resta come versione dell'utente, staccata da Google (`google_id` nullo), con il conflitto.
- Google rifiuta la modifica (400/403): versione messa da parte, il calendario si riscarica.

Da Impostazioni > Google Calendar si riapplica (torna in coda) o si lascia stare.

### Cosa si può cambiare dall'app

Solo se il calendario è segnato modificabile, l'utente è `owner` o `writer`, l'evento è suo o permette agli ospiti di modificarlo, è di tipo normale (non compleanni, eventi da Gmail, luogo di lavoro) e la privacy del calendario è "Tutti i dettagli". Il resto si apre in sola lettura con il link a Google Calendar.

### Privacy e Planner

- Privacy per calendario: `FULL`, `TITLE` (niente luogo e note), `BUSY` (titolo "Occupato"). "Escluso" è il calendario non mostrato.
- Planner: gli eventi occupati dei calendari "Nel Planner" sono `ItemType.GOOGLE` e tolgono tempo come gli eventi interni; quelli liberi o fuori dal Planner sono `GOOGLE_FREE`, visibili ma senza peso.

### Quote

API Google Calendar gratuita; la quota del progetto (milioni di richieste al giorno) è molto sopra l'uso di una persona. Con tre calendari: circa 4 richieste per passata, 600 al giorno per dispositivo con l'app sempre aperta.

## Conseguenze

- Il consenso in modalità Testing scade dopo 7 giorni (documentazione Google): per l'uso continuo il progetto va pubblicato "In production" senza verifica (`docs/setup-account.md` §3.3).
- Su Android serve la firma registrata nel progetto Google: con gli APK debug della CI l'autorizzazione fallisce.
- Drag (dal 2026-11-27, step 22b): solo eventi modificabili senza invitati, con dettagli visibili; passa dalla stessa `update` dell'editor, quindi cache e coda di invio. Gli eventi con invitati si spostano dalla scheda, che chiede conferma.
- Spostamento tra calendari (dal 2026-11-27, step 22c, DB 16): la riga cambia `calendar_id` subito e ricorda in `moved_from_calendar_id` il calendario che ha su Google; la sync chiama `events.move` prima della patch. Tornare al calendario di partenza prima della sync annulla lo spostamento. Rifiuto di Google: la riga torna al calendario di partenza e la modifica va tra quelle messe da parte. Non per le occorrenze di una serie (Google non le sposta da sole).
- Serie intera (dal 2026-11-27, step 22d, DB 17): da un'occorrenza si cambiano titolo, luogo e note di tutta la serie. La riga dell'occorrenza porta il cambio (`series = 1`), le altre occorrenze in cache senza modifiche proprie lo mostrano subito; la sync legge l'evento padre per l'etag, lo modifica e rilegge l'occorrenza. Gli orari della serie (e la regola di ripetizione) restano da Google.
- Rimandati: orari e regola di ripetizione di una serie intera, copia degli eventi interni su Google (regole per entità, categoria e progetto), routine sul calendario Google, sync ad app chiusa, gravità dei conflitti di orario con proposte alternative.

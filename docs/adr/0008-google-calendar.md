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
- I collegamenti agli eventi Google nei progetti riusano `project_link`, che è sincronizzato e incluso nel backup. Il riferimento versionato (`v1`) contiene l'ID del calendario Google e l'ID dell'occorrenza, non titolo, orari o note; l'ID del calendario può essere un indirizzo email ed è necessario per risolvere l'evento sugli altri dispositivi. I dettagli si leggono dalla cache locale. Per gli eventi interni si sincronizza l'ID della serie. Eliminare il progetto rimuove il collegamento, non l'evento. Le versioni dell'app che introducono questo tipo di link vanno distribuite insieme: quelle precedenti possono interpretare un tipo sconosciuto come un link generico. Il controllo centralizzato delle versioni resta un seguito separato.
- Eventi espansi in singole occorrenze (`singleEvents=true`): una serie Google si mostra e si modifica per occorrenza, l'app non espande le RRULE (dallo step 22g legge e scrive solo la regola della serie, vedi sotto).
- Orari in istanti UTC (ms); eventi di tutto il giorno come date ISO con fine esclusiva come Google, più gli istanti a mezzanotte UTC per le query per intervallo.
- Una modifica locale cambia la riga e la segna `pending` (`CREATE`, `UPDATE`, `DELETE`) nella stessa transazione: è la coda. Gli eventi interni di MyRoutines restano in `calendar_event`; su Google ne va solo la copia, se scelta (vedi sotto).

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

La conferma dei conflitti di orario prima del salvataggio è una preferenza condivisa (`calendar.conflict_confirmation`) usata dagli editor degli eventi interni e Google: `SERIOUS` (predefinito) chiede conferma solo per conflitti gravi, `ALL` per ogni sovrapposizione e `NONE` non apre il dialogo. Gli avvisi e gli orari alternativi restano visibili in tutti i modi. Il trascinamento conserva il proprio avviso con Annulla.

### Cosa si può cambiare dall'app

Solo se il calendario è segnato modificabile, l'utente è `owner` o `writer`, l'evento è suo o permette agli ospiti di modificarlo, è di tipo normale (non compleanni, eventi da Gmail, luogo di lavoro) e la privacy del calendario è "Tutti i dettagli". Il resto si apre in sola lettura con il link a Google Calendar.

### Privacy e Planner

- Privacy per calendario: `FULL`, `TITLE` (niente luogo e note), `BUSY` (titolo "Occupato"). "Escluso" è il calendario non mostrato.
- Planner: gli eventi occupati dei calendari "Nel Planner" sono `ItemType.GOOGLE` e tolgono tempo come gli eventi interni; quelli liberi o fuori dal Planner sono `GOOGLE_FREE`, visibili ma senza peso.

### Quote

API Google Calendar gratuita; la quota del progetto (milioni di richieste al giorno) è molto sopra l'uso di una persona. Con tre calendari: circa 4 richieste per passata, 600 al giorno per dispositivo con l'app sempre aperta.

### Copia degli eventi interni su Google (step 22e, decisione di Matteo del 2026-11-27)

Gli eventi di MyRoutines possono comparire anche in un calendario Google scelto. La copia va in un solo verso: MyRoutines resta la fonte e una modifica fatta su Google alla copia viene sovrascritta alla modifica successiva nell'app.

- Impostazioni condivise (uguali su tutti i dispositivi, `CopySettings`): `google_calendar.copy_calendar` (id Google del calendario di destinazione, vuoto = copia spenta), `copy_blocks`, `copy_order` (id dei dispositivi, il primo è il principale), `copy_timeout_hours` (24 di default), `copy_cleanup` ("1" mentre si tolgono le copie da Google).
- Si copiano gli eventi di tipo Evento e, se scelto, i Blocchi; mai margini e spostamenti. Titolo, orari, tutto il giorno, luogo, note e ripetizione (RRULE con FREQ, INTERVAL, BYDAY, UNTIL, WKST=MO; giorni tolti come EXDATE). Una serie settimanale che parte in un giorno non scelto inizia, nella copia, dal primo giorno scelto: per RFC 5545 Google conterebbe anche il primo giorno. Le volte staccate da una serie sono eventi a sé. Niente invitati; promemoria di Google spenti (`reminders.useDefault=false`) perché li dà già l'app; `extendedProperties.private.myroutinesId` con l'id interno.
- Id Google deterministico: `mr` + UUID dell'evento senza trattini (34 caratteri base32hex). Google risponde 409 a un secondo insert con lo stesso id: chi copia passa a `update` (PUT) sullo stesso id, che riattiva anche una copia cancellata. Due dispositivi che copiano insieme non creano doppioni.
- Il download scarta le copie (id `mr` + 32 esadecimali, anche come occorrenza `_...`): nell'app lo stesso evento non compare due volte.
- Legame sincronizzato: tabella `google_copy` (migrazione `18.sqm`, DB 19), id = id dell'evento interno (UUID v7), `calendar_id` dove sta la copia, `content_hash` (FNV-1a di calendario e corpo inviato), `copied_at`. Viaggia con la sync come le altre righe. È una riga a parte e non una colonna di `calendar_event`: chi copia non riscrive l'evento, quindi non entra in conflitto con una modifica fatta intanto su un altro dispositivo.
- Chi copia, un dispositivo alla volta: ogni dispositivo con Google Calendar collegato tiene la sua riga in `google_copy_device` (id = id del dispositivo, nome, piattaforma, `ready` = vede il calendario di destinazione come owner o writer, `seen_at`), sincronizzata e riscritta quando cambia o al massimo ogni 6 ore (circa 4 scritture Firestore al giorno per dispositivo). Copia il primo di `copy_order` (poi i dispositivi non ancora in elenco, dal più vecchio) che è `ready` e si è fatto sentire entro il timeout. Se il principale tace oltre il timeout copia il successivo; quando torna riprende lui. Nel passaggio due dispositivi possono copiare nella stessa finestra: id deterministico e `content_hash` evitano doppioni. Senza sync cloud c'è un solo dispositivo, che copia se vede il calendario.
- Passata: dentro quella di Calendar, dopo l'invio della coda e prima del download. Il dispositivo eletto manda gli eventi con hash o calendario diversi da `google_copy` (con calendario cambiato, prima toglie la copia dal vecchio), toglie da Google quelli cancellati o non più copiabili, e aggiorna `google_copy` con il suo `sync_outbox` nella stessa transazione. Con `copy_cleanup` toglie tutte le copie e poi spegne il flag. Un rifiuto di Google (400, 403) salta l'evento per quella passata; gli altri errori seguono il backoff della passata. Una modifica agli eventi interni chiede una passata dopo 3 secondi.
- Quote: una chiamata Google per evento cambiato; su Firestore una scrittura per copia più le righe dei dispositivi.

## Conseguenze

- Il consenso in modalità Testing scade dopo 7 giorni (documentazione Google): per l'uso continuo il progetto va pubblicato "In production" senza verifica (`docs/setup-account.md` §3.3).
- Su Android serve la firma registrata nel progetto Google: con gli APK debug della CI l'autorizzazione fallisce.
- Drag (dal 2026-11-27, step 22b): solo eventi modificabili senza invitati, con dettagli visibili; passa dalla stessa `update` dell'editor, quindi cache e coda di invio. Gli eventi con invitati si spostano dalla scheda, che chiede conferma.
- Spostamento tra calendari (dal 2026-11-27, step 22c, DB 16): la riga cambia `calendar_id` subito e ricorda in `moved_from_calendar_id` il calendario che ha su Google; la sync chiama `events.move` prima della patch. Tornare al calendario di partenza prima della sync annulla lo spostamento. Rifiuto di Google: la riga torna al calendario di partenza e la modifica va tra quelle messe da parte. Non per le occorrenze di una serie (Google non le sposta da sole).
- Serie intera (dal 2026-11-27, step 22d, DB 17): da un'occorrenza si cambiano titolo, luogo e note di tutta la serie. La riga dell'occorrenza porta il cambio (`series = 1`), le altre occorrenze in cache senza modifiche proprie lo mostrano subito; la sync legge l'evento padre per l'etag, lo modifica e rilegge l'occorrenza. Gli orari della serie (e la regola di ripetizione) restano da Google.
- Orari di una serie intera (dal 2026-11-27, step 22f, nessuna migrazione): con Tutta la serie si cambiano anche ora di inizio e di fine, non il giorno. In cache l'occorrenza prende i nuovi orari e le altre senza modifiche proprie si spostano dello stesso scarto con la nuova durata. La sync confronta l'occorrenza con quella di Google: se gli orari sono cambiati, la serie riceve `start` ed `end` nello stesso primo giorno all'ora nuova (nel fuso della serie) con la nuova durata. Le occorrenze cambiano ID su Google, quindi il calendario passa a un download completo. Solo serie con orario, non tutto il giorno.
- Ripetizione di una serie intera (dal 2026-11-27, step 22g, migrazione `19.sqm`, DB 20): con Tutta la serie si cambia anche come si ripete (ogni giorno, settimana con i giorni, mese, anno, intervallo, fino a). La cache tiene in `google_event.series_rule` le righe RRULE della serie come le ha Google (stringa vuota se non si leggono) e in `pending_rule` la regola scelta, sulla sola occorrenza che porta il cambio. Le regole si leggono dall'evento padre (il download elenca solo occorrenze), una chiamata per serie e solo per i calendari modificabili, quando le occorrenze cambiano e dopo ogni download completo. L'app mostra solo ciò che sa dire il modello interno (`Recurrence`): FREQ giornaliera, settimanale, mensile, annuale, INTERVAL, BYDAY settimanale, UNTIL, BYMONTHDAY e BYMONTH uguali al giorno della serie, WKST; con COUNT, BYSETPOS, giorni ordinali, più RRULE o altro la regola resta in sola lettura e si cambia da Google. La sync sostituisce solo le righe RRULE di `recurrence` e tiene EXDATE e RDATE; le occorrenze cambiano su Google, quindi il calendario passa a un download completo. `pending_rule` si cancella all'invio riuscito, con una modifica Solo questa volta, al rifiuto o alla cancellazione da Google; una regola che perde contro una modifica su Google non entra tra le versioni messe da parte (si sceglie di nuovo). Non si trasforma la serie in un evento singolo.
- Spostamento della data di una serie intera (step 22h): da un'occorrenza, Tutta la serie sposta il primo giorno dello stesso numero di giorni. La regola settimanale sposta allo stesso modo i giorni scelti e UNTIL; per le regole giornaliere, mensili e annuali si sposta DTSTART e UNTIL. Durata, orario, fuso e durata in giorni degli eventi tutto-il-giorno restano invariati; EXDATE e RDATE si spostano dello stesso delta. La sync aggiorna il master con etag e ricarica il calendario. La data si può spostare dall'app solo con una RRULE riconosciuta; con COUNT, BYSETPOS, giorni ordinali o altre regole non supportate si usa Google Calendar.
- Ad app chiusa su Android (step 22i, nessuna migrazione): `CalendarScheduler` affida a WorkManager, come la sync cloud dell'ADR 0007, un passaggio periodico ogni 30 minuti e uno una tantum quando restano modifiche da inviare a Google (`pending`), con rete e batteria non in riserva, solo con Google Calendar collegato sul dispositivo. Il job chiama `CalendarCoordinator.syncOnce()`, lo stesso passaggio dell'app (download, coda di invio e copia 22e): legge l'account anche senza `start()`, aspetta il passaggio in corso e salta se uno è finito bene da meno di un minuto (il processo avviato dal job fa già il suo passaggio di avvio). Il token arriva da Play services senza interfaccia; se serve di nuovo il consenso il job si ferma fino all'azione dell'utente. Rete e errori di Google ritentano con backoff. Quote: circa 48 passaggi incrementali al giorno, poche chiamate per calendario selezionato, lontani dalla quota gratuita di Calendar API. Windows non cambia: controlla finché l'app è aperta o nel tray.
- Importazione Google → MyRoutines (2026-11-28): dalla scheda si può salvare una copia indipendente della singola occorrenza visibile. Non si crea un legame permanente: le modifiche successive su Google non riscrivono l'evento locale. Le serie importate diventano un evento singolo per evitare di perdere parti di RRULE che il calendario interno non memorizza.
- Rimandati: altri tipi di regole di copia oltre agli eventi interni, blocchi e routine già configurabili; la gravità dei conflitti di orario con proposte alternative è configurabile dallo step 6d.

### Estensione RRULE e importazione selettiva (2026-11-28)

- L'editor di una serie Google riconosce anche `COUNT`, `BYDAY` mensile ordinale (per esempio `2TH` o `-1FR`) e `BYSETPOS` mensile con giorni della settimana. Il conteggio include il primo evento. `COUNT` e `UNTIL` sono alternativi. Combinazioni che l'app non rappresenta fedelmente restano in sola lettura e si modificano su Google.
- Il conteggio e i selettori mensili avanzati valgono solo per le serie Google: la tabella degli eventi interni non ha campi per conservarli.
- La copia dalla scheda Google salva la versione attualmente visibile come nuovo evento interno indipendente, senza ripetizione. Gli eventi mascherati non offrono la copia. Non è un'importazione continua e non aggiorna la copia in seguito.

### Importazione Google con aggiornamenti (seguito, 2026-11-28)

- La scheda offre un'azione distinta dalla copia indipendente: importa la sola occorrenza visibile e mantiene aggiornati titolo, note, luogo, date, orari e fuso dalla sorgente Google. Una serie resta un evento interno singolo, collegato all'occorrenza scelta.
- Migrazione `24.sqm`: `google_event_import` è locale al dispositivo ed esclusa da sync e backup; contiene la sorgente, l'ultimo snapshot applicato e un eventuale snapshot in conflitto. L'evento interno resta un normale `calendar_event`: le modifiche automatiche aggiornano la versione e scrivono nella `sync_outbox` nella stessa transazione, quindi si sincronizzano e si salvano nei backup.
- Se i campi tracciati dell'evento interno non sono cambiati dall'ultimo snapshot, la passata applica la versione Google. Se entrambi sono cambiati, conserva il contenuto locale e mette da parte lo snapshot Google per la risoluzione in Impostazioni > Google Calendar. Usare la versione Google applica il suo snapshot e accoda l'evento interno; tenere la versione dell'app rimuove il collegamento.
- Se Google elimina la sorgente o il calendario sparisce, si elimina solo il collegamento: l'evento interno si conserva. Scollegare l'account rimuove i collegamenti locali senza eliminare gli eventi interni.
- Eliminare l'evento interno rimuove il collegamento senza cancellare la sorgente Google; se la cancellazione dell'evento interno arriva da un altro dispositivo, un nuovo import sostituisce il collegamento non più valido.
- L'importazione è idempotente per ID del calendario e dell'occorrenza; gli ID sorgente non entrano nella sync cloud né nel backup. L'azione di copia indipendente resta invariata.

### Copia delle routine programmate (2026-11-28)

- In Impostazioni > Google Calendar si può attivare separatamente la copia delle routine programmate. Usa i giorni, l'ora preferita e la durata stimata della variante predefinita; pubblica una serie settimanale senza fine, nel fuso del dispositivo eletto.
- Una routine senza giorni, ora preferita, passi selezionati o stime complete non viene copiata. Quando torna valida viene pubblicata; se viene tolta dal programma o eliminata, la copia viene rimossa da Google. Il nome della routine è il titolo dell'evento.
- La riga `google_copy` usa `routine:<id>` per distinguere il template dagli eventi MyRoutines; l'id Google resta deterministico dal UUID della routine. Le modifiche a routine e passi programmate chiedono una passata Calendar. La scelta è disattiva all'inizio.

### Regole di copia per categorie e progetti (2026-11-28)

- La chiave condivisa `google_calendar.copy_rules` conserva inclusioni ed esclusioni per ID di categoria e progetto; non serve una migrazione. Le categorie considerate sono quelle del progetto collegato all'evento e dell'attività collegata; i progetti considerati sono quello collegato all'evento e quello dell'attività.
- Una regola sul progetto prevale sulle regole di categoria; altrimenti vale la regola di categoria applicabile e, senza corrispondenze, il comportamento precedente. Se più regole dello stesso livello corrispondono, prevale l'esclusione.
- Le regole filtrano solo gli eventi che superano già il filtro di tipo: i blocchi richiedono anche l'interruttore Copia anche i blocchi; le routine programmate restano indipendenti. Escludere un evento già copiato lo rimuove da Google attraverso la normale passata di copia.
- La passata viene richiesta quando cambiano eventi, attività, progetti, collegamenti progetto-evento o categorie, oltre che quando cambia la regola. Gli ID delle regole sono sincronizzati come impostazione condivisa; nessun contenuto degli eventi Google viene aggiunto alla sync.

### Questo e i successivi (2026-12-06)

Richiesta di Matteo del 2026-12-05. Si segue la procedura documentata da Google: la serie si taglia sull'occorrenza scelta.

- In locale `google_event.series = 2` (cache del dispositivo, nessuna migrazione, niente sync né backup). L'occorrenza e le successive in cache senza modifiche proprie mostrano subito il cambiamento.
- All'invio: prima si inserisce la nuova serie, copia della serie madre (invitati, promemoria, colore, conferenza, allegati) con titolo, luogo, note, orari e regola voluti; poi la vecchia riceve `UNTIL` un secondo (per le serie di tutto il giorno, un giorno) prima del taglio. Un conteggio `COUNT` rimasto invariato perde le volte precedenti. Date escluse, aggiunte ed eliminate dal taglio in poi passano alla nuova serie e seguono il nuovo giorno e orario; le eliminate si cercano fino a due anni dopo il taglio.
- L'id della nuova serie deriva dalla modifica in attesa: un passaggio interrotto si ripete senza crearne una seconda. Se Google rifiuta il taglio (412 o 4xx), la nuova serie viene tolta e la modifica va nei conflitti.
- Sulla prima occorrenza equivale a "Tutti". "Tutto il giorno" non si può cambiare, e il giorno si sposta solo se l'app riconosce la regola.
- Limiti: le modifiche fatte a singole occorrenze successive si perdono (l'app lo dice nella domanda); l'eliminazione resta solo per la singola occorrenza. Se la rete cade tra inserimento e taglio e prima del nuovo tentativo l'utente rimodifica quella stessa occorrenza, la serie inserita resta su Google.

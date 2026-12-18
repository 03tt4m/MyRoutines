# Piano di ricerca degli errori

Direttiva per una sessione di sola analisi, da lanciare con il modello più potente e il massimo ragionamento. Il documento è autosufficiente: non serve la cronologia di nessun thread. Ordine di lettura obbligatorio prima di cominciare: [REGOLE.md](../REGOLE.md), [STATO.md](../STATO.md), [PIANO.md](../PIANO.md) (soprattutto «Decisioni già prese» e «Fatti da conoscere prima di lavorare»), [mappa di implementazione](../requirements/implementation-map-v0.3.md).

## 1. Obiettivo e divieti

Trovare, con prove, ciò che oggi è sbagliato o rischia di esserlo: bug, errori silenziosi, difetti di analisi non evidenziati, problemi logici, contrasti tra ciò che Matteo ha chiesto o deciso e ciò che fa il codice, contrasti tra le richieste stesse. Il risultato è un rapporto, non una correzione.

- **Non correggere il codice di produzione.** Nessuna modifica a `shared/` e `apps/`. Unica eccezione: test di riproduzione scritti in un branch o in una cartella di lavoro a parte, mai uniti e mai committati su `main`; servono a provare un difetto, poi si cancellano.
- Non cambiare decisioni già prese (REGOLE §2). Una decisione che sembra sbagliata si segnala come «contrasto», non si corregge.
- Non dichiarare provato ciò che non lo è: ogni voce dice se la prova è un test eseguito, una lettura del codice o solo un sospetto.
- Nessun costo, nessun servizio a pagamento, nessuna chiamata reale a Firebase, Google o mappe: si ragiona sul codice e sui test con fake. Segreti e `local.properties` non si leggono e non si citano.
- Si ignorano la cartella `.claude/worktrees/` (copie vecchie, non tracciate) e i branch `wip/*`.
- Nel clone scrive un solo agente alla volta: questa sessione non scrive nulla fuori dal rapporto.

## 2. Come lavorare

1. Fotografia iniziale: `git status --short --branch`, `git log --oneline -20`, versione del database (`shared/database/src/commonMain/sqldelight/migrations`, oggi fino a `64.sqm`, database 65), ADR in [adr/](../adr/) (fino a 0059; i due 0005 si citano per nome intero).
2. Lavora **area per area** nell'ordine della sezione 4 (dal rischio più alto). Per ogni area: leggi i file indicati, rispondi alle domande, esegui le verifiche, scrivi subito le voci nel rapporto. Non accumulare nel contesto: a fine area il rapporto è già aggiornato.
3. Per ogni sospetto cerca la **controprova**: un test esistente che lo copre, un'altra parte del codice che già gestisce il caso, un ADR che lo dichiara voluto. Se esiste, non è un difetto: scrivilo in «Verificati e a posto» (breve, serve a non rifare il lavoro).
4. Riproduci quando puoi. Per la logica pura (`commonMain`, nessuna piattaforma) scrivi un test temporaneo e lancia `./gradlew :shared:<modulo>:desktopTest --tests '<classe>'` (REGOLE §6.1, Git Bash su Windows). Rispetta REGOLE §6.3: al quinto avvio dello stesso comando, fermati e riferisci.
5. Leggi anche i test esistenti di ogni area e chiediti cosa **non** provano: un test che passa non prova l'assenza del difetto.
6. Chiudi con una sintesi ordinata per gravità e con le domande che solo Matteo può sciogliere.

### Ricerche trasversali con grep (da fare una volta, poi seguire le piste)

Sul codice di produzione (escludi `*Test*`, `build/`, `.claude/`):

| Cosa cercare | Pattern | Perché |
|---|---|---|
| Eccezioni ingoiate | `catch \((_\|[a-z]+): (Exception\|Throwable)`, `runCatching`, `getOrNull()`, `getOrElse`, `onFailure` | Oggi `runCatching` compare circa 39 volte in `shared/sync`, 24 in `shared/feature`, 9 in `shared/database`. Per ognuno: l'errore viene registrato, mostrato o propagato? `CancellationException` viene rilanciata? |
| Risultati ignorati | chiamate a funzioni che restituiscono `Outcome`, `Result`, `Boolean`, `QueryResult` senza usare il valore | Una scrittura fallita che nessuno vede |
| Fallback muti | `?: return`, `?: continue`, `?: emptyList()`, `?: ""`, `orEmpty()` dopo il parsing di JSON, date o ID | Un dato corrotto diventa «vuoto» senza avviso |
| Cast e asserzioni | `!!`, `as `, `checkNotNull`, `requireNotNull`, `executeAsOne()` (lancia se la riga manca) | Crash su dati vecchi, righe cancellate, sync parziale |
| `when` non esaustivi | `else ->` su enum o classi sigillate, `valueOf(` su stringhe salvate | Un valore nuovo di un'altra versione cade nel ramo sbagliato o fa crashare (ADR 0021) |
| Tempo | `TimeZone`, `ZoneProvider`, `toLocalDateTime`, `atStartOfDayIn`, `Clock`, `DAY_MS`, `86_400`, `plus(1, DateTimeUnit.DAY)`, `Instant.parse`, `LocalDate.parse` | Ora legale, fusi, mezzanotte, giorni di 23 o 25 ore |
| Concorrenza | `Mutex`, `withLock`, `launch`, `GlobalScope`, `Dispatchers.Unconfined`, `stateIn`, `SharingStarted`, `flatMapLatest`, `transaction {` con `suspend` dentro | Gare, scope orfani, scritture fuori transazione |
| Testi nell'interfaccia | stringhe letterali dentro `Text(`, `stringResource` mancanti, emoji | Linee guida di stile e lingue (ADR 0032) |
| Lavoro finto-completo | `TODO`, `FIXME`, `@Suppress`, `@Deprecated`, funzioni mai chiamate | REGOLE §5: una funzione è finita solo se l'utente la raggiunge dall'interfaccia |
| Segreti e log | `Log.`, `logger.`, `println`, URL con chiavi, token nei messaggi di errore | Privacy |

## 3. Gravità e formato del rapporto

Un solo file, `docs/rapporto-errori.md`, creato dalla sessione di analisi (è l'unico file nuovo permesso). Struttura:

1. **Sintesi**: conteggio per gravità e per area, le dieci voci più urgenti, le decisioni che servono da Matteo.
2. **Voci**, raggruppate per area e ordinate per gravità. Ogni voce ha esattamente questi campi:

```
### E-<area>-<n>: titolo in una riga
- Gravità: S1 | S2 | S3 | S4
- Tipo: bug | errore silenzioso | analisi non evidenziata | logica | contrasto con richiesta o ADR | concorrenza | dati | piattaforma | test debole | documentazione
- Prova: eseguita (comando ed esito) | lettura del codice (percorso del ragionamento) | sospetto (cosa manca per confermarlo)
- Dove: file:riga (tutti i punti, con il nome della funzione)
- Scenario: passi minimi, con dati e stato iniziale, che portano al difetto
- Effetto: cosa vede o perde l'utente; dati persi, duplicati o incoerenti; quali dispositivi
- Perché non è già coperto: test esistenti guardati, ADR consultati
- Correzione proposta: cosa cambiare in poche righe; compatibilità con dati e sync già esistenti; test da aggiungere
- Fonte della richiesta: ADR, riga di PIANO o STATO, scelta di Matteo con data (solo per i contrasti)
```

Gravità:

- **S1**: perdita o corruzione di dati, doppioni su Google, sync che si blocca o diverge, crash all'avvio, migrazione che fallisce, sicurezza o privacy.
- **S2**: funzione che sbaglia in uso normale, notifica che manca o suona due volte, orario calcolato male, errore silenzioso che nasconde un guasto.
- **S3**: caso al limite raro, incoerenza visibile ma recuperabile, contrasto con una richiesta senza perdita di dati.
- **S4**: debito tecnico, test debole, documentazione che non corrisponde, nome ingannevole.

3. **Verificati e a posto**: elenco corto di ciò che sembrava un difetto e non lo è, con il motivo.
4. **Non verificabile qui**: ciò che richiede un dispositivo, un account o una piattaforma reale; si propone come voce di [QA-manuale](../QA-manuale.md), senza scriverla.

Una voce senza file:riga preciso non è pronta: va tra i «sospetti» con l'indicazione di cosa leggere per chiuderla.

## 4. Aree, in ordine di rischio

I percorsi sono relativi a `shared/` (moduli: `core`, `database`, `sync`, `notifications`, `automation`, `app`, `designsystem`, `feature/{tasks,calendar,routines,goals,projects,timer,analytics,search}`) e `apps/{android,desktop}`.

### A1. Sincronizzazione su Firebase (rischio massimo)

Dove: `sync/engine/` (`SyncCoordinator`, `SyncEngine`, `SyncUpload`, `SyncBackoff`, `SyncTriggers`, `CloudResetMarker`, `DeviceCleanup`), `sync/remote/` (`FirestoreCloudStore`, `FirestoreDocuments`, `FirestoreDeviceDirectory`, `CloudException`), `database/sync/` (`SyncRows`, `SyncMerger`, `SyncTableRows`, `FieldMerge`, `SyncConflictWriter`, `SyncBaseStore`, `SyncExtraStore`, `SyncProgressStore`), `database/SyncOutbox`, `database/trash/Purger`. Decisioni: ADR [0007](../adr/0007-sync.md), [0021](../adr/0021-sync-versioni-diverse.md), [0026](../adr/0026-revoca-dispositivi.md), [0042](../adr/0042-merge-per-campo-e-revoca-segnali.md), [0053](../adr/0053-impostazioni-sincronizzate.md), [0014](../adr/0014-cestino.md).

Domande:
- La scrittura locale e la riga in `sync_outbox` stanno sempre nella stessa transazione (REGOLE §3)? Cerca ogni `INSERT`, `UPDATE`, `DELETE` su tabelle sincronizzate fuori da `database.write` o da un repository che chiama `outbox.record`.
- Ogni tabella con `id` testo è davvero sincronizzata, o esclusa di proposito (`syncedTables`, `isShared`)? Una tabella o colonna nuova resta fuori senza avviso? Le colonne di versioni più nuove (`SyncExtraStore`) si conservano e tornano indietro intatte?
- Ordine e orologi: il confronto per `updated_at`, poi `version`, poi ID dispositivo regge con orologi sfasati, con `updated_at` uguale, con `version` che non cresce (righe inserite da più dispositivi)? Cosa succede a una riga con `updated_at` nullo?
- Merge per campo (`FieldMerge`): le colonne derivate (hash, contatori, `version`) unite campo per campo restano coerenti con quelle da cui dipendono?
- Cancellazioni: soft delete contro modifica concorrente; purge definitivo (`Purger`, marcatori) contro un dispositivo offline che poi reinserisce la riga. Una riga eliminata «per sempre» può tornare?
- Download parziale, interrotto o duplicato: il cursore (`saveCursor`) avanza solo dopo la scrittura? Una pagina a metà lascia lo stato coerente? Le chiamate ripetute sono idempotenti?
- Coda in errore: le righe rifiutate (`markRejected`, 400 e 413) restano fuori dalla coda e tornano con «Sincronizza ora». Si perdono per sempre se il rifiuto dipendeva da un nostro bug? L'utente lo vede?
- Quota Spark: l'uso di letture e scritture è dimensionato sulle quote gratuite (REGOLE §3)? Un ciclo di retry o un segnale realtime può moltiplicare le chiamate? `SyncBackoff` ha un tetto?
- Primo accesso, cambio account, `startOver`, restore da backup (`fullResyncRequested`): le righe locali sono caricate una volta sola e senza sovrascrivere il cloud più nuovo?
- Revoca e rimozione dei dispositivi, reset del cloud (`CloudResetMarker`, `WasReset`): cosa resta in locale, cosa viene ricaricato per errore?

Come verificare: leggi i test in `sync/src/desktopTest` e `database/src/desktopTest` e cerca gli scenari mancanti; scrivi test temporanei a due dispositivi con `JdbcSqliteDriver.IN_MEMORY` e un cloud finto.

### A2. Copia e importazione con Google Calendar

Dove: `sync/calendar/` (`GoogleCopier`, `TaskCopyPass`, `SeriesCopyPass`, `GooglePush`, `GoogleSeries*`, `EventCopies`, `NewEventIds`, `RestoredCommitments`, `TaskCopyDeletions`, `RecurrenceCut`, `ConvertedCommitments`, `CopyReconciler`, `CopyPresence`, `GoogleDownload`, `GoogleEventImportSync`, `GoogleImportedOccurrence`, `TripCopy`), `database/calendar/`. ADR [0008](../adr/0008-google-calendar.md), [0041](../adr/0041-tempo-di-tragitto.md), [0046](../adr/0046-attivita-impegni-eventi.md), [0047](../adr/0047-etichette-google-calendar.md), [0048](../adr/0048-attivita-brevi-anche-su-google-calendar.md), [0049](../adr/0049-orari-del-giorno-al-posto-del-tipo.md), [0051](../adr/0051-luoghi-dagli-eventi-google.md), [0052](../adr/0052-serie-di-attivita-in-google-calendar.md), [0055](../adr/0055-serie-annulla-e-vicino-a.md), [0056](../adr/0056-attivita-programmate-evento-e-ritorno-su-tasks.md), [0057](../adr/0057-programmazione-attivita-calendar-tasks.md), [0058](../adr/0058-destinazione-attivita-e-dispositivi-calendar.md), [0059](../adr/0059-preferenza-dispositivo-copia-calendar.md).

Domande:
- Doppioni: l'ID dell'evento è deciso prima dell'invio e `upsert` regge se la risposta si perde (timeout dopo la creazione)? Due dispositivi che copiano la stessa attività producono lo stesso ID derivato? Chi decide che un dispositivo è «il copiatore» (`CopyPresence`), e cosa succede nel passaggio di consegne o con orologi diversi?
- Eventi cancellati su Google (`status = cancelled`), spostati su un altro calendario, di un calendario non più scrivibile o rimosso: la copia locale si allinea, si ricrea o resta orfana? Un evento ripristinato dal cestino di Google torna a esistere due volte?
- Serie: UNTIL in UTC, in ora locale o a giornata intera; istanze annullate, eccezioni, «da questa in poi» (`GoogleSeriesSplit`, `GoogleSplitRules`), tagli (`RecurrenceCut`). Confini a cavallo della mezzanotte e del cambio ora. Dopo uno split le copie vecchie vengono ritirate?
- `etag` e conflitti: un 412 o un 409 sono trattati come «già fatto» quando non lo sono? Una modifica fatta su Google mentre l'app scrive vince o si perde?
- Quote e paginazione: `nextPageToken`, `syncToken` scaduto (410), limite di richieste; cosa fa il codice quando Google risponde con errore a metà elenco?
- Importazione: luoghi (`GooglePlaceImport`), colori ed etichette, partecipanti, eventi di tutto il giorno e su più giorni, eventi senza titolo, titoli con caratteri speciali, descrizioni lunghe. Troncamenti o perdite silenziose?
- Tragitti (`TripCopy`): un tragitto collegato a un evento che cambia o si cancella resta senza padre?
- I testi mostrati all'utente promettono ciò che il codice fa? Messaggi di errore generici che nascondono la causa.

Come verificare: test con `GoogleCalendarSyncFixture` e `CopyGoogle` (fake) in `sync/src/desktopTest/.../calendar`; ripeti ogni scenario due volte di seguito e con due fixture che scrivono insieme.

### A3. Google Tasks

Dove: `sync/tasks/` (`GoogleTasksSync`, `TasksUpload`, `TasksImport`, `TaskLinkSync`, `TaskMerge`, `TaskPlacement`, `TasksListMove`, `ProjectLists`, `TaskInsertMarker`, `TaskIdentityKey`, `GoogleTaskStore`). ADR [0013](../adr/0013-google-tasks-rimandato.md) (superato), [0016](../adr/0016-google-tasks.md), [0056](../adr/0056-attivita-programmate-evento-e-ritorno-su-tasks.md), [0057](../adr/0057-programmazione-attivita-calendar-tasks.md).

Domande: attività presenti insieme su Calendar e su Tasks (regola «o l'uno o l'altro»); riapertura da una parte e completamento dall'altra; sottoattività (un solo livello); titoli duplicati (`TaskIdentityKey`); liste cancellate o rinominate; scadenze senza ora (Tasks tiene solo la data: giorno spostato dal fuso); attività eliminate «per sempre»; dispositivo non abilitato (`settings.claim`). Cosa succede a un task completato su Tasks mentre in locale è stato cancellato? La coda di invio può duplicare un task se la risposta si perde (`TaskInsertMarker`)?

### A4. Migrazioni del database, backup, esportazione, cestino

Dove: `database/src/commonMain/sqldelight` (schema e migrazioni `1.sqm`-`64.sqm`), `database/backup/` (`SqliteTables`), `database/export/`, `database/trash/`; test di migrazione in `database/src/desktopTest`. ADR [0004](../adr/0004-backup.md), [0014](../adr/0014-cestino.md), [0015](../adr/0015-backup-google-drive.md), [0031](../adr/0031-export-e-ripristino-selettivo.md), [0034](../adr/0034-cancellare-i-dati.md).

Domande:
- Ogni migrazione è applicabile in sequenza a partire da un database della versione più vecchia ancora in circolazione, non solo dall'ultima? Esiste un test che parte dalla 1 (o dalla più vecchia supportata) e arriva alla 65 con dati dentro? Le migrazioni che riempiono colonne nuove gestiscono righe con valori nulli o strani?
- `.sq` e `.sqm` coincidono (stesso schema finale, indici, chiavi esterne, `DEFAULT`)? Un database nuovo e uno migrato sono identici (confronto di `sqlite_master`)?
- Una migrazione per task (REGOLE §3): ce ne sono che accorpano cambi non correlati? Alcune toccano tabelle sincronizzate senza alzare la versione del payload (`TaskSync.PAYLOAD_VERSION`, oggi 15) o senza ritrasmettere le righe?
- Backup e ripristino: un backup di una versione più vecchia o più nuova si carica? Ripristino a metà, file troncato o con codifica errata, tabelle nuove assenti dal backup, chiavi esterne durante il ripristino (`defer_foreign_keys`).
- Cestino e purge: eliminare un padre elimina anche figli, checklist, serie, copie su Google? Svuotare il cestino lascia riferimenti orfani (`Purger`)? Una riga rimessa a posto torna con tutte le dipendenze?
- Esportazione CSV e JSON: virgolette, a capo, caratteri non ASCII, ore, campi nulli; colonne coerenti con l'ADR [0038](../adr/0038-sovrapposizioni-e-colonne-csv.md).

Come verificare: elenca le migrazioni, controlla che i numeri siano consecutivi, rileggi riga per riga quelle degli ultimi 20 numeri e i test che le coprono; scrivi un test temporaneo che crea un database alla versione N-10 con dati e lo porta all'ultima.

### A5. Fusi orari, ora legale, durate, mezzanotte

Dove: `core/time/` (`ZoneProvider`, `today`) e tutti i punti dell'elenco «Tempo» della sezione 2, in particolare Planner e Calendario (`feature/calendar`), promemoria (`notifications/engine`), ricorrenze (`feature/tasks`, `feature/routines`), copie su Google (`sync/calendar`), statistiche (`feature/analytics`), obiettivi (`feature/goals`).

Domande:
- Dove si usano millisecondi UTC e dove stringhe di data locale (`planned_date`, `due_date` come testo `AAAA-MM-GG`, minuti dall'inizio del giorno)? Il passaggio dall'uno all'altro avviene sempre con il fuso corrente dell'utente? Se l'utente cambia fuso o viaggia, un'attività «alle 9:00» resta alle 9:00 locali? E i promemoria già programmati?
- Giorni di 23 o 25 ore (ultima domenica di marzo e di ottobre in Europa/Roma): divisioni per `86_400_000`, somme di `24 * 60` minuti, `atStartOfDayIn`, ore inesistenti (02:30 il giorno dell'ora legale) o doppie (02:30 il giorno in cui si torna indietro).
- Durate sotto un minuto, zero, negative; attività a cavallo della mezzanotte (giorno di appartenenza, tragitto, tracciamento del tempo, statistica); arrotondamenti (`MINUTE_MS`).
- Settimana che inizia di lunedì (obiettivi), primo giorno del mese, fine anno; ricorrenze mensili al 29, 30, 31; ricorrenze con `UNTIL` e fuso.
- Orologio di sistema che torna indietro o salta: `Clock.now()` ripetuto, intervalli negativi, timer che non si chiudono.

Come verificare: test temporanei con `TimeZone.of("Europe/Rome")` e le date 2026-03-29, 2026-10-25, 2026-12-31, 2027-02-28; ripeti con `Pacific/Auckland` e con un fuso a mezz'ora (`Asia/Kolkata`).

### A6. Concorrenza e ciclo di vita

Dove: `sync/engine/SyncCoordinator` (`mutex`, `retryJob`), `sync/remote/GoogleWriterGate`, `FirestoreGoogleWriterLease`, `GoogleWriterExecution`, `notifications/engine/ReminderEngine` (lock), `automation/engine`, `database/DatabaseWrites.kt` (`write`), i coordinatori di Calendar e Tasks, i `ViewModel` con `stateIn` e `flatMapLatest`, servizi e `WorkManager` in `apps/android`, supervisori in `apps/desktop`.

Domande:
- Due passate contemporanee (supervisore, allarme, WorkManager, pulsante «Sincronizza»): il blocco copre tutto il tratto che modifica lo stato o solo una parte? Ci sono blocchi annidati o che aspettano se stessi? Una `CancellationException` ingoiata lascia `running = true` per sempre?
- Presa del writer Google (lease) tra dispositivi: scadenza, rinnovo, presa persa, 409 `ALREADY_EXISTS`, orologi diversi; il dispositivo che perde la presa smette davvero di scrivere a metà passata?
- Transazioni: una chiamata di rete o un `suspend` dentro `transaction {}` tiene bloccato il database; una scrittura fuori dalla transazione rompe l'atomicità della coda di sync. `Dispatchers.Unconfined` o `Main` usati per lavoro pesante in produzione?
- Flussi: `stateIn(WhileSubscribed)` che perde lo stato; collezioni vive dopo la chiusura della schermata; `combine` con una sorgente che non emette mai (schermata vuota per sempre); eccezioni dentro un `flow` che chiudono lo stato senza avviso.
- Stato condiviso mutabile: `var` in oggetti usati da più coroutine, mappe non sincronizzate, `lazy` senza modalità sicura.
- Ripetizioni: pulsante premuto due volte, azione ripetuta al ritorno dall'app in background, allarme che scatta mentre il supervisore gira (la notifica doppia è stata corretta in #370: verifica che la correzione copra tutti i percorsi).

### A7. Errori silenziosi trasversali

Applica la tabella di grep della sezione 2 a tutti i moduli e, per ogni occorrenza, decidi: l'errore è registrato (`logger`) e visibile all'utente quando incide sul risultato? Il valore di ripiego è sensato o nasconde un dato rovinato? Il chiamante controlla l'`Outcome`? Concentrati su scritture nel database, invio alla coda di sync, salvataggio delle impostazioni, pianificazione di allarmi e notifiche, importazioni da Google, lettura di file (backup, CSV, allegati Inbox), analisi di JSON e date. Cerca anche gli errori che il codice **trasforma in successo**: `catch` che restituisce `Outcome.Success`, `runCatching { ... }.getOrNull()` su una scrittura.

### A8. Notifiche, promemoria, timer, suoni

Dove: `notifications/` (`engine/ReminderEngine`, `ReminderPlanner`, `OverdueDigest`, `AutoRules`, `domain/`, `data/NotificationCenter`), `feature/timer`, `apps/android` (allarmi, canali, permessi, `SystemRestrictions`), `apps/desktop` (notifiche di Windows, tray, avvio con il sistema). ADR [0005 notifiche](../adr/0005-notifications.md), [0009](../adr/0009-timer-multi-dispositivo.md), [0027](../adr/0027-timer-intervalli-progressivi.md), [0033](../adr/0033-audio-del-timer.md), [0035](../adr/0035-suono-ambientale.md).

Domande: promemoria con ripetizioni e «risposto» (`isAnswered`); orari nel passato; recupero dopo lo spegnimento (`LOOKBACK` di un giorno: dopo più giorni cosa succede?); ore silenziose a cavallo della mezzanotte; promemoria automatici per categoria o calendario contro quelli a mano (`handSet`); riepilogo dei ritardi; ritiro delle notifiche quando l'attività cambia (`withdrawStale`); notifiche su due dispositivi insieme (Matteo vuole che suoni uno solo); timer che continua con l'app chiusa e suona alla fine su Android e su Windows; permessi di notifica e sveglie esatte negati; risparmio energetico; riavvio del telefono.

### A9. Ricorrenze, dipendenze, Planner, regole e obiettivi

Dove: `feature/tasks` (ricorrenze, dipendenze, `TaskSync`, checklist), `feature/routines`, `feature/calendar/domain/planner`, `feature/calendar/data`, `core/rule` (motore di regole unico), `automation/`, `feature/goals/domain/GoalEvaluator`, `feature/analytics/domain`. ADR [0006](../adr/0006-recurrence-dependencies.md), [0010](../adr/0010-routine-engine.md), [0011](../adr/0011-routine-triggers.md), [0012](../adr/0012-unified-rule-engine.md), [0017](../adr/0017-planner-ai-automation.md), [0022](../adr/0022-attivita-routine-avanzate.md), [0023](../adr/0023-automazioni-escalation.md), [0025](../adr/0025-obiettivi-avanzati.md), [0036](../adr/0036-criteri-e-varianti-delle-routine.md), [0037](../adr/0037-modelli-e-tappe-condizionali.md), [0043](../adr/0043-criteri-delle-attivita-e-regole-per-modello.md), [0044](../adr/0044-inneschi-evento-e-luogo.md), [0045](../adr/0045-livelli-di-automazione-del-planner.md), [0054](../adr/0054-completare-e-ordinare-dal-planner.md).

Domande: generazione delle occorrenze (orizzonte, mancate, «Si salta» contro «Da riprogrammare»); dipendenze cicliche e profonde; il Planner che sposta più attività in conflitto (ordine deterministico? stesso risultato su due dispositivi?); `PlanTier`; blocchi sovrapposti; attività senza durata o con stima minima e massima; valutazione degli obiettivi (finestra, ritmo, scadenza, pause); regole che si innescano due volte o in cascata infinita; azioni di automazione ripetute dopo un riavvio (idempotenza di `automation_run`); conferma richiesta contro esecuzione immediata.

### A10. Android contro Windows

Dove: tutto ciò che sta in `androidMain` (33 file) e `desktopMain` (30 file), più `apps/android` e `apps/desktop`; confronta le coppie `expect/actual` e le interfacce con due implementazioni (`LocalDevicePermissions`, `LocalHomeShortcuts`, `LocalDeviceAuthenticator`, `LocalWindowsIntegration`, `PlatformSignIn`, `PlatformCalendarConsent`, notifiche, audio, selezione file, appunti). Parti anche da `docs/20261208_Problematiche_MyRoutines.md` (richieste di Matteo, in buona parte già chiuse: verifica che lo siano davvero).

Domande: ogni funzione presente su una piattaforma ha il suo equivalente o un messaggio chiaro sull'altra? Il tasto Indietro di Android torna alla schermata precedente esatta? Le scorciatoie da tastiera di Windows (Ctrl+1-9, Ctrl+Z, Ctrl+A) funzionano e non vengono mangiate da un campo di testo? Percorsi di file con spazi o accenti; separatori di riga (LF/CRLF) nei file importati ed esportati; codifica UTF-8 senza BOM (`RepositoryEncodingTest`); accesso al database su disco con due istanze dell'app avviate insieme (Windows); sospensione e riattivazione del PC; accesso a Google su ciascuna piattaforma (redirect, browser, refresh del token); `minSdk 35` usato davvero (nessun controllo di versione inutile, nessuna API non disponibile). Ciò che richiede un dispositivo reale va in «Non verificabile».

### A11. Sicurezza e privacy

Domande: regole di Firestore e dati per utente ([setup-account.md](../setup-account.md)): un dispositivo revocato può ancora leggere o scrivere? Token OAuth e chiavi nei log, nei messaggi di errore, nei backup, nei file esportati. Allegati Inbox su Drive (ADR [0029](../adr/0029-file-allegati-inbox.md)): permessi e visibilità dei file. Diagnostica: cosa contiene. Ripristino da backup di un altro account. **Contrasto da verificare con Matteo**: l'ADR [0030](../adr/0030-blocco-app-e-database-cifrato.md) descrive blocco dell'app e database cifrato, mentre una scelta di Matteo registrata nella memoria di progetto è «niente PIN né cifratura». Controlla in [PIANO.md](../PIANO.md), nella mappa di implementazione e nel codice (`app/lock`, `SecuritySettingsPage`) cosa c'è davvero e se documenti e testi dell'interfaccia dicono la stessa cosa.

### A12. Contrasti tra richieste, decisioni, documenti e codice

Questa area ha un metodo a parte. Costruisci nel rapporto una tabella con una riga per ogni **richiesta o decisione** e le colonne: fonte e data, cosa chiede, dove vive nel codice, esito (coerente, non implementata, implementata in modo diverso, in conflitto con un'altra decisione).

Fonti, in quest'ordine:
1. [PIANO.md](../PIANO.md): «Decisioni già prese», «A carico di Matteo», «Punti chiusi», «Più avanti», «Note tecniche aperte».
2. La [mappa di implementazione](../requirements/implementation-map-v0.3.md), in particolare le sezioni sugli scostamenti e le scelte di Matteo del 2026-12-01 (S1-S15: Google Tasks reintegrato, cestino, IA nel Planner).
3. Tutti gli ADR, con attenzione a quelli «sostituiti» (0013) e alle coppie che si toccano: 0046, 0048, 0049, 0056, 0057 (attività, impegni, orari, programmazione); 0041 e 0050 (tragitti e mappe); 0042 e 0053 (merge e impostazioni condivise); 0008, 0047, 0058, 0059 (Calendar e dispositivi). Un ADR accettato può contraddirne uno più vecchio senza dichiararlo.
4. Le richieste recenti in [STATO.md](../STATO.md), nelle ultime 40 voci di [REGISTRO_ATTIVITA.md](../REGISTRO_ATTIVITA.md), in `changelog.d/` e nelle prove ancora aperte di [QA-manuale.md](../QA-manuale.md) (segnale di funzioni non verificate).
5. Se disponibile sul computer di Matteo, la memoria di progetto del tool in `C:\Users\matte\.claude\projects\D--MyRoutines\memory\` (una nota per argomento, con richieste e scelte datate: Google Tasks reintegrato, cestino, IA nel Planner, ADR 0018, ripetizioni future, serie su Google, tragitti, completate per periodo, doppioni). Se non è disponibile, dichiaralo nel rapporto e prosegui con le fonti 1-4.

Verifica ogni coppia: richiesta contro codice (la funzione è raggiungibile dall'interfaccia, REGOLE §5? i testi in `strings.xml` dicono ciò che accade?) e richiesta contro richiesta (due scelte di Matteo in tempi diversi che non possono valere insieme, per esempio «attività su Calendar» contro «attività su Tasks», «programmazione per dispositivo» contro «impostazioni sincronizzate», «niente ora nel titolo» contro etichette). Per ogni contrasto indica quale fonte è più recente e autorevole (gerarchia in REGOLE §2), cosa propone la sessione e la domanda precisa per Matteo. Segnala anche: ADR con codice già su `main` ancora «proposto» (REGOLE §2); voci del PIANO spuntate ma senza codice raggiungibile; funzioni «parziali» presentate come fatte; manuale (`docs/manuale.md`) che descrive comportamenti diversi dal codice; mappa di implementazione non allineata.

### A13. Interfaccia, testi, lingue, accessibilità

Dove: `designsystem/`, `strings.xml` per modulo (italiano, inglese e spagnolo, ADR [0032](../adr/0032-lingue-inglese-spagnolo.md)), [linee-guida-stile.md](../design/linee-guida-stile.md). Domande: testi letterali fuori dalle risorse; chiavi presenti in una lingua e non nelle altre; plurali; formati di data e ora per lingua; icone non Material Rounded; emoji (vietate); contrasto dei colori; `contentDescription` mancanti; dimensioni minime dei bersagli; schermate inutilizzabili su finestre strette o con testo grande (richiesta di Matteo sul Planner); stati vuoti, di errore e di caricamento; azioni distruttive senza conferma né «Annulla».

### A14. Qualità dei test

Cerca i test che non provano nulla: assenza di `assert`, asserzioni su valori calcolati con la stessa funzione sotto prova, `@Ignore`, `Unconfined` che nasconde le gare, fixture con valori comodi (id fissi, orologio fermo) che non vedono i doppioni, test che passano anche con il codice rimosso. Per le aree A1-A6 elenca gli scenari di [REGOLE §6.2](../REGOLE.md) non coperti: valori vuoti e nulli, minimi e massimi, durate sotto un minuto, fusi e ora legale, liste vuote e molto lunghe, dati vecchi, dati corrotti, errori di rete, operazioni ripetute due volte, annulla e ripristina, due dispositivi che scrivono insieme.

### A15. Documentazione contro codice

Controlla a campione, per ogni documento, tre affermazioni verificabili con il codice (numeri di versione, nomi di funzioni e moduli, comportamenti dichiarati): [manuale.md](../manuale.md), [STATO.md](../STATO.md), [mappa di implementazione](../requirements/implementation-map-v0.3.md), [release.md](../release.md), [setup-account.md](../setup-account.md), i README dei moduli. Segnala le discrepanze come S4, salvo quelle che portano l'utente a fare un'operazione dannosa (S2).

## 5. Dopo il rapporto

La sessione di analisi non apre PR di correzione. Matteo legge la sintesi e decide cosa correggere; ogni correzione approvata diventa una voce di [PIANO.md](../PIANO.md) e una PR a parte, in ordine di gravità, con il test che riproduce il difetto scritto prima della correzione. Il rapporto resta in `docs/rapporto-errori.md` finché le voci non sono chiuse; le prove manuali proposte passano in [QA-manuale.md](../QA-manuale.md).

# Rapporto della ricerca degli errori

Esecuzione del [piano di ricerca degli errori](piano/ricerca-errori.md) su `main` al commit `39be95b6` (PR fino alla #376, database 65, ADR fino a 0059). Data: 2026-12-18 19:59 (Europe/Rome), Claude. Sessione di sola analisi: nessuna modifica a `shared/` e `apps/`. I test di riproduzione sono stati scritti come file temporanei, eseguiti e poi cancellati (mai committati).

Come leggere la «Prova»:
- **eseguita**: un test temporaneo scritto apposta è fallito sull'asserzione attesa. Comando unico usato: `./gradlew :shared:notifications:desktopTest :shared:database:desktopTest :shared:feature:tasks:desktopTest :shared:feature:calendar:desktopTest :shared:sync:desktopTest --tests '*ReproTest' --tests '*SyncPurgeAfterRestoreTest' --tests '*SyncLostEditRaceTest' --tests '*SyncRetryStormTest' --continue --max-workers=2`. Esito: 20 test su 20 falliti, ognuno sull'asserzione che descrive il difetto, nessuno per errori di preparazione. Ogni voce riporta il messaggio di errore.
- **lettura del codice**: percorso del ragionamento sul codice, senza esecuzione.
- **sospetto**: manca una conferma, scritta nella voce.

Tutti i riferimenti `file:riga` sono stati controllati con uno script (la riga esiste e la funzione citata è lì vicino); quelli delle aree A3 e A6, che non tornavano, sono stati corretti a mano. Prima di correggere conviene comunque rileggere il punto.

## 1. Sintesi

### Conteggio per gravità e area

| Area | S1 | S2 | S3 | S4 | Totale |
|---|---|---|---|---|---|
| A1 Sync Firebase | 2 | 2 | 5 | 1 | 10 |
| A2 Google Calendar | 2 | 2 | 4 | 1 | 9 |
| A3 Google Tasks | 2 | 3 | 3 | 0 | 8 |
| A4 Migrazioni, backup, cestino | 0 | 1 | 2 | 2 | 5 |
| A5 Fusi e ora legale | 0 | 0 | 2 | 0 | 2 |
| A6 Concorrenza | 0 | 0 | 5 | 0 | 5 |
| A7 Errori silenziosi | 0 | 1 | 3 | 2 | 6 |
| A8 Notifiche e timer | 0 | 3 | 3 | 2 | 8 |
| A9 Ricorrenze, Planner, regole | 2 | 1 | 3 | 0 | 6 |
| A10 Android contro Windows | 0 | 1 | 1 | 0 | 2 |
| A11 Sicurezza e privacy | 0 | 1 | 1 | 2 | 4 |
| A12 Contrasti | 0 | 0 | 4 | 6 | 10 |
| A13 Interfaccia e testi | 0 | 1 | 5 | 2 | 8 |
| A14 Qualità dei test | 0 | 0 | 0 | 8 | 8 |
| A15 Documentazione | 0 | 0 | 0 | 7 | 7 |
| **Totale** | **8** | **16** | **41** | **33** | **98** |

### Le dieci voci più urgenti

| # | Voce | Gravità | Prova | In breve |
|---|---|---|---|---|
| 1 | E-A1-1 | S1 | eseguita | Un errore 5xx o una sola modifica rifiutata fanno ripartire la sync ogni secondo: 100 passate in 5 minuti con 503, 300 con un 400. La quota Spark si esaurisce per tutti i dispositivi. |
| 2 | E-A1-2 | S1 | eseguita | Un dispositivo rimasto spento svuota all'avvio il Cestino con dati vecchi e cancella per sempre, ovunque, ciò che un altro dispositivo aveva ripristinato. |
| 3 | E-A3-2 | S1 | eseguita | Un task di Google Tasks con titolo e scadenza uguali a una sottoattività locale viene collegato e al passaggio dopo cancellato da Google. |
| 4 | E-A9-2 | S1 | eseguita | Un valore con «)», «;» o «#» in una dipendenza condizionale rompe la decodifica: eccezione fuori dal `runCatching` (chiusura delle liste) oppure dipendenza persa. |
| 5 | E-A2-2 | S1 | eseguita | «Questa e le successive» ripetuto dopo un errore di rete e una nuova modifica lascia due serie nuove su Google. |
| 6 | E-A2-1 | S1 | eseguita in parte | Un dispositivo che non è il copiatore, con collegamenti vecchi, toglie giorno e ora alle volte di una serie cambiata da un altro dispositivo. |
| 7 | E-A9-1 | S1 | eseguita in parte | Due dispositivi che scrivono il piano dello stesso giorno creano blocchi doppi (anche su Google) e il controllo «piano già salvato» non li vede. |
| 8 | E-A3-1 | S1 | lettura del codice | Un passaggio di Tasks interrotto rilascia la presa senza pubblicare i collegamenti: un altro dispositivo reinvia gli stessi task. |
| 9 | E-A1-3 | S2 | eseguita | Una modifica caricata durante la passata di un altro dispositivo si perde senza conflitto. |
| 10 | E-A3-3 | S2 | eseguita | Un'attività tornata su Tasks e completata lì viene cancellata da Google Tasks e il suo evento ricompare. |

Subito dopo, tutte provate con un test: E-A4-1 (un backup non UTF-8 manda in crash l'app), E-A8-1 (riepilogo dei ritardi e «È ora di partire» spariscono dal centro notifiche), E-A9-3 (un'occorrenza «Si salta» spostata viene chiusa il giorno dopo quello originale).

### Decisioni che servono da Matteo

Ogni domanda ha l'opzione consigliata; la voce collegata spiega il contesto.

**Scelte di Matteo (2026-12-19, nel thread del progetto):** opzione consigliata per tutte e quindici. Per la 9 vale l'opzione (a): testo e colore tornano come impostazione facoltativa, spenta all'inizio. Per la 14: Tasks API e scope sono abilitati (fatto il 2026-12-06) e Tasks sembra funzionare; la voce esce dalle cose in sospeso e la prova pratica resta in QA-manuale.

1. **Cestino automatico e sync (E-A1-2)**: la pulizia automatica dei 30 giorni parte solo dopo una sync riuscita? Consiglio: sì.
2. **Lista di un progetto cancellata su Google (E-A3-4)**: le attività collegate tornano su Google in una lista ricreata, o vanno nel Cestino? Consiglio: ricreare la lista e reinviarle.
3. **Copia spostata su Google in un altro calendario (E-A2-5)**: l'app segue lo spostamento o lo tratta come cancellazione? Consiglio: segue lo spostamento.
4. **Fine dei timer nel centro notifiche (E-A8-4)**: toglierle dal centro, come chiede il punto 93? Consiglio: sì.
5. **Promemoria su due dispositivi (A8, sospetti)**: la regola «suona un solo dispositivo» vale anche per i promemoria o solo per il timer? Consiglio: solo per il timer, come oggi.
6. **Chiavi esterne di `task.place_id` (E-A4-2)**: allineare i database nuovi a quelli migrati (togliere la chiave) o il contrario (migrazione pesante)? Consiglio: togliere la chiave dai database nuovi.
7. **Impostazioni del dispositivo nel ripristino (E-A4-3)**: un backup riporta anche finestre, blocco, calendario predefinito e `sync.*` del dispositivo che l'ha fatto? Consiglio: no, restano quelle del dispositivo.
8. **Completamento su Google di un'attività eliminata in locale (E-A3-7)**: va salvato prima di cancellare? Consiglio: sì.
9. **Testo «Attività: » e colore delle attività su Google Calendar, tolti con la #357 (E-A12-3)**: li rimettiamo come impostazione facoltativa? Consiglio: sì, vuoti di default.
10. **Orari del giorno, riposo e orari senza proposte (E-A12-1)**: restano uguali su tutti i dispositivi come oggi (ADR 0053)? Consiglio: sì, e si correggono ADR 0049 e manuale.
11. **Eliminare una volta di una serie Google dall'app (E-A12-5)**: chiedere «solo questa / successive / tutte»? Consiglio: sì.
12. **Timeout di 6-48 ore per la copia su Calendar con la sync cloud (E-A12-4)**: toglierlo e far gestire le cancellazioni remote a chi ha la presa? Consiglio: sì.
13. **Luoghi dagli eventi Google (ADR 0051)**: confermi 40 ricerche al giorno e solo eventi futuri? Consiglio: sì.
14. **Tasks API e scope**: sono già abilitati, così si toglie la voce da STATO e PIANO? Consiglio: sì, se Tasks ti funziona.
15. **Allineamento dei documenti (A12, A15)**: una PR di soli documenti per ADR 0016, 0046, 0048, 0049, 0056, mappa, PIANO, STATO e manuale? Consiglio: sì.

### Ordine consigliato per le correzioni

Una PR per voce, con il test di riproduzione scritto prima (piano §5): E-A1-1, E-A1-2, E-A3-2, E-A9-2, E-A2-2, E-A2-1 insieme a E-A2-3 (stessa guardia), E-A9-1 insieme a E-A9-4, E-A3-1, E-A1-3, E-A3-3, E-A4-1, E-A8-1, E-A9-3, poi le S2 restanti e il resto per gravità. Ogni voce con prova «eseguita» descrive il test da riscrivere.

## 2. Voci

Le voci sono raggruppate per area e, dentro l'area, ordinate per gravità. I percorsi sono quelli del repository a `39be95b6`.

### Area A1: Sincronizzazione su Firebase

### E-A1-1: un errore del server o una sola modifica rifiutata fanno ripartire la sync circa ogni secondo, senza backoff, fino a esaurire la quota Spark
- Gravità: S1
- Tipo: errore silenzioso / concorrenza
- Prova: eseguita. Test temporaneo `SyncRetryStormTest` (`SyncCoordinator.start()` con un cloud finto che risponde con errore al `push`, 5 minuti di tempo virtuale): con 503 «passes in 5 minutes with 503: 100», con un solo 400 «300 passes»; con il backoff dell'ADR 0007 sarebbero al massimo 6. Percorso del ragionamento: Ogni scrittura su `sync_outbox` fa rileggere `countSendable` (`asFlow().mapToOne`, senza `distinctUntilChanged`). Il conteggio resta > 0, quindi `filter { it > 0 }.debounce(1s)` chiama `request(false)`. `runOnce(false)` salta solo per la pausa da quota, non per il backoff. Nella passata fallita `markFailed`, `markRejected` e `retryRejected` riscrivono `sync_outbox` e il giro riparte.
- Dove: `shared/sync/.../engine/SyncTriggers.kt:29-35` (`launchSyncTriggers`, trigger sulla coda); `shared/database/.../sync/SyncQueueStatus.kt:30-34` (`observePendingCount`); `shared/sync/.../engine/SyncCoordinator.kt:121-128` (`runOnce`: solo QUOTA blocca) e `:175-197` (`fail`: il backoff è solo un job in più); `shared/sync/.../engine/SyncUpload.kt:23` (`markFailed`) e `:54-56` (`oneByOne` → `retryRejected`); `SyncOutbox.sq:38,46-47,52-53`.
- Scenario: (a) Firestore risponde 503 per qualche minuto con almeno una modifica in coda. (b) In coda c'è una sola modifica che Firestore rifiuta con 400, per esempio un documento oltre 1 MiB. In tutti e due i casi: passata, errore, scrittura sulla coda, 1 s, nuova passata, e così via all'infinito.
- Effetto:
  - Almeno 1 lettura (runQuery) per passata, cioè circa 50-80 mila letture al giorno. La quota Spark del progetto (50k) si esaurisce e la sync resta in pausa fino a mezzanotte del Pacifico su tutti i dispositivi.
  - Batteria e rete consumate.
  - Nel caso (a), dopo 100 passate (circa 2 minuti) `attempts` arriva a 100 e tutto il primo blocco (fino a 200 modifiche) diventa "messo da parte" senza che il cloud l'abbia rifiutato. Riparte solo con "Sincronizza ora".
- Perché non è già coperto: `SyncCoordinatorTest` chiama solo `syncOnce()` e non avvia mai `start()`/trigger. `SyncRefusedChangeTest.whenEverythingIsRefusedNothingIsSetAside` prova che la riga resta in coda, ma non cosa succede dopo. L'ADR 0007 promette un'attesa crescente da 1 a 30 minuti.
- Correzione proposta:
  - `distinctUntilChanged()` sul conteggio.
  - In `runOnce(manual=false)` saltare se `now < ultimoFallimento + retryDelayMs(failures)`.
  - Non contare in `attempts` gli errori 5xx, oppure non convertirli in "rifiutati".
  - Nessun effetto su dati o cloud.
  - Test: il test temporaneo descritto in «Prova» (`SyncRetryStormTest`).

### E-A1-2: la pulizia automatica del Cestino su un dispositivo rimasto indietro cancella per sempre ciò che un altro dispositivo aveva ripristinato
- Gravità: S1
- Tipo: logica / analisi non evidenziata
- Prova: eseguita. Test temporaneo `SyncPurgeAfterRestoreTest` (`SyncEngineFixture`, due dispositivi): il PC mette il progetto nel Cestino, 20 giorni dopo il telefono lo ripristina e lo rinomina, al giorno 31 il PC lancia `trash.purgeExpired()` e poi sincronizza. Esito: «expected:<Tesi ripristinata> but was:<null>». Percorso del ragionamento: `purgeExpired` gira all'avvio (`AppViewModel.kt:72`) prima che la sync abbia scaricato qualcosa. Lavora sul `deleted_at` locale, ormai superato. Il marcatore che produce vince sempre: `SyncMerger.accept`, `applyPurges`.
- Dove:
  - `shared/database/.../trash/Trash.kt:80-86` (`purgeExpired`) e `:92-101` (`purgeRow`, registra i marcatori);
  - `shared/app/.../settings/AppViewModel.kt:72`;
  - `shared/database/.../sync/SyncMerger.kt:60-64` (`accept`: la riga ripristinata viene scartata) e `:67-74` (`applyPurges`).
- Scenario:
  1. Il PC elimina il progetto P (cestino) e sincronizza.
  2. 20 giorni dopo il telefono lo ripristina e continua a usarlo. Il PC resta spento.
  3. Al giorno 31 il PC si apre: `purgeExpired` vede P nel cestino da oltre 30 giorni, lo elimina con le sue dipendenze e carica i marcatori.
  4. Il telefono riceve i marcatori e cancella P.
- Effetto: perdita definitiva su tutti i dispositivi di un elemento che l'utente aveva ripristinato e modificato, figli obbligatori compresi, senza conflitto né avviso.
- Perché non è già coperto: `TrashTest` e `SyncEngineDevicesTest.aRowDeletedForGoodDisappearsEverywhereAndNeverComesBack` provano un solo dispositivo o una cancellazione manuale. L'ADR 0014 accetta che "l'eliminazione definitiva vince" per un ripristino "in contemporanea" e per una scelta esplicita. Non parla dell'eliminazione automatica decisa su dati locali vecchi.
- Correzione proposta: lanciare `purgeExpired` solo dopo una passata di sync riuscita in questa sessione (o subito se non c'è un account). In più, rileggere `deleted_at` dopo il download. I dati esistenti sono compatibili. Test: il test temporaneo descritto in «Prova» (`SyncPurgeAfterRestoreTest`).
- Fonte della richiesta: ADR 0014, "Conservazione" e "Conseguenze".

### E-A1-3: una modifica caricata mentre l'altro dispositivo scaricava va persa senza conflitto
- Gravità: S2
- Tipo: concorrenza / dati
- Prova: eseguita. Test temporaneo `SyncLostEditRaceTest` (`SyncTestDevice` e `FakeCloud` con un aggancio nel `pull`): il telefono rinomina, fra il suo download e il suo upload il PC elimina e sincronizza. Esito: «rename lost: names=[Tesi, Tesi], conflicts=[]». Percorso del ragionamento:
  - `push` sovrascrive il documento senza precondizioni.
  - Chi riceve una copia più vecchia senza nulla in coda la tratta come "copia tardiva" e reinvia la propria riga intera. Non salva la remota tra i conflitti.
  - Il merge per campo si attiva solo con modifiche in coda (`pending`).
- Dove: `shared/sync/.../remote/FirestoreCloudStore.kt:32-63` (`push`, nessun `currentDocument`); `shared/database/.../sync/SyncMerger.kt:87-92` (`merge`) e `:140-144` (`keepLocal`, ramo `else`).
- Scenario:
  1. Il telefono rinomina P alle 10:00, con la modifica in coda.
  2. Il telefono avvia la passata e scarica: nessuna novità.
  3. Durante la passata il PC elimina P (10:01) e carica.
  4. Il telefono carica il rinomino e sovrascrive il documento del PC.
  5. Il PC scarica la copia del telefono: è più vecchia e lui non ha nulla in coda, quindi ricarica la sua (nome vecchio).
  6. Il telefono prende quella del PC.
- Effetto: il rinomino sparisce su tutti i dispositivi e non compare in "Versioni messe da parte". La finestra è la durata di una passata, cioè secondi; con i segnali realtime le passate dei due dispositivi si sovrappongono più spesso.
- Perché non è già coperto: `SyncEngineTest.anOlderCopyWrittenLateToTheCloudIsRepaired` copre solo una copia identica alla base. `SyncFieldMergeTest` copre solo le modifiche entrambe in coda.
- Correzione proposta: nel ramo `else` di `keepLocal`, se la copia remota viene da un altro dispositivo e differisce da `sync_base`, salvarla come conflitto `REMOTE` (è il minimo per non perdere nulla). Meglio ancora: precondizione `updateTime` sul commit, con un nuovo download quando fallisce. Il formato nel cloud non cambia. Test: il test temporaneo descritto in «Prova» (`SyncLostEditRaceTest`).

### E-A1-4: una passata completa non riprende da dove si è fermata e costa letture pari a tutto lo storico del cloud
- Gravità: S2
- Tipo: analisi non evidenziata
- Prova: il meccanismo è provato dalla lettura del codice; la dimensione reale del cloud no, va misurata.
- Dove:
  - `shared/sync/.../engine/SyncEngine.kt:49` (`full` vale per primo accesso, cambio di schema, ripristino, impostazioni condivise);
  - `:53` (download da cursore null);
  - `:153-159` (tutte le pagine in memoria prima di unire);
  - `:58-65` (il cursore si salva solo alla fine);
  - `:182` (`MAX_PAGES = 200`, cioè 60.000 documenti);
  - `shared/database/.../sync/SyncRows.kt:98-116` (`enqueueAll` confronta solo con `seen`).
- Scenario:
  - Ogni aggiornamento con migrazione (il database è a 65) fa rileggere tutti i documenti su ogni dispositivo. I tombstone e i marcatori restano nel cloud per sempre (ADR 0014).
  - Se i documenti superano la quota di letture rimasta nel giorno, la passata prende 429 a metà. Non si salva niente e il giorno dopo riparte da zero: non finisce mai.
  - Oltre 60.000 documenti: le righe locali oltre il cursore vengono riaccodate e ricaricate in blocco, consumando scritture (quota 20k al giorno).
- Effetto: la sync si blocca in modo permanente su quel dispositivo e per tutti i dispositivi la quota del giorno si esaurisce.
- Perché non è già coperto: l'ADR 0007 ("Quote Spark") e l'ADR 0053 ("dentro il piano Spark") non stimano il costo in funzione dello storico. Nessun test supera una pagina.
- Correzione proposta: download completo a tappe, con le pagine salvate in una tabella locale di appoggio, il cursore salvato a ogni pagina e un'unione finale. Dopo un cambio di schema, scaricare solo i documenti con `schema` maggiore di quello precedente. Prima di tutto contare i documenti dell'account.

### E-A1-5: l'id di una ripetizione eliminata per sempre viene riusato, e la nuova volta non si sincronizza mai
- Gravità: S3
- Tipo: bug
- Prova: lettura del codice. I marcatori hanno id `"<tabella>/<id>"` (`Purger.kt:104`, e `TaskLinkSync.kt:88` lo usa bene). `isFree` invece cerca l'id nudo, quindi non trova mai il marcatore.
- Dove: `shared/feature/tasks/.../data/OccurrenceIds.kt:29-31` (`isFree`); `shared/database/.../sync/SyncMerger.kt:61` (`accept` scarta le righe con marcatore).
- Scenario: la volta del giorno D di una serie viene eliminata e il Cestino svuotato. Poi `TaskRecurrences.createOccurrence(serie, D)` la ricrea con lo stesso id derivato (indice 0).
- Effetto: gli altri dispositivi la scartano perché marcata. Ognuno può generarne una propria copia con lo stesso id, che non si allinea mai: un completamento fatto sul telefono non arriva al PC.
- Perché non è già coperto: nessun test di `feature/tasks` tocca `purged_row`.
- Correzione proposta: `purgedRowQueries.exists("task/$id")`. È compatibile con i dati esistenti. Test: svuotare il Cestino, ricreare D, controllare che l'id sia diverso.

### E-A1-6: se il merge urta un vincolo, la modifica locale esce dalla coda senza essere stata inviata
- Gravità: S3
- Tipo: dati
- Prova: lettura del codice. `deleteForEntity` viene prima di `write`. Se `write` fallisce per un vincolo, la riga locale resta com'era ma la sua voce in coda è già cancellata.
- Dove: `shared/database/.../sync/SyncMerger.kt:111-112` (`mergeFields`) e `:122-123` (`takeRemote`).
- Scenario: una modifica locale è in coda. Arriva una remota più recente della stessa riga che viola un vincolo UNIQUE (per esempio la revisione della stessa settimana).
- Effetto: il dispositivo mostra la propria versione, il cloud ne ha un'altra e niente le riallinea.
- Perché non è già coperto: nessun test con vincolo UNIQUE e modifica in coda.
- Correzione proposta: cancellare la coda solo dopo un `write` riuscito, oppure riaccodare la riga locale quando fallisce.

### E-A1-7: una riga figlia arrivata prima del padre viene tolta dal dispositivo e non torna più
- Gravità: S3
- Tipo: concorrenza / dati
- Prova: lettura del codice.
  - L'upload procede a blocchi di 200, un commit per blocco (`SyncUpload.kt:15-33`), quindi un altro dispositivo può scaricare tra un blocco e l'altro.
  - `removeOrphans` toglie la riga figlia, il cursore la supera e la riga non viene più riletta.
- Dove: `shared/database/.../sync/SyncConflictWriter.kt:39-57` (`removeOrphans`, `setAside`); `shared/sync/.../engine/SyncEngine.kt:58-61`.
- Scenario: il telefono fa la prima sync con 3000 righe (15 blocchi). Il PC, appena collegato, scarica dopo il blocco 3, che contiene voci di checklist il cui padre sta nel blocco 9.
- Effetto: sul PC quelle voci mancano per sempre. Sono recuperabili solo a una a una da "Versioni messe da parte".
- Perché non è già coperto: `SyncEngineDevicesTest.aChildWithoutItsParentIsSetAside` prova la messa da parte, non il ritorno della riga quando arriva il padre.
- Correzione proposta: quando arriva una riga che è padre di righe messe da parte per `MISSING_PARENT`, riapplicarle. In alternativa, caricare in ordine di genitore (tabelle ordinate per chiavi esterne).

### E-A1-8: il primo accesso salva il cursore prima di accodare le righe locali, fuori da una transazione comune
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `startOver` e `saveCursor` stanno prima di `enqueueAll`, in istruzioni separate. Se l'app si chiude in mezzo, o se `enqueueAll` lancia un errore, la passata successiva non è più "completa": le righe create prima dell'accesso non vengono mai caricate. Il commento a riga 57 dice il contrario.
- Dove: `shared/sync/.../engine/SyncEngine.kt:57-65`.
- Scenario: primo accesso o cambio di account, con chiusura del processo tra il salvataggio del cursore e il commit della coda.
- Effetto: dati locali mai arrivati nel cloud, senza avviso.
- Perché non è già coperto: `theFirstSyncUploadsDataCreatedBeforeSignIn` non simula l'interruzione.
- Correzione proposta: un solo `database.transaction` per `startOver`, cursore, `enqueueAll` e `clearFullResync`, oppure `enqueueAll` prima del cursore.

### E-A1-9: una richiesta automatica arrivata dopo "Sincronizza ora" ne cancella il significato
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. Il canale `CONFLATED` tiene solo l'ultimo valore: un `request(false)` arrivato dopo `request(true)` lo sostituisce. Così `retryRejected()` non parte, la pausa per la quota resta e l'aggiornamento di Google non è forzato.
- Dove: `shared/sync/.../engine/SyncCoordinator.kt:39`, `:72-74`, `:122-131`.
- Scenario: l'utente tocca "Sincronizza ora" durante una passata. Entro 1 s il trigger della coda manda `request(false)`.
- Effetto: le modifiche messe da parte non vengono ritentate, senza alcun messaggio.
- Perché non è già coperto: nessun test del canale.
- Correzione proposta: unire con OR (un flag `@Volatile manualPending`), oppure usare un canale non conflated per le richieste manuali.

### E-A1-10: l'ADR 0007 descrive tempi e tabelle diversi dal codice
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice.
- Dove: `docs/adr/0007-sync.md` ("5 secondi dopo una modifica locale"; "attesa crescente da 1 a 30 minuti"; esclusa "tranne notification_entry"). Nel codice: `SyncTriggers.kt:17` (`CHANGE_DEBOUNCE_MS = 1_000`), la periodica ogni 10 minuti e il trigger della coda che ignorano il backoff (E-A1-1), `SyncTableRows.kt:19` (esclusa anche `automation_run`).
- Scenario: lettura del documento.
- Effetto: chi lavora sulla sync parte da tempi sbagliati.
- Perché non è già coperto: non c'è un test sulla documentazione.
- Correzione proposta: allineare l'ADR dopo la correzione di E-A1-1.

**Scenari che mancano nei test esistenti**

- Trigger e backoff del coordinatore: nessun test avvia `start()`.
- Download su più pagine e passata completa oltre `MAX_PAGES`, oppure con 429 a metà.
- Cancellazione automatica dal Cestino (`purgeExpired`) insieme alla sync.
- Una riga figlia che arriva prima del padre in un upload diviso su più blocchi.
- Vincolo UNIQUE durante il merge con una modifica in coda.
- `OccurrenceIds` dopo uno svuotamento del Cestino.
- Interruzione tra `saveCursor` ed `enqueueAll`.
- "Sincronizza ora" insieme a un trigger automatico.
- Ripristino di un backup dopo un reset del cloud.

### Area A2: Copia e importazione con Google Calendar

### E-A2-1: un dispositivo con collegamenti vecchi toglie la programmazione alle volte di una serie, o chiude la serie, dopo che la serie è stata cambiata dall'app su un altro dispositivo
- Gravità: S1
- Tipo: concorrenza
- Prova: eseguita in parte. Test temporaneo `StaleSeriesLinkReproTest` (`GoogleCopierFixture` e `MockEngine`, master cancellato): un dispositivo che non è il copiatore, con un vecchio segmento `series:`, riceve l'istanza cancellata e toglie giorno e ora alla volta. Esito: `planned_date` nullo. Percorso del ragionamento: In `TaskCopyDeletions.apply`, il ramo delle serie (`unplanOccurrence`) gira prima del controllo `copier` e su qualunque dispositivo. Usa i segmenti `series:` della `google_copy` locale, che possono essere vecchi. Resta da confermare che la sync incrementale con `singleEvents=true` restituisca come `cancelled` le istanze di una serie cancellata o accorciata (QA, sezione 4).
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/TaskCopyDeletions.kt:33-37` (`apply`: `unplanOccurrence` gira senza guardia) e `:40` (la guardia `copier` vale solo per il ramo delle attività singole).
  - `TaskCopyDeletions.kt:66-109` (`unplanOccurrence`) e `:111-122` (`seriesOf`).
  - Il commento della classe a `:18-21` dice "Only the copying device acts…": il ramo delle serie lo contraddice.
  - `RecurrenceCut.kt:13-36` (`wasCutBefore`: con un segmento vecchio senza `until` risulta sempre "tagliata").
  - Cancellazioni fatte dall'app stessa: `SeriesSegments.kt:137-160` (`retire` cancella il master, `end` mette UNTIL a ieri).
  - `GoogleDownload.kt:39` (chiamata).
  - `GoogleWriterGate.kt:57-65` (`acquire` aspetta solo `pendingCount()==0`, non che il dispositivo abbia scaricato le righe degli altri).
  - `CalendarSyncTriggers.kt:31-36` (il segnale realtime avvia subito il pass Calendar).
- Scenario: Firebase attivo, telefono A e PC B. Serie giornaliera r1 su calendario X, volte già create fino al 30/11.
  1. Su A l'utente cambia la categoria della serie e il calendario diventa Y.
  2. A carica le modifiche, prende la presa, e il copiatore cancella il master su X (`retire`, start ≥ oggi) oppure lo chiude a ieri (`end`, start < oggi). Poi crea il segmento su Y, pubblica i collegamenti e rilascia la presa.
  3. B prende la presa prima di aver scaricato da Firestore la modifica dell'attività e dei collegamenti. Il suo copiatore non vede differenze e non scrive nulla.
  4. B scarica X in modo incrementale e riceve le istanze cancellate. `seriesOf` trova il segmento vecchio (`until` vuoto). Il master risulta cancellato, oppure con UNTIL prima della data.
  5. Nel caso UNTIL, `cut=true`: B stacca dalla serie tutte le volte future (`setRecurrence(null)`, `planned=null`) e chiama `endSeries`. Nel caso cancellazione, B toglie giorno e ora a ogni volta futura già creata.
- Effetto: dopo una modifica legittima, le volte future della serie perdono giorno e ora, oppure la serie viene chiusa. Il dato passa a tutti i dispositivi tramite l'outbox. Il copiatore poi vede `day == null` e cancella anche le istanze nel calendario nuovo. È un cambiamento fatto dall'app scambiato per una cancellazione fatta dall'utente su Google.
- Perché non è già coperto: non c'è nessun test con `recurringEventId` sul ramo delle serie. `unplanOccurrence` e `wasCutBefore` non sono mai eseguiti dai test (grep in `desktopTest`). `anEventOfItsOwnGivesWayToTheSeriesWithoutUnplanningTheTask` prova solo il ramo dell'attività singola. L'ADR 0059 (riga 40) avverte proprio che "due dispositivi che leggono snapshot diversi… potrebbero entrambi agire". L'ADR 0057 (riga 58) chiede test con due dispositivi, che non esistono.
- Correzione proposta:
  - Applicare a `unplanOccurrence` la stessa guardia del ramo singolo: agisce solo il dispositivo che ha scritto l'ultima volta su quel calendario in questo pass. Oppure agisce solo se il segmento in `google_copy` ha lo stesso hash di quello che il dispositivo invierebbe adesso.
  - Prima di dedurre un taglio, confrontare l'UNTIL del master con il `until` del segmento salvato da chi ha scritto.
  - Più in generale, `acquire` dovrebbe chiedere anche che il dispositivo abbia completato un download Firestore dopo l'ultimo rilascio della presa.
  - Nessuna migrazione.
  - Test: due fixture con DB separati e un solo `CopyGoogle`, più il test temporaneo descritto in «Prova».

### E-A2-2: "Questa e le successive" ripetuto dopo un errore di rete e una nuova modifica lascia due serie nuove su Google
- Gravità: S1 (doppioni su Google). Serve però un errore 5xx o di rete esattamente tra le due chiamate.
- Tipo: bug
- Prova: eseguita. Test temporaneo `SplitRetriedAfterNewEditReproTest` (`GoogleSeriesSplitFixture`, taglio che fallisce con 500, poi una seconda modifica e un nuovo pass). Esito: la serie orfana «Nuovo» resta confermata su Google accanto alla nuova. Percorso del ragionamento: L'ID della nuova serie dipende da `updated_at` della riga in attesa. `takeBack` scatta solo sugli errori 4xx.
- Dove:
  - `GoogleSeriesSplit.kt:26-46` (`patch`: `created` cercato con `followingId()` attuale; `upsert` a `:42`, poi `trim`).
  - `GoogleSeriesSplit.kt:55-61` (`trim`: con 5xx o IOException rilancia senza `takeBack`).
  - `GoogleSeriesSplit.kt:71-72` (`followingId()` = id + "f" + `updated_at`).
- Scenario:
  1. Serie settimanale "Corso". Sull'occorrenza del 7/11 l'utente salva "questa e le successive" con titolo "Nuovo".
  2. Il pass crea la serie `…f<t1>`, ma la PATCH di taglio del master fallisce con 500 o per la rete. Il pass si ferma e la riga resta in attesa.
  3. Prima del nuovo tentativo l'utente corregge il titolo in "Nuovo 2": `updated_at=t2`.
  4. Il pass successivo cerca `…f<t2>`, non la trova, vede che l'istanza esiste ancora, crea `…f<t2>` e taglia il master.
  5. `…f<t1>` resta confermata e nessuno la toglie più.
- Effetto: dal 7/11 in poi ogni volta compare due volte su Google ("Nuovo" e "Nuovo 2") e due volte nella cache dell'app. Se ci sono invitati, ricevono due inviti.
- Perché non è già coperto: `GoogleSeriesSplitTest.aPassInterruptedHalfWayDoesNotMakeASecondSeries` riprova con lo stesso `updated_at`, mai dopo una seconda modifica.
- Correzione proposta: ricavare l'ID da qualcosa che non cambia finché il push non è finito, cioè id della riga + `google_id` dell'istanza, che resta tale fino al `markPushed`. In alternativa, prima di creare, cancellare le serie `…f*` lasciate da tentativi precedenti. Compatibile con i dati esistenti. Test: il test temporaneo descritto in «Prova».

### E-A2-3: nella sync distribuita la cancellazione di una copia da Google la legge il dispositivo eletto, non quello che scrive
- Gravità: S2
- Tipo: concorrenza
- Prova: lettura del codice.
- Dove:
  - `TaskCopyDeletions.kt:40` e `:53` (`presence.isCopier` = elezione per anzianità).
  - `GoogleCopier.kt:75-78` (`canWrite`: con `distributedWriter` scrive chiunque abbia la presa, senza elezione).
  - `CopyPresence.kt:53-61`.
- Scenario:
  1. A è eletto (il più vecchio pronto). B ha la presa e cambia il calendario della copia di un'attività da X a Y, perché è cambiata la categoria o la scelta del calendario. Il copiatore cancella su X, crea su Y e salva il collegamento.
  2. A, prima di scaricare da Firestore, fa un pass: ha ancora il collegamento su X e vede in incrementale `mr<id>` cancellato.
  3. `copier=true`, quindi `setPlannedDate(null)`.
  - Stesso effetto se B ha tolto la copia perché l'attività è stata annullata o eliminata: A scrive su un'attività che per B è già eliminata.
- Effetto: l'attività perde giorno e ora su tutti i dispositivi, e la copia sparisce anche da Y al pass successivo. La garanzia scritta nel commento ("its links are up to date") non vale in modalità distribuita.
- Perché non è già coperto: `deletingTheCopyOnGoogleTakesTheTaskOffThePlanOnce` usa un solo dispositivo. `onlyTheElectedDeviceCopiesButEveryDeviceAnnouncesItself` non riguarda la modalità distribuita.
- Correzione proposta: passare a `TaskCopyDeletions` lo stesso criterio di `canWrite`, cioè chi ha la presa in questo pass. Inoltre dedurre una cancellazione solo se, in questo stesso pass, il copiatore ha confermato il collegamento (hash uguale). Nessuna migrazione. Test con due fixture.

### E-A2-4: le copie che Google rifiuta (400/403) non vengono mai segnalate né registrate nel log
- Gravità: S2
- Tipo: errore silenzioso
- Prova: lettura del codice. `CalendarReport.copyRefused` non ha nessun lettore nel codice (grep su `apps` e `shared`). Anche `CalendarStatus.lastReport` della Calendar non viene letto da nessuna interfaccia.
- Dove:
  - `CopyReconciler.kt:51-57` (`tryOn`: conta e basta, nessun `logger`).
  - `GoogleCalendarSync.kt:48`.
  - `CalendarCoordinator.kt:147`.
  - `CalendarReport.kt` (il KDoc dice "for the settings page").
- Scenario: un'etichetta di progetto (`eventLabelId`) non valida per il calendario di destinazione, oppure il calendario diventato in sola lettura tra la lista e la scrittura. Google risponde 400 o 403 a ogni pass.
- Effetto: l'evento non arriva mai su Google e l'utente non lo sa. Il tentativo si ripete ogni 10 minuti (`CalendarSyncTriggers.kt:57-61`) con chiamate sprecate. Succede su tutti i dispositivi che scrivono.
- Perché non è già coperto: nessun test controlla `copyRefused`. Nella card Calendar non c'è un "hint" come quello di Tasks (`TasksAccountCard.kt:115`).
- Correzione proposta: registrare nel log l'ID e lo stato. Mostrare in Impostazioni > Google Calendar "N eventi non accettati da Google", con il motivo. Valutare un rinvio progressivo per le copie rifiutate.

### E-A2-5: una copia spostata su Google in un altro calendario viene trattata come cancellata, oppure resta orfana
- Gravità: S3
- Tipo: analisi non evidenziata
- Prova: lettura del codice. Uno spostamento appare come `cancelled` nel calendario di origine.
- Dove:
  - `TaskCopyDeletions.kt:38-60` (attività: diventa una cancellazione).
  - `GoogleCopier.kt:94-125` e `CopyReconciler.kt:22-24` (eventi interni: l'hash è uguale, quindi nessuna azione).
  - `EventMapping.kt:63` (gli ID `mr…` sono nascosti dall'importazione).
- Scenario:
  - Su Google l'utente sposta la copia di un'attività da "Personale" a "Lavoro": l'app toglie giorno e ora all'attività, e l'evento in "Lavoro" resta per sempre, invisibile all'app e mai aggiornato.
  - Per un evento interno spostato su Google l'app crede che la copia sia ancora nella destinazione e non la ricrea. Alla modifica successiva fa POST nella destinazione, riceve 409 per la lapide e la PUT la riporta in vita: possibile doppione (sezione 4).
- Effetto: incoerenza tra app e Google, e un evento orfano su Google.
- Perché non è già coperto: l'ADR 0057 (righe 29-36) parla solo di cancellazioni, non di spostamenti. Non ci sono test.
- Correzione proposta: prima di togliere la programmazione, fare `api.event` sull'ID `mr…` (sempre lo stesso) negli altri calendari scrivibili. Se l'evento è vivo altrove, aggiornare `calendar_id` del collegamento, oppure chiedere all'utente. Decisione di prodotto per Matteo.

### E-A2-6: le cancellazioni fatte su Google non vengono lette quando il download è completo (token scaduto o finestra spostata)
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `taskCopies?.apply` si chiama solo nel ramo incrementale.
- Dove: `GoogleDownload.kt:36-52` (`run`: chiamata a `:39`; il ramo completo da `:45` la salta).
- Scenario: l'utente cancella su Google la copia di un'attività. Il pass successivo è completo: 410 dopo settimane offline, oppure ogni circa 100 giorni per lo spostamento della finestra (`WINDOW_AHEAD - WINDOW_MARGIN`).
- Effetto: l'attività resta programmata nell'app e l'evento manca su Google. Il collegamento ha lo stesso hash, quindi la copia non viene mai ricreata: divergenza permanente fino alla modifica successiva.
- Perché non è già coperto: nessun test con `expireTokens` sul copiatore.
- Correzione proposta: nel ramo completo passare a `apply` solo gli elementi `cancelled` con `updated` successivo all'ultimo pass riuscito. In alternativa, dopo un download completo, verificare i collegamenti vivi del calendario con un `api.event` per ID mancante. Test con `FakeGoogle.expireTokens`.

### E-A2-7: un'istanza cancellata dall'app stessa toglie poi giorno e ora alla sua volta
- Gravità: S3
- Tipo: bug
- Prova: lettura del codice.
- Dove:
  - `SeriesInstances.kt:58-62` (`look` è null se `looks.of` restituisce null per le regole di copia, oppure se la volta è `removed`) e `:83-90` (salva il segno `SERIES_MARK` e poi cancella l'istanza).
  - Poi `TaskCopyDeletions.kt:66-107`, che ignora il segno (il segno protegge solo il ramo a `:47`).
- Scenario:
  1. Regola di copia "non copiare la categoria Privato". L'utente cambia solo su una volta della serie la categoria in Privato.
  2. Il copiatore cancella l'istanza.
  3. Al download incrementale `unplanOccurrence` trova la serie viva e il master senza UNTIL, e toglie giorno e ora a quella volta.
  - Per una volta annullata o archiviata (`removed`) cancella lo storico del giorno e crea scritture inutili nell'outbox.
- Effetto: la volta sparisce dal piano dell'app solo perché non doveva andare su Google.
- Perché non è già coperto: `aSkippedTimeIsRemovedFromTheSeries` controlla solo la DELETE, non il download che segue.
- Correzione proposta: in `unplanOccurrence` saltare le volte il cui collegamento `task:` ha un hash `SERIES_MARK` con `look` nullo, cioè rimosse dall'app.

### E-A2-8: le PATCH sulle istanze delle serie che falliscono con 404 sono considerate riuscite; dopo un cambio di fuso gli ID delle istanze non corrispondono più
- Gravità: S3
- Tipo: errore silenzioso
- Prova: lettura del codice. Il formato degli ID delle istanze lo decide Google (sezione 4).
- Dove:
  - `SeriesInstances.kt:100` (il risultato null di `api.patch` viene ignorato, poi `links.save` a `:83` e `copied+1`).
  - `SeriesEvents.kt:69-72` (`instanceId` calcolato con `zones.current()`).
  - `SeriesSegments.kt:24` (l'hash del segmento non contiene il fuso, quindi il master non viene reinviato).
  - `TaskCopyPass.kt:25`.
- Scenario: serie alle 9:00 creata a Roma. L'utente va a Londra, o cambia il fuso di Windows, e spunta una volta come fatta. L'ID calcolato `…_20261120T090000Z` non esiste (quello vero è `…T080000Z`), la PATCH risponde 404, l'app salva l'hash e non riprova più.
- Effetto: spunte, spostamenti e modifiche delle singole volte si perdono senza avviso.
- Perché non è già coperto: `CopyGoogle` risponde 200 a qualunque istanza di un master esistente (`CopyGoogle.kt:49`, `:72-79`), quindi il 404 non si vede mai nei test.
- Correzione proposta: con PATCH null non salvare l'hash e contare un rifiuto. Mettere il fuso nell'hash del segmento, oppure ricavare `instanceId` dal `timeZone` del master. Collegare con A5.

### E-A2-9: mancano i test chiesti dall'ADR 0057, e l'ADR 0052 dice il contrario del codice
- Gravità: S4
- Tipo: test debole / documentazione
- Prova: lettura del codice (grep `recurringEventId`, `unplan`, `wasCutBefore` in `shared/sync/src/desktopTest`: nessun uso nei test del copiatore).
- Dove:
  - `docs/adr/0057-programmazione-attivita-calendar-tasks.md:58` (chiede test per la cancellazione di una singola volta, per "questa e le successive", per la stessa notifica ripetuta e per due dispositivi).
  - `docs/adr/0052-serie-di-attivita-in-google-calendar.md:20` ("Cancellando in Google un evento di una serie l'attività non perde giorno e ora") contraddice `TaskCopyDeletions.kt:66-109` e l'ADR 0057 (righe 33-34). Lo 0057 (riga 50) chiede di aggiornare lo 0052, cosa non fatta.
- Scenari mancanti:
  - `deletions.apply` con un'istanza cancellata, ripetuto due volte.
  - Taglio con UNTIL.
  - Due `GoogleCopier` o `GoogleCalendarSync` con DB separati su un solo fake.
  - Download completo con cancellazioni.
  - Copie rifiutate.
  - Spostamento su Google.
  - Seconda modifica tra due tentativi di split.
  - Il fake `CopyGoogle` non supporta GET (risponde 400) né i 404 sulle istanze.
- Correzione proposta: aggiungere i test elencati. Aggiungere a `CopyGoogle` GET e una modalità che risponde 404 sulle istanze sconosciute. Aggiornare l'ADR 0052, riga 20, con un rimando allo 0057.
- Fonte della richiesta: ADR 0057, righe 50 e 58.

### Area A3: Google Tasks

### E-A3-1: un passaggio di Tasks interrotto rilascia il turno di scrittura senza pubblicare i collegamenti, e un altro dispositivo rimanda gli stessi task su Google
- Gravità: S1
- Tipo: concorrenza
- Prova: lettura del codice (percorso del ragionamento qui sotto)
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksCoordinator.kt:131-164` (`runPass`): `releaseClaim` diventa false solo se fallisce la pubblicazione. Se `sync.run` lancia un'eccezione, il `finally` chiama comunque `finish(claim, true)`.
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/GoogleWriterExecution.kt:18-38`: `publishAfterGoogle()` parte solo dopo un `operation` riuscito.
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/GoogleWriterGate.kt:57-65` (`acquire`, controllo della coda a `:60`): controlla solo la coda del dispositivo che chiede il turno (`rows.pendingCount()`), non quella degli altri.
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskInsertMarker.kt:22-31`: il segnale di invio in corso sta solo in memoria locale (chiave non in `TasksSettings.sharedKeys`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksUpload.kt:36-69` (`run`) e `TasksUpload.kt:71-77` (`alreadyExistsRemotely`): un task senza scadenza non ha chiave d'identità, quindi viene rimandato.
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksImport.kt:20-47` (`receive`) e `TasksImport.kt:149-159` (`twinOf`): il task orfano senza scadenza diventa una nuova attività locale.
- Scenario: Firebase configurato, quindi più dispositivi possono scrivere su Google, uno alla volta. Telefono A e PC B, tre attività nuove senza scadenza (T1, T2, T3).
  1. A ha il turno. Invia T1 e T2 (collegamenti salvati solo in locale, ancora da pubblicare), poi la rete cade durante l'invio di T3: errore, la richiesta di rilascio fallisce e il turno scade dopo 2 minuti.
  2. B, online, prende il turno. Su B T1, T2 e T3 non hanno collegamento. L'importazione vede su Google i tre task creati da A, senza collegamento e senza scadenza: nessun gemello, quindi li accetta come nuove attività locali (conferma spenta di default). Poi l'invio rimanda T1, T2 e T3.
  3. Quando A torna online pubblica i suoi collegamenti, che per lo stesso id di attività si scontrano con quelli di B.
- Effetto: doppioni su Google Tasks (due copie per attività) e attività locali doppie su tutti i dispositivi. Dopo la fusione dei collegamenti restano task Google orfani o due attività locali sullo stesso task Google.
- Perché non è già coperto: `GoogleTasksInterruptedInsertTest` prova il segnale di invio su un solo dispositivo. `GoogleWriterLeaseRaceTest` e `GoogleWriterGateRenewalTest` provano il turno, non la pubblicazione dopo un errore. Per Calendar il rischio non esiste perché gli id degli eventi sono derivati (`NewEventIds`); per Tasks gli id li sceglie Google.
- Correzione proposta:
  1. In `runPass`, se il turno era distribuito, pubblicare comunque la coda (best effort) prima di rilasciarlo. Se la pubblicazione non riesce, non rilasciare e lasciar scadere il turno.
  2. Su B, prima di inviare, collegare un task Google senza collegamento a un'attività locale aperta e senza collegamento quando titolo, note e scadenza coincidono esattamente (era il vecchio `twinOf`), anche senza scadenza. Va confrontato con la scelta dell'ADR 0059, citata dal commento del test: «senza scadenza il solo titolo non fa un gemello».

  Compatibile con i dati esistenti. Test: due fixture sullo stesso `FakeGoogleTasks`, eccezione simulata sul terzo inserimento in A, passaggio in B: Google deve avere 3 task, non 5.

### E-A3-2: il gemello di un task Google non controlla più il genitore, e il passaggio dopo cancella il task dell'utente su Google
- Gravità: S1
- Tipo: bug
- Prova: eseguita. Test temporaneo `GoogleTasksSubtaskTwinReproTest` (`GoogleTasksFixture`): un task Google dell'utente con lo stesso titolo e giorno di una sottoattività locale viene collegato e al passaggio dopo cancellato da Google. Percorso del ragionamento: Il controllo sul genitore è stato tolto nel commit a2810434 ma il commento della funzione lo descrive ancora («A subtask matches only under the linked twin of Google's parent»).
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksImport.kt:144-159` (`twinOf`, usa solo titolo e scadenza).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskLinkSync.kt:27` (`run`: `!followsParent(task) -> if (parentIsKnown(task)) deleteOnGoogle(...)`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskLinkSync.kt:75-80` (`followsParent`) e `TaskLinkSync.kt:60-66` (`deleteOnGoogle`).
- Scenario:
  1. Nell'app: attività «Spesa» programmata per un giorno futuro, quindi su Calendar con la sua copia. Sotto di lei la sottoattività aperta «Latte» con scadenza 2026-12-20.
  2. Su Google Tasks, in «Le mie attività», l'utente ha un task «Latte» con scadenza 2026-12-20 e delle note.
  3. Passaggio 1: `twinOf` collega la sottoattività al task Google.
  4. Passaggio 2: `followsParent` è falso (il genitore è su Calendar) e `parentIsKnown` è vero, quindi `api.delete` cancella il task Google.
- Effetto: il task dell'utente su Google sparisce per sempre, con le sue note (la chiave d'identità ignora le note) e la sua lista. Nel caso opposto (attività locale principale contro sottoattività Google) resta un collegamento con la struttura sbagliata.
- Perché non è già coperto: `GoogleTasksImportTest.aSubtaskElsewhereIsNotTakenForTheSameTask` (righe 93-106) usa task senza scadenza. Lì `taskIdentityKey` restituisce null, quindi il test passa per il motivo sbagliato e non prova il controllo sul genitore (test debole).
- Correzione proposta: ripristinare in `twinOf` le condizioni sul genitore, cioè `task.parent_id?.let { store.link(it)?.google_id } == remote.parentId` e lo stesso livello da entrambe le parti. Nessuna migrazione. Aggiungere al test esistente una scadenza; il test temporaneo descritto in «Prova».

### E-A3-3: un'attività tornata su Tasks e poi completata viene cancellata da Google Tasks; dopo la PR #376 l'evento tolto ricompare
- Gravità: S2
- Tipo: contrasto con richiesta o ADR
- Prova: eseguita. Test temporaneo `GoogleTasksCompletedAfterReturnReproTest` (`GoogleTasksFixture`, codice dopo la #376): l'attività tornata su Tasks e completata su Google viene cancellata da Google Tasks.
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskPlacement.kt:18-27` (`isOnCalendar`: `task.isClosed() || day >= today`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskLinkSync.kt:26` (`run` → `deleteOnGoogle`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/TaskCopies.kt:25-30, 54-55` (`source`, `isDuplicateOfDeadline`: falso appena lo stato è COMPLETED).
  - `shared/database/src/commonMain/sqldelight/it/matteopinna/myroutines/database/GoogleCopy.sq:79-89` (`selectTaskCopyCandidates`: l'attività con giorno resta candidata).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleCalendarApi.kt:109-122` (`upsert` riporta in vita l'evento cancellato).
- Scenario:
  1. Attività «Bolletta», giorno programmato 30/11, scadenza 30/11, senza ora, non fatta.
  2. Dal 1/12 è su Tasks. Con la #376 l'evento di giornata intera viene tolto (copia segnata come cancellata).
  3. Il 2/12 l'utente la completa in Google Tasks. Il passaggio Tasks la segna completata in locale.
  4. Il passaggio Calendar ricrea la copia, perché ora `source()` non è più null, e su Google torna l'evento del 30/11.
  5. Il passaggio Tasks dopo trova `isOnCalendar` vero (chiusa e con copia) e cancella il task da Google Tasks.

  Senza la #376 succede lo stesso con gli eventi con ora rimasti come storico. È provato dall'assenza di un test e dal ramo `isClosed()`.
- Effetto: il task completato sparisce dai completati di Google Tasks, e su Calendar ricompare l'evento che la #376 aveva tolto. Ci sono chiamate in più su entrambe le API.
- Perché non è già coperto: `GoogleCopierDueWholeDayTest` prova solo stati fissi. `GoogleTasksUploadTest.aTaskNotDoneOnItsDayComesBack...` completa l'attività prima che venga inviata. ADR 0057: «le attività in Tasks vengono completate come normali task».
- Correzione proposta:
  - In `isOnCalendar`, considerare il ramo `isClosed()` solo se il task non è già collegato su Tasks con il giorno passato (cioè `day >= today` oppure nessun collegamento).
  - In `isDuplicateOfDeadline`, non far rinascere una copia tolta quando un'attività con scadenza uguale al giorno viene completata dopo (per esempio: copia già cancellata e giorno passato, quindi resta null).

  Test: il test temporaneo descritto in «Prova».
- Fonte della richiesta: ADR 0057 («Il completamento aggiunge la spunta al titolo della copia Calendar; le attività in Tasks vengono completate come normali task»; eccezione del 2026-12-18).

### E-A3-4: una lista cancellata su Google lascia collegamenti e associazioni a vuoto per sempre
- Gravità: S2
- Tipo: errore silenzioso
- Prova: lettura del codice
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTaskStore.kt:56-69` (`replaceLists`: toglie la lista dalla cache, lascia associazioni e collegamenti).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTasksSync.kt:37-48` (`run`: i collegamenti si elaborano solo se `list_id in changes`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksUpload.kt:50` (collegamento vivo, quindi nessun reinvio).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/ProjectLists.kt:15, 23` (il progetto risulta ancora associato, quindi la lista non viene ricreata).
- Scenario: progetto «Casa» con la sua lista su Google e 5 attività aperte collegate. L'utente cancella la lista «Casa» in Google Tasks, e Google cancella anche i task. Nell'app le 5 attività restano aperte, con un collegamento a una lista che non esiste: nessun passaggio le guarda più, non tornano su Google e non vanno nel Cestino. `ProjectLists` non ricrea la lista, quindi le attività nuove del progetto finiscono nella lista predefinita. Lo stesso succede ripristinando un backup fatto con un altro account Google: `google_task_link` è nel backup, `google_task_list` no.
- Effetto: attività sparite da Google senza nessun avviso, su tutti i dispositivi (i collegamenti sono sincronizzati). Diverge dall'ADR 0056 («Ogni progetto con attività aperte ha una lista»).
- Perché non è già coperto: nessun test in `sync/src/desktopTest/.../tasks` cancella una lista. `GoogleTasksImportTest.aListSwitchedOffStaysOff...` prova solo una lista disattivata.
- Correzione proposta: dopo `replaceLists`, per ogni collegamento vivo con `list_id` assente dall'account:
  - togliere il collegamento (l'attività verrà reinviata), oppure
  - trattarla come «cancellata su Google» (Cestino, come `trashHere`). Questa scelta spetta a Matteo.

  Togliere `projectId` e `categoryId` dalle associazioni di liste scomparse. Nessuna migrazione. Test: lista cancellata nel fake (`lists()` senza di lei) e verifica del comportamento scelto.

### E-A3-5: dopo il ripristino di un backup, Tasks non riscarica nulla e app e Google restano diversi
- Gravità: S2
- Tipo: dati
- Prova: lettura del codice
- Dove:
  - `shared/database/src/commonMain/kotlin/it/matteopinna/myroutines/database/backup/BackupService.kt:42-56` (`restore`).
  - `shared/database/src/commonMain/kotlin/it/matteopinna/myroutines/database/backup/SqliteTables.kt:61-65` (`replaceAll`) e `SqliteTables.kt:127-142` (`LOCAL_ONLY_TABLES`, che include `google_task_list` e quindi conserva `updated_min`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTasksSync.kt:38, 60-61`.
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskLinkSync.kt:35-36` (`merge`: con `remote` null, google = base).
- Scenario:
  1. Backup del 1/12 con il task T aperto e collegato.
  2. Il 3/12 T viene completato su Google; il passaggio lo completa anche in locale.
  3. Il 5/12 si ripristina il backup del 1/12: T torna aperto, la base del collegamento è «aperto», ma `updated_min` resta al 5/12.
  4. Il passaggio non riceve T, che non è cambiato dopo il 5/12. App e base coincidono, quindi non fa nulla.
  5. Se poi l'utente rinomina T nell'app, la patch manda anche `status: needsAction` e riapre T su Google.
- Effetto: lo stato diverge senza avviso. Un completamento fatto su Google si perde e il task viene riaperto su Google. Lo stesso vale per i task creati su Google dopo la data del backup: non vengono più importati finché non cambiano.
- Perché non è già coperto: nessun test unisce ripristino e Tasks (`BackupDomainRestoreTest` riguarda solo il database). `KEY_FULL_RESYNC` vale per Firebase, non per Tasks.
- Correzione proposta: nella stessa transazione del ripristino (la tabella è locale ma sta nello stesso database), `UPDATE google_task_list SET updated_min = NULL` e svuotamento di `google_task_pending`. Il primo passaggio scarica tutto, e la fusione per campo fa vincere Google (più recente). Nessuna migrazione. Test: fixture Tasks, ripristino simulato, verifica di COMPLETED.

### E-A3-6: il punto di partenza dei download viene dall'orologio del dispositivo con soli 5 minuti di margine
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice
- Dove: `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTasksSync.kt:8` (`MARGIN_MS`) e `GoogleTasksSync.kt:26, 60-61` (`run`).
- Scenario: il PC ha l'orologio avanti di 10 minuti. Il passaggio parte alle 12:10 locali (12:00 reali) e salva `updatedMin = 12:05`. Un completamento fatto su Google alle 12:02 reali non verrà mai scaricato.
- Effetto: modifiche di Google perse senza avviso. Se poi l'app cambia l'attività, la patch rimette lo stato dell'app (vedi E-A3-5).
- Perché non è già coperto: i test usano un solo orologio (`TestClock`) per fake e app.
- Correzione proposta: usare come `updatedMin` il massimo `updated` ricevuto da Google meno il margine, oppure l'header `Date` della risposta. Nessuna migrazione.

### E-A3-7: un task completato su Tasks ma eliminato in locale viene cancellato su Google; ripristinato dal Cestino torna aperto
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice
- Dove: `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TaskLinkSync.kt:26, 60-66` (`deleteOnGoogle` + `removeLink`) e `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksUpload.kt:50-62`.
- Scenario: l'attività va nel Cestino sul telefono. Prima del passaggio l'utente la completa su Google. Il passaggio cancella il task Google e toglie il collegamento. Ripristinata dal Cestino, l'attività è aperta e viene inviata come task nuovo e aperto.
- Effetto: il completamento fatto su Google si perde. Si può recuperare a mano.
- Perché non è già coperto: `GoogleTasksUploadRemovalTest.deletingHereDeletesThere...` non considera un completamento concorrente. Che la cancellazione vinca è voluto (ADR 0057), la perdita del completamento al ripristino non è descritta.
- Correzione proposta: in `deleteOnGoogle`, se `remote?.fields?.completed == true` e la base era aperta, salvare il completamento nell'attività nel Cestino prima di cancellare. Oppure documentarlo come scelta.

### E-A3-8: il blocco dei doppioni all'invio guarda solo i task Google cambiati in quel passaggio
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice
- Dove: `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksUpload.kt:51, 71-77` (`alreadyExistsRemotely` su `remoteTasks`), `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTasksSync.kt:58`, `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksImport.kt:56-94` (`flagLinkedDuplicates`).
- Scenario: l'attività A «Bolletta 20/12» è collegata. L'utente crea B con lo stesso titolo e la stessa scadenza (voluto). Se nel passaggio il task Google di A è cambiato, B non parte. Al passaggio dopo parte, e quello successivo lo segnala come doppione da cancellare.
- Effetto: comportamento non deterministico, e un doppione legittimo viene proposto per la cancellazione.
- Perché non è già coperto: nessun test con due attività locali uguali.
- Correzione proposta: decidere una regola sola. Per esempio confrontare con tutti i collegamenti locali vivi (stessa chiave = non inviare e chiedere), non con i task cambiati nel passaggio.

### Area A4: Migrazioni del database, backup, esportazione, cestino

### E-A4-1: un file di backup che non è UTF-8 valido manda in crash l'app invece di essere rifiutato
- Gravità: S2
- Tipo: bug
- Prova: eseguita due volte. Test temporaneo `BackupEncodingReproTest` (`BackupServiceFixture`, 2 casi): `java.nio.charset.MalformedInputException` non intercettata. Prima ancora, con le classi compilate: un piccolo `Repro.java` fuori dal repository, lanciato con `java` (JDK 25) usando le classi già compilate `shared/database/build/classes/kotlin/desktop/main` (compilate il 18-12 11:50; il sorgente non cambia dal 06-12), più kotlin-stdlib 2.4.21 e kotlinx-serialization 1.13.0. Ho chiamato `BackupCodec.INSTANCE.decode(...)` su tre file: un JSON salvato in UTF-16, un JSON in Latin-1 con "è" e i byte di un PNG. Esito per tutti e tre: `THROWN: java.nio.charset.MalformedInputException ... isIAE=false`. Ho anche controllato il bytecode della stdlib: `decodeToString(throwOnInvalidSequence = true)` usa `CharsetDecoder` con `REPORT`, che lancia `CharacterCodingException`. Questa è una `IOException`, non una `IllegalArgumentException`.
- Dove: `shared/database/src/commonMain/kotlin/it/matteopinna/myroutines/database/backup/BackupCodec.kt:39-44` (`decode`: cattura solo `SerializationException` e `IllegalArgumentException`); `BackupService.kt:78-80` (`inspectNow`: `decode` sta fuori dal `try` della riga 87); `shared/app/src/commonMain/kotlin/it/matteopinna/myroutines/app/settings/backup/BackupViewModel.kt:94, 99, 168, 170-171` (`chooseFile`, il ripristino da Drive, `restoreFrom`, `inspect`) e `:177-185` (`work` ha `try/finally` senza `catch`, dentro `viewModelScope.launch`).
- Scenario: Impostazioni > Backup > Ripristina da file, e si sceglie un JSON salvato in UTF-16 o ANSI da un editor, una foto o un PDF. Oppure si sceglie un backup troncato in mezzo a un carattere accentato (titolo "Caffè"), o lo si scarica da Drive.
- Effetto: eccezione non gestita nella coroutine. Su Android l'app si chiude (`CrashLogging` registra l'errore e poi lo passa al gestore precedente); su Windows è un errore non gestito. Nessun dato perso. Il messaggio "file non valido / danneggiato" non compare mai.
- Perché non è già coperto: `BackupServiceTest.rejectsFilesThatAreNotIntactBackups` usa solo testi ASCII; il troncamento a metà file cade su un byte ASCII. Gli altri decodificatori (`ActivityExchange.kt:55`, `ConfigExchange.kt:27`) sono già protetti da `runCatching`.
- Correzione proposta: in `decode` catturare anche `CharacterCodingException` (oppure leggere senza `throw` e poi validare), restituendo `unreadable`. In più, un `catch` con messaggio in `BackupViewModel.work`. Nessun impatto su dati o sync. Test: il test temporaneo descritto in «Prova».

### E-A4-2: un database migrato e uno nuovo hanno schemi diversi (chiavi esterne `task.place_id` e `task.next_place_id`)
- Gravità: S3
- Tipo: dati
- Prova: eseguita due volte. Test temporaneo `MigrationParityReproTest` (database v1 in memoria con `JdbcSqliteDriver`, migrato fino alla 65 e confrontato con `Schema.create`). Esito: «table task differs, only in fresh: `next_place_id|place|id|NO ACTION`, `place_id|place|id|NO ACTION`». Prima ancora, con uno script: `python -I cmp.py`, fuori dal repository: crea lo schema nuovo dalle istruzioni DDL dei `.sq`, poi parte dalla v1 e applica `1.sqm`…`64.sqm`, e confronta `sqlite_master`, `table_xinfo`, `foreign_key_list` e `index_list`. Esito: `FKDIFF task`. Il database nuovo ha `place_id -> place` e `next_place_id -> place`; quello migrato no. Ci sono anche differenze nell'ordine delle colonne di `task`, `google_copy_device` e `task_dependency`, che sono innocue (vedi la sezione 2). Nessun'altra differenza in colonne, `DEFAULT`, NOT NULL, indici o vista.
- Dove: `shared/database/src/commonMain/sqldelight/migrations/31.sqm:28-29` (`ALTER TABLE task ADD COLUMN place_id TEXT;`, senza `REFERENCES`) contro `.../database/Task.sq:40-41` (`REFERENCES place(id)`). Il codice che dipende dalle chiavi esterne dichiarate:
  - `trash/Purger.kt` (`children`, `detach`, `release`);
  - `backup/SqliteRelations.kt:9-14` (`foreignKeyViolations`) e `:66-67` (`orphans`);
  - `sync/SyncConflictWriter.kt:39-56` (`removeOrphans`, che controlla tutto il database);
  - `BackupService.kt:50-52` (`restore`) e `rehearse`;
  - `SelectiveRestore.kt` e `RowRecovery` ("con i genitori che servono").
- Scenario: il telefono (database migrato dalla 31 o precedente) e il PC (installato da zero, database con la chiave esterna) hanno un'attività con `place_id = P` mentre la riga `place/P` manca. Succede per esempio con un luogo rifiutato in invio (`markRejected`), o con un backup del telefono che contiene l'attività e non il luogo.
  - Sul PC, dopo un download, `removeOrphans` toglie l'attività dalla tabella e la mette tra i conflitti `MISSING_PARENT`. Sul telefono resta.
  - Un backup del telefono con quel riferimento viene rifiutato sul PC ("INCONSISTENT: task -> place"), mentre sul telefono si ripristina.
- Effetto: dispositivi divergenti su una regola che l'ADR 0014 vuole uguale per tutti. Il caso è raro e recuperabile dai conflitti.
- Perché non è già coperto: `MigrationTest` e `RecentMigrationTest` confrontano solo i nomi delle colonne di alcune tabelle. `verifyMigrations = true` ma in `src/commonMain/sqldelight/databases` non c'è nessun `.db`, quindi non avviene alcun confronto. L'ADR 0014 dice di seguire "le chiavi esterne dichiarate" e non distingue tra database nuovi e migrati.
- Correzione proposta: scegliere una regola sola. (a) Migrazione `65.sqm` che ricostruisce `task` con le chiavi esterne. È pesante, è una tabella sincronizzata, e va prima ripulito ogni `place_id` orfano. (b) In alternativa togliere `REFERENCES place(id)` da `Task.sq` per allinearlo ai database migrati: non serve una migrazione per i dispositivi già migrati, ma i database installati da zero resterebbero con la chiave esterna e servirebbe comunque una ricostruzione. Test: il test temporaneo descritto in «Prova». Decide Matteo.

### E-A4-3: il ripristino completo sovrascrive `sync.reset_seen` e scollega l'account con un falso "dati del cloud cancellati"
- Gravità: S3
- Tipo: analisi non evidenziata
- Prova: eseguita. Test temporaneo `RestoreResetNoticeReproTest` (`BackupServiceFixture`): dopo il ripristino di un backup vecchio `sync.reset_seen` è quello del backup. Esito: «expected:<1700000000500> but was:<null>». Percorso del ragionamento: `BackupService.restore` (`BackupService.kt:42-56`) chiama `SqliteTables.replaceAll` (`SqliteTables.kt:61-65`), che svuota `app_setting` (non è tra le `LOCAL_ONLY_TABLES`) e reinserisce le righe del backup. `sync_state` invece resta, perché è locale. Alla sync successiva `full = fullResyncRequested()` (`SyncEngine.kt:48-52`) e il download riparte da zero, compreso il documento `cloud_reset`. In `stopIfReset` (`SyncEngine.kt:97-107`) vale `joined = true` e `seen` è quello del backup, cioè vecchio o nullo, quindi viene lanciata `WasReset`. A quel punto `SyncCoordinator.fail` (`SyncCoordinator.kt:177-183`) chiama `auth.signOut()` e `rows.forget()`. La chiave sta in `CloudResetNotice.kt:7`.
- Scenario: sul dispositivo A si usa "Cancella i dati nel cloud" (ADR 0034); `deleteCloudData` scrive `reset_seen = T`. Poi si ripristina un backup fatto prima di T, cosa che l'ADR 0034 stesso prevede ("ricollegando e ripristinando il backup"). Alla sync successiva l'account si scollega e compare l'avviso che il cloud è stato svuotato da un altro dispositivo.
- Effetto: uscita dall'account immotivata con un messaggio falso. I dati restano in locale e con un nuovo accesso tutto torna normale. Lo stesso meccanismo riporta sul dispositivo le impostazioni locali di un altro: `windows.*`, `lock.*`, `drive.backup.connected`, `calendar.default_calendar`, che punta a ID di `google_calendar` locali. `DataEraser` invece considera queste chiavi come "scelte del dispositivo" (`KEPT_SETTINGS`).
- Perché non è già coperto: `BackupServiceTest.exportThenRestoreBringsBackEveryRow` verifica proprio che le impostazioni tornino (`appearance.theme_mode`). Nessun test combina un reset del cloud con un ripristino.
- Correzione proposta: in `restore` conservare le chiavi `sync.*` locali (almeno `sync.reset_seen`) e forse le stesse prefissate di `KEPT_SETTINGS`. Nessun impatto sul formato del backup. Test: il test temporaneo descritto in «Prova». Matteo deve dire se le impostazioni del dispositivo vanno ripristinate.

### E-A4-4: i test di migrazione non provano che il database migrato coincida con quello nuovo, né il percorso recente con dati
- Gravità: S4
- Tipo: test debole
- Prova: eseguita (lo script di E-A4-2) e lettura del codice.
- Dove:
  - `shared/database/src/desktopTest/kotlin/it/matteopinna/myroutines/database/MigrationTest.kt` (`migratingFromVersion1CreatesEveryLaterTable`, `migratedTaskTableHasTheSameColumnsAsAFreshOne`);
  - `RecentMigrationTest.kt` (tutti i test): la "v1" contiene solo `app_setting`, mentre la vera v1 (commit 2858d1da) aveva anche `device_info`, `sync_outbox` e l'indice `sync_outbox_by_state`;
  - `shared/database/build.gradle.kts` (`verifyMigrations.set(true)` senza snapshot `.db`).
- Scenario: una migrazione che dimentica una chiave esterna, un `DEFAULT` o un indice passa tutti i controlli (è il caso di E-A4-2). Delle ultime dieci migrazioni, con dati è provata solo la 60-64 su una sola riga di `task`.
- Effetto: le differenze di schema arrivano in produzione senza avviso.
- Perché non è già coperto: nessun test confronta l'intero schema (`sqlite_master`, chiavi esterne).
- Correzione proposta: un test di parità dello schema completo (come il test temporaneo di E-A4-2) e uno che parte dalla 55 con dati. In più si può generare lo snapshot `.db` con `generateCommonMainMyRoutinesDatabaseSchema`, così `verifyMigrations` confronta davvero qualcosa.

### E-A4-5: le versioni dei payload (`TaskSync.PAYLOAD_VERSION` e simili) non servono a niente: la sync invia sempre la riga intera
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `SyncRows.pending` (`database/sync/SyncRows.kt:53-65`) legge la riga attuale dalla tabella (`rows.readRow`) e ignora `payload` e `payload_version` della coda. Le uniche scritture sono in `SyncOutbox.kt:33`; non c'è nessuna lettura.
- Dove: `database/task/TaskSync.kt:22, 99`; `ledger/ActivityLedger.kt:159, 167`; `docs/PIANO.md`, sezione "Fatti da conoscere prima di lavorare" (punto sulle versioni dei payload).
- Scenario: chi aggiunge una colonna crede di dover alzare la versione o scrivere il payload, ma nessuna delle due cose cambia ciò che arriva al cloud. Il JSON del payload viene costruito a ogni modifica e poi buttato.
- Effetto: nessuno per l'utente. È un fatto documentato che inganna chi lavora sul codice.
- Perché non è già coperto: la domanda del piano A4 sulla versione del payload si basa su questo fatto.
- Correzione proposta: correggere PIANO.md (conta lo schema e `sync_extra`, ADR 0021) e, più avanti, togliere il payload dalla coda. Nessuna migrazione.

### Area A5: Fusi orari, ora legale, durate, mezzanotte

### E-A5-1: Il promemoria «è ora di partire» per un impegno subito dopo mezzanotte suona a mezzanotte, non quando bisogna partire
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `departuresOf` calcola la partenza in minuti dalla mezzanotte del giorno dell'impegno e la porta a 0 con `leave.coerceAtLeast(0)`. `LeaveReminder.at(day, 0)` diventa quindi le 00:00 di quel giorno. Il commento di `pass` («Tomorrow too: an early start can mean leaving soon after midnight») mostra che il caso era previsto, ma la partenza non passa mai al giorno prima.
- Dove: `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/data/PlannerTrips.kt:121-123` (`departuresOf`); `.../data/LeaveReminder.kt:80-90` (`pass`) e `:127-128` (`at`)
- Scenario: un evento il 2026-03-29 alle 00:20 in un luogo a 40 minuti (margine compreso). L'utente è a casa. La partenza giusta è il 2026-03-28 alle 23:40. Il codice calcola 00:00 del 29 e il promemoria suona 20 minuti in ritardo.
- Effetto: avviso di partenza in ritardo, su tutti i dispositivi che hanno i promemoria di partenza attivi.
- Perché non è già coperto: nessun test di `PlannerTrips` o di `LeaveReminder` ha un arrivo con minuto più piccolo della durata del viaggio.
- Correzione proposta: lasciare `leaveMinute` negativo e convertirlo con `LocalDateTime(day, 00:00).toInstant(zone) + leaveMinute.minutes`. La chiave `occurrenceKey` non cambia, quindi nessun effetto su sync o dati. Test: arrivo alle 00:20 con viaggio di 40 minuti, con atteso le 23:40 del giorno prima.

### E-A5-2: Statistiche: la vista Giorno mette tutta una sessione lunga nell'ora in cui è iniziata e unisce le due ore 02 del 25 ottobre
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `timeline` con `Granularity.HOUR` usa `index = activity.start.hour` e somma tutta la durata in quell'ora. `heatmap` invece la distribuisce sulle ore con `spread`. Tutte e due lavorano sull'ora dell'orologio: il 2026-10-25 le due ore 02:xx finiscono nella stessa cella, il 2026-03-29 la cella 02 resta vuota e una sessione 01:30–04:30 (3 ore reali) occupa le celle 01–03 invece di 01, 03 e 04.
- Dove: `shared/feature/analytics/src/commonMain/kotlin/it/matteopinna/myroutines/feature/analytics/domain/TimeStatistics.kt:29-39` (`timeline`), `:80-91` (`spread`)
- Scenario: una sessione di timer dalle 09:00 per 3 ore. Statistiche > Giorno: la colonna delle 09 vale 180 minuti, le 10 e le 11 sono vuote. La mappa settimanale invece la mostra divisa su tre ore.
- Effetto: grafico orario incoerente con la mappa; ore sbagliate nei due giorni del cambio d'ora. Nessun dato perso.
- Perché non è già coperto: `StatisticsTest.timelineUsesHoursForADayAndDaysForAWeek` (`shared/feature/analytics/src/commonTest/.../StatisticsTest.kt:48-59`) usa solo sessioni di 60 e 30 minuti che iniziano alle 9:00 e restano dentro quell'ora.
- Correzione proposta: per `Granularity.HOUR` usare `spread` limitato al giorno del periodo. Solo calcolo, nessun dato da migrare. Test: sessione di 3 ore che parte alle 09:00, poi una che attraversa la mezzanotte.

### Area A6: Concorrenza e ciclo di vita

### E-A6-1: La pubblicazione dopo Google lancia `SyncEngine.run()` senza il blocco del coordinatore, quindi due passate cloud possono girare insieme
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. `SyncCoordinator` protegge le sue passate con `mutex` (SyncCoordinator.kt:128). La lambda `publishAfterGoogle` di Calendar (SyncModule.kt:121-127, `engine.run()` a :125) e quella di Tasks (TasksSyncModule.kt:63) chiamano invece `SyncEngine.run()` direttamente. Il blocco che tengono è solo il proprio (CalendarCoordinator.kt:122, TasksCoordinator `runOnce`). `SyncEngine.run()` (SyncEngine.kt:44-71) non ha un blocco suo. `SyncRows.pending()` (SyncRows.kt:53-65) legge le righe senza segnarle IN_FLIGHT e `markSent` (:68-75) le cancella dopo.
- Dove: SyncModule.kt:125 (`CalendarCoordinator` publishAfterGoogle); TasksSyncModule.kt:63; SyncEngine.kt:44 `run`; SyncUpload.kt:18-29 `run`; SyncCoordinator.kt:91-96 `deleteCloudData`, :98-104 `endSession`; DataReset.kt:37-44 `run`.
- Scenario: (1) Calendar fa una passata con writer distribuito e crea righe di collegamento. Mentre `publishAfterGoogle` sta caricando, l'utente modifica un'attività e dopo 1 s parte la passata di `SyncCoordinator`. Le due passate leggono lo stesso lotto dalla coda e lo inviano entrambe. Le scritture su Firestore raddoppiano e il cursore salvato può tornare indietro. (2) L'utente avvia "Elimina dati dal cloud", con reset solo del cloud: in questo caso Calendar e Tasks non vengono scollegati (DataReset.kt:45-50). Se nel frattempo una passata Google è in corso, il suo `engine.run()` carica le righe di collegamento e `registerDevice` mentre `deleteRows` sta cancellando. Alcune righe restano nel cloud "svuotato".
- Effetto: scritture doppie sulla quota Spark. Altri dispositivi possono vedere per poco una versione vecchia: il caso si ripara da sé con il ramo `else` di `SyncMerger.keepLocal`, che rimanda la copia locale. Dopo un reset del cloud possono restare righe di collegamento e la voce del dispositivo. Riguarda telefono e PC con account cloud e Google collegati.
- Perché non è già coperto: nessun test fa girare due `SyncEngine.run()` in parallelo. Il controllo su "concurrent" in GoogleCalendarSyncTest riguarda le modifiche fatte insieme in app e su Google, non le passate. L'ADR 0059 chiede che si pubblichi prima di rilasciare la presa, ma non dice con quale blocco.
- Correzione proposta: mettere un `Mutex` dentro `SyncEngine`, attorno a `run()` e `deleteCloudData()`. Non va usato il mutex di `SyncCoordinator`: `refreshGoogle` gira mentre quel mutex è tenuto (SyncCoordinator.kt:160) e il `Mutex` non è rientrante, quindi `publishAfterGoogle` si bloccherebbe da solo. Nessun impatto su dati o sync esistenti. Test da aggiungere: due `run()` concorrenti su un fake che conta i push, e un `deleteCloudData` con una passata Calendar in corso.

### E-A6-2: La presa del writer Google usa l'orologio del dispositivo; con orologi sfasati due dispositivi scrivono insieme e su Google Tasks nascono doppioni
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. La scadenza `expiresAt` viene scritta con l'orologio di chi prende la presa (GoogleWriterGate.kt:62-63 in `acquire`, :79-86 in `renew`). Chi la legge la confronta con il proprio orologio (FirestoreGoogleWriterLease.kt:45-46: `expiry > now`). Le regole Firestore non usano `request.time` (firebase/firestore.rules:11-13). Per Calendar l'id dell'evento è deciso in base alla riga (NewEventIds.kt:16-19), quindi un secondo invio riceve "already exists". Per Tasks la nota dell'invio in corso è solo locale, in KeyValueStore (TaskInsertMarker.kt:22-34, chiave `google_tasks.insert_marker`), quindi non ferma l'altro dispositivo.
- Dove: GoogleWriterGate.kt:57-65 `acquire`, :78-88 `renew`; FirestoreGoogleWriterLease.kt:25-49 `acquire`; TaskInsertMarker.kt:12-37.
- Scenario: l'orologio del PC A è indietro di più di 90 s rispetto al telefono B. A prende la presa "tasks" e scrive come scadenza la propria ora più 2 minuti. B confronta quella scadenza con la propria ora, la vede già passata e prende la presa con `updateTime`. Fino al prossimo rinnovo di A (al massimo 30 s) entrambi inviano la stessa attività non ancora collegata a Google Tasks.
- Effetto: la stessa attività compare due volte su Google Tasks. Calendar è protetto dagli id decisi in anticipo. Serve uno sfasamento superiore a circa 90 s tra due dispositivi.
- Perché non è già coperto: GoogleWriterLeaseRaceTest e GoogleWriterGateRenewalTest usano un solo orologio. ADR 0059 (riga 80) fissa durate e rinnovi ma non parla di orologi diversi.
- Correzione proposta: misurare la scadenza con il tempo del server. Per esempio si calcola `updateTime` del documento + LEASE_MS e si confronta con il `commitTime` o l'header `Date` della risposta, oppure le regole verificano `request.time`. In alternativa si condivide nel cloud la nota di `TaskInsertMarker`. È compatibile con il documento esistente: i campi restano gli stessi. Test da aggiungere: due gate con orologi sfasati di 3 minuti.

### E-A6-3: Il margine di sicurezza del rinnovo si conta da quando il rinnovo finisce, non dall'istante scritto nella presa
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. `renew()` prende `now` all'inizio (GoogleWriterGate.kt:79) e scrive la scadenza `now + LEASE_MS`. `whileOwned` però aggiorna `renewedAt = clock.now()` solo dopo che la chiamata è tornata (:104). Inoltre il controllo `>= LEASE_SAFE_MS` (:110) avviene solo quando un tentativo fallisce. Ogni rinnovo fa fino a tre chiamate HTTP: `idToken`, GET e commit, ognuna con un limite di 60 s (HttpClientFactory.kt:29-30).
- Dove: GoogleWriterGate.kt:78-88 `renew`, :91-124 `whileOwned`.
- Scenario: con una rete lenta il rinnovo delle 10:00:30 impiega 50 s e riesce. La presa scade alle 10:02:30, ma `renewedAt` vale 10:01:20. Il tentativo successivo resta appeso fino a 60 s e poi fallisce. Il lavoro viene annullato solo quando sono passati 90 s da 10:01:20, cioè alle 10:02:50. Un altro dispositivo può prendere la presa dalle 10:02:30 e per circa 20 s, o di più se le chiamate sono più lente, due writer lavorano insieme.
- Effetto: per qualche decina di secondi ci sono due writer attivi. Su Google Tasks può nascere un doppione come in E-A6-2.
- Perché non è già coperto: GoogleWriterGateRenewalTest prova solo rinnovi che falliscono all'istante (`renewalsFailing`).
- Correzione proposta: fare restituire a `renew()` l'istante usato per la scadenza e assegnarlo a `renewedAt`. Mettere un `withTimeout` sul rinnovo, ad esempio LEASE_SAFE_MS meno il tempo già trascorso. Nessun impatto sui dati. Test da aggiungere: un rinnovo che risponde dopo 50 s.

### E-A6-4: Una passata annullata lascia `running = true` e il pulsante "Sincronizza ora" resta disattivato
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. `running = true` viene impostato in SyncCoordinator.kt:129, CalendarCoordinator.kt:132 e TasksCoordinator.kt:132. Nei rami `catch (CancellationException)` (SyncCoordinator.kt:149-150, CalendarCoordinator.kt:158-159, TasksCoordinator.kt:151) l'eccezione viene rilanciata senza riportare `running` a false, e non c'è un `finally` che lo faccia. In CalendarCoordinator e TasksCoordinator il `finally` rilascia solo la presa. Il pulsante è `enabled = !running` (StatusLines.kt:122). Il pulsante rapido di Windows ignora il tocco quando `running` è vero (QuickSyncAction.kt:48).
- Dove: SyncCoordinator.kt:121-156 `runOnce`; CalendarCoordinator.kt:131-171 `runPass`; TasksCoordinator.kt:131-163 `runPass`; SyncWorker.kt:17-28 (e CalendarWorker e TasksWorker), che chiamano `syncOnce()`.
- Scenario: su Android è attivo "solo Wi-Fi" (vincolo UNMETERED in CalendarScheduler.kt:115-120). Durante una passata del worker il Wi-Fi cade, WorkManager ferma il worker e la coroutine riceve una CancellationException. Il singleton del coordinatore resta in stato "in corso".
- Effetto: in Impostazioni si vede "Sincronizzazione in corso" con il pulsante disattivato. Si sistema solo alla passata successiva, che parte dal timer di 10 minuti (SyncTriggers.kt:36-41) e solo se `start()` è stato chiamato in quel processo. Riguarda Android, e su Windows solo se la passata viene annullata.
- Perché non è già coperto: nessun test annulla una passata a metà.
- Correzione proposta: nei tre punti, dentro un `finally`, impostare `_status.update { it.copy(running = false) }` se la passata non è finita bene. Nessun impatto sui dati. Test da aggiungere: `syncOnce()` annullato durante `engine.run`, poi verificare `status.running == false`.

### E-A6-5: La correzione di #370 sui promemoria non copre le automazioni; se la scrittura fallisce, la notifica o la richiesta di conferma va persa per sempre
- Gravità: S3
- Tipo: errore silenzioso
- Prova: lettura del codice. `ReminderEngine.tick` chiama prima `participants.map { it.pass(now) }` (ReminderEngine.kt:79) e solo dopo salva le notifiche in `database.write` (:100-109). Dopo un fallimento non fa avanzare `lastCheck` (:114-116), ma questo vale solo per i promemoria. `AutomationEngine.handle` inserisce la riga `runs.insert(..., key, ...)` prima di restituire le notifiche (AutomationEngine.kt:110-124). Alla passata successiva `runs.exists(key) > 0` restituisce `emptyList()` (:111).
- Dove: AutomationEngine.kt:75-88 `pass`, :109-125 `handle`; ReminderEngine.kt:75-133 `tick`.
- Scenario: una regola con conferma (`confirm && changesData`) scatta. `pass` registra la riga PENDING e restituisce la notifica "Vuole eseguire delle azioni". La transazione di `insertWithin` fallisce, per esempio con disco pieno o database bloccato. `lastCheck` non avanza e i promemoria verranno riprovati, ma la regola risulta già gestita.
- Effetto: la richiesta di conferma o l'avviso NOTIFY non compare mai. L'esecuzione resta PENDING e si vede solo aprendo Automazioni. Riguarda ogni dispositivo che esegue la regola.
- Perché non è già coperto: ReminderFailedWriteTest prova solo i promemoria e non usa partecipanti.
- Correzione proposta: salvare le notifiche dei partecipanti nella stessa transazione del loro `runs.insert`, cioè usare `center.insertWithin` dentro `pass`, oppure fare la passata dei partecipanti dentro la `write` del motore. Nessuna migrazione. Test da aggiungere: una regola con NOTIFY e una scrittura del centro che fallisce, e la notifica deve uscire alla passata dopo.

### Area A7: Errori silenziosi trasversali

### E-A7-1: Azioni e condizioni delle regole che questa versione non legge diventano "nessuna": la regola scatta senza condizioni e il salvataggio successivo le cancella su tutti i dispositivi
- Gravità: S2
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. `decodeActions` scarta le azioni di tipo sconosciuto e un JSON illeggibile diventa `emptyList()` (RuleRows.kt:31-40). Il commento dice "never runs half-understood", ma le azioni conosciute vengono eseguite lo stesso. `RuleNodeCodec.decode` trasforma un errore di parsing in `null` (RuleNodeCodec.kt:19-24, con `error("bad condition")` per una lettera sconosciuta). `RoutineTrigger.fromStorage` trasforma `null` in un trigger vuoto e scarta le condizioni non supportate e i gruppi annidati (RoutineTrigger.kt:100-115). In `AutomationEngine.skipReason`, condizioni vuote significano "nessun motivo per saltare" (AutomationEngine.kt:130). `setEnabled` chiama `save`, che riscrive `storedConditions()` e `actions.encode()` dal modello ridotto e manda la riga in sync (SqlAutomationRepository.kt:75-121).
- Dove: RuleRows.kt:32 `decodeActions`; RuleNodeCodec.kt:19 `decode`; RoutineTrigger.kt:100 `fromStorage`; AutomationEngine.kt:127-133 `skipReason`; SqlAutomationRepository.kt:75 `save`, :121 `setEnabled`.
- Scenario: il telefono ha una versione nuova con una condizione o un'azione in più, per esempio una lettera nuova in RuleNodeCodec o un nuovo `AutomationActionType`. Il PC, non ancora aggiornato, riceve la regola. Lì la regola scatta senza condizioni ed esegue solo una parte delle azioni. Se l'utente la disattiva e la riattiva dal PC, la riga viene riscritta senza condizioni e senza l'azione nuova e la sync la porta anche sul telefono.
- Effetto: azioni eseguite quando non dovrebbero. Condizioni e azioni perse in modo definitivo su tutti i dispositivi.
- Perché non è già coperto: l'ADR 0021 (riga 7 e sezione B) conserva le colonne sconosciute (`SyncExtraStore`), non i valori sconosciuti dentro una colonna nota. SyncAcrossVersionsTest prova solo le colonne.
- Correzione proposta: se la decodifica fallisce o trova valori sconosciuti, segnare la regola come "non leggibile in questa versione". In quel caso non va eseguita, il testo originale si conserva e non si riscrive. Si salva solo con conferma dell'utente. Compatibile con i dati esistenti: la colonna resta testo. Test da aggiungere: una regola con una condizione `Z...` non deve scattare e `setEnabled` non deve cambiare `conditions`.

### E-A7-2: "Ripristina" su un conflitto di sync può chiudere l'app e mostra "Ripristinata" anche quando non ha fatto nulla
- Gravità: S3
- Tipo: bug
- Prova: lettura del codice. `SyncViewModel.restore` chiama `rows.restore` dentro `viewModelScope.launch` senza try/catch e poi mostra sempre `sync_restored` (SyncViewModel.kt:162-167). `SyncConflictStore.restore` imposta `defer_foreign_keys = ON` e fa un `upsert` (SyncConflictStore.kt:73-74). Le chiavi esterne sono attive su entrambe le piattaforme (AndroidDatabaseModule.kt:41, DesktopDatabaseModule.kt:47). Se il commit fallisce, l'eccezione esce dalla transazione e `viewModelScope` non ha un gestore: CrashLogging la registra e poi la passa alla piattaforma. Se il conflitto non c'è più o la tabella non è sincronizzata, la funzione esce in silenzio (SyncConflictStore.kt:53-56) e il messaggio parla comunque di ripristino.
- Dove: SyncViewModel.kt:162-175 `restore`, `dismiss`, `dismissAll`; SyncConflictStore.kt:51-79 `restore`.
- Scenario: un conflitto CONCURRENT_EDIT su un'attività. Poi un altro dispositivo elimina per sempre il progetto padre (purge). L'utente tocca "Ripristina": la riga ripristinata punta a un progetto che non esiste, il commit fallisce per la chiave esterna e su Android l'app si chiude.
- Effetto: chiusura dell'app su Android ("l'app si è arrestata") o errore non gestito su Windows. In altri casi un messaggio di successo falso.
- Perché non è già coperto: nessun test del ViewModel prova `restore` con errore.
- Correzione proposta: far restituire a `restore` un `Outcome` (con `database.write`) e mostrare il messaggio in base all'esito. Nessun impatto sui dati. Test da aggiungere: ripristino con padre eliminato, che deve dare un messaggio d'errore senza eccezione.

### E-A7-3: Il timer arrivato al traguardo non si chiude se la scrittura fallisce, e l'errore non lascia traccia
- Gravità: S3
- Tipo: errore silenzioso
- Prova: lettura del codice. In `TimerSupervisor` l'`Outcome` di `timer.settle(clock.now())` viene ignorato (TimerSupervisor.kt:47). `settle` restituisce `Outcome<Unit>` (SqlTimerRepository.kt:159). Non c'è né un log né un nuovo tentativo: il blocco riparte solo quando `observeActive()` emette di nuovo.
- Dove: TimerSupervisor.kt:33-50 `start`.
- Scenario: un timer da 25 minuti arriva al traguardo e `settle` fallisce, per esempio con database bloccato o disco pieno.
- Effetto: il timer risulta ancora in corso oltre il traguardo, finché l'utente non lo tocca o riavvia l'app. Nel log non c'è nulla.
- Perché non è già coperto: nessun test fa fallire la scrittura di `settle`.
- Correzione proposta: in caso di `Failure`, registrare l'errore e riprovare dopo qualche secondo. Nessun impatto sui dati.

### E-A7-4: Il backup automatico su Drive e il caricamento degli allegati dell'Inbox falliscono senza log e senza avviso
- Gravità: S3
- Tipo: errore silenzioso
- Prova: lettura del codice. `uploadIfDue` cattura ogni `Exception` e restituisce `false` senza logger (DriveBackups.kt:93-107). Il chiamante all'avvio ignora il risultato (AppViewModel.kt:67). `InboxUploads.attempt` trasforma qualsiasi errore in `null` senza log (InboxUploads.kt:98-106). Il worker poi riprova all'infinito con `Result.retry()` (InboxUploadWorker.kt:27).
- Dove: DriveBackups.kt:93 `uploadIfDue`; InboxUploads.kt:69 `uploadPending`, :98 `attempt`; InboxUploadWorker.kt:27.
- Scenario: l'utente revoca l'accesso a Drive dal suo account Google, oppure lo spazio di Drive è pieno. Ogni avvio tenta il backup e fallisce. Un file condiviso nell'Inbox non viene mai caricato.
- Effetto: l'utente crede di avere una copia giornaliera. Lo vede solo se apre la pagina Backup e controlla la data dell'ultimo caricamento (DriveBackupSection.kt:87). L'allegato resta in attesa per sempre. Nella Diagnostica non c'è nulla.
- Perché non è già coperto: i test sono lettura del codice; non ho trovato un test del ramo di errore.
- Correzione proposta: registrare `logger.warn` con il motivo. Mostrare un avviso quando l'ultimo backup è più vecchio di 3 giorni. Per l'Inbox, distinguere gli errori permanenti (403, 413) da quelli temporanei. Nessun impatto sui dati.

### E-A7-5: Cento errori temporanei del server fanno finire una modifica tra le "rifiutate"
- Gravità: S4
- Tipo: logica
- Prova: lettura del codice. `markFailed` incrementa `attempts` a ogni errore `Server`, compresi i 5xx (SyncUpload.kt:22-24, SyncOutbox.sq:47). Il valore `attempts >= 100` è la stessa soglia usata per le modifiche rifiutate (SyncOutbox.sq:38-53). Superata la soglia, la riga non viene più inviata da sola, non trattiene più i writer Google e compare tra le rifiutate.
- Dove: SyncUpload.kt:20-24 `run`; SyncOutbox.sq:38 `selectSendable`, :41 `countSendable`, :44 `countRejected`, :50 `markRejected`.
- Scenario: Firestore risponde 503 per molte ore e solo durante l'invio. È raro perché il download avviene prima.
- Effetto: un avviso di "modifica rifiutata" falso. Google viene aggiornato prima che la modifica arrivi nel cloud, contro l'ordine stabilito dall'ADR 0059.
- Perché non è già coperto: SyncRefusedChangeTest prova solo 400 e 413.
- Correzione proposta: usare uno stato distinto, per esempio `state = 'REJECTED'`, invece della soglia su `attempts`. Serve una migrazione leggera.

### E-A7-6: `runCatching` su chiamate suspend cattura anche la CancellationException
- Gravità: S4
- Tipo: errore silenzioso
- Prova: lettura del codice. Succede in TimerSupervisor.kt:39 (`surface.show`, suspend, dentro `collectLatest`: un nuovo valore annulla il blocco e si registra un falso "Timer surface failed"), SyncTriggers.kt:61 (`auth.idToken()`), CalendarCoordinator.kt:109 e TasksCoordinator.kt:101 (`tokens.revoke()`).
- Dove: le quattro righe indicate.
- Scenario: mentre `show` è in corso il timer cambia stato e la coroutine viene annullata.
- Effetto: errori falsi nel log di Diagnostica. Lo scollegamento continua anche se è stato annullato. Non ci sono dati persi.
- Perché non è già coperto: nessun test.
- Correzione proposta: usare try/catch che rilancia `CancellationException`, come già fanno DriveBackups e InboxUploads.

**Conteggi grep (produzione: shared/*/src/*Main, apps/*/src/main)**

| Pattern | Occorrenze per modulo | Esaminate | In voci |
|---|---|---|---|
| `catch (x: Exception/Throwable)`, anche su più righe | sync 31, database 10, app 2 (totale 43) | 43 | 3 (E-A7-4; E-A6-4 per l'ordine dei catch) |
| `runCatching` | sync 39, feature 25, database 6, desktop 6, core 4, notifications 3, android 2, automation 1 (totale 86) | 86, quasi tutte parsing di date, fusi o JSON | 7 (E-A7-1, E-A7-6) |
| `getOrNull()` | sync 31, feature 20, database 5, core 4, desktop 3, notifications 1, android 1 (totale 65) | 65, nessuna su una scrittura | 1 |
| `getOrElse`/`getOrDefault` | feature 4, sync 3, desktop 1, database 1, notifications 1, automation 1 (totale 11) | 11 | 1 (RuleRows) |
| `onFailure` | sync 6, feature 2, core 1 (totale 9) | 9 | 0 |
| `as? Outcome.Success)?.value` | 4 | 4 | 1 (E-A6-5) |
| `!!` | database 13, feature 7, sync 4 (totale 24) | 0 lette una per una | 0 |
| `executeAsOne()` | feature 88, database 17, sync 11, notifications 8, automation 4 (totale 128) | circa 55 non aggregate | 0 |
| `valueOf(` | feature 4, database 2, core 1, sync 1 (totale 8) | 1 | 0 |
| `?: return` | feature 360, sync 119, database 34, app 15, core 10, notifications 9, android 9, desktop 7, designsystem 3, automation 1 (totale 567) | solo a campione | 0 |
| `stateIn(` / `WhileSubscribed` / `Eagerly` | 113 / 103 / 4 | 0 (vedi i sospetti) | 0 |
| `flatMapLatest` | 44 | 0 | 0 |
| `GlobalScope` / `Dispatchers.Unconfined` | 0 / 0 | n/d | 0 |
| `Dispatchers.Main` / `runBlocking` | 2 / 5 (3 punti) | tutti | 0 |
| `Mutex`/`withLock` nei coordinatori, nel gate, nei motori | SyncCoordinator, Calendar, Tasks, ReminderEngine, AutomationEngine, InboxUploads | tutti | 5 (E-A6-1…E-A6-5) |

### Area A8: Notifiche, promemoria, timer, suoni

### E-A8-1: Il riepilogo dei ritardi e "È ora di partire" spariscono dal centro notifiche nella stessa passata in cui arrivano
- Gravità: S2
- Tipo: bug
- Prova: eseguita. Test temporaneo `WithdrawOwnNotificationsReproTest` (`ReminderEngineFixture`, 2 casi: riepilogo dei ritardi e notifica di partenza). Esito: «withdrawn in the same pass: [id-1]». Percorso del ragionamento: In `tick()` le notifiche nuove si scrivono prima (`ReminderEngine.kt:89-109`), poi parte `withdrawStale(now)` (`:110`). Questa legge tutte le righe `kind='REMINDER'` che hanno `occurrence_key` e non sono lette (`NotificationEntry.sq:33-36`, `selectActiveReminders`). Poi tiene solo quelle la cui chiave sta nel piano dei promemoria, cioè chiavi `reminderId@istante` (`ReminderEngine.kt:151-156`). Il riepilogo ha chiave `overdue@<data>` o `overdue@<id>@<data>` (`OverdueDigest.kt:53`, `:68`). La notifica di partenza ha chiave `leave:...` (`LeaveReminder.kt:113-125`). Tutte e due sono di tipo REMINDER e nessuna delle due chiavi è mai nel piano, quindi la riga riceve subito `deleted_at` (`:158`).
- Dove: `ReminderEngine.kt:110` e `:146-162` (`withdrawStale`); `OverdueDigest.kt:53`, `:68`; `LeaveReminder.kt:123`; `NotificationEntry.sq:33-36`; `ReminderSupervisor.kt:57-58` (`runOnce`: prima `cancel` dei ritirati, poi `post`).
- Scenario: riepilogo dei ritardi alle 9:00 e almeno un'attività scaduta. Alla passata delle 9:01 la notifica viene scritta, consegnata e marcata come cancellata. La stessa cosa succede con un evento in un altro luogo e "È ora di partire" attivo.
- Effetto: su Android la notifica di sistema resta, perché viene annullata prima di essere pubblicata. Nel centro notifiche dell'app invece non compare mai: `selectRecent` esclude le righe cancellate, il contatore dei non letti non la conta e manca da "Rinvia". Su Windows arriva il toast, ma il centro resta vuoto. Vale per tutti e due i dispositivi.
- Perché non è già coperto: `ReminderEngineTest.overdueSummaryArrivesOnceADayOnlyWithLateTasks` controlla solo `delivered`, non `withdrawn` né il centro. Nessun test fa girare un `PassParticipant` insieme a `withdrawStale`. L'ADR 0005 e lo 0023 non prevedono questo ritiro.
- Correzione proposta: in `withdrawStale` considerare solo le righe con `reminder_id` non nullo, cioè aggiungere `AND reminder_id IS NOT NULL` a `selectActiveReminders`. Il riepilogo e la partenza vanno ritirati con regole loro, se servono. Non serve migrazione. Test: il test temporaneo descritto in «Prova».

### E-A8-2: Su Windows la fine di un timer che si chiude da solo perde il toast, la voce nel centro e spesso anche il suono
- Gravità: S2
- Tipo: concorrenza
- Prova: lettura del codice. Sul dispositivo che suona, `DesktopTimerSurface.show` mette in attesa `ring` fino a `point.at` (`DesktopTimerSurface.kt:65-72`). Allo stesso istante `TimerSupervisor` chiama `timer.settle(now)` (`TimerSupervisor.kt:44-47`, dove `targetReachedAt = targetAt` se `autoEnd`). Il conto alla rovescia finisce, oppure il Pomodoro passa alla pausa. `observeActive` emette e `show(null|pausa)` esegue `pendingAlert?.cancel()` (`:58`). Se l'annullamento arriva prima del suono, non succede niente. Se arriva mentre `chime` suona (circa 0,6 s bloccanti dentro `withContext(IO)`, `DesktopTimerSoundPlayer.kt:44-48`), alla ripresa il `withContext` lancia `CancellationException`. Così `alertEvents.emit`, `center.record` e `markAlerted` (`:86-89`) non vengono mai eseguiti. Con un file audio personale la `delay` di `playFile` viene interrotta e il suono si tronca.
- Dove: `TimerSupervisor.kt:38-48` (`start`); `DesktopTimerSurface.kt:56-73` (`show`), `:76-90` (`ring`); `DesktopTimerSoundPlayer.kt:44-48`, `:61-70`; `TimerTray.kt:72`.
- Scenario: su Windows avvia un timer di 1 minuto (tipo che finisce da solo) e lascia la finestra nella tray.
- Effetto: alla fine al massimo un breve suono, nessun toast, nessuna voce "Timer" nel centro. Corrisponde alla segnalazione di Matteo ("su windows non arrivi bene la notifica"). Su Android il caso è gestito da `PendingAlarm`.
- Perché non è già coperto: non ci sono test su `DesktopTimerSurface`. QA §64 non è ancora spuntata.
- Correzione proposta: non annullare un avviso il cui istante è già arrivato. Per esempio: in `show()` annullare `pendingAlert` solo se il prossimo punto è ancora futuro, oppure eseguire `ring` in uno scope `NonCancellable` una volta superato l'istante. In alternativa: il supervisore chiama `settle` solo dopo `markAlerted`. Test desktop con orologio finto: `settle` allo stesso istante, e il toast deve arrivare comunque.

### E-A8-3: Il dispositivo di riserva del timer non suona quando dovrebbe e suona quando non dovrebbe
- Gravità: S2
- Tipo: logica / contrasto con richiesta
- Prova: lettura del codice.
  - (a) Il dispositivo di riserva, se il processo è vivo, chiude il timer da solo a T (`TimerSupervisor.kt:44-47`). Poi `show(null)` porta a `alarms.cancel()` (`AndroidTimerSurface.kt:58-61`). `PendingAlarm.slotToCancel` (`PendingAlarm.kt:19-24`) annulla l'allarme di riserva fissato a T+30 s (`AndroidTimerSurface.kt:64`), perché non è ancora scaduto. Su Windows `show(null)` annulla `pendingAlert` (`DesktopTimerSurface.kt:58-59`). Risultato: se l'app della riserva è aperta, la riserva non suona mai, anche se il dispositivo principale è spento.
  - (b) Se invece il processo Android della riserva è morto, a T+30 `TimerAlarmReceiver` suona sempre (`TimerReceivers.kt:35-58`). Non controlla `ringsOn` né `alerted_at`, e non può sapere se il dispositivo principale ha già suonato. Risultato: suonano tutti e due.
  - (c) `alerted_at` viene solo scritto e sincronizzato (`TimerSession.sq:81`, `TimerPayloads.kt:56`), nessuno lo legge. Inoltre `markAlerted` esce senza fare nulla su un timer già chiuso (`SqlTimerRepository.kt:151-157`), quindi per i timer che finiscono da soli la segnalazione "momento passato" non viene mai scritta.
- Dove: `AndroidTimerSurface.kt:55-67`; `TimerAlarms.kt:27-31`; `PendingAlarm.kt:19-24`; `TimerReceivers.kt:35-58` (`TimerAlarmReceiver.onReceive`); `SqlTimerRepository.kt:151-157`; `DesktopTimerSurface.kt:56-64`.
- Scenario:
  - (a) Timer avviato sul telefono, il PC ha preso il ruolo con "Passa a questo dispositivo", poi il PC si chiude prima della fine. Il telefono ha l'app viva in background e non suona. È il caso di QA §64, terzo punto.
  - (b) Timer avviato sul telefono, il PC ha preso il ruolo, poi Android chiude il processo del telefono. Il PC suona a T, il telefono a T+30.
- Effetto: avviso che manca oppure suona due volte. Va contro la richiesta 20 e il manuale ("l'altro suona con 30 secondi di ritardo").
- Perché non è già coperto: nessun test su riserva e annullamento. L'ADR 0009 non descrive il caso.
- Correzione proposta: non annullare l'allarme di riserva quando il timer finisce per `settle`. Al risveglio della riserva: prima una sync breve, poi leggere `alerted_at` della sessione, anche se chiusa, e suonare solo se è precedente al punto. `markAlerted` deve funzionare anche sui timer chiusi. Compatibilità: `alerted_at` esiste già (migrazione 57). Test sulla regola "suona la riserva?" estratta in commonMain.
- Fonte della richiesta: `docs/20261208_Problematiche_MyRoutines.md` punto 20; PIANO A11; `docs/manuale.md:654`.

### E-A8-4: La fine di ogni timer resta nel centro notifiche, contro il punto 93
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. Ogni fine timer registra una voce: Android in `AndroidTimerSurface.kt:84`, Windows in `DesktopTimerSurface.kt:87`, tramite `TimerNotification.kt:9-18`. Nessun codice la toglie quando il timer viene fermato o ripreso. Su Android si toglie solo la notifica di sistema (`setTimeoutAfter`, `:99`).
- Dove: `AndroidTimerSurface.kt:84`; `DesktopTimerSurface.kt:87`; `TimerNotification.kt:8-18`.
- Scenario: tre Pomodori in un giorno. Il centro mostra tre o più voci "Timer" da leggere o cancellare a mano.
- Effetto: il centro si riempie di notifiche che Matteo ha chiesto di non avere.
- Perché non è già coperto: PIANO A10 dà il punto 93 per chiuso, ma solo per la notifica di sistema.
- Correzione proposta: non registrare le fini timer nel centro, oppure segnarle come lette o cancellarle quando la sessione si chiude. Va chiesto a Matteo.
- Fonte della richiesta: Problematiche, punto 93 ("nella sezione notifiche dell'app non voglio notifiche inutili").

### E-A8-5: Dopo un rinvio le ripetizioni di un promemoria riprendono e possono arrivare all'escalation
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `countAnswered` conta come "risposto" anche `snoozed_until IS NOT NULL` (`NotificationEntry.sq:51-54`). Alla riconsegna, `redeliver` rimette `snoozed_until = NULL` e `snooze` aveva già azzerato `read_at` (`:62-67`). Da quel momento la catena non risulta più risposta, e `ringing` fa suonare la ripetizione successiva (`ReminderEngine.kt:176-185`).
- Dove: `NotificationEntry.sq:51-67`; `NotificationCenter.kt:101-102`, `:120-123`; `ReminderEngine.kt:184`.
- Scenario: promemoria alle 9:00, ripetizione ogni 5 minuti per 3 volte, con escalation. Alle 9:01 l'utente rinvia di 10 minuti. Alle 9:11 torna il promemoria originale, alle 9:15 suona la ripetizione 3, che è "importante" e suona anche nelle ore di silenzio.
- Effetto: due notifiche ravvicinate, l'ultima importante, dopo che l'utente aveva già risposto con "Rinvia".
- Perché non è già coperto: `ReminderRepeatTest.answeringOneRingStopsTheOthers` non prova il rinvio seguito dalla riconsegna.
- Correzione proposta: segnare la catena come risposta in modo stabile (per esempio `read_at` alla riconsegna, oppure contare anche le righe riconsegnate dopo un rinvio). Test: rinvio, riconsegna, nessuna ripetizione successiva.

### E-A8-6: Su Windows i toast delle prime passate dopo l'avvio si perdono
- Gravità: S3
- Tipo: errore silenzioso
- Prova: lettura del codice. I supervisori partono in `startServices` (`DesktopServices.kt:32-35`) prima di `application {}`. Chi raccoglie i toast si iscrive solo quando la tray viene composta (`AppTray.kt:28-30`, `TimerTray.kt:72`). Entrambi i flussi sono `MutableSharedFlow` senza replay (`DesktopNotificationPoster.kt:32-34`, `DesktopTimerSurface.kt:49-50`): un `emit` senza iscritti va perso. Il suono invece parte (`DesktopNotificationPoster.kt:49`).
- Dove: `DesktopServices.kt:32-35`; `Main.kt:47-88`; `AppTray.kt:28-30`; `DesktopNotificationPoster.kt:32-48`.
- Scenario: PC acceso alle 9:05 con avvio automatico e un promemoria alle 9:00. La prima passata (dopo 300 ms di attesa) consegna un promemoria "sonoro" prima che la tray esista.
- Effetto: suono senza toast. La voce resta nel centro.
- Perché non è già coperto: nessun test.
- Correzione proposta: `replay = 1` o un buffer che conserva gli eventi finché qualcuno si iscrive, oppure avviare i supervisori dopo la tray.

### E-A8-7: Il commento e l'ADR dicono "preferenze dei promemoria per dispositivo", ma quasi tutte sono condivise
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `ReminderSettings.kt:24-28` dice "Device-local reminder preferences", e l'ADR 0005 dice "Le preferenze ... per dispositivo". `SettingKeys.sharedPrefixes` contiene invece `"reminders."`, e `deviceOnly` tiene sul dispositivo solo `reminders.enabled` e `reminders.last_check` (`SettingKeys.kt:155-184`, ADR 0053).
- Dove: `ReminderSettings.kt:24-28`; `docs/adr/0005-notifications.md` (riga "Le preferenze..."); `SettingKeys.kt:172-184`.
- Scenario/Effetto: chi legge crede che ora predefinita, rinvio, riepilogo dei ritardi e regole automatiche siano per dispositivo, ma passano tra i dispositivi. Il riepilogo arriva quindi su tutti e due.
- Perché non è già coperto: l'ADR 0053 ha cambiato la regola senza aggiornare il KDoc né lo 0005.
- Correzione proposta: aggiornare il KDoc e aggiungere una nota allo 0005 che rimanda allo 0053.

### E-A8-8: `NotificationPermission` contiene stato morto
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `active` e `reminders` vengono raccolti ma non usati, e `needed = true` è costante (`MainActivity.kt:142-148`).
- Dove: `MainActivity.kt:131-153` (`NotificationPermission`).
- Scenario/Effetto: due flussi del database seguiti senza motivo per tutta la vita dell'Activity.
- Perché non è già coperto: detekt senza risoluzione dei tipi non lo segnala.
- Correzione proposta: togliere `activeTimer`, `reminders` e `needed`.

### Area A9: Ricorrenze, dipendenze, Planner, regole e obiettivi

### E-A9-1: Due dispositivi che scrivono il piano dello stesso giorno creano blocchi doppi, e il controllo «piano già salvato» non li vede
- Gravità: S1 (doppioni su Google quando la copia su Google Calendar è attiva; senza copia sarebbe S2)
- Tipo: analisi non evidenziata
- Prova: eseguita in parte. Test temporaneo `PlannerDoubledBlocksReproTest`: con due blocchi uguali salvati per un solo blocco proposto, `DayPlan.isStoredAs` risponde vero. La doppia scrittura da due dispositivi è dedotta dal codice. Percorso del ragionamento:
  1. `MorningPlan.applyByItself` scrive da solo il piano quando sul dispositivo non c'è ancora nessun blocco PLANNER per oggi (`hasBlocks`). Livello Automatico, oppure Semiautomatico se tutto ci sta.
  2. `replacePlannerBlocks` cancella i blocchi PLANNER dal minuto di adesso in poi e li riscrive con `id = ""`. `EventRows.put` gli assegna quindi `ids.newId()`, un id casuale.
  3. Due dispositivi che lo fanno prima che la sync li allinei producono due serie di blocchi con id diversi, che dopo la sync coesistono.
  4. `isStoredAs` confronta *insiemi* di coppie (attività, inizio, fine). Due blocchi identici contano come uno, quindi `saved = true`. `keepUpToDate` allora non riscrive nulla e il doppione resta.
  5. Il blocco di un'attività senza orario va su Google anche con la copia dei blocchi spenta (`ofTask`), quindi ogni doppione diventa un evento doppio su Google.

  L'ADR 0045 dice che il livello è «per dispositivo» e «Nessun cambio di schema o sync», ma non analizza due dispositivi.
- Dove: `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/presentation/planner/MorningPlan.kt:56-77` (`applyByItself`), `:80-81` (`hasBlocks`), `:84-91` (`keepUpToDate`); `.../data/SqlEventRepository.kt:109-127` (`replacePlannerBlocks`, riga 125); `.../data/EventRows.kt:21-23` (`put`); `.../presentation/planner/PlanWriter.kt:45-48` (`isStoredAs`); `.../presentation/planner/PlannerStateBuilder.kt:114` (`saved`); `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/calendar/GoogleCopier.kt:97-110`; `docs/adr/0045-livelli-di-automazione-del-planner.md:7,17`
- Scenario: telefono e PC con livello Automatico e la copia su Google attiva. Il 2026-12-18 alle 08:00 l'utente apre il Planner sul telefono, che scrive il blocco «Spesa» 09:00–09:30. Il PC è offline (oppure la sync arriva dopo qualche secondo) e alle 08:01 l'utente apre lì il Planner: anche il PC scrive «Spesa» 09:00–09:30, con un altro id. Dopo la sync, nell'app e su Google ci sono due «Spesa» alle 09:00. Lo stesso succede premendo «Applica» su tutti e due i dispositivi.
- Effetto: blocchi doppi nel Calendario e nel Planner di tutti e due i dispositivi, e doppioni su Google. Il doppione resta perché `saved` risulta vero. I blocchi già passati (prima di `fromMinute`) non vengono mai più toccati.
- Perché non è già coperto: `PlannerMorningProposalTest` (8 test, un solo dispositivo) e `SqlPlannerSourceBlocksTest.replanningKeepsEarlierPlannerBlocksAndUserEvents` non provano mai due serie di blocchi per la stessa attività. Le occorrenze delle serie hanno già id derivati (`OccurrenceIds.kt:18-21`); i blocchi del Planner no.
- Correzione proposta:
  - Id derivato da giorno e attività (o obiettivo), per esempio `UuidV7Generator.derived(...)` con seme `planner:<day>:<taskId>`, così due dispositivi scrivono la stessa riga.
  - In `isStoredAs`, confrontare liste ordinate (o il conteggio) al posto degli insiemi, così un doppione fa riscrivere il piano.
  - Compatibilità: le righe vecchie restano e alla prima riscrittura vengono cancellate.
  - Test: due serie identiche di blocchi devono dare `saved = false`; con l'id derivato, due scritture devono dare una sola riga.

### E-A9-2: Un valore di campo con «)», «;» o «#» in una dipendenza condizionale rompe la decodifica (crash delle liste di attività, oppure dipendenza persa senza avviso)
- Gravità: S1 (crash ripetuto in ogni schermata che mostra attività, su tutti i dispositivi a cui arriva la riga sincronizzata)
- Tipo: bug
- Prova: eseguita. Test temporaneo `DependencyGuardValueReproTest` (andata e ritorno con `RuleNodeCodec`, 3 casi): con «#1» i valori diventano `[]`; con «Alta (1)» `Failure(IllegalStateException: unexpected Not at the root of a dependency tree)`; con «a;b» `Success(null)`, dipendenza persa. Percorso del ragionamento:
  - `RuleNodeCodec.encodeCondition` scrive i valori di `FieldIs` senza escape (riga 46). `parseCondition` taglia l'argomento al primo `;`, `)` o `#` (riga 114).
  - Un guard `When` si salva come `GOR(N(LF<task>:<campo>:Alta (1));LX<pre>#STRICT)`. Il parser chiude il valore a «Alta (1», chiude il Not alla `)` successiva e il gruppo alla `)` dopo ancora. Restituisce `Group(OR, [Not(...)])` con un figlio solo, perché `decode` non controlla di aver letto tutta la stringa.
  - `toDependencyNode` non riconosce più la forma When (vuole `children.size == 2`), chiama `toDependencyNode` sul `Not` e arriva a `error("unexpected Not ...")`. È fuori dal `runCatching` di `RuleNodeCodec.decode`.
  - L'eccezione esce dai `combine` di `SqlDependencyBlocker.observeBlocked` e `PrerequisiteStreams`. Quest'ultimo entra in `TaskStreams` (riga 74), che alimenta le liste delle attività. Nel modulo non c'è nessun `.catch`.
  - Con «;» il `require` di riga 84 lancia dentro il `runCatching`: l'albero diventa `null` e la dipendenza smette di bloccare, senza avviso. Con «#» il valore diventa vuoto e il guard non vale più.
  - Il valore lo scrive l'utente in un campo di testo libero, diviso solo sulle virgole.
- Dove: `shared/core/src/commonMain/kotlin/it/matteopinna/myroutines/core/rule/RuleNodeCodec.kt:19-23` (`decode`), `:46` (`encodeCondition`), `:82-85` (`'N'`), `:106`, `:110-117` (`parseCondition`); `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/domain/DependencyTreeRuleCodec.kt:39,47,82`; `.../feature/tasks/data/SqlDependencyBlocker.kt:40`; `.../data/PrerequisiteStreams.kt:78`; `.../data/TaskStreams.kt:74`; `.../presentation/editor/DependencyTreeEditor.kt:113-130`
- Scenario: l'attività B dipende da A «solo se il campo Priorità di A è …». Nell'editor delle dipendenze l'utente scrive «Alta (1)». Al primo ricalcolo delle attività bloccate l'eccezione chiude il flow; su Android un'eccezione non gestita in `viewModelScope` chiude l'app. La riga va in sync e fa lo stesso sull'altro dispositivo.
- Effetto: chiusura improvvisa delle schermate con le liste di attività (Oggi, Attività, Planner), finché la riga resta così. Con «;» o «#» la dipendenza sparisce o cambia senza avviso.
- Perché non è già coperto: `RuleEvaluatorTest` e `DependencyNodeTest` usano solo valori come «HIGH» e «X,Y». ADR 0012 non dice niente sui caratteri riservati.
- Correzione proposta:
  - Codificare gli argomenti in `encodeCondition` (percent-encoding di `;`, `)`, `#`, `,`, `%`) e decodificarli in `parseCondition`. Così le stringhe già salvate senza caratteri riservati si leggono come prima.
  - In `decode`, accettare il risultato solo se la stringa è stata letta tutta.
  - Mettere `DependencyTreeRuleCodec.decode` in un `runCatching` con log.
  - Rifiutare nell'editor i caratteri riservati finché il codec non li gestisce.
  - Test: andata e ritorno con «Alta (1)», «a;b», «#1» (il test temporaneo descritto in «Prova»).

### E-A9-3: Un'occorrenza «Si salta» spostata a un giorno successivo viene chiusa come saltata il giorno dopo quello originale
- Gravità: S2
- Tipo: bug
- Prova: eseguita. Test temporaneo `MissedSkipMovedReproTest` (`RecurrenceAndDependencyFixture`: volta «Si salta» del 2026-03-28 spostata al 03-30, manutenzione il 03-29). Esito: «expected:<TODO> but was:<CANCELLED>». Percorso del ragionamento:
  - `SeriesUpkeep.skipMissed` chiude ogni occorrenza aperta con `occurrence_date < today` e la segna come mancata (`REASON_MISSED`).
  - Gli spostamenti normali non toccano `occurrence_date`: `reschedule` (Da riprogrammare, Replanner del Planner), `planAt` (trascinamento nel Calendario, conferma del Planner) e `setPlannedDate` (editor, revisione).
  - Solo gli spostamenti di serie (`SeriesMoves.setDays`) la aggiornano.
- Dove: `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/data/SeriesUpkeep.kt:37-41` (`skipMissed`); `.../data/SeriesGenerator.kt:120-123` (`occurrenceDates`, usata da `ensure`); `shared/database/src/commonMain/sqldelight/it/matteopinna/myroutines/database/Task.sq:306-310` (`planAt`), `:336-339` (`setPlannedDate`), `:372-377` (`reschedule`); `.../feature/tasks/data/SqlOverdueRepository.kt:35-50` (`rescheduleWithin`)
- Scenario: «Spesa» settimanale con «Si salta», occorrenza di sabato 2026-03-28. Sabato l'utente la sposta a lunedì 2026-03-30 (Domani/Sposta, o trascinandola nel Calendario). Domenica 2026-03-29, alla manutenzione, l'occorrenza è CANCELLED come mancata ed esce da Oggi e dal Planner.
- Effetto: un'attività rimandata a mano sparisce prima del giorno scelto, su tutti i dispositivi dopo la sync. Il manuale (`docs/manuale.md:311`) dice «finito il suo giorno viene chiusa». Per l'utente il «suo giorno» è quello che ha scelto.
- Perché non è già coperto: `MissedSkipTest.aWeeklyOccurrenceIsSkippedTheDayAfterAndCanStillBeTicked` prova solo l'occorrenza non spostata. `SqlTaskSeriesCalendarTest` non sposta nulla.
- Correzione proposta: in `skipMissed` considerare mancata solo se `max(occurrence_date, planned_date, due_date) < today`. Solo logica: nessun cambio di schema o di payload. Test proposto sotto.

### E-A9-4: Il Planner ordina le attività a parità di punteggio secondo l'ordine delle righe SQLite, che non è lo stesso sui due dispositivi
- Gravità: S3
- Tipo: logica
- Prova: lettura del codice. `inOrder` ordina per `fillsLeftoverOnly`, livello, `-score`, `title`, e le scadenze dure solo per limite e `-score`. `sortedWith` è stabile, quindi a parità decide l'ordine d'ingresso. `selectPlannable` non ha `ORDER BY`: le righe arrivano in ordine di rowid, cioè di inserimento, che con la sync cambia da un dispositivo all'altro. Stesso titolo è frequente con le occorrenze di una serie o i modelli.
- Dove: `shared/feature/calendar/src/commonMain/kotlin/it/matteopinna/myroutines/feature/calendar/domain/planner/DayPlanner.kt:86-101` (`inOrder`); `shared/database/src/commonMain/sqldelight/it/matteopinna/myroutines/database/Task.sq:268-292` (`selectPlannable`)
- Scenario: due attività «Chiamare» senza data, stessa priorità, 30 minuti ciascuna, e solo 30 minuti liberi. Il telefono ne mette una, il PC l'altra.
- Effetto: piani diversi su due dispositivi; aggrava E-A9-1, perché i blocchi non coincidono e si riscrivono a vicenda.
- Perché non è già coperto: i test di `DayPlanner` usano titoli diversi.
- Correzione proposta: aggiungere `{ it.candidate.id }` come ultima chiave in tutti e due gli ordinamenti. Test: stessi candidati in ordine invertito, stesso piano.

### E-A9-5: Due dipendenze aggiunte su due dispositivi possono chiudere un ciclo che nessuno rileva
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. Il controllo del ciclo esiste solo al momento di scrivere, sui dati locali. Dopo la sync nessuno ricontrolla, e `selectPlannable` esclude per sempre le attività con prerequisiti STRICT aperti.
- Dove: `shared/feature/tasks/src/commonMain/kotlin/it/matteopinna/myroutines/feature/tasks/data/SqlDependencyRepository.kt:80-83`; `.../domain/Dependencies.kt:54-65` (`wouldCreateCycle`); `Task.sq:286-290`
- Scenario: sul telefono A dipende da B, sul PC offline B dipende da A. Dopo la sync, A e B sono tutte e due bloccate e il Planner non le propone più.
- Effetto: due attività ferme senza spiegazione. Si recupera con «completa comunque» o togliendo una dipendenza.
- Perché non è già coperto: i test del ciclo sono su un solo database. Le routine hanno `RuleGraph.cyclicIds` (`PlannerRoutineSignals.kt:54`), le attività no.
- Correzione proposta: in `observeBlocked`, considerare non bloccanti gli archi che fanno parte di un ciclo e mostrare un avviso nell'editor. Test con due archi inseriti direttamente.

### E-A9-6: Un'automazione in attesa può essere eseguita due volte, e una interrotta resta «in attesa» e si può rilanciare
- Gravità: S3
- Tipo: concorrenza
- Prova: lettura del codice. `confirm` legge la riga PENDING, esegue le azioni e solo alla fine scrive DONE. Non usa il `Mutex` di `pass` e non ha un aggiornamento condizionale (del tipo «UPDATE … WHERE status='PENDING'»). Due «Esegui» quasi insieme (impostazioni e notifica, o un doppio tocco) eseguono le azioni due volte. Inoltre `handle` inserisce PENDING prima di `execute`: se il processo muore a metà, la riga resta PENDING e compare tra quelle «in attesa» con «Esegui», che rifà anche le azioni già fatte.
- Dove: `shared/automation/src/commonMain/kotlin/it/matteopinna/myroutines/automation/engine/AutomationEngine.kt:91-105` (`confirm`), `:119-124` (`handle`), `:136-154` (`execute`); `.../presentation/AutomationSettingsSection.kt:61-71`
- Scenario: una regola «al completamento di X crea l'attività Y» con conferma. L'utente tocca due volte «Esegui»: Y viene creata due volte.
- Effetto: azioni doppie (attività, cambi di stato) sul dispositivo che esegue la regola, poi sincronizzate.
- Perché non è già coperto: i test del motore non provano due `confirm` concorrenti né l'interruzione a metà. L'ADR 0023 §3 copre i doppioni tra dispositivi, non questi.
- Correzione proposta: segnare la riga come in esecuzione con un UPDATE condizionale (`… WHERE id=? AND status='PENDING'`) prima di eseguire, e procedere solo se ha cambiato una riga. Mettere `confirm` sotto lo stesso `lock`. Uno stato nuovo nel registro solo locale non cambia il formato di sync. Test: due `confirm` in parallelo, una sola esecuzione.

### Area A10: Android contro Windows

### E-A10-1: L'istanza unica su Windows non funziona: si possono aprire due app sullo stesso database
- Gravità: S2
- Tipo: piattaforma
- Prova: lettura del codice. `SingleInstance.acquire` usa `FindAtomW` e `AddAtomW` (`SingleInstance.kt:29`, `:33`), che lavorano sulla tabella degli atom **locale del processo**. Gli atom visibili tra processi sono `GlobalFindAtom` e `GlobalAddAtom`, mentre il prefisso `Local\` vale per gli oggetti del kernel, non per gli atom. Un secondo avvio trova sempre la tabella vuota e prosegue. Anche l'inoltro è rotto: la finestra "owner" è una `Window` AWT mai mostrata e senza titolo, quindi `FindWindowW(null, OWNER_TITLE)` (`:30`) non la trova. `GetMessageW` gira su un thread che non possiede quella finestra (`:41-55`). Il commento di `Main.kt:36-37` ("forwards its command line") non corrisponde al codice.
- Dove: `SingleInstance.kt:25-60` (`acquire`, `startOwner`, `raiseWindows`); `Main.kt:38`.
- Scenario: doppio clic sull'icona mentre MyRoutines è già nella tray, oppure avvio automatico più un avvio manuale.
- Effetto: due processi sullo stesso `%APPDATA%\MyRoutines`, con due icone nella tray. Ogni avviso dei timer suona due volte, con due toast e due voci nel centro. Due motori di sync e Calendar lavorano sullo stesso dispositivo. Le notifiche di modifica di SQLDelight non passano da un processo all'altro, quindi una finestra mostra dati vecchi. Possibili errori `SQLITE_BUSY` in scrittura. Le scorciatoie globali risultano occupate nella seconda istanza. La porta 8770 dell'accesso Google è occupata.
- Perché non è già coperto: nessun test (codice solo Windows), nessuna voce QA sull'istanza unica.
- Correzione proposta: un mutex con nome (`CreateMutexW("Local\\MyRoutines...")` più `GetLastError == ERROR_ALREADY_EXISTS`), oppure un `FileChannel.tryLock` su un file nella cartella dati. Per l'inoltro: una finestra nativa creata dal thread stesso, o un socket locale. Da provare a mano.

### E-A10-2: Ctrl+Z esegue l'azione della snackbar anche quando si sta scrivendo in un campo di testo
- Gravità: S3
- Tipo: bug
- Prova: lettura del codice. La finestra passa ogni tasto a `keys.handle` in anteprima (`Main.kt:107`), quindi prima del campo che ha il focus. `desktopShortcut` su Ctrl+Z chiama `onUndo` (`DesktopShortcuts.kt:43-45`, nel guscio condiviso). `onUndo` esegue `currentSnackbarData?.performAction()` (`ShellLayouts.kt:67`), cioè qualsiasi azione della snackbar, non solo "Annulla". Le snackbar con azione durano `SnackbarDuration.Long` (`UserMessage.kt:95-100`).
- Dove: `apps/desktop/.../Main.kt:107`; `shared/app/.../shell/DesktopShortcuts.kt:43-45`; `shared/app/.../shell/ShellLayouts.kt:59-68`.
- Scenario: elimini un'attività (snackbar "Annulla"), entro circa 10 secondi scrivi nella ricerca e premi Ctrl+Z per correggere il testo.
- Effetto: l'eliminazione viene annullata, oppure parte un'altra azione della snackbar, e il testo non viene corretto. Ctrl+A è a posto: passa per `onKeyEvent` dopo il campo.
- Perché non è già coperto: `DesktopShortcutsTest.ctrlZIsUsedOnlyWhenThereIsSomethingToUndo` prova la funzione da sola, senza un campo con il focus.
- Correzione proposta: spostare Ctrl+Z in `handleUnused`, come Ctrl+A, e far scattare solo una snackbar di tipo `undo`.

### Area A11: Sicurezza e privacy

### E-A11-1: «Revoca accesso» non toglie l'accesso alle API Google, e un dispositivo uscito da Firebase torna a scrivere senza turno
- Gravità: S2
- Tipo: analisi non evidenziata
- Prova: lettura del codice
- Dove:
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/engine/SyncCoordinator.kt:175-183` (`fail`: `auth.signOut()`).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/auth/FirebaseAuth.kt:124-128` (`endSession`: cancella solo la sessione Firebase).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/GoogleWriterGate.kt:34, 59` (`shared` falso, quindi `Claim.LocalOnly` senza turno).
  - `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/TasksCoordinator.kt:166-170` (`claimWriter`) e `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/tasks/GoogleTasksSync.kt:27-28`.
  - Gli accessi Google su Windows restano in file DPAPI (`DesktopGoogleTokens.kt:30-33`).
- Scenario: PC perso, revocato da un altro dispositivo. Firestore lo rifiuta e l'app chiude la sessione Firebase. Gli accessi Google (Calendar, Tasks, Drive) restano validi. Se `google_tasks.device` indica ancora quel PC, il PC continua a scrivere su Google Tasks fuori dal turno, in parallelo con gli altri dispositivi e con dati locali che non si aggiornano più. La lettura dei nomi delle liste avviene sempre (`GoogleTasksSync.kt:27`).
- Effetto:
  - Privacy: il dispositivo revocato continua a leggere e scrivere Tasks, Calendar e Drive dell'utente.
  - Concorrenza: possibili doppioni o riaperture su Google.

  I limiti dell'ADR 0026 parlano solo di rientrare con un nuovo accesso, non dei token Google.
- Perché non è già coperto: `SyncDeviceRevocationTest` prova solo Firestore. ADR 0026 «Limiti» e `docs/setup-account.md` §2.4 non lo dicono.
- Correzione proposta:
  - Con `AccessDenied`, cancellare anche gli accessi Google locali (`tokens.revoke()` per Calendar, Tasks e Drive) e liberare `google_tasks.device` se è questo dispositivo.
  - Dopo un'uscita da Firebase, non trattare un dispositivo già distribuito come «LocalOnly».
  - Scrivere il limite nell'ADR 0026: per un telefono rubato serve togliere l'accesso dall'account Google.

### E-A11-2: il testo del blocco promette avvisi sempre nascosti a schermo bloccato, il codice dipende da un'impostazione di Android
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice
- Dove: `shared/app/src/commonMain/composeResources/values/strings.xml:263` (`lock_setting_hint`: «Gli avvisi non mostrano il contenuto a schermo bloccato»), traduzioni alla stessa riga in values-en e values-es; `shared/notifications/src/androidMain/kotlin/it/matteopinna/myroutines/notifications/platform/LockScreenVersion.kt:9-21` (`VISIBILITY_PRIVATE` + `publicVersion`).
- Scenario: Android con «Mostra tutti i contenuti delle notifiche» attivo e blocco dell'app acceso. Il promemoria mostra il titolo dell'attività sulla schermata di blocco.
- Effetto: l'utente si fida di una protezione che non c'è.
- Perché non è già coperto: l'ADR 0030 descrive correttamente il comportamento («che il sistema mostra se nelle sue impostazioni i contenuti sensibili sono nascosti»), il testo dell'interfaccia no.
- Correzione proposta: correggere il testo nelle tre lingue («…se nelle impostazioni di Android i contenuti sensibili sono nascosti»), oppure usare `VISIBILITY_SECRET` o la versione generica come notifica principale quando il blocco è acceso.
- Fonte della richiesta: ADR 0030, «Realizzazione», punto «Notifiche».

### E-A11-3: l'ADR 0026 dice che il Realtime Database non controlla le revoche, ma ora le controlla
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice
- Dove: `docs/adr/0026-revoca-dispositivi.md` («Limiti», terzo punto), `firebase/database.rules.json` (regole su `revoked`), `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/FirebaseRealtimeSyncSignal.kt:76-80` (`revoke`), `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/engine/SyncEngine.kt:135`.
- Scenario: chi legge l'ADR crede che il segnale resti aperto a un dispositivo revocato.
- Effetto: nessun effetto sui dati.
- Perché non è già coperto: l'ADR non è stato aggiornato quando la revoca è stata estesa al Realtime Database.
- Correzione proposta: aggiornare il punto dei limiti e `docs/setup-account.md` §2.5, che parla solo dello stesso UID.

### E-A11-4: gli errori dello stream del Realtime Database vengono ignorati senza registro
- Gravità: S4
- Tipo: errore silenzioso
- Prova: lettura del codice
- Dove: `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/remote/FirebaseRealtimeSyncSignal.kt:44-56` (`observe`: `catch (_: Exception) { delay }`).
- Scenario: regole non pubblicate, URL sbagliato o dispositivo revocato: lo stream fallisce, riprova ogni 5 minuti per sempre e non scrive nulla.
- Effetto: la sync in tempo reale non funziona e la diagnostica non lo mostra.
- Perché non è già coperto: nessun test dell'osservatore con errori.
- Correzione proposta: `logger.warn` (solo la classe dell'errore: gli URL dello stream contengono `?auth=`), e fermarsi sui 401 ripetuti.

### Area A12: Contrasti tra richieste, decisioni, documenti e codice

**Tabella dei contrasti**

| # | Fonte e data | Cosa chiede | Dove vive nel codice | Esito |
|---|---|---|---|---|
| 1 | PIANO «Decisioni già prese», 2026-12-04 | Re-ingegnerizzazione R1-R8 | Commit #176-#215; R5 lasciato `[ ]` di proposito | coerente |
| 2 | PIANO «Decisioni già prese», 2026-12-03 | ADR 0018 strada A (progetti in un modulo) | `:shared:feature:projects` dipende da `tasks` | coerente |
| 3 | PIANO «Decisioni già prese», 2026-12-03 | ADR 0017 parte 2 (IA) ferma finché non si verifica che OpenRouter sia gratuito | nessun client OpenRouter in `shared/` | coerente (non implementata per scelta) |
| 4 | PIANO «A carico di Matteo» r.360 | «Rivedere le tre scelte sui dati dell'ADR 0016» | La scelta 2 di 0016 (r.82, «la durata toglie da Tasks») non vale più: `TaskPlacement.kt:18-28` decide in base al giorno | in conflitto con una decisione successiva (0046/0056/0057), vedi E-A12-6 |
| 5 | PIANO «A carico» r.362 / STATO r.30 | Abilitare la Tasks API e lo scope | Lo scope `TasksAccess.kt:4` è nel codice; dalle segnalazioni del 2026-12-18 su Tasks sembra già fatto | sospetto che la voce sia superata (domanda 6) |
| 6 | PIANO «Più avanti» r.323 | «Da decidere la cancellazione dei dati nel cloud» | Già fatta: ADR 0034, `ResetCard.kt:37`, stringa `reset_cloud` | voce superata (E-A12-8) |
| 7 | PIANO «Più avanti» r.326 / STATO r.30 | Tragitti con openrouteservice; Matteo crea la chiave | ADR 0050: Google Maps è primario e ORS è di riserva (`MYROUTINES_GOOGLE_MAPS_KEY` in `release.yml:22`) | implementata in modo diverso (documenti non aggiornati) |
| 8 | PIANO «Più avanti» r.330 | Merge per campo (ADR 0042), Matteo pubblica le regole RTDB | `database/sync/SyncMerger`, `sync_base` | coerente; la pubblicazione delle regole resta a Matteo |
| 9 | PIANO «Note tecniche» r.346-347 | Serie Google: EXDATE con il vecchio orario; eliminare tocca solo la singola volta | `GoogleEventRemoval.kt:28-38` (`repository.delete(id)` senza ambito), `GoogleEventEditorViewModel.kt:193-195` | nota ancora vera; in conflitto con la richiesta del 2026-12-11 (riga 33) |
| 10 | PIANO «Punti chiusi» r.380 | ADR 0051 «[x] (… in PR)» | unito con #340 | testo superato (E-A12-8) |
| 11 | PIANO «Da fare dopo i mockup» r.197 | Contatore dell'Inbox nella barra laterale | `ShellLayouts.kt:147`, `SyncPresentation.kt:124` (`inboxToSort()`) | già fatto, voce superata |
| 12 | PIANO Sequenza r.36 [x] | Orari in minuti limitati a 0-1439 | `core/time/TimeUnits.kt:24-27` (`timeOfMinute` con `coerceIn`), usato dai 5 file citati | coerente |
| 13 | PIANO Sequenza r.31 [ ] | `PlannerNotices` senza test | nessun `*Test*.kt` lo cita | coerente (aperto) |
| 14 | PIANO r.139 / registro 2026-12-18 11:05 | «Nessun file tracciato supera le 200 righe» | `SyncCoordinator.kt` ha 204 righe (commit `1f3d8a45`, #373) | in conflitto con REGOLE §3 (E-A12-10) |
| 15 | Mappa S1 (2026-12-01) e «Scostamenti» r.46 | Sync LWW per riga, da preservare | ADR 0042 (2026-12-07) introduce il merge per campo | implementata in modo diverso, mappa non aggiornata (E-A12-7) |
| 16 | Mappa S2 (2026-12-01) | Senza durata = elemento Tasks; con durata = evento | `TaskPlacement.kt:18-28`, `TaskCopies.kt:25-55` (decide il giorno pianificato, non la durata) | implementata in modo diverso (superata da 0056/0057), mappa non aggiornata |
| 17 | Mappa S3 | Google Tasks reintegrato, bidirezionale, più liste | `sync/tasks/*` | coerente |
| 18 | Mappa S5 | «Rimuovi dalla lista» | superata da ADR 0026/0059 (Revoca ed Escludi) | coerente (dichiarata superata) |
| 19 | Mappa S9 / memoria 2026-12-01 | IA nel Planner (massimo 200 richieste al giorno) | assente | non implementata, posticipata (Matteo, 2026-12-06); la mappa r.36 dice «esclusa» |
| 20 | Mappa S10 | Cestino | ADR 0014, #146 | coerente |
| 21 | Mappa S11 / memoria 2026-12-07 «niente PIN né cifratura» | Solo la protezione del dispositivo, database in chiaro | nessuna libreria di cifratura in `libs.versions.toml` né nei `build.gradle.kts`, nessun PIN; `SettingKeys.kt:65-66` (blocco per dispositivo) | coerente con l'ADR 0030 (il nome del file è spiegato nell'ADR); la colonna Seguito («Privacy Center più avanti») è superata |
| 22 | Mappa S12 | Motore Trigger → Azioni; «restano innesco da luogo e da eventi» | ADR 0044 (#252) li ha fatti | mappa non aggiornata |
| 23 | Mappa S13, S6, S7, S8, S14 | Export, Duplica, lingue, stili del Planner, campi personalizzati | ADR 0031, 0032, #150 | coerenti |
| 24 | ADR 0049 (2026-12-10) e 0046 r.90 | Orari del giorno, riposo e orari senza proposte come «impostazioni del dispositivo» | `SettingsPlannerHours.kt:15,55`, `SqlPlannerPlacements.kt:98` sotto il prefisso `planner.`, condiviso in `SettingKeys.kt:164` | in conflitto con l'ADR 0053 (più recente); il codice segue la 0053 (E-A12-1) |
| 25 | ADR 0053 (2026-12-11) | Impostazioni condivise, salvo quelle della macchina | `SettingKeys.kt:155-184` | coerente |
| 26 | ADR 0046 r.5, 36, 41 (2026-12-08/10) | Instradamento per durata o tabella per tipo | sostituito dal codice 0057 | ADR non aggiornato (E-A12-2) |
| 27 | ADR 0048 (2026-12-10) | Brevi con orario anche come evento con prefisso «Attività: » e colore; la task resta su Tasks | Prefisso e colore tolti in #357 (`3419525c`: via `TASK_PREFIX`, `TASK_COLOR`, `DEFAULT_TASK_PREFIX`); `TaskCopies.kt:35` manda il titolo nudo | implementata in modo diverso, senza decisione registrata (E-A12-3) |
| 28 | ADR 0056 (2026-12-11) | Programmata = evento; «torna su Tasks con il suo giorno»; «le singole con il solo giorno restano su Tasks»; «testo davanti al titolo» | `TaskPlacement.kt:30-31` (solo la scadenza esplicita), `TaskCopies.kt:29` (il solo giorno va su Calendar) | in conflitto con la 0057, non marcato come sostituito (E-A12-2) |
| 29 | ADR 0057 (2026-12-11, eccezione del 2026-12-18) | Solo giorno → giornata intera; scadenza solo esplicita; cancellazioni remote; evento doppio tolto | `TaskCopies.kt:25-55`, `TaskPlacement.kt`, `TaskCopyDeletions.kt:18-40` | coerente |
| 30 | ADR 0052, 0055 | Serie come un solo evento ricorrente, «✓ » sulle volte | `SeriesEvents.kt`, `TaskCopies.kt:13,35` | coerente; il manuale r.317 è diverso (E-A15-3) |
| 31 | ADR 0058 (2026-12-12) | Calendario «Attività programmate»; elezione automatica con timeout | `CopySettings.kt:48-55`, `CopyPresence.kt:53-61`, selettore 6/12/24/48 ore in `GoogleCopyParts.kt:35` | coerente da sola, ma vedi la riga 32 |
| 32 | ADR 0059 (2026-12-12) | Presa condivisa di 2 minuti, prima l'origine, failover | `GoogleWriterGate.kt:34`, `GoogleCopier.kt:77` (`distributedWriter \|\| presence.isCopier`) | in conflitto parziale con la 0058: il timeout in ore resta visibile e governa ancora `TaskCopyDeletions.kt:40` (E-A12-4) |
| 33 | Memoria «Ripetizioni future» (2026-12-11) e «Planner e modifica rapida» (2026-12-11) | Per le cose ripetute chiedere sempre solo questa / tutte / successive, ovunque | Eventi app: `EventEditor.kt:127` sì. Eventi Google: eliminazione senza ambito (`GoogleEventRemoval.kt:35`) | non implementata per l'eliminazione delle serie Google (E-A12-5) |
| 34 | Memoria «Colori, calendario, Tasks» (2026-12-10) | «Niente orario nel titolo» di Google Tasks | `TaskSnapshot.kt:36` (solo il titolo) | coerente; nessun contrasto con le etichette (ADR 0047 usa `eventLabelId`, non il titolo) |
| 35 | Memoria «Luoghi da Google Calendar» (2026-12-11) | Massimo 40 ricerche al giorno e solo eventi futuri: scelte di Claude da confermare | ADR 0051 | in attesa di conferma (domanda 5) |
| 36 | Memoria «Revisione calendario 2026-12-15» | Non fatte restano come storico; Si salta / Resta in ritardo; tragitti che seguono | PIANO r.26-40, `TaskCopies.kt:54-55` | coerente; i seguiti sono aperti nel PIANO r.33-39 |
| 37 | Memoria «PR 369», 5 punti deboli (2026-12-17) | Correggerli | PIANO r.16 [x] (#375); dichiarati ancora aperti: orologio del dispositivo e nota di Tasks locale | coerente (seguito dichiarato) |
| 38 | ADR 0050 r.3, ADR 0051 r.3 | Stato che inizia con «proposto … Accettato con il merge» | codice su `main` (#325, #340) | ambiguo rispetto a REGOLE §2 (E-A12-9) |
| 39 | ADR 0013 | Sostituito da 0016 | — | coerente |
| 40 | ADR 0049 (tipo di giornata tolto) | Condizioni e azioni «Tipo di giornata» tolte dalle scelte, ma visibili se già salvate | solo etichette in `AutomationLabels.kt:54` e `ConditionFields.kt:119` | coerente (verificato solo l'uso delle etichette) |

### E-A12-1: orari del giorno, riposo e orari senza proposte: l'ADR dice «del dispositivo», il codice li sincronizza
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. `SettingsPlannerHours.kt:15-16,55` scrive `planner.rest*` e `planner.hours.*`; `SqlPlannerPlacements.kt:98` scrive `planner.blocked.*`. `SettingKeys.kt:164` mette `planner.` tra i prefissi condivisi e `deviceOnly` (r.172-184) non li esclude.
- Dove: `docs/adr/0049-orari-del-giorno-al-posto-del-tipo.md:9` («Sono impostazioni del dispositivo»; «il riposo è uno solo», ma oggi vale per data, giorno della settimana o tutti i giorni); `docs/adr/0046-attivita-impegni-eventi.md:90`; `docs/manuale.md:162` («Resta su questo dispositivo») contro `docs/manuale.md:858` («viaggiano … Planner (orari, riposo e orari senza proposte compresi)»).
- Scenario: Matteo imposta sul telefono un riposo diverso per una data, pensando che resti lì come dice il manuale.
- Effetto: anche il Planner del PC cambia; il manuale si contraddice da una sezione all'altra.
- Perché non è già coperto: l'ADR 0053 non nomina la 0049 né la 0046; nessun test controlla che queste chiavi siano condivise.
- Correzione proposta: aggiungere a 0049 e 0046 una nota «superato dalla 0053»; correggere il manuale r.162 (e «il riposo è uno solo»).
- Fonte della richiesta: ADR 0049 (2026-12-10) contro ADR 0053 (2026-12-11, merge #342). Vale la 0053, più recente e accettata con il merge.

### E-A12-2: la catena 0046 → 0048 → 0056 → 0057 non è marcata come sostituita
- Gravità: S4
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. `TaskPlacement.kt:18-31` e `TaskCopies.kt:25-55` applicano la 0057: il solo giorno diventa evento di giornata intera e a Tasks va solo la scadenza esplicita.
- Dove: `0046:5` («su Calendar solo le attività sopra i 15 minuti»), `0046:41` (tabella: «con giorno, Tasks con due = giorno»); `0056:7` («torna su Tasks, con il suo giorno»), `0056:33` («le singole con il solo giorno restano su Tasks»); `0057:50` dice che 0046 e 0056 «vanno aggiornati o sostituiti», ma nessuna delle due è stata toccata.
- Scenario: un agente legge la 0046 o la 0056 e riporta su Tasks le attività con il solo giorno, o manda il giorno pianificato come `due`.
- Effetto: regressione sul routing di Google; oggi nessun effetto per l'utente.
- Perché non è già coperto: la verifica della documentazione del 2026-12-18 10:35 non ha toccato gli ADR.
- Correzione proposta: intestazione «parzialmente sostituito dalla 0057 (routing per giorno, scadenza esplicita)» in 0046, 0048 e 0056; nella 0016 una nota sul punto 2.
- Fonte della richiesta: ADR 0057 (2026-12-11, approvato da Matteo).

### E-A12-3: prefisso «Attività: » e colore degli eventi delle attività tolti senza una decisione scritta
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice e della storia. Il commit `3419525c` (#357) toglie `TASK_PREFIX`, `DEFAULT_TASK_PREFIX = "Attività: "` e `TASK_COLOR` da `CopySettings.kt`, la stringa `task_events_prefix` e il campo dell'interfaccia. `TaskCopies.kt:35` manda il titolo senza testo davanti; nel codice non c'è più nessun prefisso.
- Dove: `docs/adr/0048-…:9` e `docs/adr/0056-…:11` lo descrivono ancora; l'ADR 0058 non ne parla; `CHANGELOG.md:154` (0.12) lo annunciava; nel manuale è stato tolto.
- Scenario: Matteo cerca nelle impostazioni il testo e il colore delle attività su Google Calendar.
- Effetto: le attività compaiono in Google Calendar come normali eventi, senza segno né colore proprio; un'impostazione chiesta e approvata è sparita.
- Perché non è già coperto: l'ADR 0058 riguarda la destinazione e i dispositivi, non dice nulla del prefisso; nessuna voce di QA.
- Correzione proposta: chiedere a Matteo. Se vuole il prefisso, ripristinare `task_prefix` e il colore o l'etichetta (impostazioni condivise, nessuna migrazione). Se no, scrivere nella 0058 che sono stati tolti e aggiornare 0048 e 0056.
- Fonte della richiesta: memoria «Colori, calendario, Tasks», 2026-12-10, punto 7(b): «approvato da Matteo: … con impostazioni (attivazione, calendario, prefisso, colore/etichetta)»; ADR 0048.

### E-A12-4: «Passa a un altro dispositivo dopo 6-48 ore» convive con la presa di 2 minuti e regola ancora le cancellazioni remote
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice, effetto da confermare.
  - `GoogleCopier.kt:77`: con Firebase collegato (`GoogleWriterGate.kt:34`) la copia la fa chi ha la presa, a prescindere dal timeout.
  - `TaskCopyDeletions.kt:40` usa ancora `presence.isCopier()` (`CopyPresence.kt:53-61`), cioè l'elezione dell'ADR 0058 col timeout in ore.
  - L'interfaccia offre ancora 6/12/24/48 ore: `GoogleCopyParts.kt:35`, stringa `copy_timeout` in `strings.xml:130`.
- Dove: `docs/manuale.md:680`, `docs/adr/0058-…:17`, `docs/adr/0059-…` (sezione «Implementazione»).
- Scenario: il dispositivo eletto con la 0058 è spento. Matteo cancella su Google la copia di un'attività.
- Effetto (sospetto): l'attività resta programmata finché quel dispositivo non torna, o fino a 24 ore, anche se un altro dispositivo pronto ha la presa. In più l'impostazione in ore non dice cosa governa davvero.
- Perché non è già coperto: nessun test incrocia la presa distribuita con `TaskCopyDeletions`; QA §132 non c'è ancora.
- Correzione proposta: con la sync condivisa, far gestire le cancellazioni remote a chi ha la presa (o a ogni writer, in modo idempotente); nascondere o rinominare il timeout quando c'è il writer condiviso; test con due dispositivi finti.
- Fonte della richiesta: ADR 0059 (2026-12-12): «fare subentrare un dispositivo pronto».

### E-A12-5: eliminare dall'app un evento di una serie Google non chiede «solo questa / successive / tutte»
- Gravità: S3
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. `GoogleEventEditorViewModel.kt:193-195` chiama `deleteEvent(repository, eventId, …)`; `GoogleEventRemoval.kt:28-38` fa `repository.delete(id)` senza ambito, mentre l'editor degli eventi dell'app lo chiede (`EventEditor.kt:127`).
- Dove: `docs/PIANO.md:347` (nota tecnica del 2026-12-07, «non urgente»).
- Scenario: Matteo apre una volta di una serie di Google Calendar ed elimina.
- Effetto: sparisce solo quella volta; per fermare la serie deve andare su Google.
- Perché non è già coperto: la nota del PIANO è precedente alla richiesta del 2026-12-11 e la classifica «non urgente».
- Correzione proposta: stesso dialogo d'ambito del salvataggio (`GoogleEditorQuestions.choosing`), usando `GoogleSeriesCut` / `GoogleFollowingSeries` già presenti; portare la nota nella Sequenza del PIANO.
- Fonte della richiesta: memoria «Ripetizioni future», 2026-12-11 («va sempre chiesto solo questa / tutte / successive») e memoria «Planner e modifica rapida 2026-12-11» («serie ripetute chiedono … ovunque»).

### E-A12-6: ADR 0016, «Da rivedere prima del merge» punto 2 superato ma ancora tra i compiti di Matteo
- Gravità: S4
- Tipo: contrasto con richiesta o ADR
- Prova: lettura del codice. Il routing dipende da `planned_date` (`TaskPlacement.kt:18-28`), non dalla durata.
- Dove: `docs/adr/0016-google-tasks.md:82`, `docs/PIANO.md:360`.
- Scenario: Matteo «rivede le tre scelte» e approva la 2, che il codice non applica più.
- Effetto: una decisione su una regola che non esiste più.
- Perché non è già coperto: la 0046 dice di sostituire solo la sezione «Quali liste e quali attività».
- Correzione proposta: nota nella 0016 («punto 2 sostituito da 0046/0056/0057»); togliere la voce dal PIANO o ridurla ai punti 1 e 3.
- Fonte della richiesta: ADR 0057 (2026-12-11).

### E-A12-7: mappa di implementazione non allineata su S1, S2, S11, S12, §7 e §8
- Gravità: S4
- Tipo: documentazione
- Prova: lettura dei documenti e degli ADR. ADR 0042 è il merge per campo; il Privacy Center è fatto (ADR 0034, `ResetCard.kt`); gli inneschi da evento e da luogo ci sono (ADR 0044); Maps è primario (ADR 0050); l'IA è posticipata, non esclusa (PIANO r.155, r.291).
- Dove: `implementation-map-v0.3.md:46` (preservare LWW per riga), `:60` (S1), `:64` (S2), `:72` (S11, «Privacy Center più avanti»), `:73` (S12, «restano innesco da luogo e da eventi»), `:36` («esclusa»), `:41` (solo openrouteservice).
- Scenario: un agente si fida della mappa (REGOLE §2, quarta fonte) e «ripristina» il comportamento LWW per riga o riapre lavoro già fatto.
- Effetto: decisioni prese su dati superati.
- Perché non è già coperto: la verifica del 2026-12-18 10:35 ha toccato solo la riga di intestazione.
- Correzione proposta: aggiornare quelle righe con il rimando agli ADR 0042, 0034, 0044, 0050 e 0056/0057.
- Fonte della richiesta: scelte di Matteo del 2026-12-01 (S1-S15) e decisioni successive del 2026-12-07 e del 2026-12-10.

### E-A12-8: voci del PIANO superate
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `ResetCard.kt:37` con «Cancella i dati nel cloud»; `ShellLayouts.kt:147` con il contatore dell'Inbox; #340 unita.
- Dove: `docs/PIANO.md:323` («Da decidere la cancellazione dei dati nel cloud»), `:197` (contatore Inbox «da fare»), `:326` (ORS, «Matteo crea la chiave»: Maps è primario), `:380` («in PR»).
- Scenario: Matteo o un agente riprende come aperto un punto già fatto.
- Effetto: lavoro o domande inutili.
- Perché non è già coperto: la verifica del 2026-12-18 si è fermata alla Sequenza.
- Correzione proposta: spuntare o togliere queste voci, con il rimando ad ADR 0034, G5 e #340.
- Fonte della richiesta: ADR 0034 (2026-12-07); ADR 0050 (2026-12-10).

### E-A12-9: ADR 0050 e 0051 con stato che inizia con «proposto»
- Gravità: S4
- Tipo: documentazione
- Prova: lettura dei documenti. Il codice è su `main` (#325, #340).
- Dove: `docs/adr/0050-…:3`, `docs/adr/0051-…:3`.
- Scenario: lettura veloce dello stato degli ADR.
- Effetto: sembrano non approvati, contro REGOLE §2.
- Perché non è già coperto: gli altri ADR usano la forma «accettato (…); proposto (…)», questi due l'ordine inverso.
- Correzione proposta: «Stato: accettato (merge #325 / #340)», poi la storia.
- Fonte della richiesta: REGOLE §2.

### E-A12-10: `SyncCoordinator.kt` sopra le 200 righe subito dopo la divisione
- Gravità: S4
- Tipo: contrasto con richiesta o ADR
- Prova: eseguita. `git ls-files '*.kt' '*.kts' | xargs wc -l` dà 204 righe, unico file oltre la soglia. L'ultimo commit che lo tocca è `1f3d8a45` (#373, che ha aggiunto `afterPass`).
- Dove: `shared/sync/src/commonMain/kotlin/it/matteopinna/myroutines/sync/engine/SyncCoordinator.kt`; `docs/REGISTRO_ATTIVITA.md:11` («nessun file tracciato supera le 200 righe»); `docs/PIANO.md:139`.
- Scenario: nessun effetto per l'utente.
- Effetto: regola di progetto violata e registro non più vero.
- Perché non è già coperto: nessun controllo automatico sulla lunghezza dei file.
- Correzione proposta: spostare `afterPass` in un file a parte; eventualmente un test di lunghezza accanto a `RepositoryEncodingTest`.
- Fonte della richiesta: REGOLE §3; memoria «Pulizia del codice» (2026-12-05: «nessun file oltre le 200 righe … da mantenere»).

### Area A13: Interfaccia, testi, lingue, accessibilità

### E-A13-1: azioni distruttive con un tocco, senza conferma né Annulla, su dati che non vanno nel Cestino
- Gravità: S2
- Tipo: logica (azione distruttiva senza conferma)
- Prova: lettura del codice
- Dove: `feature/tasks/.../places/PlacesScreen.kt:152` → `PlaceViewModel.kt:103-104` (tragitto/movimento, `SqlPlaceRepository.kt:90-94`); `notifications/.../NotificationSettingsSection.kt:99-105` → `NotificationSettingsViewModel.kt:86` (periodo di silenzio); `NotificationCenterScreen.kt:121` → `NotificationCenterViewModel.kt:124` («Elimina le lette», in blocco) e `NotificationCenterViewModel.kt:101` (una voce). `TrashKind` (`database/trash/Trash.kt:18-29`) non comprende movimenti, periodi di silenzio e notifiche.
- Scenario: Luoghi > tocco sul cestino di un tragitto, oppure Centro notifiche > «Elimina le lette».
- Effetto: il dato sparisce subito. Movimenti e periodi di silenzio spariscono anche dagli altri dispositivi, perché il soft delete si sincronizza. Non c'è un «Annulla» e la voce non compare nel Cestino.
- Perché non è già coperto: per le altre eliminazioni c'è una conferma (luoghi, modelli, traguardi di progetto, etichette) oppure un `UserMessage(undo=…)` (Inbox, note, obiettivi, attività in blocco). Per queste tre nessun test.
- Correzione proposta: aggiungere `UserMessage(..., undo = restore)`, con un `restore` nel repository, oppure un AlertDialog come chiedono le linee guida («Conferme distruttive sempre in un AlertDialog»). Test del ViewModel: elimina, poi Annulla, poi riga di nuovo viva.
- Fonte della richiesta: `docs/design/linee-guida-stile.md`, sezione Android > Interazione.

### E-A13-2: nomi di mesi e giorni scritti solo in italiano anche in inglese e spagnolo
- Gravità: S3
- Tipo: contrasto con ADR
- Prova: lettura del codice
- Dove: `feature/calendar/.../presentation/Labels.kt:52-71`, usati alle righe 73-128 (`longLabel`, `periodLabel`, testata del Calendario); `feature/analytics/.../presentation/Labels.kt:43-61`, `ChartAxisLabels.kt:34`, `Charts.kt:140`; `feature/projects/.../ProjectCalendarPanel.kt:28`, `ProjectCalendarPanelMonths.kt:5-16`, `ProjectMonthViews.kt:47`; `feature/routines/.../Labels.kt:60`; `feature/tasks/.../tasks/TimelineHeader.kt:35,74`; `notifications/.../QuietPeriodDialog.kt:40-42`; `apps/android/.../widget/ListWidgets.kt:55` (`Locale.ITALY`); `feature/calendar/.../Commitments.kt:50` (data ISO grezza `${item.start.date}`).
- Scenario: lingua inglese o spagnola, poi si apre Calendario, Statistiche, il calendario di un progetto, il widget Android o il dialogo «Ore silenziose».
- Effetto: testate come «giovedì 26 novembre» e assi come «gen feb» dentro un'interfaccia in inglese. Nell'elenco degli impegni compare «2026-12-18 09:00».
- Perché non è già coperto: `core/time/DateLabels.kt:13-56` ha già `monthLabel` e `shortDateLabel` nelle tre lingue con `AppLanguage`, ma questi moduli non li usano. `TranslationsTest` controlla solo `strings.xml`.
- Correzione proposta: spostare le liste in `core/time/DateLabels.kt` (giorni, mesi, abbreviazioni, iniziali) scelte per `AppLanguage` e usarle ovunque. Test: `DateLabelsTest` per en ed es, più un test architetturale che vieti `"gennaio"` e `"lun"` fuori da `core/time`.
- Fonte della richiesta: ADR 0032 («date brevi … usano `AppLanguage.pick`»).

### E-A13-3: testo bianco sotto il contrasto AA su eventi e attività colorati
- Gravità: S3
- Tipo: accessibilità (contrasto)
- Prova: eseguita, con un calcolo python della luminanza WCAG sulle tavolozze del codice. Su 12 colori di `Palette.chart`, 9 sono sotto 4,5:1 (per esempio `#84CC16` a 1,98 e `#F59E0B` a 2,15). Su 25 colori di `CalendarLabelPalette`, 14 sono sotto 4,5:1 (per esempio `#F09300` a 2,37).
- Dove: `feature/calendar/.../presentation/Colors.kt:67` (`LIGHT_FILL = 0.5f`), `:71` (`solid`), applicato agli eventi (`:20`), ai Google (`:52`) e alle attività pianificate (`:95`).
- Scenario: un evento con etichetta verde lime, ambra o ciano.
- Effetto: il titolo bianco su fondo chiaro si legge male. Con il nero si arriverebbe da 5 a 10:1.
- Perché non è già coperto: `ContrastTest` controlla solo i ruoli del tema, gli accenti, i colori semantici e i bordi. Non controlla `solid()`.
- Correzione proposta: scegliere fra bianco e nero quello con il contrasto maggiore (soglia di luminanza circa 0,179). Test che per ogni colore delle due tavolozze verifichi un contrasto di almeno 4,5.

### E-A13-4: Planner su finestra larga ma bassa, o con testo grande: gli avvisi schiacciano la giornata
- Gravità: S3
- Tipo: piattaforma / layout
- Prova: sospetto (lettura del codice, da confermare a schermo)
- Dove: `feature/calendar/.../planner/PlannerScreen.kt:74-104`, una `Column` senza scorrimento in cui `wide` dipende solo dalla larghezza (`:30`, 900 dp). `PlannerNotices.kt:53-55` in modalità larga mostra sempre tutti gli avvisi. I pannelli prendono il resto con `weight(1f)` (`PlannerPanes.kt:67,80,97`). La colonna dell'ora è fissa a 56 dp (`TimelineRowViews.kt:95`).
- Scenario: Windows, finestra 1000×600 o portatile 1366×768, testo «Più grande», un giorno con domanda sugli orari più avvisi di sovrapposizione più spostamenti proposti.
- Effetto: la griglia o l'elenco del giorno restano alti pochi pixel o spariscono, e gli avvisi in fondo vengono tagliati. È lo stesso problema segnalato da Matteo in `docs/20261208_Problematiche_MyRoutines.md:6` («nessuno spazio per vedere la programmazione del giorno»). Con testo grande «09:00» va a capo nella colonna da 56 dp.
- Perché non è già coperto: nessun test di layout. QA 1039 e 1047 riguardano Calendario e barra, non il Planner.
- Correzione proposta: in modalità larga mettere anche gli avvisi nel pulsante richiudibile, oppure renderli scorrevoli con un'altezza massima. Decidere `wide` anche in base all'altezza. Rendere la colonna dell'ora `widthIn(min = 56.dp)`.
- Fonte della richiesta: `docs/20261208_Problematiche_MyRoutines.md:6`.

### E-A13-5: bersagli sotto 48 dp per spuntare un'attività e per eliminare una vista salvata
- Gravità: S3
- Tipo: accessibilità
- Prova: lettura del codice. L'effetto sul tocco reale è un sospetto, perché l'espansione automatica del bersaglio non vale quando la riga madre è a sua volta cliccabile.
- Dove: `feature/calendar/.../TaskChecks.kt:77,85` (valore di partenza 24 dp); da 18 dp in `ItemChip.kt:37` e `TimedItem.kt:97`, da 32 dp in `AgendaRow.kt:63`, `planner/RankedRow.kt:80-81` e `planner/TimelineRowViews.kt:64,97`; `feature/tasks/.../tasks/SavedViewsRow.kt:70` (`IconButton` da 24 dp dentro un chip cliccabile).
- Scenario: su telefono si tocca la casella di un blocco nel Calendario o nel Planner.
- Effetto: si apre l'elemento invece di spuntarlo, oppure lo si spunta per errore.
- Perché non è già coperto: `ClickableRoleTest` controlla il ruolo, non la misura.
- Correzione proposta: area di tocco di almeno 48 dp (`minimumInteractiveComponentSize()`) con la casella visiva da 16 dp. Dove manca lo spazio, nei chip della griglia, spuntare dal dettaglio o dal menu.

### E-A13-6: frasi con un numero senza plurali («Scaduto da 1 giorni»)
- Gravità: S3
- Tipo: testi
- Prova: lettura del codice. Un conteggio con script dà 78 stringhe italiane con `%d` seguito da un sostantivo al plurale, contro 20 `<plurals>` in tutta l'app.
- Dove: `project_due_ago` (projects `strings.xml:173`, usata in `DueText.kt:33`); `streak_weeks` (routines `strings.xml:154`, usata in `StreakLine.kt:30` e `RoutineMetrics.kt:64`); `reason_idle` e `reason_streak_broken` (goals `strings.xml:87,244`, usate in `GoalDetailText.kt:97,125`); `finish_missing_steps` (routines `strings.xml:221`, usata in `FinishParts.kt:74`); `trash_confirm_all_text` (app `strings.xml:229`, usata in `TrashSection.kt:110`); `move_earlier` e `move_later` (calendar `strings.xml:156-157`).
- Scenario: progetto scaduto ieri; serie di 1 settimana; un solo elemento nel Cestino.
- Effetto: «Scaduto da 1 giorni», «1 settimane di fila», «1 elementi spariscono»; in inglese «1 days», «1 weeks».
- Perché non è già coperto: `TranslationsTest` confronta solo chiavi e segnaposto.
- Correzione proposta: convertire in `<plurals>` le stringhe con un conteggio variabile e usare `pluralStringResource`. Si può aggiungere un controllo in `TranslationsTest` che segnali `%1$d` seguito da un plurale fuori da `<plurals>`.

### E-A13-7: circa 590 stringhe morte e copiate tra i moduli tasks e projects
- Gravità: S4
- Tipo: debito tecnico
- Prova: eseguita, con script python che cerca `Res.string.<chiave>` nel modulo. In `feature/projects` 420 chiavi su 615 non sono usate, in `feature/tasks` 154 su 863. Le due cartelle hanno 583 chiavi in comune, 2 delle quali con testo diverso: `editor_estimate` («Stima» contro «Stima (minuti)») e `project_parent`. Altre chiavi senza uso: calendar `profile_*` (7, perché i profili usano `AppLanguage.pick`), `event_saved`, `planner_tab_plan`, `calendar_label_color`; sync `sync_done`; timer `timer_saved` e `log_today`; altre sparse.
- Dove: `shared/feature/projects/src/commonMain/composeResources/values*/strings.xml`, `shared/feature/tasks/src/commonMain/composeResources/values*/strings.xml`.
- Scenario: una traduzione corretta in un modulo resta sbagliata nell'altro.
- Effetto: nessuno visibile oggi; triplica il lavoro di traduzione.
- Perché non è già coperto: nessun test cerca le chiavi non usate.
- Correzione proposta: togliere le chiavi non usate da ogni modulo e aggiungere un test «nessuna chiave senza riferimento».

### E-A13-8: piccoli difetti per i lettori di schermo e simboli emoji
- Gravità: S4
- Tipo: accessibilità
- Prova: lettura del codice
- Dove: pulsanti «−» e «+» senza descrizione e senza il nome del valore in `feature/routines/.../ExceptionsRow.kt:136-141` (`Stepper`) e `StepInputs.kt:48,61` (`MinutesStepper`); `PresetPlanFields.kt:123,132` e `SummaryDialog.kt:63,72` hanno «$title −», che si legge uguale in ogni lingua. `LATE_MARK = "⚠"` (U+26A0, carattere che può comparire come emoji) in `designsystem/.../LateTasks.kt:9`, usato in `calendar/.../Labels.kt:175` e `planner/UnplacedTray.kt:54`.
- Scenario: TalkBack sullo stepper di un passo della routine.
- Effetto: si sente «meno» o «più» senza sapere cosa cambia. Su alcuni Android ⚠ può comparire come emoji a colori.
- Perché non è già coperto: nessun test. ⚠ è documentato nel manuale (`manuale.md:175`).
- Correzione proposta: usare `Icons.Rounded.Remove` e `Add` con `contentDescription` da risorsa («Meno minuti», «Più minuti»). Per ⚠ aggiungere U+FE0E (forma testo), oppure un'icona Rounded dove c'è spazio.

### Area A14: Qualità dei test

### E-A14-1: nessun test di due passate contemporanee sullo stesso dispositivo
- Gravità: S4
- Tipo: test debole (concorrenza)
- Prova: lettura del codice. Con grep risultano 123 `Dispatchers.Unconfined` e 47 `UnconfinedTestDispatcher` nei test; nessun test usa `async`, `launch` paralleli o `Dispatchers.Default` sui coordinatori.
- Dove: `sync/engine/SyncCoordinator.kt:40,92`; `notifications/engine/ReminderEngine.kt:53,76`; nei test `SyncCoordinatorTest.kt`, `ReminderEngineTest.kt`, `ReminderFailedWriteTest.kt`; fixture con dispatcher Unconfined, per esempio `database/RepositoryFixture.kt:27` e `automation/AutomationEngineTestBase.kt:52`.
- Scenario: il supervisore e un allarme avviano insieme il passaggio dei promemoria; WorkManager e «Sincronizza ora» partono nello stesso momento.
- Effetto: se si toglie il `Mutex`, nessun test fallisce. Non è provato che la correzione della notifica doppia (#370) copra tutti i percorsi.
- Perché non è già coperto: Unconfined esegue tutto in sequenza.
- Correzione proposta: test con `StandardTestDispatcher` e due `launch` di `run()` o `pass()`, con una pubblicazione sola o una sola chiamata al cloud.

### E-A14-2: download e invio a più pagine non provati (Firebase e Google Calendar)
- Gravità: S4
- Tipo: test debole
- Prova: lettura del codice. Valori nel codice: `SyncEngine.kt:181-182` (`PAGE_SIZE` 300, `MAX_PAGES` 200), `SyncUpload.kt:65-66` (`BATCH_SIZE` 200, `MAX_BATCHES` 50). Con grep, nessun test crea più di 200 righe. `FakeGoogle.kt:98-100` non restituisce mai `nextPageToken`, mentre `GoogleCalendarApi.kt:30-37,58-84` scorre le pagine.
- Scenario: primo accesso con 1000 attività; calendario con più di 250 eventi.
- Effetto: non sono provati l'avanzamento del cursore tra pagine, l'interruzione a metà e i tetti di 10.000 e 60.000 righe.
- Perché non è già coperto: i fake funzionano, ma i test restano sotto una pagina.
- Correzione proposta: rendere le dimensioni delle pagine parametri del costruttore e testare con pagine da 2: 5 righe, poi interruzione dopo la seconda pagina, poi ripresa senza righe doppie.

### E-A14-3: i dispositivi di test condividono lo stesso orologio
- Gravità: S4
- Tipo: test debole (dati, sync)
- Prova: lettura del codice
- Dove: `sync/engine/SyncEngineFixture.kt:10-14` (un solo `TestClock` per «phone» e «pc»); `SyncTestDevice.kt:130-134`.
- Scenario: il PC ha l'orologio 5 minuti avanti e il telefono modifica la stessa riga dopo.
- Effetto: non è provato chi vince con orologi sfasati, né con `version` che non cresce. Il pareggio sul dispositivo è provato solo con tempi uguali (`SyncAcrossVersionsTest.kt:89`).
- Perché non è già coperto: la fixture lo esclude per costruzione.
- Correzione proposta: un `TestClock` per dispositivo e due test: modifica più recente su un orologio indietro; stesso `updated_at` con `version` diverse.

### E-A14-4: i test dipendono dal fuso del computer che li lancia
- Gravità: S4
- Tipo: test debole (tempo)
- Prova: lettura del codice. `SystemZoneProvider` o `TimeZone.currentSystemDefault()` compaiono in 52 file di test. Il build fissa solo `user.language` (`build-logic/.../KmpLibraryConventionPlugin.kt:49`), non `user.timezone`.
- Dove: per esempio `sync/calendar/GoogleCalendarSyncFixture.kt:35,54`, `GoogleCopierFixture.kt:57`, `sync/tasks/GoogleTasksFixture.kt:55`, `feature/calendar/.../planner/PlannerViewModelFixture.kt`, `feature/routines/.../SqlRoutineRepositoriesFixture.kt`.
- Scenario: la CI gira in UTC, oppure Matteo è in viaggio.
- Effetto: risultati diversi tra macchine. I casi «fuso diverso da Roma» non sono mai scelti di proposito: compaiono solo `America/New_York` 3 volte ed `Europe/London` 2 volte, mai `Pacific/Auckland` o `Asia/Kolkata`.
- Perché non è già coperto: `TimeSourcesTest` controlla il codice di produzione, non i test.
- Correzione proposta: `systemProperty("user.timezone", "Europe/Rome")` nei test e fixture con zona esplicita, più alcuni test ripetuti con Auckland e Kolkata.

### E-A14-5: «due dispositivi» su Google simulati in un solo database
- Gravità: S4
- Tipo: test debole
- Prova: lettura del codice
- Dove: `sync/calendar/GoogleCopierTest.kt:87-94`, dove il «secondo dispositivo» è un `markCopyDeleted` sullo stesso database; nelle fixture di `sync/calendar` e `sync/tasks` non esistono due database collegati allo stesso `FakeGoogle` o `FakeGoogleTasks`.
- Scenario: telefono e PC copiano la stessa attività prima che arrivi il collegamento via Firebase.
- Effetto: il doppione è provato solo nella forma che il test riproduce.
- Perché non è già coperto: `EventCopiesTest` prova solo la scelta deterministica del dispositivo.
- Correzione proposta: una fixture con due database, un Google finto condiviso e una sync Firebase finta tra le due, che faccia girare insieme copiatore e Tasks.

### E-A14-6: nessun test in apps/android e apps/desktop
- Gravità: S4
- Tipo: test debole
- Prova: eseguita (`find` sui sorgenti dei test: 0 file in `apps/*/src/test`)
- Dove: `apps/android` (widget, servizi, `ListWidgets.kt:55`), `apps/desktop` (`Main.kt`, `MiniWindow.kt`, supervisori).
- Scenario: un errore nel widget o nell'avvio di Windows.
- Effetto: lo vede solo la QA manuale.
- Perché non è già coperto: alcune parti sono provate in `shared/app/desktopTest/windows`; il resto no.
- Correzione proposta: test JVM almeno per la logica pura del widget (testi e date) e dei supervisori desktop.

### E-A14-7: asserzioni troppo larghe o affidate al timeout
- Gravità: S4
- Tipo: test debole
- Prova: lettura del codice
- Dove: `sync/tasks/GoogleTasksMergeTest.kt:141-147` (`assertFailsWith<Exception>`, che passa con qualunque eccezione, anche un NPE della fixture); `feature/calendar/.../planner/PlannerMorningProposalTest.kt:41-52` (solo `first { it }`: se il valore non arriva, il test fallisce per timeout di `runTest` senza un messaggio utile).
- Scenario: una regressione cambia il tipo di errore, o la proposta del mattino non torna mai.
- Effetto: il test passa per il motivo sbagliato, oppure resta bloccato a lungo.
- Perché non è già coperto: non applicabile.
- Correzione proposta: `assertFailsWith<CloudException.…>` specifico; `withTimeout(1.seconds)` più `assertTrue`.

### E-A14-8: ora legale coperta solo per Google e per le date di base
- Gravità: S4
- Tipo: test debole (tempo)
- Prova: lettura del codice. Con grep, le date 2026-03-29 e 2026-10-25 compaiono solo in `core/time/ZonedDatesTest.kt:26-31`, `sync/calendar/GoogleSeriesSyncTest.kt:118-161`, `feature/calendar/data/SqlGoogleEventSeriesTest.kt`, `CommitmentConversionTest.kt` ed `export/ExportWritersTest.kt`.
- Scenario: un promemoria alle 02:30 del 29 marzo; il Planner in una giornata di 23 ore; una routine giornaliera e la statistica del 25 ottobre.
- Effetto: errori di un'ora o di un giorno non vengono visti.
- Perché non è già coperto: i test di notifiche, Planner, routine, obiettivi e statistiche non usano giorni con il cambio d'ora.
- Correzione proposta: un caso per ciascun modulo con le date del cambio d'ora a Roma (2026-03-29 e 2026-10-25).

**Tabella di copertura**

| Scenario | Sync Firebase | Google Calendar | Google Tasks | Migrazioni e backup | Tempo | Concorrenza |
|---|---|---|---|---|---|---|
| Vuoti e nulli | coperto (SyncCoordinatorTest `withoutAccount…`, SyncEngineDevicesTest `aChildWithoutItsParent…`) | coperto (CalendarCoordinatorTest `withoutCalendarConnected…`, ConvertedCommitmentsTest `aTaskWithoutItsTime…`) | coperto (GoogleTasksMergeTest `anEmptyTitleOnGoogle…`, GoogleTasksUploadTest `withoutAUsableList…`) | coperto (BackupServiceTest `rejectsRowsWithMissingParents…`) | coperto (ZonedDatesTest) | n/a |
| Minimo e massimo | non coperto (tetti di MAX_PAGES e MAX_BATCHES) | parziale (GooglePlaceImportTest `noMoreThanTheDailyLimit…`) | non coperto | parziale (CsvExporterTest, ExportWritersTest `longTableNames…`) | parziale (TimeOfMinuteTest) | n/a |
| Durate sotto un minuto | n/a | non coperto | n/a | n/a | coperto (timer: TimeFormatTest, IntervalPlanTest; TaskDurationLearnerTest) | n/a |
| Fusi e ora legale | n/a (ms UTC) | coperto (GoogleSeriesSyncTest:118-161; ConvertedCommitmentsTest `…AcrossMidnight…`) | non coperto (scadenza solo con data, fixture sul fuso del computer) | coperto per l'export (ExportWritersTest `weeklyEventAcrossMidnight…`, `allDayEvent…`) | parziale (ZonedDatesTest; non per promemoria, Planner, routine, obiettivi, statistiche) | n/a |
| Liste vuote e lunghe | vuote coperte; lunghe non coperte (E-A14-2) | lunghe non coperte (FakeGoogle senza `nextPageToken`) | parziale (FakeGoogleTasks.kt:148-152 scorre le pagine; nessun test dedicato trovato) | non coperto (solo un PDF da 200 righe) | n/a | n/a |
| Dati vecchi | coperto (SyncAcrossVersionsTest, SyncEngineCompatibilityTest) | coperto (GoogleSyncConflictTest `expiredToken…` (410), `editAgainstANewerGoogleVersion…`) | non coperto | coperto (MigrationTest `migratingFromVersion1…`, BackupFilesTest `restoresATaskFromABackupOfSchema33`, BackupServiceTest `rejectsBackupsFromNewerSchema…`) | n/a | n/a |
| Dati corrotti | parziale (SessionClaimsTest `anUnreadableToken…`; riga di payload illeggibile non coperta) | non coperto (nessun evento con JSON malformato) | coperto ma debole (GoogleTasksMergeTest `anUnreadableAnswer…`, E-A14-7) | coperto (BackupServiceTest `rejectsFilesThatAreNotIntactBackups`, ActivityExchangeTest `unreadableFiles…`, `badRows…`) | coperto (PlannerMorningProposalTest, data illeggibile) | n/a |
| Errori di rete | coperto (SyncCoordinatorTest `cloudFailures…`, SyncRefusedChangeTest, FirestoreCloudStoreTest `anExhaustedQuota…`) | coperto (CalendarWriterOfflineTest, CalendarCoordinatorTest `withoutNetwork…`, GoogleLostAnswerTest) | coperto (GoogleTasksMergeTest `aRateLimit…`, GoogleTasksProjectListTest `aMoveGoogleRefuses…`) | parziale (BackupFilesTest `…failedVerification…`; errori di rete di Drive non trovati) | n/a | coperto (GoogleWriterGateRenewalTest `aSingleFailedRenewal…`) |
| Ripetute due volte | coperto (SyncDeviceRevocationTest `revokingTwice…`, SyncEngineTest `aRestoreUploadsEverythingAgain`) | coperto (CalendarCoordinatorTest `aPassThatJustEndedWell…`, GoogleSeriesSplitTest `aPassInterruptedHalfWay…`) | coperto (GoogleTasksInterruptedInsertTest, GoogleTasksImportTest `theSameTaskOnBothSides…`) | coperto (SelectiveRestoreTest `aSecondRecovery…`, ActivityExchangeTest `importingTwice…`) | n/a | parziale (DriveBackupViewModelTest `aSecondRequestIsIgnored…`; nessun parallelo vero, E-A14-1) |
| Annulla e ripristina | coperto (SyncEngineTest `aLocalEditThatLosesCanBeRestored`) | coperto (RestoredCommitmentsTest) | parziale (GoogleTasksMergeTest `deletedOnGoogleGoesToTheTrash`; ripristino verso Tasks non trovato) | coperto (BackupServiceTest `restoreSavesCurrentDataFirst…`, TrashTest) | n/a | n/a |
| Due dispositivi insieme | coperto ma con orologio condiviso (SyncEngineTest, SyncEngineDevicesTest; E-A14-3) | parziale, simulato (GoogleCopierTest:87, EventCopiesTest) | parziale (GoogleTasksUploadRemovalTest `anotherDeviceOnlyReadsTheLists`) | parziale (restore con `fullResync` più SyncEngineTest) | n/a | coperto per la presa del writer (GoogleWriterLeaseRaceTest); non per passate parallele |

### Area A15: Documentazione contro codice

### E-A15-1: STATO.md fermo a #372 e «In corso» con PR già unite
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `git log --first-parent` mostra #373-#376 unite (#373 detekt da `r0a78q`, #375 e #376 da `p8msu9`).
- Dove: `docs/STATO.md:3,16` («PR fino alla #372»), `:18` («dopo di lei #367-#370»: in realtà #367-#376), `:23-24` (due PR «in attesa di ok», entrambe unite).
- Scenario: Matteo legge cosa aspetta il suo ok.
- Effetto: crede di dover ancora unire due PR.
- Perché non è già coperto: lo STATO si aggiorna nella PR stessa, prima del merge.
- Correzione proposta: `main` con #376 (`39be95b6`), svuotare «In corso», elenco #367-#376 dopo `0.13.3-alpha.5`.
- Fonte della richiesta: REGOLE §7.

### E-A15-2: il manuale dichiara «per dispositivo» impostazioni che si sincronizzano
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice per riposo e raggruppamento; sospetto per i promemoria automatici. Riposo: vedi E-A12-1. Raggruppamento: `TaskListSettings.kt:30` (`tasks.list.grouping`) è condiviso, solo `tasks.list.layout` è in `deviceOnly` (`SettingKeys.kt:183`). Promemoria automatici: `ReminderSettings.kt:110` (`reminders.auto`) è sotto un prefisso condiviso; restano per dispositivo solo `reminders.enabled` e `reminders.last_check`.
- Dove: `docs/manuale.md:162`, `:258` («Raggruppamento ed Elenco o Bacheca … su ogni dispositivo per conto suo»), `:641` («valgono solo su questo dispositivo»; forse vuol dire le notifiche e non la regola, da chiarire).
- Scenario: si cambia il raggruppamento o una regola di promemoria sul telefono.
- Effetto: cambia anche sul PC, al contrario di quanto dice il manuale.
- Perché non è già coperto: il manuale r.858 elenca correttamente cosa viaggia, ma le sezioni di dettaglio non sono state allineate.
- Correzione proposta: correggere le tre frasi; a r.641 distinguere la regola (condivisa) dalle notifiche (per dispositivo).
- Fonte della richiesta: ADR 0053.

### E-A15-3: il manuale dice che eliminare su Google una volta di una serie non cambia l'attività
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice. `TaskCopyDeletions.kt:18-40` (`unplanOccurrence` su eventi `cancelled`, con le serie salvate) toglie la programmazione all'occorrenza, come vuole l'ADR 0057.
- Dove: `docs/manuale.md:317`.
- Scenario: Matteo elimina in Google Calendar una volta di una serie di attività.
- Effetto: l'attività torna tra quelle da programmare (su Tasks), mentre il manuale dice che non cambia nulla.
- Perché non è già coperto: l'ADR 0052 era a senso unico; la 0057 l'ha cambiato, il manuale no.
- Correzione proposta: riscrivere la frase secondo la 0057 (singola volta, «questa e le successive»).
- Fonte della richiesta: ADR 0057.

### E-A15-4: Google Tasks nel manuale: «un dispositivo alla volta» e «note uguali» contro il failover e la chiave senza note
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice.
  - Con Firebase, `TasksAccountCard.kt:64-68` mostra `tasks_writer_hint` e non «Fallo da questo dispositivo»; `GoogleTasksSync.kt:28` scrive con `distributedWriter` anche se il proprietario manuale è un altro dispositivo.
  - `TaskIdentityKey.kt:3-19` confronta titolo normalizzato e scadenza, senza le note e mai senza scadenza.
- Dove: `docs/manuale.md:903` («il primo che colleghi … se quel dispositivo è spento, Google si aggiorna quando torna»), contro `:344`; `docs/manuale.md:912` («titolo, note e scadenza uguali»), contro `:344` e l'ADR 0059.
- Scenario: Matteo legge la sezione Google Tasks.
- Effetto: due descrizioni opposte dello stesso comportamento.
- Perché non è già coperto: la #361 ha aggiornato la r.344 ma non la sezione Google Tasks.
- Correzione proposta: dire che vale solo senza sync cloud; allineare la regola dei doppioni alla r.344.
- Fonte della richiesta: ADR 0059.

### E-A15-5: il manuale descrive il cambio di dispositivo per la copia «entro 6-48 ore»
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice (vedi E-A12-4).
- Dove: `docs/manuale.md:680`, `:885`.
- Scenario: con la sync cloud il subentro avviene in circa 2 minuti (la presa).
- Effetto: il manuale non corrisponde a ciò che succede.
- Perché non è già coperto: vedi E-A12-4.
- Correzione proposta: descrivere la presa e quando conta il tempo scelto.
- Fonte della richiesta: ADR 0059.

### E-A15-6: setup-account.md §1.5-1.6 contro release.md e il workflow Release
- Gravità: S4
- Tipo: documentazione
- Prova: lettura del codice.
  - `.github/workflows/release.yml:63-76` usa i secret `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`; senza il primo si ferma con «vedi docs/release.md».
  - `docs/release.md` non nomina quei secret.
  - `docs/setup-account.md:83` dice «Non creare repository secrets per Actions» e `:87` dice di compilare sul PC e creare la Release a mano, che salterebbe i controlli del CHANGELOG del workflow.
  - La riga 1 di `setup-account.md` è una riga di tabella (`drive.file`) finita prima del titolo.
- Dove: i file e le righe sopra.
- Scenario: un nuovo setup o un agente segue setup-account.md.
- Effetto: il workflow Release fallisce, oppure si pubblica a mano senza le verifiche.
- Perché non è già coperto: setup-account è precedente al workflow Release.
- Correzione proposta: in release.md elencare i quattro secret e come crearli (base64 del `.jks`); in setup-account §1.5-1.6 rimandare a release.md; togliere la riga 1.
- Fonte della richiesta: REGOLE §9, release.md.

### E-A15-7: il comando dell'ora di Roma in REGOLE §7 dà l'ora UTC su Git Bash
- Gravità: S4
- Tipo: documentazione
- Prova: eseguita. `TZ=Europe/Rome date '+%H:%M %Z'` dà `13:57 GMT`, mentre `date` dà `14:57`.
- Dove: `docs/REGOLE.md:99`; memoria «Ora di Roma in Git Bash» (2026-12-04).
- Scenario: un agente nuovo segue la regola alla lettera.
- Effetto: voci di registro e STATO un'ora indietro.
- Perché non è già coperto: la soluzione è solo nella memoria del tool, non nelle regole.
- Correzione proposta: indicare `date '+%Y-%m-%d %H:%M'` senza TZ su Git Bash, o `TZ=CET-1CEST,M3.5.0,M10.5.0/3`.
- Fonte della richiesta: REGOLE §7.

Documenti controllati con almeno tre affermazioni:
- **manuale:** voci sopra; a posto le r.879 (30 minuti, 10 minuti) e 344.
- **STATO:** E-A15-1; database 65 e versione corretti.
- **mappa:** E-A12-7.
- **release.md:** E-A15-6; a posto partenza solo da main, apksigner, sha256 e blocco sul CHANGELOG.
- **setup-account:** E-A15-6; scope e variabili corretti.
- **README:** solo quello di primo livello (non ci sono README di modulo sotto `shared/` e `apps/`): tutto a posto.

## 3. Verificati e a posto

Ciò che sembrava un difetto e non lo è, con il motivo, area per area.

### A1

- Scritture su tabelle sincronizzate fuori dalla coda. Ho estratto da `.sq` tutte le query `INSERT`/`UPDATE`/`DELETE` e le ho cercate nei file Kotlin senza `outbox`/`record`. Tutti i casi passano da un helper (`TaskSync`, `GoalSync`, `ActivityLedger`, `recordTask`) oppure toccano tabelle locali (`place_alias`, `app_setting` `sync.*`). `DataEraser` e `SyncMerger.removeOrphans` scrivono senza coda di proposito (ADR 0034, ADR 0007).
- Nessuna `UPDATE` di tabella sincronizzata cambia `updated_at` senza `version`. Le uniche sono su tabelle locali (Google, notifiche, `place_alias`).
- Tabelle escluse: `LOCAL_ONLY_TABLES` più `notification_entry` e `automation_run`. Le chiavi intere (`task_state_change`) restano locali, come dice l'ADR 0007. Le chiavi esterne verso tabelle locali partono solo da tabelle locali.
- Colonne sconosciute: `keep`, `complete` e `adopt` coprono i casi dell'ADR 0021, coperti da `SyncAcrossVersionsTest`.
- Merge per campo: i gruppi coerenti (stato con `completed_at`, date, posizione) si muovono insieme. `version` diventa max+1 e `updated_at` il massimo. `dependency_tree` è una regola scelta dall'utente, non un valore derivato.
- Parità di data e versione: il confronto per ID del dispositivo che ha caricato dà lo stesso vincitore ovunque. Le righe senza `updated_at` sono storico in sola aggiunta.
- Cursore: avanza sull'ultimo documento grezzo anche se non si decodifica. Ripetere un download è idempotente (`sameData` restituisce UNCHANGED). Una pagina a metà non salva nulla.
- Righe rifiutate: il conteggio è visibile in `SyncViewModel.kt:59`; una modifica nuova della stessa riga le sostituisce.
- Ripristino completo: il cloud più recente vince senza conflitto. È documentato nel manuale (riga 862) e nell'ADR 0004.
- Cambio di account: i dati locali si uniscono al nuovo cloud. È documentato nell'ADR 0007 ("Accesso").
- Revoca: un commit unico (revoked più delete). Le regole negano l'accesso e `AccessDenied` porta all'uscita senza perdere dati, coperto da `SyncDeviceRevocationTest`.
- Reset del cloud: il marcatore va prima delle cancellazioni e chi entra per la prima volta non riceve l'avviso. Coperto da `CloudResetTest`.
- Purge contro una modifica offline: il marcatore arriva col download prima dell'upload, e `purge` toglie anche la riga dalla coda.

### A2

- **ID scelto prima dell'invio e risposta persa:** `NewEventIds.forRow` e `EventCopies.googleId` sono deterministici, `upsert` fa POST e su 409 una PUT (`GoogleCalendarApi.kt:109-122`). Coperto da `GoogleLostAnswerTest`.
- **Due dispositivi sulla stessa copia:** lo stesso ID derivato (`mr` + UUID), coperto da `GoogleCopierTest.aSecondDeviceCopyingTheSameEventReplacesItInsteadOfDuplicating`. Gli ID delle serie sono derivati con `UuidV7Generator.derived(0, key)`.
- **Ripetizione dello split con lo stesso `updated_at`:** nessuna seconda serie (test esistente).
- **412 sul taglio:** la nuova serie viene ritirata e la modifica messa da parte (`aRefusedCutTakesTheNewSeriesBackAndKeepsTheChangeAside`).
- **412 sulla PATCH di un evento importato:** diventa `EventChanged`, la modifica va in conflitto e non è trattata come fatta (`GooglePush.kt:143-151`).
- **Paginazione:** `events()` raccoglie tutte le pagine prima di applicarle. Un errore a metà elenco non applica nulla e non salva il token; l'applicazione avviene in una transazione (`GoogleDownload.kt:73-87`). Il 410 diventa `SyncTokenExpired` e poi un download completo.
- **UNTIL ed EXDATE:** UNTIL a giornata intera in forma DATE, con orario come fine giornata in UTC (`EventCopies.untilValue`, `SeriesEvents.recurrence`). EXDATE con TZID e ora locale. L'ID delle istanze usa l'UTC di ogni singola volta, quindi regge l'ora legale finché il fuso non cambia (vedi E-A2-8).
- **Importazione:** la fine esclusiva degli eventi di giornata intera (`ImportedFields.kt:36-43`), il titolo vuoto con valore di riserva, le copie `mr…` escluse dall'importazione (`EventMapping.kt:63`).
- **Calendario non scrivibile:** si copia solo verso destinazioni in `writable`; con la destinazione assente `ready=false` e non si copia. La copia in un calendario irraggiungibile viene dimenticata di proposito (`CopyLinks.kt`, KDoc).
- **Ripristino dal Cestino (`RestoredCommitments`):** PATCH a `confirmed`, oppure `upsert` con ID derivato dalla riga del cestino. Ripetibile senza doppioni da parte dell'app.
- **Attività singola cancellata su Google:** agisce solo il copiatore e solo se il collegamento è nello stesso calendario. È idempotente (`deletingTheCopyOnGoogleTakesTheTaskOffThePlanOnce`). La cancellazione fatta dall'app quando una serie prende il posto di un evento non toglie la programmazione (filtro `SERIES_MARK`, testato).
- **Spostamento di una copia tra calendari fatto dall'app:** il collegamento viene aggiornato prima del download dello stesso pass, perché il copiatore gira prima del download in `GoogleCalendarSync.kt:41`.

### A3, A11

- Scadenze senza ora e fuso: la scadenza si legge come la scrive Google, i primi 10 caratteri senza conversione (`RemoteTask.kt:52`), e si scrive come `T00:00:00.000Z` (`RemoteTask.kt:66`). Il giorno non si sposta.
- Riapertura da una parte e completamento dall'altra: fusione per campo, vince la modifica più recente e l'altra si conserva (`TaskMerge.kt:26-51`, `mergeTask`). Coperto da `GoogleTasksMergeTest.completionCrossesBothWays`.
- Eliminate per sempre: `isPurged` porta alla cancellazione su Google, mentre una riga mancante per sync in ritardo no (`TaskLinkSync.kt:20-23`). Coperto da `GoogleTasksUploadRemovalTest`.
- Risposta dell'inserimento persa su un solo dispositivo: il segnale `TaskInsertMarker` collega il task al passaggio dopo (`GoogleTasksInterruptedInsertTest`). Il caso con più dispositivi è E-A3-1.
- Dispositivo non abilitato senza Firebase: legge solo le liste (`GoogleTasksSync.kt:27-28`, test `anotherDeviceOnlyReadsTheLists`).
- Sottoattività a un livello: `placeOf` e `followsParent` richiedono un genitore principale, collegato e non su Calendar.
- Occorrenze di serie non fatte: diventano CANCELLED (`SqlRecurrenceRepository.kt:148`), quindi non tornano su Tasks, come chiede l'ADR 0057.
- Contrasto da verificare ADR 0030 contro «niente PIN né cifratura» (2026-12-07): non c'è contrasto. L'ADR 0030 (accettato il 2026-12-07) dice «Nessun PIN dell'app» e «Il database resta in chiaro». Coincidono `PIANO.md:38`, `implementation-map-v0.3.md:72` (S11) e il codice (`app/lock/*`, `core/lock/DeviceAuthenticator`, nessuna libreria di cifratura). L'unico «pin» nei testi è una parola chiave di ricerca (`settings_security_keywords`), non una funzione. Resta solo il nome del file dell'ADR, già spiegato nell'ADR stesso.
- Regole Firestore: ogni utente accede solo sotto il proprio uid, le sessioni revocate sono rifiutate, tutto il resto è negato (`firebase/firestore.rules`).
- Token: refresh token in file DPAPI o nel Keystore (`DpapiSessionStore`, `Session.kt:27`); token nel corpo delle richieste, non negli URL, tranne `?auth=` del Realtime Database. Il registro su file salva solo il messaggio di primo livello: `CloudException.Offline` scrive «Offline» e non la causa Ktor, che contiene l'URL (`FileLogger.kt:36-38`, `JsonHttp.kt:56-57`). Nessun `Log.` o `println` con dati.
- Diagnostica: contiene versioni, fuso e registro locale, nessun dato di attività (`DiagnosticReport.kt`).
- Allegati Inbox su Drive: con lo scope `drive.file` e senza permessi aggiunti, il file è visibile solo al proprietario; il link è quello standard di `drive.google.com` (`DriveFileStore.kt`).
- Backup di un altro account: nessuna fuga di dati, perché il file lo sceglie l'utente. Gli effetti su Tasks sono in E-A3-4 ed E-A3-5.
- PR #376 su attività con ora, con scadenza in un altro giorno o completate entro il giorno: coperta da `GoogleCopierDueWholeDayTest`.

### A4

- Numerazione delle migrazioni: `1.sqm`-`64.sqm` consecutive, senza buchi. La v1 vera (`app_setting`, `device_info`, `sync_outbox`) coincide con i `.sq` di oggi.
- Le migrazioni 1→64 girano su SQLite 3.53 senza errori (eseguito). Le migrazioni 55→64 con dati in `task` (testo non ASCII e `place_id`), `goal`, `movement`, `timer_session`, `standalone_checklist`, `google_calendar`, `google_event` e `google_copy_device` le ho eseguite in Python (`run55.py`): i valori restano, le colonne nuove prendono il loro `DEFAULT`, e la 61 azzera `sync_token` e `window_end`.
- Migrazioni 45-64 rilette riga per riga: solo colonne nuove o tabelle nuove. Le uniche scritture di dati sono la 48 (`size`, coerente con l'ADR 0046 §72-74) e la 61 (nuovo download degli eventi Google), insieme a 3. Le tabelle locali nuove (`google_label`, `google_trash`, `place_alias`, `google_task_pending`) sono in `LOCAL_ONLY_TABLES`.
- Migrazioni che accorpano cambi non correlati: nessuna. La 45 viene da un solo ADR (0037); 63 e 64 sono nello stesso commit, stesso tema.
- Il diverso ordine delle colonne tra database nuovo e migrato è innocuo: SQLDelight espande `SELECT *` in colonne esplicite (`build/generated/.../GoogleCopyQueries.kt:308`), le `INSERT` nominano le colonne, e backup e sync lavorano per nome (`SqliteTables.kt:69-73`, `SqliteValues.kt:66`).
- Le migrazioni sono atomiche. Su desktop, `JdbcSqliteDriver` 2.4.1 migra dentro una `transaction` (bytecode di `JdbcSqliteSchemaKt`); su Android `onUpgrade` gira già in una transazione. Il backup `PRE_MIGRATION` viene fatto prima su entrambe le piattaforme.
- minSdk 35 (SQLite 3.44 o più recente): nessuna sintassi troppo nuova (UPSERT richiede 3.24).
- Backup più vecchio: aggiornato in un database temporaneo e poi migrato (`BackupService.upgrade`), testato da v1 e v33. Backup più nuovo: rifiutato. Troncato o modificato: CRC-32. Le chiavi esterne si controllano con `defer_foreign_keys` più `foreign_key_check` in prova e nel ripristino vero. Le tabelle assenti dal backup vengono svuotate. L'eccezione è E-A4-1.
- Cestino: il purge segue le chiavi esterne dichiarate. I figli obbligatori vengono eliminati, quelli facoltativi perdono il collegamento o vengono eliminati se sono già nel cestino. Le copie Google spariscono già alla cancellazione morbida. I riferimenti senza chiave esterna restano orfani, come dichiarato nell'ADR 0014. I luoghi non si eliminano mai fisicamente.
- Export CSV delle tabelle: BOM, separatore `;`, virgolette raddoppiate, a capo racchiusi tra virgolette, formule neutralizzate, righe eliminate escluse. Registro: `,` più lo strip del BOM all'import, istanti ISO in UTC, colonne scelte come dice l'ADR 0038. Il registro usa la virgola come stabilisce l'ADR 0020.

### A5, A9

- Spostare o ridimensionare un evento usa l'ora dell'orologio passando da UTC, quindi il cambio d'ora non sposta niente. È voluto (commento in `EventMove.kt:89-91`; `TimeConflicts.minutesBetween`).
- Il giorno di 25 ore in `EventAutoReminders.google` (`to + 86_400_000`) non fa perdere eventi: `ReminderPlanner.plan` allarga la finestra di 7 giorni più 1.
- `EventReminderSource.observeChanges` usa il giorno UTC, ma osserva l'intera tabella: è dichiarato nel commento.
- Automazione «a un orario» nei giorni del cambio d'ora: la chiave `time:<data>` impedisce che scatti due volte; le 02:30 inesistenti del 2026-03-29 diventano le 03:30 e la regola scatta una volta.
- Automazioni doppie tra dispositivi: è voluto, ADR 0023 §3 (`device_id`, `SqlAutomationRepository.kt:81`). Dopo un riavvio la regola non si ripete, perché la chiave regola più evento si controlla prima di eseguire.
- Ricorrenze mensili al 29, 30 o 31 e il 29 febbraio: si usa l'ultimo giorno del mese, ma i mesi dopo si calcolano sempre dal giorno di partenza (`RecurrenceRule.inMonth`, `addMonths`). UNTIL è una data senza fuso, confrontata come data.
- Settimane ogni N contate dal lunedì della partenza, uguali a WKST=MO della regola RFC (`RecurrenceRfc.kt:25-26`). I modi «ultimo» e «quinto giorno della settimana» del mese coincidono con l'RFC (-1).
- Settimana degli obiettivi e delle statistiche: inizia il lunedì (`GoalWindow.periodStart`, `Period`).
- Calcoli a 24 ore fisse dove una differenza di un'ora non conta: `SeriesUpkeep.purge` (giorni da tenere), `PlaceAliases.addedToday`, margini delle query in `SqlCalendarFeed` e `SqlGoogleEventRepository`.
- Durata zero nel registro del tempo di un obiettivo: la finestra di dialogo accetta solo minuti maggiori di 0 (`TimeLogDialog`), quindi in `AppGoalHost` una fine uguale all'inizio non viene presa per «tutta la notte».
- Stima zero dall'editor: `DurationField` passa solo valori positivi (`ScheduleFields.kt:81`).
- Doppioni delle occorrenze tra dispositivi: gli id sono derivati (`OccurrenceIds`), e `SeriesUpkeep.removeDoubles` sistema quelli vecchi.
- Cicli tra dipendenze sullo stesso dispositivo: `DependencyGraph.wouldCreateCycle`. Cicli tra routine: `RuleGraph.cyclicIds`.
- Previsione degli obiettivi: la divisione per i giorni trascorsi è sicura, perché `elapsed` vale almeno 1 quando oggi è nella finestra.
- Partenza prima della mezzanotte in `departuresOf`: il valore è portato a 0, quindi `toTime` non crea un orario non valido. L'unico effetto è il ritardo di E-A5-1.
- Il fuso non viene mai memorizzato: `zones.current()` si chiede dentro le funzioni.

### A6, A7

- Promemoria doppio tra supervisore e allarme: `ReminderEngine.lock` e il controllo `hasOccurrence` dentro la stessa transazione di `insertWithin` (NotificationCenter.kt:67-90) lo impediscono. `runOnce` gira in `NonCancellable` (ReminderSupervisor.kt:53-66).
- Blocchi annidati: il mutex di SyncCoordinator porta a `refreshGoogle`, che prende il mutex di Calendar o Tasks. Nessuno dei due riprende quello di SyncCoordinator, quindi non c'è stallo.
- La presa persa ferma davvero il lavoro: `async` viene annullato con `WriterLeaseLost`. Nei percorsi di sync Calendar e Tasks i `runCatching` riguardano solo il parsing e i `catch` prendono solo `CloudException`, quindi l'annullamento non viene ingoiato.
- Il 409 ALREADY_EXISTS sulla presa vale come gara persa (FirestoreGoogleWriterLease.kt:126-129, GoogleWriterLeaseRaceTest).
- Se la pubblicazione fallisce, la presa non viene rilasciata e scade da sola dopo 2 minuti, come dice l'ADR 0059 alla riga 80.
- `database.write` usa un blocco non suspend (`() -> T`) e rilancia CancellationException (DatabaseWrites.kt:10-21): non c'è suspend né rete dentro le transazioni.
- `saveCursor` dopo `forget` è un UPDATE senza righe (SyncState.sq:20), quindi non resta un cursore vecchio dopo un'uscita dall'account fatta in parallelo.
- Una copia vecchia mandata da una passata concorrente torna giusta da sola: il ramo `else` di `SyncMerger.keepLocal` rimette in coda la riga locale.
- `GlobalScope` e `Dispatchers.Unconfined` non compaiono mai in produzione.
- `executeAsOne()` sulle righe appena scritte sta dentro `database.write` e quindi diventa `Outcome.Failure`, non un crash.
- Backup, ripristino selettivo ed esportazione CSV trasformano gli errori in `Outcome.Failure` e rilanciano la CancellationException.
- Il backup prima della migrazione che fallisce viene registrato e la migrazione prosegue: è una scelta dichiarata nel KDoc di AutomaticBackups.kt.
- `InboxUploads` usa un `Mutex`, quindi una condivisione e il worker insieme non caricano due volte lo stesso file.
- Il gate dei writer conta `countSendable`, non `countPending`: una modifica rifiutata non blocca Google (SyncQueueStatus.kt:28).
- Il "Salva" della scheda rapida chiude la scheda allo stesso tocco (QuickCards.kt:136-138): un doppio tocco è improbabile.

### A8, A10

- Recupero dopo lo spegnimento al massimo un giorno indietro: voluto, ADR 0005 ("al massimo un giorno indietro"; la prima passata non recupera il passato).
- Ore di silenzio a cavallo della mezzanotte: `QuietPeriod.covers` (`QuietPeriod.kt:23-33`) assegna la notte al giorno in cui inizia; c'è il test `quietHoursAcrossMidnightBelongToTheDayTheyStart`.
- Allarme e supervisore insieme: `Mutex` più `occurrence_key UNIQUE` con `INSERT OR IGNORE`, coperto da test.
- Scrittura fallita: il segno non avanza e c'è il nuovo tentativo dopo 5 minuti (`ReminderFailedWriteTest`); `runOnce` rimette l'allarme anche dopo un errore.
- `reminders.last_check` non passa tra i dispositivi: è in `deviceOnly`.
- Promemoria automatici contro quelli a mano: `AutoRules.remindersFor` esclude gli elementi che hanno un promemoria a mano; `withoutDoubles` toglie i doppioni tra attività ed evento.
- Ripetizioni con il telefono spento: suona solo l'ultima della catena (`ringing`), test `ringsMissedWhileOffArriveOnce`.
- Android, allarme del timer e chiusura nello stesso istante: `PendingAlarm` lascia suonare l'allarme già scaduto.
- Riavvio, cambio di ora o fuso: `BOOT_COMPLETED`, `TIME_SET` e `TIMEZONE_CHANGED` sono broadcast esenti dai limiti dei receiver nel manifest; `MY_PACKAGE_REPLACED` è esplicito.
- Permesso delle sveglie esatte: `USE_EXACT_ALARM` è concesso all'installazione, con ripiego non esatto (`AndroidNotificationPoster.kt:132-136`). Non serve chiederlo a runtime, quindi la richiesta "permessi sveglie" è soddisfatta.
- POST_NOTIFICATIONS viene chiesto al primo avvio (`MainActivity.kt:146-152`); se negato, la scheda Sistema lo spiega.
- Servizio in primo piano del suono ambientale avviato in background: l'eccezione viene gestita (`AndroidAmbientPlayer.kt:21-22`).
- minSdk 35: nessun controllo `SDK_INT` inutile.
- AltGr non viene preso per una scorciatoia (`DesktopShortcuts.kt:31`).
- Accesso Google su Windows: loopback su 127.0.0.1 con PKCE e controllo di `state` (`LoopbackAuthorization.kt:52-103`).
- Tasto Indietro da Impostazioni > Aspetto: il `BackHandler` di `SettingsHub` (`SettingsHub.kt:61`) viene registrato dopo quello del guscio (`AppShell.kt:59`) e quindi ha la precedenza. Va comunque provato sul telefono.
- Separatori di riga: `AutoRules.parse` usa `lines()`, che accetta anche CRLF.

### A12, A15

- Routing della ADR 0057, compresa l'eccezione del 2026-12-18 (`TaskPlacement.kt`, `TaskCopies.kt:54-55`); a Google Tasks va solo la scadenza esplicita.
- «Niente ora nel titolo» di Tasks (`TaskSnapshot.kt:36`); le etichette usano `eventLabelId`, non il titolo.
- ADR 0030 e «niente PIN né cifratura»: nessuna libreria di cifratura, nessun PIN, blocco per dispositivo.
- Limite dei minuti tra 0 e 1439 (`timeOfMinute`), usato nei 5 file citati dal PIANO.
- Cancellazione dei dati nel cloud raggiungibile dall'interfaccia (`ResetCard`).
- Contatore dell'Inbox nella barra.
- Il proprietario manuale di Tasks vale solo senza sync cloud (`TasksAccountCard.kt:64-68`).
- La chiave dei doppioni di Tasks segue l'ADR 0059.
- PIANO «Fatti da conoscere»: `64.sqm` / database 65 e versioni dei payload (15, 6, 2, 1, 9, 5, 1) giuste.
- Versione `0.13.3-alpha.5` in `gradle.properties`.
- Scope di setup-account uguali a `CalendarAccess`, `TasksAccess` e `DriveAccess`.
- Workflow manuali (solo `workflow_dispatch`).
- `changelog.d/README` coerente con `release-changelog.sh`.
- Sync Android ogni 30 minuti e Calendar ogni 10 minuti, come nel manuale.

### A13

- Chiavi complete e uguali in it, en ed es in tutti i 15 `strings.xml` (script python); quantità dei plurali uguali; segnaposto controllati da `TranslationsTest`.
- Nessuna icona `Icons.Filled`, `Outlined`, `Default`, `Sharp` o `TwoTone`.
- Tutti i 106 `IconButton` hanno una `contentDescription` (script). Ogni `clickable` dichiara un `role`, anche in androidMain, desktopMain e apps (`ClickableRoleTest` più grep).
- Nessun `Text("…")` con parole: solo simboli (`:`, `%`, `+`, `−`) e il nome «MyRoutines».
- I testi italiani nel codice sono quelli del riconoscimento dell'Inbox e dei messaggi tecnici di Google, voluti dall'ADR 0032.
- Le eliminazioni di attività (anteprima e Annulla), Inbox, note, obiettivi e traguardi (Annulla), luoghi, modelli, traguardi dei progetti ed etichette (conferma) sono a posto.
- `ContrastTest` copre i testi su tutte le superfici, gli accenti, i colori semantici e i bordi.
- Il segno ✓ nei titoli su Google (`sync/calendar/TaskCopies.kt:13`) è voluto e coperto dai test.

### A14

- Nessun `@Ignore` o `@Disabled` nei 412 file di test.
- Nessun test senza asserzioni (script python). I 18 casi sospetti usano `assertIs`, `assertFailsWith` o asserzioni annidate; resta solo il caso del timeout in E-A14-7.
- Le asserzioni che confrontano l'uscita della stessa funzione sono confronti di equivalenza voluti: `MigrationTest.kt:165` e `RecentMigrationTest.kt:34,63,90` (database nuovo contro migrato), `PlaceMatchTest.kt:16`, `ScoreWeightsTest.kt:49`.
- Gli id nelle fixture di sync sono distinti per dispositivo (`SyncTestDevice.kt:147`, prefisso con il nome), quindi non nascondono collisioni.
- La correzione #370 sui promemoria ha un suo test (`ReminderFailedWriteTest.kt`), ma solo per la scrittura fallita, non per il parallelo.

## 4. Non verificabile qui

### 4.1 Sospetti da chiudere

Voci senza prova sufficiente: per ognuna è scritto cosa leggere o provare per chiuderla.

#### A1

- `REQUEST_TIME` come cursore (`FirestoreCloudStore.kt:46-49` e `:80-88`). Ha precisione al millisecondo e l'ordine non è garantito uguale all'ordine di visibilità dei commit: un commit lento con un timestamp più basso potrebbe diventare visibile dopo che il cursore l'ha superato, e allora andrebbe perso. Da leggere: la documentazione Firestore su `ServerValue.REQUEST_TIME` rispetto al tempo di commit. Rimedio poco costoso: riscaricare una finestra di 1-2 minuti prima del cursore, tanto l'unione è idempotente.
- Un backup ripristinato riporta anche la chiave locale `sync.reset_seen`, perché `app_setting` è una tabella dati. Dopo un reset del cloud già visto, ripristinare il backup `PRE_RESTORE` farebbe partire un falso `WasReset` (`SyncEngine.kt:97-107`). Confermato con un test: è la voce E-A4-3.
- `deleteRows` (`SyncEngine.kt:87-95`) si ferma se una pagina contiene un documento che non si decodifica (`changes.size < BATCH_SIZE`) e lascia il resto del cloud. Da verificare se possono esistere documenti senza `table`/`rowId`.
- Due accessi nello stesso secondo hanno lo stesso `auth_time`: revocarne uno blocca anche l'altro. Vedi la sezione 0026 delle regole.

#### A2

- **Scrittore distribuito con stato vecchio che riporta indietro Google per un pass:** succede se riceve le righe `google_copy` prima della `calendar_event` modificata. Leggere l'ordine del download in `sync/engine` (A1). L'ADR 0059, riga 26, lo indica come rischio.
- **E-A2-3 con un'attività eliminata altrove:** `setPlannedDate` dal dispositivo vecchio, con `updated_at` più recente, può far tornare l'attività con il merge per campo? Leggere `FieldMerge` e `SyncMerger` (ADR 0042).
- **Evento importato cancellato su Google:** `GoogleDownload.kt:94` toglie il collegamento senza avviso e l'evento interno resta indipendente. Verificare nell'ADR dell'importazione se è voluto.
- **Tragitti senza evento padre:** `TripCopy` contiene solo la configurazione. Leggere in `feature/calendar` la cancellazione o lo spostamento del padre di un `kind="TRAVEL"` (ADR 0041).
- **`GooglePush.create` dopo un 409:** il corpo (`toGoogleBody`) non ha `"status":"confirmed"`. Se l'evento fosse stato cancellato su Google tra i due tentativi, la PUT potrebbe lasciarlo cancellato mentre la riga risulta inviata.

#### A3, A11

- PR #376 e impegni convertiti in attività: `selectTaskCopyCandidates` esclude `origin_event IS NOT NULL` (`GoogleCopy.sq:89`), mentre `hasCalendarCopy` dice vero (`TaskSnapshot.kt:26`). Un impegno di giornata intera convertito, con scadenza uguale al giorno e lasciato aperto, torna su Tasks e l'evento resta: la scadenza compare due volte. Da leggere: `ConvertedCommitments.kt`, per capire se la conversione può impostare `due_date`.
- Calendar dopo l'uscita da Firebase: un comportamento senza turno analogo a E-A11-1. Da leggere: il passaggio che sceglie lo scrittore in `CalendarCoordinator` e `CopyPresence`.
- Un rifiuto permanente all'inserimento (400, per esempio una scadenza malformata) blocca tutti i passaggi Tasks: `TasksUpload.kt:59` usa `call` e non salta il task, e `recovery` riprova all'infinito. Da leggere: dove si valida `due_date` prima di salvarla.
- Con Firebase, `settings.claim` viene ignorato (`GoogleTasksSync.kt:28`, `distributedWriter`). Da confrontare con gli ADR 0058 e 0059 per capire se l'interfaccia mostra ancora «Sposta qui» quando non conta.

#### A4

- `SyncEngine.download` si ferma dopo `MAX_PAGES` (200 × 300 righe). Al primo download di un account grande, una riga figlia nel primo blocco con il genitore nel secondo finisce tra i conflitti `MISSING_PARENT` per colpa di `removeOrphans`. Da leggere: `SyncEngine.kt:144-160` e `SyncConflictWriter.kt:39`; è area A1.
- La colonna `google_copy_device.excluded` (63): le versioni precedenti alla 64 la ignorano, quindi un dispositivo escluso ma non aggiornato continua a copiare su Google. Da leggere: `CopyPresence` e `GoogleWriterGate`; è area A2.
- `standalone_checklist_item.parent_id` e `checklist_item.parent_id` (52) non hanno chiave esterna. Da verificare se eliminare una voce madre elimina anche le figlie: repository delle checklist.

#### A5, A9

- `AppGoalHost.logTime` (`shared/app/.../di/AppGoalHost.kt:38-41`) conta i minuti sull'orologio: 01:30–03:30 del 2026-03-29 registra 120 minuti contro 60 reali. Da decidere se è voluto; leggere l'ADR 0025.
- Una stima zero arrivata da altre strade (import di Google Tasks, modelli, payload vecchi) dà un blocco lungo zero, quindi `CalendarEvent.validate` fallisce e tutta `replacePlannerBlocks` fallisce. Leggere la mappatura di Google Tasks e `TemplateTaskBuilder`.
- `conditionHolds` (`SeriesDays.kt:14-20`) valuta `AfterTime` con l'ora di adesso anche per giorni futuri, e il giorno viene saltato per sempre. Non sembra raggiungibile dall'interfaccia: controllare `RuleBlueprint.kt` e i payload.
- I valori di `PlaceIs` e `ProfileIs` nelle regole delle routine e delle automazioni: se sono nomi scritti dall'utente, hanno lo stesso problema di E-A9-2. Leggere `PlaceChips` e `ConditionFields.kt`.
- Automazione «quando inizia un evento»: la chiave contiene l'istante. Se l'utente cambia fuso, l'istante di un evento locale può cambiare e la regola scattare di nuovo. Leggere `CalendarRuleContextProvider.eventStarts`.
- Obiettivi di costanza in pausa: i giorni di pausa interrompono la serie (`GoalEvaluator.streak`); l'ADR 0025 non ne parla.

#### A6, A7

- Con lo stesso schema di E-A7-1, una condizione illeggibile delle serie diventa `null` (RecurrenceRows.kt:32, riscritta da SeriesRules.kt:53 e :87) e così i prerequisiti (DependencyTreeRuleCodec.kt:82). Va letto cosa significa una condizione `null` nella generazione delle volte e se ogni salvataggio della serie la riscrive.
- In `LeaveReminder.observeChanges` il giorno "oggi" è fissato al momento dell'iscrizione (LeaveReminder.kt, `observeChanges`), mentre il supervisore si iscrive una sola volta per processo. Dopo mezzanotte le modifiche agli eventi del giorno nuovo non attivano questa sorgente. Va verificato se le sorgenti dei promemoria degli eventi coprono comunque il caso (`observeChanges` delle `ReminderSource`).
- Quando WorkManager avvia il processo, non è verificato se `SyncCoordinator.start()` viene chiamato. Da questo dipende se lo stato di E-A6-4 si ripara da solo: va letto l'Application di apps/android.
- `SyncEngine.lastDeviceUpdate` è un `var` condiviso dalle passate concorrenti di E-A6-1. Il danno sembra limitato a una registrazione del dispositivo in più.
- Se le sessioni salvate non si decifrano, l'utente risulta uscito dall'account senza log (KeystoreSessionStore.kt:24-33, DpapiSessionStore.kt:69-76). Va verificato se l'interfaccia mostra "sessione scaduta" o solo "non collegato".
- Le 113 occorrenze di `stateIn` e le 44 di `flatMapLatest` non sono state lette una per una, quindi restano aperti `combine` con sorgenti che non emettono ed eccezioni nei flow. Sono da fare per modulo.
- `QuickTiles` raccoglie su `Dispatchers.Main` (QuickTiles.kt:44): va verificato che i flow a monte usino `flowOn` o `mapToList(io)`.

#### A8, A10

- Promemoria sui due dispositivi: l'ADR 0005 fa suonare ogni dispositivo, mentre "un solo dispositivo suona" (A11) vale solo per il timer. Il punto 20 delle Problematiche è troncato ("mi servirebbe che ci siano"): va chiesto a Matteo se valeva anche per i promemoria.
- Registrazione di una scorciatoia globale (PR #375): se l'`AlertDialog` di Compose Desktop sta nella stessa finestra, `onPreviewKeyEvent` della finestra (`Main.kt:107`) prende Ctrl+N, Ctrl+K, Ctrl+1-9 e Ctrl+/ prima del `ShortcutRecorderDialog`, e quelle combinazioni non si possono registrare. Per chiuderlo: leggere il tipo di livello dei dialog nella versione di Compose usata, oppure provarlo a mano.
- `TimerRestoreReceiver.onReceive` non usa `goAsync()` (`TimerReceivers.kt`, ultima classe). Al riavvio il lavoro del supervisore gira fuori dal receiver e il processo può essere chiuso prima. Si chiude leggendo se `ReminderAlarmReceiver`, che riceve lo stesso BOOT e usa `goAsync`, basta a tenerlo vivo.
- Sospensione e ripresa del PC: `ReminderSupervisor` aspetta con `delay` (orologio monotono) senza ascoltare la ripresa (`DesktopServices.kt` non la gestisce). Se `nanoTime` non conta il tempo in sospensione, i promemoria arrivano in ritardo fino a 24 ore.
- Due istanze dopo un aggiornamento (legato a E-A10-1): le due migrazioni dello schema sullo stesso file potrebbero sovrapporsi. Si chiude leggendo se `JdbcSqliteDriver(url, properties, Schema)` migra dentro una transazione.

### 4.2 Prove su dispositivo proposte per QA-manuale

Richiedono un dispositivo, un account o Google reali. Sono proposte, non ancora scritte in [QA-manuale](QA-manuale.md).

#### A1

- QA: con un account Spark reale, togliere la rete al server (o simulare 503 con un proxy) per 5 minuti e contare le richieste `runQuery` nella console Firestore (E-A1-1).
- QA: due dispositivi; uno resta spento più di 30 giorni dopo un'eliminazione che l'altro ha ripristinato (E-A1-2).
- QA: contare i documenti di `users/{uid}/rows` e le letture di una passata completa dopo un aggiornamento con migrazione (E-A1-4).
- QA: prima sync di un dispositivo con migliaia di righe mentre un secondo dispositivo si collega (E-A1-7).

#### A2

- Incrementale con `singleEvents=true` e `showDeleted=true`: dopo aver cancellato il master di una serie, e dopo aver accorciato l'UNTIL, le istanze arrivano come `cancelled` con `recurringEventId`? È la condizione per E-A2-1.
- Un POST con un ID `mr…` che esiste in un altro calendario, o già spostato: Google risponde 409? E la PUT su una lapide la riporta in vita creando un doppione? (E-A2-5)
- Formato dell'ID delle istanze dopo un cambio di fuso del dispositivo, e risposta di Google a una PATCH su un'istanza inesistente o cancellata. (E-A2-8)
- `RestoredCommitments`: un 410 sulla PATCH mentre l'evento è ancora nel Cestino web di Google. Se l'utente lo ripristina anche da lì, l'evento esiste due volte?
- Telefono e PC con Firebase: cambio del calendario di una serie sul telefono e pass del PC subito dopo il segnale realtime (E-A2-1, E-A2-3).
- Copia rifiutata da Google, per esempio un'etichetta non valida: cosa vede l'utente. (E-A2-4)

#### A3, A11

- Account reale, prova §142 aggiunta: completare in Google Tasks un'attività tornata su Tasks (con e senza ora) e controllare che resti tra i completati e che l'evento tolto non ricompaia (E-A3-3).
- Due dispositivi con Firebase: togliere la rete al telefono durante un passaggio Tasks con 3 attività nuove senza scadenza, poi passaggio sul PC: contare i task su Google (E-A3-1).
- Cancellare su Google la lista di un progetto e guardare l'app dopo due passaggi (E-A3-4).
- Ripristinare un backup vecchio dopo un completamento fatto su Google (E-A3-5).
- PC revocato (QA §10): controllare se scrive ancora su Google Tasks e Calendar (E-A11-1).
- Android con «Mostra tutti i contenuti delle notifiche» e blocco dell'app acceso: un promemoria sulla schermata di blocco (E-A11-2).

#### A4

- QA: su Android, Ripristina da file scegliendo una foto o un JSON salvato in UTF-16 da Blocco note. Oggi ci si aspetta un crash; il comportamento giusto è un messaggio di file non valido.
- QA: Cancella i dati nel cloud, poi ripristina un backup precedente, poi Sincronizza ora. Va verificato che l'account non venga scollegato.

#### A5, A9

- Due dispositivi con il Planner in Automatico e la copia su Google attiva: aprire il Planner sul primo, poi sul secondo prima che arrivi la sync. Controllare blocchi e eventi su Google (E-A9-1).
- Promemoria «è ora di partire» per un evento alle 00:20 con un viaggio di 40 minuti (E-A5-1).
- 2026-03-29 e 2026-10-25 a Europe/Rome sul dispositivo: un'automazione alle 02:30 scatta una volta sola; un evento alle 02:30 compare alle 03:30.
- Android: valore «Alta (1)» in una dipendenza condizionale, poi apertura di Oggi e Attività (E-A9-2, solo su un database di prova).

#### A6, A7

- Due dispositivi con orologi sfasati di 3 minuti e Google Tasks collegato: creare un'attività e controllare che su Google non compaiano doppioni (E-A6-2).
- Android con "solo Wi-Fi": staccare il Wi-Fi durante una sincronizzazione in background, poi aprire Impostazioni e controllare se il pulsante resta disattivato (E-A6-4).
- Windows: mettere il PC in sospensione prima dell'ora di un promemoria e riattivarlo dopo, per verificare se `delay` sulla JVM suona in ritardo.
- Toccare due volte velocemente "Completa" su una notifica di un'attività ripetitiva.
- "Elimina dati dal cloud" con una passata Google Calendar in corso (E-A6-1).

#### A8, A10

- **Fine timer su Windows (E-A8-2)**: timer di 1 minuto, finestra nella tray. Atteso: suono, toast e voce "Timer" nel centro.
- **Riserva del timer (E-A8-3)**:
  - Timer avviato sul telefono, "Passa a questo dispositivo" sul PC, chiudi il PC, app del telefono aperta in background. Atteso: il telefono suona circa 30 secondi dopo.
  - Stesso avvio, poi chiudi l'app del telefono dai recenti. Atteso: suona solo il PC.
- **Istanza unica (E-A10-1)**: avvia MyRoutines due volte. Atteso: una sola icona nella tray e la finestra esistente in primo piano.
- **Riepilogo dei ritardi nel centro (E-A8-1)**: riepilogo alle ore X con un'attività scaduta. Atteso: la voce resta nel centro dopo la notifica di sistema.
- **Riavvio del telefono con un promemoria fra 5 minuti**: atteso che suoni.
- **Batteria "Limitata" su Android 15**: promemoria e fine timer con lo schermo spento.
- **Ripresa dalla sospensione del PC con un promemoria scaduto durante la sospensione**: atteso un arrivo entro un minuto dalla ripresa.
- **Indietro da Menu > Impostazioni > Aspetto sul telefono**: atteso il ritorno a Impostazioni.
- **Registrazione di Ctrl+K come scorciatoia globale**: atteso che il dialog la registri.

#### A13

- Planner su Windows con finestra 1000×600 e 1366×768, testo «Più grande», più avvisi aperti; su telefono con scala di sistema al 200%.
- Spunta di un'attività da 18 e 32 dp su telefono, nel Calendario e nel Planner.
- Lingua inglese e spagnola: testate del Calendario, Statistiche, widget Android, «Ore silenziose».
- TalkBack sugli stepper delle routine; resa di ⚠ sul telefono di Matteo.
- Leggibilità degli eventi colorati in tema chiaro e scuro.

#### A14

- L'esito di tutta la suite con `user.timezone` diverso da Europe/Rome (servirebbe gradle).
- Il comportamento reale dei lock con allarme Android e supervisore insieme, e con WorkManager più «Sincronizza ora»: va provato su un dispositivo.

Per A13 e A14 sono stati usati script di sola lettura, fuori dal repository (chiavi e stringhe inutilizzate, icone, test senza asserzioni, funzioni uguali, copertura, contrasto dei colori).

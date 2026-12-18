# Piano: prossime cose da fare

Ultimo aggiornamento: 2026-12-18 10:30 (Europe/Rome), Claude. È l'unico elenco di ciò che resta da fare.

Come si usa: leggi [REGOLE.md](REGOLE.md) (procedura in ordine), poi prendi il primo punto non spuntato della sequenza. Un punto fatto si spunta così: `**Stato:** [x] (AAAA-MM-GG, <chi>, #PR)`. Una task alla volta; finita una, aspetta l'ok di Matteo.

## Sequenza

**Segnalazione di Matteo del 2026-12-18** (scorciatoie Windows, luoghi, sovrapposizioni, scadenze).

- [x] (2026-12-18, Claude) Scorciatoie globali Windows modificabili, nome di Google Maps ai luoghi nuovi, unione dei luoghi di Google senza indirizzo, luoghi per Paese, Provincia e Comune con ricerca, «Approva sovrapposizione», attività pianificata con ora fuori dalla riga «tutto il giorno» (QA §141).
- [ ] Attività non completata di ieri su Google Calendar che compare due volte (evento di giornata intera + scadenza di Google Tasks). **Aspetta la scelta di Matteo:** (1) consigliata: togliere l'evento di giornata intera quando l'attività torna su Tasks con la scadenza nello stesso giorno (lo storico resta nell'app; gli eventi con orario restano); (2) tenere l'evento e mandare l'attività su Tasks senza scadenza quando coincide col giorno programmato (contraddice ADR 0056 sulla scadenza); (3) lasciare tutto e rendere l'evento storico riconoscibile. Con la scelta 1 si modifica `TaskPlacement` e si aggiorna l'ADR 0057.

**Richiesta di Matteo del 2026-12-18** (correggere tutto ciò che la revisione del codice ha trovato, una PR).

- [x] (2026-12-18, Claude) Id Google deciso prima dell'invio, modifica rifiutata messa da parte, turno di scrittura interrotto se non si rinnova, attività Tasks senza scadenza non doppie, promemoria riprovati, orari fuori scala (QA §140). Resta aperto: la scadenza del turno di scrittura si confronta con l'orologio del dispositivo (usare l'ora del server); la nota di Tasks è locale al dispositivo scrittore.

**Richiesta di Matteo del 2026-12-17** (attività svolte).

- [x] (2026-12-17, Claude) Completate divise in ultime 24 ore, ultimi 7 giorni e precedenti, sezioni richiudibili, con il momento del completamento (QA §138).

**Segnalazione di Matteo del 2026-12-17** (notifiche e ripetizioni doppie su `0.13.3-alpha.5`).

- [x] (2026-12-17, Claude) Una sola notifica per lo stesso elemento, id condivisi per le volte delle ripetizioni e pulizia dei doppioni, 409 sulla presa del writer (QA §137).

**Richiesta di Matteo del 2026-12-15** (revisione critica delle logiche del calendario come in Google Calendar; nessuna attività non eseguita va cancellata, le ripetute restano come storico anche se non si ripetono più; arresti anomali su Android; su Android niente ridimensionamento degli eventi già in calendario, solo spostamento dopo pressione prolungata; modificando l'inizio la fine si sposta tenendo la durata). **Stato:** [x] (2026-12-15, Claude, PR del branch `claude/project-thread-icun9r`) per tocco, storico e messa in sicurezza dei crash individuati leggendo il codice. Verificato che nell'editor degli eventi, in quello Google e nel riquadro rapido la fine segue già l'inizio: in attesa che Matteo dica dove non succede. Restano da fare, una PR ciascuno, dopo il suo ok:

- [x] Letto il registro di Diagnostica di Matteo (2026-12-15): tutti gli arresti sono `CloudException.Offline` uscita da `claimWriter()` di Calendar e Tasks, fuori dal `try` del passaggio. Corretto nella stessa PR, con gestore degli errori sugli scope della sync e test `CalendarWriterOfflineTest`. Matteo ricorda che a lui la fine non ha seguito l'inizio forse nella modifica di un evento su Android: il codice di editor, riquadro rapido e trascinamento conserva la durata (test `EventLengthTest`); serve il caso preciso se ricapita.
- [x] Notifiche (2026-12-15 sera): permesso al primo avvio, avviso se bloccate, ritiro automatico quando l'elemento cambia o l'evento finisce (QA §135).
- [x] Promemoria automatici per categoria e calendario (2026-12-15, QA §136). Da valutare con Matteo: routine, preset per «tutte le categorie» e promemoria diversi per eventi tutto il giorno.
- [ ] Planner telefono: i conteggi delle schede (`PlannerNotices`) non hanno ancora un test automatico; il resto del riordino (proposte tratteggiate con Conferma, foglio unico «Da inserire») è proposto a Matteo ma non fatto.
- [x] Richiesta del 2026-12-15 sera (stesso branch): ora in «Da riprogrammare», Si salta fisse, giorni scorsi, catena, revisione serale, banner offline, Cosa finisce dove (QA §134).
- [ ] Routine: cambiare l'orario indicativo sposta anche le volte passate nel Calendario (`RoutineCalendarItems` usa l'orario attuale); le esecuzioni fatte in giorni fuori programma non compaiono. La copia Google di una routine che cambia regola riscrive anche il passato (una sola serie da `ROUTINE_ANCHOR`): andrebbe chiusa la vecchia serie e aperta una nuova.
- [ ] Eventi MyRoutines: cambiare con Tutti la regola di ripetizione (non toglierla) ricalcola anche le volte passate; Elimina Tutti di una serie iniziata cancella anche il passato. Come Google Calendar, ma contro lo storico: decidere con Matteo se dividere la serie a oggi.
- [ ] Ritardo automatico (Impostazioni > Attività in ritardo, scelta Automatico): le non fatte passano a oggi e lasciano il giorno originale vuoto; mostrare un segno nel giorno originale.
- [x] (2026-12-18, Claude) Orari salvati in minuti trasformati in `LocalTime` senza controllo (`ScheduleFields`, `QuickCards`, `SeriesEvents`, `ConvertedCommitments`, `AutomationEvents`): un valore fuori scala arrivato dalla sync chiude la schermata. Limitarli a 0-1439.
- [x] Seconda richiesta del 2026-12-15 (stessa PR #365): Si salta chiude la volta persa a fine giornata e non la ripropone, Resta in ritardo sì, entrambe segnabili dopo dal Calendario; i tragitti prima e dopo un impegno lo seguono quando si sposta o si allunga (in automatico, con Annulla); tipo Tragitto e Tragitto dopo nel riquadro rapido di Calendario e Planner.
- [ ] Con Si salta, nei giorni in cui l'app non si è aperta la serie non crea le volte intermedie (`SeriesGenerator.latestDue`): quei giorni non lasciano storico. Valutare con Matteo se crearle già chiuse come saltate.
- [ ] Tragitti collegati: il legame è dedotto da luogo e orario (15 minuti) perché nel database non c'è; un tragitto che si ripete o di Google con serie non si sposta. Se servisse più precisione, salvare il legame.
- [ ] Altri ambiti con coroutine senza gestore degli errori: `FocusShortcuts` è coperto dallo scope dell'app, restano `QuickTiles.onStartListening`, `SyncTriggers`, `ShareActivity`.

**Richiesta di Matteo del 2026-12-13:** preparare la PR di rilascio `0.13.3-alpha.4`, dopo la pubblicazione di `0.13.3-alpha.3`. Il fix per gli eventi che finiscono a mezzanotte è già unito con la #363; il changelog è consolidato e il bump versione è nella PR. **Stato:** [x] (2026-12-13, Codex, #364 unita); `0.13.3-alpha.4` pubblicata da Matteo il 2026-12-13. Seguita da `0.13.3-alpha.5` (2026-12-15, #366), pubblicata lo stesso giorno.

**Bug segnalato da Matteo il 2026-12-13:** un evento che finisce alle 00:00 del giorno dopo viene mostrato anche in quel giorno nella sezione Oggi. **Stato:** [x] (2026-12-13, Codex, #363); QA manuale su Oggi ancora da fare.

**Richiesta di Matteo del 2026-12-12:** preparare e pubblicare la `0.13.3-alpha.3` con il failover Google della PR #361. **Stato:** [x] (2026-12-12, Codex, #362); Matteo ha pubblicato il workflow Release con APK, MSI e portable ZIP. QA §132 con backup e due dispositivi aggiornati prima di valutare la beta.

**Richiesta di Matteo del 2026-12-12:** revisione funzionale delle schermate principali. **Stato:** revisione del codice registrata; nessun controllo a schermo perché MyRoutines non era aperta e non è stata avviata per evitare sync inattesa. Proposta: rendere coerenti elenco/dettaglio/modifica in Attività e Progetti; mostrare la settimana del Calendario solo quando le colonne sono leggibili; dare priorità ad Adesso/Oggi/Da recuperare in Oggi; ridurre il peso di avvisi e strumenti secondari nel Planner; rendere più evidente l'azione suggerita in Inbox. Discutere e approvare il perimetro prima di implementare.

**Richiesta di Matteo del 2026-12-12:** escludere manualmente i dispositivi non disponibili dai writer Google senza revocarne la sync cloud; il dispositivo che crea/modifica/cancella aggiorna subito localmente e ha la prima opportunità di scrittura Google; condividere prima lo stato tra dispositivi e fare subentrare un writer pronto. Evitare doppioni in Google Tasks per stesso titolo e stessa scadenza esplicita. [ADR 0059](adr/0059-preferenza-dispositivo-copia-calendar.md) accettato da Matteo: coda condivisa versionata, cloud prima di Google, presa in carico atomica e failover Calendar/Tasks; esclusione manuale distinta dalla revoca; deduplicazione Tasks distinta dagli eventi Calendar; doppioni storici segnalati e risolti senza cancellazione automatica. **Stato:** [x] (2026-12-12, Codex, #361); QA reale con account e due dispositivi ancora da fare (§132).

**Richiesta di Matteo del 2026-12-12** (destinazione chiara per le attività programmate in Calendar; dispositivi di copia con priorità automatica; testi adattivi nelle celle piccole; [ADR 0058](adr/0058-destinazione-attivita-e-dispositivi-calendar.md)): **Stato:** [x] (2026-12-12, Codex, #357 unita). QA §130/§131 con due dispositivi aggiornati e verifica visiva dei testi ancora da fare.

**Richiesta di Matteo del 2026-12-12:** preparare la pre-release `0.13.3-alpha.2` dopo il merge #357. **Stato:** [x] (2026-12-12, Codex, #358); workflow Release completato, APK, MSI e portable ZIP pubblicati il 2026-12-12.

**Richiesta di Matteo del 2026-12-11** (regole complete per attività, progetti e Google Calendar/Tasks; [ADR 0057](adr/0057-programmazione-attivita-calendar-tasks.md)): instradamento per giorno/ora, scadenze esplicite, rientro a Tasks, importazione da programmare, serie ricorrenti, cancellazioni singole e «questa e le successive», occorrenze saltate non recuperabili automaticamente. **Stato:** [x] (2026-12-12, Codex, #354 unita); prove con account Google reale ancora da fare (QA §130).

**Richiesta di Matteo del 2026-12-11** (attività ripetute come in Google Calendar, con meno chiamate possibili): **Stato:** [x] (2026-12-11, Claude, PR del branch `claude/project-thread-a4qhj9`, ADR 0052).

**Richiesta di Matteo del 2026-12-11** (attività ed eventi ripetuti con le volte di almeno 6 mesi in Calendario e Planner): **Stato:** [x] (2026-12-11, Claude, PR del branch `claude/project-thread-a4qhj9`).

**Richiesta di Matteo del 2026-12-11** (Planner e tragitti, modifica rapida, ripetizioni, luoghi, storico, Settimana, checklist, routine, menu): **Stato:** [x] (2026-12-11, Claude, #332 unita). Seguiti (avvisi sugli spostamenti, Annulla sulle serie, calendario rapido): [x] (#333 unita). Partenza, soluzioni agli avvisi, Calendario e Settimana: [x] (#334 unita). Tragitto che spariva alla conferma: [x] (2026-12-11, Claude, #336 unita).

**Richiesta di Matteo del 2026-12-08:** correzioni dalle sue prove sulla 0.9.0-alpha.2 ([docs/20261208_Problematiche_MyRoutines.md](20261208_Problematiche_MyRoutines.md)). Prima i bug bloccanti.

| # | Lavoro | Stato |
|---|---|---|
| A0 | Blocco 0: crash categoria, indietro Android, scorciatoie Windows, suoni timer, permessi, scorciatoie dall'icona, trascinamento | [x] (2026-12-08, Claude, #263-#264) |
| A0.1 | Conferma di uscita dagli editor con modifiche non salvate (tasto indietro e chiusura) | [x] (2026-12-08, Claude, con A2.1) |
| A2.1 | Blocco 2: dettaglio separato dalla modifica, Salva e Annulla (punti 31 e 32) | [x] (2026-12-08, Claude, #268-#269) |
| A2.2 | Blocco 2: creare tag, progetti e luoghi dal selettore (punto 29) | [x] (2026-12-08, Claude, #265-#269) |
| A2.3 | Blocco 2: controlli in tempo reale e durate in ore e minuti ovunque (33, 39) | [x] (2026-12-08, Claude); restano in minuti passi delle routine, campi personalizzati di durata, timer e registrazione attività |
| A2.4 | Blocco 2: ora sulle scadenze, da verificare dove manca dopo il blocco 1 (30) | [x] per le attività (blocco 1); progetti, tappe e obiettivi da valutare con Matteo |
| A2.5 | Blocco 2: campi su richiesta, tempo stimato e registrato accanto al nome, campi personalizzati per elemento (61, 65, 77) | [x] (2026-12-08, Claude), blocco 2 completo; campi personalizzati sugli eventi non fatti |
| A2.6 | Blocco 2: zona pericolosa per le cancellazioni definitive, apostrofi con la barra nei testi (114, 69) | [x] (2026-12-08, Claude, #265-#269) |
| A0.2 | Ctrl+A in Attività funziona solo se qualcosa nell'elenco ha il focus: decidere se deve valere sempre | [x] (2026-12-08, Claude, scelta di Matteo: vale sempre nella schermata) |
| A3 | Blocco 3: Planner (disposizione, dettaglio senza uscire, trascinamento, orari senza proposte, colori, livelli, anticipabili, bloccate, quando è stata fatta) | [x] (2026-12-08, Claude, #290). Tragitti e controllo dei luoghi nel blocco 7 |
| A4 | Blocco 4: checklist (livelli, sezioni, trascinamento, svuotamento) e progetti (obiettivi separati, panoramica con sottoprogetti, chiusura, file su Drive) | [x] (2026-12-08, Claude, #290) |
| A4.1 | Collegare una checklist a un progetto (punto 70; le routine si collegano già da Documenti) | [x] fatto (#272) |
| A5 | Blocco 5: routine (storico, rapide, esecuzione, cambio giorni; punti 25-27, 87, 95) e attività ripetute (78-80) | [x] (#273) |
| A6 | Blocco 6: obiettivi a condizioni, registra tempo, tutto modificabile, nuovo tag (punti 38, 39, 82-86, 97) | [x] (#274) |
| A7 | Blocco 7: tragitti automatici, sveglia e partenza, spostamenti con conferma (punti 19, 89, 90, 109) | [x] (#275) |
| A8 | Blocco 7b: mezzi di viaggio (auto, bici, a piedi, treno, aereo, nave) e attività vicine suggerite nella scheda spostamenti | [x] (#276) |
| A9 | Blocco 8: modifica delle voci dell'Inbox, Appunti (nuova nota, rimetti in Inbox, trasforma in attività), ricerca su appunti e checklist (punti 21, 22, 40-42). Restano allegati su Drive e note con formattazione, suggerimenti di conversione migliori | [x] (#277) |
| A10 | Blocco 9, parte 1: suono dei promemoria e del timer scelto nelle impostazioni di sistema, avviso di fine timer che si toglie da solo, indicazione del dispositivo che ha avviato il timer (punti 5, 92, 93). Restano audio ambientale, un solo dispositivo che suona (punto 20), reattività della sync | [x] (2026-12-09, Claude, unito) |
| A11 | Blocco 9, parte 2: un solo dispositivo suona (`ringer_device_id`, "Passa a questo dispositivo", l'altro fa da riserva dopo 30 s), attesa della sincronizzazione dopo una modifica da 5 s a 1 s | [x] (2026-12-09, Claude) |
| B1.3 | ADR 0046, resto: impegni con invitati da trasformare (con conferma) e modifiche fatte in Google riportate nell'attività | [x] (2026-12-09, Claude); da provare con un account Google vero (QA-manuale §73) |

**Richiesta di Matteo del 2026-12-09 (correzioni Windows, risposte alle 12 domande):** rendere la grafica fedele ai mockup Stitch (chiaro, scuro e AMOLED; Windows e Android), ripensare le Impostazioni, calendario interattivo, colori Google, retroattivo. Una PR per blocco completo, commit separati.

| # | Lavoro | Stato |
|---|---|---|
| C1 | Calendario: anteprima in tempo reale del nuovo evento, crea trascinando, ridimensiona dal bordo, orari passati consentiti | [x] (2026-12-09, Claude), nella PR di C1-C3 |
| C2 | Colori Google nei due sensi: colorId 1-11 letto e inviato, nomi e categorie dei colori nelle Impostazioni, categoria che colora le copie (colori liberi del sito non esposti dalle API) | [x] (2026-12-09, Claude), nella PR di C1-C3 |
| C3 | Retroattivo: Calendario e Planner accettano orari passati; il registro manuale del Timer li accettava già | [x] (2026-12-09, Claude), nella PR di C1-C3; resta il modulo "segna fatta con data e ora" per le attività rapide |
| C4 | Planner: trascinamento delle attività sulla griglia, ri-modifica dopo la conferma, luoghi semi-automatici (raggruppamento proposto, scelta confermata dall'utente) | [ ] il trascinamento c'è (`UnplacedTray`, `PriorityDrag`, blocco 3); ri-modifica dopo la conferma e luoghi semi-automatici non verificati nel codice: da chiudere o ridefinire con Matteo |
| C5 | Grafica fedele ai mockup: controllate a schermo su Windows tutte le schermate (Oggi a schede, Filtri con contatore in Attività, Impostazioni, Calendario, Timer, Routine, Statistiche, Checklist, Luoghi, Notifiche, Progetti, Settimana, Revisione); smartphone e tablet visti con lo stile mobile su finestra ridimensionata (l'emulatore Android non parte: manca l'accelerazione). Resta da vedere sul telefono vero (barre di sistema, tocco) | [x] (2026-12-09, Claude) |
| C6 | Impostazioni da zero: 7 gruppi (Account e servizi, Aspetto, Pianificazione, Notifiche e suoni, Sicurezza e privacy, Dati, Desktop e Info), Google Calendar e Google Tasks in un'unica sottosezione, Gmail fuori | [x] (2026-12-09, Claude) per la struttura; grafica delle pagine con C5 |

**Richiesta di Matteo del 2026-12-09 (sera, 0.10.0-alpha.3):** 23 modifiche in 7 blocchi, una PR ciascuno, in quest'ordine.

| # | Lavoro | Stato |
|---|---|---|
| D1 | Editor in pagine separate (Attività, Progetti, Obiettivi, Routine, Checklist, Calendario), creazione essenziale con "Aggiungi altro", tappe in pagina, liste a tutta larghezza | [x] (2026-12-09, Claude, #293). Restano passi routine e voci checklist in pagina propria |
| D2 | Luoghi: togliere "Luogo successivo", luoghi codificati anche negli eventi, indirizzo libero o luogo salvato, luogo salvato come indirizzo su Google Calendar | [x] (2026-12-09, Claude, #294) |
| D3 | Planner: ore riservate visibili con etichetta, modificabili, anche nel Calendario e lette dal Planner, con luogo; "da dove inizio"; spostamenti subito nel calendario (evento Google, calendario e colore scelti nelle impostazioni) con approvazione; attività proposta nello stesso luogo prima di un impegno | [x] (2026-12-09, Claude, #298 e #303) |
| D4 | Oggi: Attività completate, linea "adesso", barra "ora", pannello laterale con dettaglio (doppio tocco apre Calendario o Attività) | [x] (2026-12-09, Claude, #299) |
| D5 | Calendari Google: barretta sottile del calendario più colore evento; conferma unica prima di eliminare, elimina da app e Google insieme o solo dall'app | [x] (2026-12-09, Claude, #300) |
| D6 | Sync: scrittura automatica verso Google Calendar e Tasks, lettura a richiesta e ogni N minuti; verifica import/export attività; attività normali e rapide solo Task (max 15 min), con durata in Google Calendar | [x] (2026-12-09, Claude, #301) |
| D7 | Esecuzione Routine e Checklist in pagina dedicata (routine a passi, checklist a elenco) | [x] (2026-12-09, Claude, #302) |

**Richiesta di Matteo del 2026-12-05 (sera):** quattro lavori, uno alla volta e con una PR ciascuno.

| # | Lavoro | Stato |
|---|---|---|
| M1 | Serie Google: "Questo e i successivi" (ADR 0008) | [x] (2026-12-06, Claude, #216) |
| M2 | Sync: un dispositivo con versione vecchia non deve sovrascrivere i campi nuovi (ADR 0007); le scelte importanti su dati o architettura si propongono prima | [x] (2026-12-06, Claude, #217, [ADR 0021](adr/0021-sync-versioni-diverse.md) strada B) |
| M3 | Completare widget, riquadri rapidi, tray, scorciatoie e accessibilità secondo spec v0.3 e manuale | [x] (2026-12-06, Claude, #218); il resto in "Più avanti" |
| M4 | I 26 rilievi detekt rimasti: smaltirli in modo sensato o documentare la scelta | [x] (2026-12-06, Claude, #218-#219): tutti risolti, baseline vuota |

**Richiesta di Matteo del 2026-12-06:** quattro funzioni posticipate, una alla volta e con una PR ciascuna.

| # | Funzione | Stato |
|---|---|---|
| 7 | Attività e routine avanzate ([ADR 0022](adr/0022-attivita-routine-avanzate.md)) | [x] (2026-12-06, Claude, #220) |
| 4 | Motore Trigger e Azioni con escalation dei promemoria (S12, [ADR 0023](adr/0023-automazioni-escalation.md)) | [x] (2026-12-06, Claude, #221) |
| 6 | Obiettivi avanzati: insiemi annidati, bonus e massimo, collegamenti con parola, riquadri ([ADR 0025](adr/0025-obiettivi-avanzati.md)) | [x] (2026-12-06, Claude, #222-#223) |
| 8 | Inbox: tipi idea, nota, link e riferimento, più i suggerimenti ([ADR 0024](adr/0024-inbox-appunti-suggerimenti.md)) | [x] (2026-12-06, Claude, #222) |

**Richiesta di Matteo del 2026-12-07:** due funzioni posticipate, una alla volta e con una PR ciascuna, nell'ordine.

| # | Funzione | Stato |
|---|---|---|
| 9 | Timer a intervalli e progressivi, profili audio ([ADR 0027](adr/0027-timer-intervalli-progressivi.md)) | [x] (2026-12-07, Claude, #227) |
| 10 | Widget configurabili, scorciatoie Android personalizzate e resto dell'accessibilità ([ADR 0028](adr/0028-widget-scorciatoie-accessibilita.md)) | [x] (2026-12-07, Claude, #228) |
| 11 | Mini finestra Windows completa e file di testo verso l'Inbox | [x] (2026-12-07, Claude, #229) |
| 12 | File non di testo verso l'Inbox, su Google Drive ([ADR 0029](adr/0029-file-allegati-inbox.md)) | [x] (2026-12-07, Claude, #229-#230) |

**In corso (richiesta di Matteo del 2026-12-05):** pulizia del codice, task per task in [piano/pulizia-codice.md](piano/pulizia-codice.md), insieme alla divisione dei file lunghi di produzione e di test. P1, P2, P4, P5.1-P5.3, P5.5 e la divisione di tutti i file oltre le 200 righe fatti. P3, P5 e lo smaltimento della baseline detekt (R8) sono completi (2026-12-06). Controllo del 2026-12-18: 16 file Kotlin superavano di nuovo le 200 righe (otto erano test); divisi lo stesso giorno in una PR di sola divisione, senza cambiare il comportamento. La regola vale a ogni modifica (REGOLE §3).

Ogni passo è una o più PR piccole. I passi R sono la re-ingegnerizzazione incrementale approvata da Matteo il 2026-12-04 (analisi del codice dello stesso giorno, tra i file di progetto, fuori dal repository): nessuna riscrittura, comportamento invariato, test prima e dopo.

| # | Passo | PR stimate | Stato |
|---|---|---|---|
| 1 | R0: riallineare i documenti di stato | 1 | [x] (2026-12-04, Claude, #175) |
| 2 | R1: test dei ViewModel e confini tra moduli | 3 | [x] (2026-12-04, Claude, #176-#178) |
| 3 | R2: chiusura di B4 | 1-2 | [x] (2026-12-04, Claude, #179) |
| 4 | R3: divisione di ViewModel e composable grandi | 4-5 | [x] (2026-12-04, Claude, #180-#184) |
| 5 | B5: campi mancanti delle attività | 1 o più | [x] (2026-12-05, Claude, #189) |
| 6 | R4: alleggerire `shared/app` | 1 | [x] (2026-12-04, Claude, #185) |
| 7 | R6: orologio e fuso iniettati | 2 | [x] (2026-12-04, Claude, #187, #188) |
| 8 | R5: divisione di `feature/tasks`, solo se R2 non basta | 2-3 | [ ] |
| 9 | B2: Google Tasks | 1 | [x] (2026-12-05, Claude, #207) |
| 10 | B7: registro attività più ricco | 1 | [x] (2026-12-05, Claude, #208) |
| 11 | B3 parte 2: Planner con IA | da pianificare | posticipato (Matteo, 2026-12-06) |
| 13 | Audio ambientale con campioni CC0 aggiunti all'app | da pianificare | posticipato (Matteo, 2026-12-09); servono file audio nuovi |
| 12 | Note in stile Notion (pagine con blocchi e collegamenti) | da pianificare | posticipato (Matteo, 2026-12-09), come l'IA nel Planner; serve prima un ADR |
| - | R7: detekt | 1 | [x] (2026-12-05, Claude, #209) |

R6 si può anticipare dentro le funzioni che toccano le date. La pre-release (REL) si fa solo se Matteo la chiede.

## Ri-design della grafica (mockup Stitch)

**Richiesta di Matteo del 2026-12-09.** Riprodurre i mockup in `docs/design/stitch_myroutines_ui_design/` (21 schermate in chiaro e scuro AMOLED per Windows, Android telefono e Android tablet), si può aggiungere ma in generale non togliere. Decisioni dello stesso giorno:

- Uno stile unico su tutte le piattaforme: stessi colori, font (Commissioner, Space Grotesk, Space Mono) e componenti; cambiano solo disposizione e spazi. Colore principale a scelta tra più palette, di serie Menta, più il colore di sistema su Android.
- Temi: Chiaro e Scuro con opzione AMOLED (sfondo nero puro, schede grigie).
- Android tablet: stessa app, disposizione a due pannelli da 840 dp di larghezza (`LayoutWidths.wideFrom`); la barra in basso resta.
- Oggi: la "giornata a fascia oraria" dei mockup e la vista a blocchi restano entrambe, scelta in Impostazioni; la prima è quella consigliata.
- Planner: livelli di urgenza (critica, molto urgente, urgente, media, non urgente) senza punteggio né "perché" visibili; toccando il livello si legge il motivo.
- Modifica e creazione separate dalla visualizzazione (attività, checklist, progetti, obiettivi, routine), come nei mockup.
- Impostazioni da zero (nessun mockup): account e servizi Google insieme, Aspetto, Home, Notifiche e suoni, Timer e Focus, Calendario e pianificazione, Sicurezza e privacy, Dati con Zona pericolosa, Scorciatoie e Windows, Informazioni; su Windows due pannelli. In più: riordino delle voci del menu di Windows.
- Funzioni dei mockup che il codice non ha: si fanno quelle con modifiche minime alla logica; le altre sono nell'elenco "Da fare dopo i mockup" qui sotto, con come cambierà la grafica. "Blocca fascia" (tempo riservato, per esempio la pausa pranzo) si fa.
- Gruppi grandi di schermate, una PR per gruppo.

| # | Gruppo | Stato |
|---|---|---|
| G1 | Fondamenta (colori, font, tablet) e navigazione: barra laterale e barra in basso come nei mockup | [x] (2026-12-09, Claude), in attesa del merge; colore di sistema e riordino del menu in G5 |
| G2 | Oggi (vista a blocchi e a fascia oraria), Inbox, Checklist, Luoghi, Notifiche | [x] fatto (2026-12-09): Oggi a fascia oraria e filtro "In arrivo" delle Notifiche fatti (2026-12-09, Claude); Checklist fatta (2026-12-09: migrazione 58, elenco con avanzamento, editor separato con contesto, note e "Ripristina spunte"); Inbox e Luoghi già coerenti coi mockup per struttura (schede Da sistemare/Appunti, proposte, luoghi e spostamenti), con lo stile unico di G1 e l'icona del luogo; resta il contatore Inbox nella barra laterale (rimandato a G5 con il riordino del menu). Da rivalutare in futuro: riquadro "Focus 25m" in Oggi (omesso per scelta di Matteo), collegamento di una checklist a progetto o routine dal suo editor (oggi si collega dal progetto) |
| G3 | Attività, Progetti, Obiettivi: elenco, dettaglio, modifica e creazione separati | [x] fatto (2026-12-09): dettaglio in sola visualizzazione e modulo con Salva/Annulla erano già separati (blocco 2); aggiunte le scelte rapide dei mockup nel modulo dell'attività (Oggi/Domani/Non pianificata, durate 0:15–2:00). Progetti e Obiettivi seguono già la struttura dei mockup con lo stile unico di G1. Da rivalutare: "Questa settimana" tra le scelte rapide, anteprima nell'elenco nei moduli |
| G4 | Planner (con Blocca fascia), Settimana, Revisione, Calendario, Timer, Routine, Statistiche | [x] fatto (2026-12-09): livelli di urgenza con spiegazione al tocco, vista Piano/Priorità, orari bloccati già presenti; aggiunto "Blocca fascia" (tocco su un orario libero del Planner: fino a che ora, solo per quel giorno). Settimana, Revisione, Calendario, Timer, Routine e Statistiche seguono già la struttura dei mockup con lo stile unico di G1. Fatti il 2026-12-09 (richiesta di Matteo: prima la logica, poi la grafica): nome per le fasce bloccate (salvato col valore delle fasce, "720-840~Pausa pranzo", compatibile con i valori vecchi), "Conferma piano da ora" con avviso a giornata iniziata, linea del tempo a elenco (la griglia oraria resta, per trascinare, dalla scelta Elenco/Griglia) |
| G5 | Impostazioni da zero, colore di sistema, riordino del menu di Windows, tasto indietro per sottopagine | [x] fatto (2026-12-09): Impostazioni su finestra larga (Windows, tablet) a due pannelli, categorie a sinistra e pagina scelta a destra; struttura delle categorie invariata (scelta di Matteo); ordine delle voci del menu di Windows già come nei mockup (Principale, Pianificazione con Checklist e Luoghi in fondo, Strumenti). Contatore Inbox fatto (barra laterale e barra in basso, 2026-12-09). Da rivalutare: tasto Indietro su Android da Menu > Impostazioni > Aspetto (non riprodotto dal codice, serve prova su dispositivo) |

**Redesign leggibilità** (richiesta di Matteo del 2026-12-10; scelte approvate: testo più grande, valori nel colore del testo, barra fino a 4 scelte e menu oltre, moduli a due colonne, pulsante principale a destra del titolo):

- [x] (2026-12-10, Claude) Regole comuni e moduli di attività, routine, progetti e obiettivi.
- [x] (2026-12-10, Claude) Attività (filtri sotto un pulsante), Planner (orari del giorno, fascia Riposo, una sola barra; ADR 0049), tolto il tipo di giornata anche da Settimana e Revisione.
- [x] (2026-12-10, Claude) Gestione del tempo nel Calendario: inserimento rapido (attività, evento, blocco), modifica rapida con 15 minuti in più o in meno e durata, bordo trascinabile anche sulle attività (il trascinamento tra giorni c'era già).
- [x] (2026-12-10, Claude) Settimana e Revisione: leggibilità, secondo i mockup.
- [x] (2026-12-10, Claude) Impostazioni e Luoghi: titoli unificati, menu a tendina, Luoghi secondo il mockup.
- [x] (2026-12-10, Claude) Il resto delle schermate: corrette Inbox, Timer e Checklist; Oggi, Progetti, Obiettivi, Routine, Statistiche e Notifiche seguivano già le regole (viste senza molti dati).
- [x] (2026-12-10, Claude) Per ultimo: menu riordinabile dall'utente, con più sottosezioni.

**Da fare dopo i mockup** (modifiche sostanziali alla logica; da riempire man mano che si guardano le schermate): voci qui sotto.

- Il tasto indietro di Android dalle impostazioni (Menu, Impostazioni, Aspetto) non è stato riprodotto nel codice: `SettingsHub` ha già il suo `BackHandler`. Si ricostruisce in G5 mettendo le sezioni delle impostazioni nella cronologia di `BackStack`.
- Sidebar Windows: contatore dell'Inbox accanto alla voce (nei mockup "Inbox 4"); richiede il conteggio dell'Inbox nel guscio, in G2.

## Fatti da conoscere prima di lavorare

- Ultima migrazione: `shared/database/src/commonMain/sqldelight/migrations/64.sqm`: il database è alla versione 65. Una nuova migrazione si chiama `65.sqm` e porta il database a 66.
- Versioni dei payload di sync: attività in `shared/database/.../database/task/TaskSync.kt` (`PAYLOAD_VERSION = 15`), routine in `shared/feature/routines/.../data/RoutinePayloads.kt` (`VERSION = 6`), promemoria in `NotificationPayloads` (`REMINDER_VERSION = 2`), regole in `AutomationPayloads` (`VERSION = 1`), le altre tabelle del modulo attività e dei progetti in `shared/feature/tasks/.../data/SyncPayloads.kt` e `shared/feature/projects/.../data/ProjectPayloads.kt` (versione unica, `SyncPayloads.VERSION = 9`), registro in `database/ledger/ActivityLedger.kt` (`PAYLOAD_VERSION = 5`), modelli in `TemplatePayloads.kt` (`VERSION = 1`).
- Backup: `shared/database/src/commonMain/kotlin/.../database/backup/` (`BackupSnapshot.kt`, `SqliteTables.kt`, `BackupCodec.kt`).
- Moduli Gradle: `:apps:android`, `:apps:desktop`, `:shared:core`, `:shared:database`, `:shared:designsystem`, `:shared:app`, `:shared:notifications`, `:shared:automation`, `:shared:sync`, `:shared:feature:{tasks,projects,timer,routines,calendar,goals,analytics,search}`. L'unica dipendenza tra feature è `projects` verso `tasks` (ADR 0018).
- Test del grafo DI: `shared/app/src/desktopTest/.../app/di/KoinGraphTest.kt`. Ingresso delle impostazioni: `shared/app/src/commonMain/.../app/settings/SettingsHub.kt`.
- Il fuso dell'utente si chiede a `ZoneProvider` (`shared/core/.../core/time`), senza valori predefiniti: i binding Koin usano `get()` espliciti e un default nasconderebbe l'errore. Nei composable: `koinInject<ZoneProvider>()`.
- Git tratta come binario un file di testo salvato in UTF-16: un "Bin" nel diff di un `.md` o `.kt` è un errore di codifica.

---

## Re-ingegnerizzazione

#### R1 Rete di sicurezza: test dei ViewModel e confini tra moduli

**Stato:** [x] (2026-12-04, Claude, #176, #177, #178)

**Obiettivo.** Prima di dividere qualcosa, fissare con i test il comportamento di oggi e rendere automatico l'ADR 0002.

**PR 1: `TimerViewModel` e `TasksViewModel`.** [x] (2026-12-04, Claude, #176): `TimerViewModelTest` (16 test) e `TasksViewModelTest` (11), con database in memoria e repository veri; si aspetta lo stato con `state.first { ... }`.

**PR 2: ViewModel degli editor.** [x] (2026-12-04, Claude, #177): test di caratterizzazione per `TaskEditorViewModel`, `EventEditorViewModel`, `GoogleEventEditorViewModel`, `GoalEditorViewModel` e `RoutineEditorViewModel`. Non coperte le azioni che leggono una risorsa di testo (Duplica di una routine, copia e importazione di un evento Google): nei test dei moduli manca la libreria grafica nativa. Dell'editor Google è coperto solo il nuovo evento.

**PR 3: confini tra moduli.** [x] (2026-12-04, Claude, #178): `ModuleBoundariesTest` in `shared/app`, su `build.gradle.kts` e import di tutti i moduli `shared`.

**Controlli.** `desktopTest` dei moduli toccati, `KoinGraphTest`, spotless.

#### R2 Chiusura di B4

**Stato:** [x] (2026-12-04, Claude, #179)

I payload delle quattro tabelle scritte solo dai progetti sono in `feature/projects`. Cosa resta in `feature/tasks` e perché: [ADR 0018](adr/0018-projects-module.md), "Seguito". Nessuna decisione dell'ADR è cambiata.

#### R3 Divisione di ViewModel e composable grandi

**Stato:** [x] (2026-12-04, Claude, #180-#184). Fatti `TasksViewModel` (585 righe, ora 201 con `TaskListControls`, `SavedViewEditor`, `TaskSelectionController` e lo stato calcolato in `TasksStateBuilder.kt`) e `GoalEvaluator` (602, ora 342 con `GoalForecast.kt`, `CompoundEvaluator.kt`, `OutcomeEvaluator.kt`): (2026-12-04, Claude, #180). Fatto `PlannerViewModel` (572, con `PlannerInputs`, `PlannerStateBuilder.kt`, `PlannerUiState.kt`): (2026-12-04, Claude, #181). Fatto `ProjectsViewModel` (430, con test nuovi e `ProjectEditorViewModel.kt`, `ProjectEditorStreams`, `ProjectLinkActions`, `ProjectTagActions`): (2026-12-04, Claude, #182). Fatto `TaskEditorViewModel` (398, con `TaskEditorStreams` e tre gruppi di azioni): (2026-12-04, Claude, #183). Fatto `RecurrenceDialog` (`RecurrenceDialog.kt`, `RecurrenceForm.kt`): (2026-12-04, Claude, #184). Fatto `AppShell` (412, con `ShellLayouts.kt`, `ShellPalette.kt`, `ShellRequests.kt`, `DesktopShortcuts.kt`): (2026-12-04, Claude, #184). Fatto `GoalEditor` (340, con `GoalEditorSections.kt`): (2026-12-04, Claude, #184).

**Obiettivo.** Estrarre state holder puri senza cambiare la schermata né registrare nuovi ViewModel in Koin. Solo i 6-8 casi più grandi.

- `TasksViewModel.kt` (585 righe), obiettivo sotto 350: `TaskListControls(listSettings, scope)` per vista, filtri, raggruppamento, disposizione e timeline; `SavedViewActions(savedViews, ids, queue, scope)`; `TaskSelectionController(runner: TaskBatchRunner, queue, scope)`. Il ViewModel le crea nel costruttore e inoltra i metodi pubblici.
- `GoalEvaluator.kt` (602 righe): `evaluateCompound` in `CompoundEvaluator.kt`, `evaluateOutcome` in `OutcomeEvaluator.kt`, `forecast` e `risk` in `GoalForecast.kt`, tutte `internal`, senza cambiare firme pubbliche; i test di `shared/feature/goals` restano identici e verdi.
- Poi `PlannerViewModel` (572), `ProjectsViewModel` (430), `TaskEditorViewModel` (398) e i composable `RecurrenceDialog`, `AppShell`, `GoalEditor`.

**Controlli.** Un commit per voce; comando completo di REGOLE.md §6.1.

#### R4 Alleggerire `shared/app`

**Stato:** [x] (2026-12-04, Claude, #185). Le pagine delle Impostazioni si registrano dai moduli e `SettingsHub` le elenca; luoghi e checklist libere sono in `feature/tasks`; Cestino e conversione dall'Inbox restano in `app` perché toccano più feature ([ADR 0002](adr/0002-modules.md)).

#### R5 Divisione di `feature/tasks`

**Stato:** [ ] non necessario per ora (valutato il 2026-12-05, Claude, su richiesta di Matteo): i confini tra package sono già verificati dal test di R1, i file stanno sotto le 200 righe e dividere il modulo costerebbe 2-3 PR senza effetti per chi usa l'app. Si riapre se `feature/tasks` rallenta il lavoro o la build.

Moduli separati per campi personalizzati e modelli e per l'Inbox, con aggiornamento dell'ADR 0002 (le dipendenze tra moduli si decidono nell'ADR prima del codice). Finché non si fa, basta una regola sui package verificata dal test di R1.

#### R6 Orologio e fuso iniettati

**Stato:** [x] (2026-12-04, Claude, #187, #188). `ZoneProvider` in `shared/core/time`; nessun uso diretto di `Clock.System` o del fuso del dispositivo fuori dai binding, verificato da `TimeSourcesTest` in `shared/app`.

`Clock` e fornitore del fuso in `shared/core`; sostituzione di tutti gli usi diretti di `Clock.System` e `TimeZone.currentSystemDefault`, con test sull'ora legale e sulla mezzanotte.

#### R7 Detekt

**Stato:** [x] (2026-12-05, Claude, #209), approvato da Matteo. detekt 2.0.0-alpha.7 (pre-release: la serie 1.x non legge Kotlin 2.4) analizza tutto il repository senza risoluzione dei tipi.

#### R8 Ridurre la baseline di detekt

**Stato:** [x] (2026-12-06, Claude, #213-#214 e ultimo blocco)

Il 2026-12-06 restano 26 voci in `config/detekt/baseline.xml`, tenute di proposito: 23 file di schermata che dichiarano anche un tipo di supporto (`MatchingDeclarationName`) e 3 classi con troppe funzioni. Si riducono a blocchi insieme alla pulizia; la baseline si rigenera con `./gradlew detektBaseline` solo dopo aver corretto, mai per accettare rilievi nuovi. Quando detekt 2.0 esce stabile, passare a quella versione.

---

## Funzioni

Qui l'obiettivo di ciascuna; istruzioni, criteri di accettazione ed effetti collaterali nel file di `piano/`.

#### B5 Campi mancanti delle attività

**Stato:** [x] (2026-12-05, Claude, #189), secondo l'[ADR 0019](adr/0019-campi-attivita.md).

Le attività hanno data di inizio, data preferita, stima minima e massima, contrassegno "opportunistica", difficoltà facoltativa. Le istruzioni di esecuzione sono nella storia di Git (file rimosso a lavoro concluso, come da docs/README.md).

#### Sync: colonne nuove e dispositivi aggiornati in ritardo

**Stato:** [x] (2026-12-06, Claude, M2) secondo l'[ADR 0021](adr/0021-sync-versioni-diverse.md); resta il limite delle versioni già installate.

Visto leggendo il codice durante B5: dopo un aggiornamento dello schema la sync riparte da zero; se un dispositivo ha ricevuto con la versione vecchia una riga che nel cloud ha colonne nuove, a parità di data e versione può vincere la sua copia, che ha i valori predefiniti, e ricaricarla sopra quella completa. Vale per ogni colonna aggiunta finora. Per le versioni precedenti si evita aggiornando tutti i dispositivi prima di usare i campi nuovi.

#### B3 parte 2: Planner con IA via OpenRouter

**Stato:** [ ] posticipato (Matteo, 2026-12-06): non si lavora finché non lo richiede.

**Prima del codice.** Rileggi `docs/adr/0017-planner-ai-automation.md` e chiedi l'approvazione della parte 2. L'ADR deve dire e verificare: solo modelli gratuiti (lista codificata nell'app, controllata sulla pagina prezzi di OpenRouter al momento della scrittura); un account senza carta (verifica sul sito, non a memoria: se serve la carta, l'IA è esclusa dal progetto e la task si ferma); limite di 200 richieste al giorno contato nell'app (contatore del dispositivo, azzerato a mezzanotte locale); la chiave la inserisce Matteo, custodita in Android Keystore o DPAPI, mai nel repository e mai sincronizzata; dati inviati minimi (titoli e durate, nessuna nota); consenso esplicito e interruttore; l'app funziona del tutto anche senza IA; ogni proposta è spiegata e va confermata (E2 della spec).

**Passi (dopo l'approvazione).**
1. Modulo o cartella `shared/sync/.../ai/` (o un modulo dedicato se l'ADR lo decide): `OpenRouterClient` con Ktor (già presente), un'interfaccia `PlanAdvisor` in `shared/core` così il Planner non dipende dal client, e un'implementazione "nessuna IA" che restituisce vuoto.
2. Custodia della chiave: stesso meccanismo dei token Google (`DesktopGoogleTokens` usa DPAPI; Android usa Keystore). File `ai.bin` su Windows.
3. Contatore giornaliero: chiave del dispositivo in `KeyValueStore` (scope DEVICE), testato con un orologio finto (mezzanotte, 199, 200, blocco).
4. Impostazioni > Planner > Assistente IA: interruttore, campo chiave (mascherato), consenso con testo chiaro su cosa viene inviato, contatore delle richieste usate oggi.
5. Proposta del piano della giornata o della settimana: la richiesta contiene solo titoli e durate; la risposta viene validata (formato, id esistenti, durate plausibili) e mostrata come proposta con spiegazione; nulla viene applicato senza conferma.
6. Classificazione delle voci dell'Inbox: proposta di tipo, progetto, priorità; mai applicata in automatico.
7. Fallimenti (rete, limite raggiunto, risposta non valida): messaggio italiano, l'app continua senza IA.
8. Test con client finto: limite, risposta non valida, nessuna chiave, consenso spento (nessuna chiamata di rete).

**Criteri.** Con IA spenta o senza chiave tutto funziona come oggi; con IA accesa nessuna proposta viene applicata senza conferma; nessun dato oltre titoli e durate esce dal dispositivo; mai oltre 200 richieste al giorno.

**Verifiche.** Test del modulo, `KoinGraphTest`, desktop e Android; controllo a mano con `grep` che nessuna chiave sia nel repository.

**Effetti.** Nuova dipendenza di rete verso OpenRouter (nessuna nuova libreria). Manuale §4.1 e §5.2 (Assistente IA, privacy); QA-manuale.

#### REL Pre-release

**Stato:** solo su richiesta di Matteo; `0.2.0-alpha.3` è saltata (decisione del 2026-12-03). Dopo `0.2.0-alpha.2` sono arrivate molte funzioni non provate a mano: una pre-release darebbe una base per la QA e un punto di ritorno.

Segui [release.md](release.md) e l'[ADR 0003](adr/0003-versioning.md). L'agente prepara tutto (versione in `gradle.properties`, `scripts/release-changelog.sh`, controlli) e si ferma: il workflow `Release` lo lancia solo Matteo.

---

## Più avanti

- Ricerca di errori (richiesta di Matteo del 2026-12-18): una sessione di sola analisi con il modello più potente, che produce un rapporto e non corregge codice. Istruzioni in [piano/ricerca-errori.md](piano/ricerca-errori.md). Dopo il rapporto, Matteo sceglie cosa correggere e ogni correzione diventa un punto qui.
- Decisioni di Matteo del 2026-12-07: le prove con TalkBack e Narrator non servono (unico utente). Tutti i punti rimandati qui sotto vanno fatti, una PR per blocco.
- Privacy Center (S11): fatto (2026-12-07, Claude). Da decidere con Matteo la cancellazione dei dati nel cloud dall'app; la cifratura locale è scartata (decisione di Matteo, 2026-12-07: database in chiaro, nessun PIN proprio, solo la protezione del dispositivo).
- Decisioni di Matteo del 2026-12-01: Duplica con nuove date (S6, fatto il 2026-12-07, Claude), export selettivi ICS, Excel e PDF e ripristino selettivo (S13, fatti il 2026-12-07, Claude, ADR 0031), altre lingue (S7, fatte il 2026-12-07, Claude, ADR 0032), motore Trigger, Condizioni, Azioni ed escalation dei promemoria (S12, fatto, ADR 0023; B3 parte 2 resta posticipata).
- Spec §6: tutto fatto, suono ambientale compreso il 2026-12-07 (ADR 0035; audio personale e volume fatti il 2026-12-07, Claude, ADR 0033). Spec §12: aree disattivabili, file delle impostazioni, precedenza per progetto e punti fatti (2026-12-07, Claude, ADR 0039).
- Spec §8: tragitto con openrouteservice fatto (2026-12-07, Claude, ADR 0041); Matteo deve creare la sua chiave.
- Spec §9: collegamenti per modelli e tappe condizionali fatti (2026-12-07, Claude, ADR 0037).
- Spec §3: occorrenze in anticipo per le serie dal completamento fatte (2026-12-07, Claude). Fatti anche (2026-12-07, Claude, ADR 0043): nei modelli, regole automatiche e criteri di completamento composti (le copie già create restano indipendenti per decisione di Matteo).
- Spec §4: varianti personalizzate e criteri per quantità, risultato o composti fatti (2026-12-07, Claude, ADR 0036).
- Sync: merge per campo e revoca sui segnali fatti (2026-12-07, Claude, ADR 0042); Matteo deve pubblicare `firebase/database.rules.json`. La cifratura end-to-end è scartata (decisione di Matteo, 2026-12-07).

- Spec §5: scelta delle colonne CSV e sovrapposizioni nelle Statistiche fatte (2026-12-07, Claude, ADR 0038).

- Spec §2: titolo ripulito dalle proposte dell'Inbox fatto (2026-12-07, Claude, ADR 0040).

## Per le prossime release

- Geofencing (chiesto da Matteo il 2026-12-07): innesco delle automazioni dalla posizione vera, con permesso di posizione in background e coordinate per i luoghi. Prima l'ADR su privacy e consumo ([ADR 0044](adr/0044-inneschi-evento-e-luogo.md), "Alternativa rimandata").

## Note tecniche aperte

Dalla verifica del codice del 2026-12-07 (da pianificare, non urgenti):

- Stringhe non più usate nei `strings.xml` di diversi moduli, da togliere.

- Serie Google, "Tutti" con solo un nuovo orario: le righe EXDATE della serie tengono il vecchio orario, quindi una data esclusa così potrebbe ricomparire (visto leggendo `GoogleSeriesPush`, non riprodotto). "Questo e i successivi" le sposta.
- Serie Google: eliminare vale solo per la singola occorrenza; "Questo e i successivi" e "Tutti" in eliminazione non ci sono.
- Due ADR con numero 0005 (non rinumerati, si citano per nome intero).

## Decisioni già prese

- 2026-12-04 (Matteo): approvata la re-ingegnerizzazione incrementale con l'ordine della tabella "Sequenza".
- 2026-12-04 (Matteo): "procedi in autonomia" sui punti di sistemazione. Per R1, R2 e R3 si va avanti senza aspettare l'ok tra un punto e l'altro e le PR si uniscono con i controlli locali verdi. Restano sue le decisioni vere: modifiche all'ADR 0018, detekt. Matteo chiede anche proposte di idee tra cui scegliere cosa sviluppare.
- 2026-12-03: ADR 0018 accettato con la strada A. ADR 0014 (Cestino) e 0015 (backup su Drive) accettati. ADR 0017 accettato come quadro di regole per il Planner con IA; la parte 2 non parte finché non è verificato che OpenRouter sia gratuito senza carta. La pre-release la pubblica solo Matteo.
- 2026-12-01: decisioni di prodotto S1-S15 nella [mappa di implementazione](requirements/implementation-map-v0.3.md).

## A carico di Matteo

- Posticipate alla fine dello sviluppo (Matteo, 2026-12-06): prove manuali su dispositivi e installazioni reali ([QA-manuale.md](QA-manuale.md)): sync su due dispositivi, notifiche, Google Calendar reale, timer multi-dispositivo, widget, funzioni Windows, Drive, Cestino, A1-A9, B6, e le funzioni del 2026-12-07 (QA §21-§26).
- Rivedere le tre scelte sui dati dell'ADR 0016, approvare la parte IA.
- Backup su Drive: abilitare la Drive API e lo scope `drive.file`, se non già fatto ([setup-account.md](setup-account.md) §3).
- Abilitare la Tasks API e aggiungere lo scope ([setup-account.md](setup-account.md) §3); inserire la chiave OpenRouter (parte IA).
- Decidere quando lanciare le prossime release.

## Punti chiusi

Le istruzioni dei punti chiusi sono nella storia di Git; esiti e controlli in [REGISTRO_ATTIVITA.md](REGISTRO_ATTIVITA.md).

| Punto | Chiuso |
|---|---|
| T0.1 Codifica e BOM | [x] (2026-12-03, Claude, commit `bb0eae5`) |
| T0.2 Stato degli ADR e T0.3 allineamento dei documenti | [x] (2026-12-03, Claude) |
| T0.4 Manuale d'uso, T0.5 test di A6 e A7, T0.6 B3 parte 1 | [x] (2026-12-03, Claude) |
| T0.7 Luoghi, T0.8 impaginazione checklist, T0.9 sync solo Wi-Fi | [x] (2026-12-03, Claude, #166, #167, #168) |
| B4 (T1) Progetti in un modulo separato | [x] (2026-12-04, commit a nome di Matteo Pinna, #169 e #170); il seguito è R2 |
| B6 (T3) Inbox verso gli altri tipi | [x] (2026-12-04, core in #172, completato da Claude in #173) |
| T7 Debito tecnico | assorbito in R1 (test) e R3 (divisioni); nessuna parte è su `main` |
| B2 Google Tasks bidirezionale e attività senza durata (ADR 0016) | [x] (2026-12-05, Claude, #207) |
| B7 Registro attività più ricco (ADR 0020) | [x] (2026-12-05, Claude, #208) |
| Luoghi dagli eventi di Google Calendar (ADR 0051) | [x] (2026-12-11, Claude, in PR) |

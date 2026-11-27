# ADR 0009: Timer su più dispositivi

Stato: proposto (2026-11-27), da approvare da Matteo prima dell'implementazione.

## Contesto

Spec §6 e C4: il timer su più dispositivi è fondamentale. Lo avvio su un dispositivo, lo vedo e lo comando dall'altro. Ogni comando ha ID, orario, dispositivo e versione, ed è idempotente. Il timer funziona offline e si riconcilia dopo. I conflitti tra comandi simultanei si conservano, non si scartano in silenzio. Il tempo non si inventa quando lo stato è incerto. Normalmente c'è un solo timer principale attivo.

Cosa c'è oggi su main (step 3, ADR 0007, PR #46):

- `timer_session` è una riga sincronizzata con il merge generico last-write-wins su `updated_at` (`SyncRows`). La colonna `state` (RUNNING, PAUSED, ENDED), `ended_at`, `outcome` e `activity_id` viaggiano con la riga.
- `timer_event` (START, PAUSE, RESUME, END) è uno storico solo in aggiunta: l'ID del comando è la chiave e una copia ripetuta si applica una volta sola. Il tempo trascorso si calcola già dagli eventi (`TimerMath.runningTime`), non da un contatore.
- La voce del registro (`activity_entry`, con `session_id`) si scrive nel dispositivo che chiude la sessione, con un ID nuovo.
- `settle()` chiude da solo i conto alla rovescia e le fasi Pomodoro arrivati al traguardo e avvia la fase successiva. Gira su ogni dispositivo che ha l'app attiva (`TimerSupervisor`) e su Android anche dall'allarme (`TimerReceivers`).
- `start()` rifiuta un nuovo timer se ce n'è già uno attivo in locale. `selectActive` ne mostra uno solo (`LIMIT 1`).
- Il segnale realtime (RTDB/SSE) fa scaricare subito i cambiamenti ai dispositivi con l'app attiva. Ad app chiusa valgono WorkManager e la sync periodica.

Problemi che questo comporta con due dispositivi:

1. **Registro doppio.** Se entrambi i dispositivi chiudono la stessa sessione prima di vedersi (offline, oppure tutti e due con `settle()` al traguardo), nascono due `activity_entry` con lo stesso `session_id` e ID diversi. Il tempo conta due volte in obiettivi, statistiche e Planner.
2. **Pause doppie.** Con `settle()` su due dispositivi, alla fine di un Pomodoro ciascuno crea la propria sessione di pausa con un ID diverso: due timer attivi.
3. **Stato che contraddice i comandi.** La riga vince per `updated_at`, gli eventi si sommano. Se A chiude alle 10:05 e B, offline, mette in pausa alle 10:07, vince la riga di B (PAUSED) mentre gli eventi dicono che la sessione è finita. La sessione risorge e il registro ha già la voce di A.
4. **Due timer attivi.** Avvii offline su due dispositivi lasciano due sessioni RUNNING. L'app ne mostra una; l'altra resta aperta senza che nessuno la veda e continua a contare.

## Decisione

### 1. I comandi decidono lo stato

Lo stato della sessione si ricava dagli eventi, ordinati per `at`, poi per ID. La riga `timer_session` resta la cache di lettura, sincronizzata come oggi, ma dopo ogni applicazione di eventi (locali o arrivati dalla sync) si ricalcola dagli eventi stessi. In caso di disaccordo vincono gli eventi.

Regole di lettura degli eventi:

- Un comando che non ha senso nel punto in cui cade si ignora: PAUSE su una sessione già in pausa, RESUME su una che sta andando, qualunque comando dopo END. Resta nello storico, ma non cambia lo stato.
- **Vince il primo END.** Una sessione chiusa resta chiusa: un comando arrivato dopo da un altro dispositivo non la riapre. Il tempo si ferma al primo END, quindi non conta tempo in più.
- Se arrivano tardi comandi che cadono prima dell'END vincente (per esempio una pausa fatta offline prima della chiusura), si applicano al loro posto e la durata si ricalcola.

### 2. Una sola voce di registro per sessione

Per le sessioni del timer, l'ID della voce di `activity_entry` è l'ID della sessione: un UUID v7, quindi la regola sugli ID resta rispettata. Due dispositivi che chiudono la stessa sessione scrivono la stessa voce e la sync le unisce in una. Dopo l'unione, la voce si ricalcola dagli eventi con l'END vincente, quindi tutti i dispositivi arrivano allo stesso risultato. Le voci già esistenti restano come sono: niente migrazione dei dati.

Le correzioni manuali (`activity_correction`) restano come oggi. Una voce corretta a mano non si ricalcola più dagli eventi.

### 3. Transizioni automatiche uguali su tutti i dispositivi

La fase che `settle()` avvia dopo il traguardo (la pausa dopo il lavoro, il lavoro dopo la pausa con `auto_next`) ha un ID ricavato dalla sessione precedente. È un UUID v7 valido: la parte del tempo è l'istante del traguardo, la parte casuale viene da un hash dell'ID precedente. Due dispositivi che fanno la stessa transizione producono la stessa sessione, e la sync la unisce in una. Anche gli ID dei comandi automatici (l'END al traguardo e lo START della fase dopo) si ricavano dalla sessione, così non si duplicano neanche nello storico.

### 4. Un solo timer principale

Se dopo una sync ci sono due sessioni attive (avvii offline su due dispositivi):

- Diventa principale quella avviata per ultima. Le schermate, i widget e le notifiche mostrano quella.
- L'altra non si chiude da sola, perché non so quando l'utente ha smesso davvero. Compare un avviso: "C'è un altro timer acceso" con titolo, dispositivo e ora di avvio. Le scelte sono: **Fermalo all'ultimo comando**, che chiude la sessione all'orario dell'ultimo comando noto senza aggiungere tempo; **Fermalo adesso**; **Scartalo**, che non va nel registro.
- Finché l'utente non sceglie, la sessione secondaria resta aperta e non scrive niente nel registro. Se intanto sembra dimenticata (regola esistente `looksForgotten`), vale la scelta già presente per i timer dimenticati.

### 5. Orari e dispositivi

- Gli orari dei comandi sono quelli del dispositivo che li dà, come oggi. Non si usa l'ora del server, che richiederebbe scritture in più su Firestore. Un comando con un orario nel futuro di oltre 2 minuti rispetto a chi lo riceve si tratta come se fosse arrivato adesso.
- Ogni comando ha il suo `device_id`. La scheda della sessione mostra da dove è stata avviata e, se diverso, da dove è stata fermata.

### 6. Offline e notifiche

- Offline il timer funziona come oggi. I comandi vanno nella coda con priorità realtime e partono al ritorno della rete.
- Quando dalla sync arriva la chiusura di una sessione che su questo dispositivo era attiva, si tolgono la notifica, il servizio in primo piano Android, l'allarme del traguardo e l'icona della tray. Non suona niente: il suono di fine resta solo sul dispositivo che ha chiuso la sessione o che ha visto il traguardo mentre era attivo.

## Fuori da questo ADR

- Timer secondari che convivono (spec: futuri o facoltativi).
- Merge per campo delle note della sessione: restano LWW sulla riga.
- Ora del server e correzione dello scostamento degli orologi.

## Conseguenze

- Nessuna nuova tabella e nessuna migrazione. Cambiano la logica del timer (`SqlTimerRepository`, `TimerMath`) e il punto in cui la sync applica le righe del timer: serve un aggancio per ricalcolare la sessione dopo l'applicazione degli eventi, senza che il modulo timer dipenda dalla sync (ADR 0002).
- Quote Firestore: invariate. Gli ID uguali non aggiungono scritture, anzi i duplicati si fondono.
- Test automatici: comandi concorrenti in ordine diverso con lo stesso stato finale; due END con una sola voce di registro; due `settle()` con una sola pausa; due avvii offline con l'avviso.
- Prova manuale: due dispositivi reali, uno offline, con i casi sopra.

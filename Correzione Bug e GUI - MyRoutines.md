## Bug tecnici e funzionalitÃ 

### Applicazione Windows
* Il programma deve essere eseguibile in un'unica istanza, non deve essere possibile a software aperto aprirlo di nuovo. Se il software Ã¨ aperto minimizzato e lo rilancio si deve aprire l'istanza minimizzata â€” implementato
* Le shortcut non funzionano, nÃ© ctrl-z per annullare, nÃ© ctrl-k per la ricerca â€” implementato

### Account
- Quando effettuo l'accesso all'account dovrebbe sincronizzare direttamente anche il calendario. In alternativa dovrebbe uscire un popup che mi chiede se voglio sincronizzarlo. â€” implementato
- All'apertura, se il token di accesso Ã¨ scaduto, l'app lo segnala subito con un avviso visibile in tutte le schermate. â€” implementato

### Calendario
- La sincronizzazione del calendario Ã¨ estremamente lenta, soprattutto modificando qualcosa su Google bisogna aspettare troppo â€” implementato
- La sincronizzazione del calendario tra dispositivi dovrebbe essere pressochÃ© immediata: se aggiungo o modifico una cosa da pc dovrei vedere subito la cosa sull'app del telefono â€” implementato
- Voglio che siano gestiti esattamente i colori di Calendar in app, in senso bidirezionale, devo poter gestire gli eventi in maniera semplice â€” implementato
- Vorrei una spunta sugli eventi in calendario per fare in modo che se due eventi in calendario si sovrappongono io possa indicare se sono presente ad entrambi (e quindi ho la necessitÃ  di spostarne uno dei due, se possibile) oppure se sono presente a solo uno dei due, spuntare di conseguenza quello dove non sarÃ² presente e che quindi anche la rappresentazione grafica cambi magari con un pattern tratteggiato nel calendario â€” implementato (modello dati, schema DB, UI editor con selettore presenza, sfondo trasparente + testo "Non presente" per eventi ABSENT; logica automatica di trattenimento sovrapposizioni gestita manualmente dall'utente tramite il selettore)

## Gestore eventi
* non deve essere possibile suggerire eventi in orari passati (ad esempio mi ha suggerito la mattina di oggi, anche se era praticamente finita e l'evento sarebbe dovuto iniziare prima dell'orario in cui apportavo la modifica) â€” implementato

### Gestore progetti
* Non posso ne creare categorie da qui. La sezione dentro al progetto Ã¨ ambigua e non posso utilizzare nemmeno quella â€” implementato

### Aggiunte
- Aggiungere una sezione di sole checklist, senza dover considerarle come cose appartenenti ad impegni o altro — implementato (modello dati, schema DB, repository, ViewModel, UI lista + dettaglio con toggle done e gestione voci, integrazione Koin e navigazione nel menu completati)
- Aggiungere una sezione spostamenti, dove inserire gli spostamenti più comuni per me, con i relativi tempi. Poi impostare per le attività i luoghi dove si svolgono e dove andare al successivo (se ho un altro impegno o se torno a casa) — implementato (modello dati, schema DB, migrazione 31.sqm, repository, ViewModel, UI PlacesScreen, selettore luogo/luogo successivo nell'editor task, integrazione Koin e navigazione completati)

### Timer
28 | - FunzionalitÃ  in tempo reale non presente: se avvio un timer un cronometro o altro non mi si sincronizza in tempo reale. — implementato (timer_session/timer_event sincronizzati, reconcile dopo download, avviso 'altro timer acceso'; verificato tramite test automatizzati desktop; non verificato su dispositivi reali)
29 | - Tempo di sincronizzazione troppo lungo per attivitÃ  concluse: ho aggiunto eventi da telefono e da pc e l'altro dispositivo ha impiegato troppo o ha sincronizzato all'avvio del timer successivo. — implementato (segnali realtime SSE/RTDB, debounce 5s, sync periodica 10min; verificato tramite test automatizzati desktop; non verificato su dispositivi reali)
30 | - Quando un timer Ã¨ in corso anche sugli altri dispositivi deve vedersi nella sezione corrispondente solo e soltanto quello con il tempo che scorre — implementato (state.others + OtherTimerCard con tre opzioni; verificato tramite test automatizzati desktop; non verificato su dispositivi reali)

## Bug e modifiche alla GUI

### Windows
* Prima del segno " ' " c'Ã¨ sempre una " \ " quindi il testo "l'applicazione" viene scritto "l\ 'applicazione" â€” implementato
* Inserire sia nella schermata un tasto rapido per la sincronizzazione â€” implementato
* Aggiungere visualizzazione AMOLED con sfondo nero â€” implementato
* Vorrei un'animazione fatta bene per quando la finestra passa sotto i 1200px di larghezza â€” implementato

### Android
- Sistemare il menu e rimuovere voci duplicate che sono presenti anche nella barra inferiore â€” implementato
- Adottare schema a caselle quadrate per il menÃ¹ â€” implementato
- Inserire visualizzazione AMOLED con nero vero â€” implementato




# Discrepanze con documento QA-manuale
- non trovo la modalitÃ  "Focus" o concentrazione o come la si voglia chiamare â€” implementato (bottone Focus reso piÃ¹ evidente nella scheda del timer attivo)
- non capisco bene dove dovrebbe funzionare ctrl-z ma ho provato con l'eliminazione di ativitÃ  (anche in gruppo) e di note in inbox e comunque non l'ha ripristinati â€” implementato (snackbar con undo ora dura di piÃ¹ quando c'Ã¨ un'azione annullabile, cosÃ¬ ctrl-z ha tempo di agire)













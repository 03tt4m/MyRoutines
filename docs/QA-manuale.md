# QA manuale (Matteo)

Aggiornato: 2026-12-18 (ultima sezione §142). Lista unica delle prove manuali; `docs/STATO.md` rimanda qui per i dettagli.

Dal 2026-12-07 Matteo inizia le prove. Le PR non le aspettano.

Segna una prova solo dopo averla eseguita (`[x]` ok, `[!]` problema) e annota sotto dispositivo, versione e risultato. Le caselle vuote indicano che l'esito non è registrato qui.

Legenda: **A** = Android, **W** = Windows. Se non indicato, vale per entrambi.

## 0. Prerequisiti

- [x] A: installa l'APK **firmato di release** (accesso Google e Calendar non funzionano con APK debug/CI: firma diversa).
- [x] W: installa MSI (o zip portatile). SmartScreen: Maggiori informazioni, Esegui comunque.
- [x] Firebase: progetto Spark pronto (`docs/setup-account.md` §2).
- [x] Realtime DB (§2.5): regole di `firebase/database.rules.json` pubblicate e URL in `MYROUTINES_FIREBASE_DATABASE_URL` **prima** di compilare la build usata per le prove RTDB.
- [x] Google Calendar: API abilitata nel progetto; consenso OAuth "In production" (§3.3), altrimenti il permesso scade dopo 7 giorni. Un account di prova con 2 calendari modificabili e uno di sola lettura.
- [x] Due dispositivi con lo stesso account Google (telefono + PC).
- [x] A: permesso notifiche concesso; allarmi esatti consentiti.
- [x] Prima di iniziare: Impostazioni > Backup > Salva un backup su file.

## 1. Installazione e primo avvio (manuale §1)

- [x] A: installa sopra una versione precedente → i dati restano.
- [x] W: MSI sopra versione precedente → i dati restano.
- [x] Avvio senza account e senza rete: l'app funziona subito.

## 2. Navigazione (§2)

- [x] A: barra in basso con 5 voci; Menu evidenziato nelle sezioni fuori barra; indietro torna alla sezione precedente.
- [x] A: pulsanti Cerca e Annota visibili, spariscono in Focus.
- [x] W: barra laterale; sotto 1200 px solo icone; Esc indietro; Ctrl+1..9.
- [x] Azione di gruppo distruttiva → avviso con Annulla (W anche Ctrl+Z).
- [x] R3 (#180-#184): la shell non cambia: stesse sezioni, scorciatoie da tastiera e globali, palette, apertura da notifica e Focus come prima (A e W).

## 3. Principale

### 3.1 Oggi
- [x] Blocchi Inbox, Eventi, Routine, Obiettivi, Attività; Impostazioni > Home > Sezioni di Oggi: spegni e riordina → Oggi si aggiorna.
- [ ] Step 13: con attività in ritardo e "Proponi di spostarle", riquadro con Sposta a oggi / A domani / Non ora.
- [ ] Step 13: "Spostale da sole": alla prima apertura del giorno le scadenze flessibili passano a oggi, le rigide solo proposte.
- [x] Step 22: eventi Google visibili nel blocco Eventi.

### 3.2 Inbox
- [x] Annota → voce in Inbox; Trasforma in > Attività; Elimina + Annulla.
- [x] B6, per Progetto, Evento, Routine e Obiettivo: il modulo si apre con titolo e note; Salva toglie la voce dall'Inbox; Annulla nell'avviso elimina l'elemento e riporta all'Inbox con la voce.
- [x] B6, per gli stessi quattro tipi: chiudere senza salvare, premere Indietro e cambiare sezione lasciano la voce nell'Inbox; un nuovo elemento creato dopo parte vuoto.
- [x] B6: ruotare il telefono con il modulo aperto da una voce non perde il testo; la voce si converte al salvataggio.
- [x] B6: "domani alle 15 dentista" propone un evento e il modulo ha giorno e ora; "toner domani" crea un'attività pianificata domani; il nome di un progetto aperto la collega al progetto.

## 4. Pianificazione

### 4.1 Planner
- [x] Piano e Priorità; Perché spiega il punteggio.
- [ ] Proponi il piano ogni mattina: acceso in Impostazioni > Planner, resta dopo il riavvio; con attività da pianificare compare il riquadro oggi; Applica mette i blocchi, Non ora lo chiude; non torna lo stesso giorno e torna il giorno dopo; spento non compare mai (A e W).
- [ ] Step 9c: obiettivo A rischio collegato a progetto/tag → attività collegate salgono; Perché mostra "Aiuta un obiettivo a rischio (titolo)".
- [ ] Step 9d: obiettivo di tempo A rischio senza attività aperte → blocco proposto; Metti nel calendario; nella scheda Segna come fatto → progresso sale; secondo tocco non conta di nuovo; il blocco arriva sull'altro dispositivo con il legame.
- [ ] Step 13b: attività in ritardo fuori dal piano → proposta di giorno; Sposta così sposta; Non ora la nasconde fino a domani.
- [x] Step 19: trascina blocchi nel Planner (A tocco, W mouse).
- [x] Step 22: eventi Google occupano tempo; "libero" e calendari fuori dal Planner non lo tolgono.
- [x] Come stai e dove sei: energia e posti cambiano il punteggio solo delle attività con contesto o energia, il Perché mostra Si fa dove sei / Si fa altrove / Adatta alla tua energia / Chiede più energia; un secondo tocco toglie l'energia; il menu Dove sei resta aperto mentre spunti; cambiando giorno le scelte sono di quel giorno; su telefono stretto la riga va a capo senza tagli.
- [x] Step 7b varianti routine nel Planner: con una routine in programma (con passi in Breve, Standard e Completa) e giornata in sovraccarico o con Poca energia / profilo Recupero, il Planner propone Breve indicando il motivo e il tempo risparmiato; toccando Usa Breve la durata nella timeline si riduce, il tempo libero cresce e le attività escluse entrano nel piano, senza modificare il modello della routine; con Molta energia o profilo Studio/Allenamento coerente senza sovraccarico propone Completa; nel Planner di oggi Avvia / Riprendi apre l'esecuzione nella variante scelta.
- [x] R3 (#180-#184): Planner come prima: proposta, applica, proposta del mattino, ripianificazione, varianti delle routine.

### 4.2 Settimana
- [x] Eventi Google presenti; pianificazione della settimana funziona.

### 4.3 Revisione
- [x] Numeri coerenti con la giornata; Sposta tutte a domani; voto e nota; Chiudi / Salta.

### 4.4 Attività
- [x] B5 editor (A e W): Stima Fissa e Intervallo, passaggio tra le due, massima sotto la minima (avviso, non salva); in Avanzate Inizio, Giorno preferito, Opportunistica, Difficoltà (secondo tocco toglie); inizio dopo la scadenza (avviso, non salva); chiudi e riapri, i valori restano; su Windows passando da un'attività all'altra la sezione non resta con lo stato della precedente.
- [x] B5 filtri: chip Opportunistiche, Non ancora iniziate, Difficoltà N solo dei valori presenti; combinati con vista e progetto; salvati in una vista e ripristinati; su telefono stretto la riga va a capo.
- [x] B5 Planner e Settimana: attività con inizio domani assente oggi e presente domani; giorno preferito nel Perché; opportunistica dopo le facoltative; durata da intervallo.
- [x] B5 aggiornamento e sync: aggiorna un database esistente (le attività restano); aggiorna tutti i dispositivi, poi imposta i campi e verifica che arrivino sull'altro.
- [x] Durata abituale: registra due sessioni completate sulla stessa attività; nell'editor compare Di solito ci metti N min, Usa compila la stima e la riga sparisce; con una sola sessione non compare.
- [x] Step 13: ripetizione: completa → nuova occorrenza; annulla; Salta questa volta; Non ripetere più.
- [x] Step 13: completare un'attività bloccata chiede conferma (motivo facoltativo).
- [x] Contesto ed energia: nell'editor imposta Dove si fa ed Energia che serve, chiudi e riapri (restano); nella lista compaiono i chip solo dei valori usati, filtrano da soli e insieme a vista e progetto/tag; la riga mostra posto ed energia; un'attività che si ripete passa i valori alla volta successiva; dopo la sync l'altro dispositivo li vede.
- [x] Step 5b panoramica progetto: apri un progetto con inizio, scadenza, attività con stima e un po' di tempo registrato dal timer; la panoramica mostra conteggi, tempo (totale e 7 giorni), stima rimasta, prossime scadenze e Da cui partire; un'attività scaduta o una scadenza passata portano a A rischio o In ritardo con il motivo; completando tutto diventa Tutto fatto; le chiuse stanno sotto Chiuse; toccando una riga si apre l'attività.
- [x] Step 2b viste: Pronte nasconde In attesa, Delegata, Bloccata, Sospesa, completate e attività con dipendenza obbligatoria aperta; In attesa mostra In attesa e Delegata; Bloccate mostra Bloccata e dipendenze obbligatorie aperte; finita la dipendenza l'attività passa a Pronte; vista vuota → messaggio; combinata con filtro progetto/tag; quattro segmenti leggibili su telefono stretto.
- [x] Step 2d raggruppa e bacheca: Raggruppa per Priorità, Progetto, Durata e Stato dà i gruppi attesi (solo quelli pieni, Chiuse in fondo); Bacheca mostra le colonne da scorrere di lato su telefono e su Windows; Sposta in cambia priorità, progetto o stato con Annulla; in Chiuse completa (con conferma se c'è una dipendenza aperta, nuova volta se si ripete); da Chiuse riapre; con Data e Durata niente Sposta in; su Windows largo l'editor si apre a destra della bacheca; chiusa e riaperta l'app le scelte restano; selezione multipla funziona anche in bacheca.
- [x] Step 2e Timeline: barre dal giorno pianificato alla scadenza nei gruppi di Raggruppa per; oggi evidenziato, scadenze passate in rosso, frecce sulle barre che continuano fuori; frecce in alto e Oggi spostano i giorni; conteggio prima, dopo, senza data; tocco apre l'editor (a destra su Windows largo); sette giorni leggibili su telefono stretto, fino a quattordici su Windows; niente Seleziona in Timeline.
- [x] Step 2f trascinamento: in Bacheca (Priorità, Progetto, Stato) pressione lunga su una scheda e rilascio su un'altra colonna la sposta con Annulla, la colonna di arrivo si evidenzia, ai bordi la bacheca scorre; in Chiuse completa; con Data e Durata non trascina; con selezione attiva non trascina; in Timeline il trascinamento laterale di una barra sposta pianificata e scadenza insieme con Annulla, le scadenze rigide e le chiuse non si muovono; con Priorità, Progetto o Stato tieni premuta una barra e rilasciala su un'altra corsia visibile, usando l'intestazione o una barra come destinazione; verifica l'evidenziazione e l'Annulla; con Data, Durata o Campo personalizzato non cambia corsia; prova con dito su Android e mouse su Windows.
- [x] Step 2e viste salvate: Salva vista con un nome, il chip rimette vista, filtri, posto, energia, raggruppamento e disposizione; chip evidenziato quando la vista è quella attuale; crocetta elimina con Annulla che la rimette al suo posto; stesso nome aggiorna; dopo la sync l'altro dispositivo vede le viste; progetto eliminato → la vista mostra tutto.
- [x] Step 13b: "Il secondo giovedì" e "L'ultimo venerdì" scelti in base alla data nell'editor; mese senza quinto giovedì → ultimo.
- [x] Step 13b: serie contata dal completamento con Crea in anticipo: le occorrenze entrano nella finestra scelta e la finestra avanza ogni giorno; chiudendo in anticipo o in ritardo, le future non modificate si riallineano, quelle ritoccate restano senza date duplicate; dopo la sync, controlla il risultato su un secondo dispositivo.
- [x] Step 19 A: tieni premuto → selezione multipla; azioni di gruppo con conteggio e Annulla; swipe (completa/riapri, elimina).
- [x] Step 19 W: Ctrl+A, Canc, Esc, Ctrl+Z.
- [x] R3 (#180-#184): lista, viste salvate, selezione e azioni di gruppo; scheda di un'attività (checklist, sotto-attività, tag, ripetizione, dipendenze); dialogo Ripetizione (tutte le frequenze, fine, altre opzioni).

### 4.5 Progetti
- [x] Crea, cambia stato, elimina (le attività restano senza progetto).
- [x] Progetti completi: le sette sezioni compaiono solo dopo Salva; Tappe: aggiungi, cambia data, segna raggiunta e riapri, elimina (le attività restano senza tappa); Attività raggruppate per tappa con il campo sotto ogni tappa; Bacheca e timeline apre Attività filtrata sul progetto.
- [x] Progetti, Tappa nell'editor dell'attività: compare solo con un progetto che ha tappe, cambiando progetto si toglie.
- [x] Progetti, Calendario (cambio mese, giorno con tappa, scadenze e pianificate), Registro (voci per giorno), Analisi (8 settimane), Documenti: link a Drive aperto nel browser (A e W), indirizzo non valido rifiutato, routine collegata, obiettivo collegato visibile.
- [x] Progetti, Calendario: collega una serie MyRoutines e verifica le occorrenze nei giorni del mese; collega una singola occorrenza Google e verifica che le altre restino scollegate; scollega dal progetto e controlla che gli eventi restino nel calendario. Dall'editor di un evento MyRoutines e di un Google già importato assegna e rimuovi il progetto.
- [x] Progetti su due dispositivi: tappe, link, riferimenti agli eventi e tappa delle attività arrivano con la sync; per Google arrivano solo i riferimenti e i dettagli restano nella cache locale; eliminando il progetto i collegamenti spariscono anche sull'altro dispositivo ma gli eventi restano nel calendario.
- [x] Step 5d, campi personalizzati: in Impostazioni > Modelli e campi crea un campo per tipo (testo, numero con virgola, sì o no, data, data e ora, scelta, voto, durata, percentuale, calcolato con {Nome}, collegamento); compilali in un'attività e in un progetto, valore non valido segnato in rosso, calcolato che si aggiorna, tipo non modificabile dopo, eliminazione con conferma.
- [x] Step 5d, modelli: Salva come modello da un'attività con checklist, sotto-attività, ripetizione, promemoria e scadenza tra 3 giorni; Da modello in Attività (anche filtrata su un progetto) crea la copia con le date spostate e la apre. Da un progetto con tappe e attività: Da modello nell'elenco con nome e inizio diverso, tappe e scadenze spostate.
- [x] Step 5d, modelli da zero: in Impostazioni > Modelli e campi crea un campo numerico attività, uno a scelta e un campo calcolato basato sul numero; crea un modello di attività senza sorgente con priorità, importanza, urgenza, contesto, energia, stima, scadenza/pianificazione relativa, checklist, sotto-attività e valori per i primi due campi. Da modello crea l'attività e verifica i valori e il calcolo. Crea anche un modello di progetto senza sorgente con obiettivo, note, priorità, campi personalizzati, scadenza dopo 30 giorni, due tappe e due attività iniziali; usalo con un nome e una data di inizio diversi e verifica valori, campo calcolato, scadenza ancorata alla data scelta, tappe e attività. Rinomina i modelli e verifica che gli elementi già creati restino indipendenti.
- [x] Step 5d, progetti annidati, tag e storico: Dentro il progetto (niente cicli, messaggio), elenco rientrato, Sottoprogetti nella Panoramica, eliminazione del genitore (i figli salgono); tag sul progetto; Storico con creazione, rinomina, stato, tappe e attività completate.
- [x] Step 5d su due dispositivi: campi, valori, modelli, tag dei progetti, storico e sottoprogetti arrivano con la sync.
- [x] R3 (#180-#184): Progetti come prima: elenco, nuovo da modello, scheda, collegamenti, tag.

### 4.6 Obiettivi
- [x] Step 9b Giorni di fila: serie regge fino a sera; si interrompe dopo un giorno saltato e lo dice.
- [x] Step 9b Risultato misurato in discesa (80 → 75 kg) e in salita (40 → 60 %): progresso = strada fatta.
- [x] Step 9b Insieme con 2 sotto-obiettivi, Quanti ne servono 1 poi 2; sotto-obiettivo non nell'elenco principale; un sotto-obiettivo non può contenerne altri.
- [x] Step 9b collegamento a un tag: contano attività e tempo con quel tag.
- [x] R3 (#180-#184): obiettivi come prima: valutazione e previsione di ogni tipo; editor di un obiettivo, nuovo ed esistente, per tutti i tipi.

### 4.7 Calendario
- [x] Viste Giorno/3 giorni/Settimana/Mese/Agenda; filtri livelli.
- [x] Evento ripetuto: Solo questo / Questo e successivi / Tutti.
- [x] Step 19: trascina eventi e blocchi (A dito, W mouse); W Alt+frecce; Annulla.
- [x] Step 6b: editor evento sopra un evento Google o un appuntamento: riga rossa, orari liberi proposti (un tocco sposta l'evento), conferma Salva lo stesso con Solo gravi; sopra un blocco o una routine solo riga gialla e nessuna conferma con la modalità predefinita.
- [x] Conferma sovrapposizioni: prova Solo gravi (predefinito), Tutte e Nessuna negli editor interni e Google; gli avvisi restano sempre visibili. Dopo la sync, verifica che la scelta sia la stessa sull'altro dispositivo.
- [x] Step 6c: trascina un blocco sopra un appuntamento (Calendario e Planner): avviso "Spostato sopra un impegno" con Annulla; trascinato in un orario libero resta "Evento spostato".
- [x] Step 9d: scheda blocco di un obiettivo: Segna come fatto una volta sola per occorrenza; cambiando tipo il legame si perde.
- [x] Google Calendar: vedi §11.

### 4.8 Timer
- [x] Cronometro, Countdown, Pomodoro; Pausa/Riprendi/Ferma/Scarta; Ferma → voce nel registro, Scarta no.
- [x] Un solo timer: avviarne un secondo propone di fermare il primo.
- [x] Pausa/ripresa automatica del Pomodoro; notifica a fine lavoro e pausa.
- [x] Focus: navigazione nascosta, nota rapida, interruzioni, riepilogo finale.
- [x] Timer dimenticato: Scegli quando ho finito.
- [x] Registro: aggiungi, modifica, elimina sessione.
- [x] A: notifica del timer con comandi, ad app chiusa.
- [x] W: timer continua con finestra chiusa (chiusura = tray).
- [x] Timer multi-dispositivo: avvio sul telefono e pausa/stop dal PC (e viceversa) dopo la sync.
- [x] Pomodoro aperto su due dispositivi: il traguardo avvia una sola pausa.
- [x] Stessa sessione fermata su entrambi offline: al riconnettere compare una sola voce nel registro.
- [x] Due avvii offline: dopo la sync compare "C'è un altro timer acceso"; prova Fermalo all'ultima azione, Fermalo adesso e Scartalo.

#### Intervalli, progressivo e suoni (ADR 0027)

- [x] Modalità Intervalli: Intervalli 40/20, Tabata e Progressivo di serie; Avvia; l'orologio scende per fase, l'etichetta passa da Lavoro: giro 1 di 8 a Riposo e di nuovo a Lavoro, la barra avanza sull'intero schema.
- [x] Pausa a metà di un riposo, attesa di qualche minuto, Riprendi: la fase riparte da dove era; la fine dello schema è slittata.
- [x] A: schermo spento e app chiusa, a ogni cambio di fase arriva l'avviso con il suono scelto (prova anche con risparmio energetico e Doze); l'ultimo si chiama Schema finito e compare nel centro notifiche, gli altri no.
- [x] A: in Impostazioni di sistema compaiono i canali Avvisi del timer (standard, delicati, decisi, solo vibrazione, silenziosi); cambia suono a uno e controlla che valga.
- [x] W: Intervalli con la finestra chiusa (tray): avvisi a ogni fase, tre toni con Deciso, nessun suono con Solo vibrazione e Silenzioso.
- [x] Fine schema: il timer si ferma da solo, nel registro una voce con la durata totale e l'esito Completata; fermandolo prima, esito Parziale.
- [x] Nuovo preset in modalità Intervalli: passa da Intervalli a Progressivo, giri e riposo a zero (niente fasi di riposo); schema troppo lungo mostra l'avviso e Salva resta spento.
- [x] Due dispositivi: avvia lo schema sul telefono, sul PC si vedono la fase e il tempo giusti; pausa dal PC.
- [x] Android: tile, scorciatoia o widget Focus con un preset a Intervalli avviano lo schema (non un Pomodoro).
- [x] Countdown con Suono Silenzioso: nessun suono alla fine.

#### Registro più ricco (ADR 0020)

- [ ] Dettagli: quantità con unità, qualità, energia salvati e riletti; correzione che li cambia.
- [ ] Conta per con due progetti 70/30: tempo dei progetti e suddivisione delle statistiche divisi, totale del giorno invariato; obiettivo collegato a un progetto conta la sua parte.
- [ ] Somma diversa da 100: Salva disattivato.
- [x] Esporta CSV, apri in Excel; reimportato: zero voci nuove. File con righe sbagliate: motivi chiari. Annulla dopo l'importazione.
- [x] Android: scelta e salvataggio del file in entrambi i versi.
- [x] Due dispositivi con sync: dettagli e parti arrivano sull'altro.

### 4.9 Routine
- [x] Crea con varianti, fasi, passi facoltativi; Avvia Guidata e Lista; Fatto/Salta; Pausa; Termina; Interrompi (tempo nel registro come interrotto); Salta oggi; serie e record.
- [x] Step 4b (ADR 0010): routine ogni 2 settimane e ogni 3 giorni da una data, con un'eccezione; controllare che compaiano solo nei giorni giusti in Routine, Oggi, Calendario, Planner e nei promemoria.
- [x] Passo consigliato: si salta, non blocca Completata; criteri Tempo, Passi e tempo, Quando la termino: il dialogo di Termina dice cosa manca e l'esito nel registro è quello atteso.
- [x] In esecuzione (Lista): sposta, togli un passo non fatto, cambia variante a metà (i passi fatti restano), aggiungi un passo e Salva nel modello; la prossima esecuzione parte dal modello aggiornato.
- [x] Modello cambiato con una routine in corso, anche dall'altro dispositivo dopo la sync: compare la proposta, Aggiorna i passi da fare cambia solo quelli da fare, Tieni com'è la fa sparire.
- [x] Tolleranza 1 e obiettivo 3 volte a settimana: serie e settimane di fila nella scheda e nello Storico; durata abituale dopo tre esecuzioni completate; Duplica crea una copia indipendente.
- [x] Copia delle routine su Google con una routine ogni 2 settimane e una ogni 3 giorni con eccezione: la serie su Google ha gli stessi giorni.
- [x] Compatibilità: con un dispositivo ancora alla versione precedente la routine ogni 3 giorni compare ogni giorno; aggiornare insieme Android e Windows.

### 4.10 Statistiche
- [x] Periodi e confronto; drill-down; Perché sui suggerimenti; Focus e interruzioni; piano contro realtà; obiettivi nelle statistiche.

### 4.11 Motore di regole condiviso (PR #121, ADR 0012)
- [ ] Trigger di routine con condizione su evento in calendario: prova un evento interno, una serie, un evento di più giorni e un evento Google; la routine compare nei giorni corretti. I blocchi del Planner non contano come eventi.
- [ ] Dipendenza condizionale su stato, campo, luogo ed evento: verifica che una condizione falsa disattivi il ramo e che luogo e calendario seguano il contesto reale.
- [ ] Ricorrenza condizionale: verifica che la nuova occorrenza venga creata solo quando la regola è soddisfatta.
- [ ] Migrazioni: installa l'APK sopra una versione precedente e avvia; nessuna schermata di errore e routine, dipendenze e ricorrenze esistenti intatte. Una routine senza trigger segue solo la programmazione.
- [ ] Trigger di routine (ADR 0011): "Dopo le 09:00", profilo, energia e "Routine completata" fanno comparire la routine solo quando vere, senza cicli su se stessa; prova Tutte e Almeno una con due condizioni; luogo ed evento in calendario si modificano dall'editor senza errori.
- [ ] Dipendenze annidate (ADR 0006): "Trasforma in gruppi", un ramo OR dentro un gruppo AND, salva e riapri; il Planner esclude l'attività bloccata e la riammette quando il gruppo è soddisfatto; prova anche le regole su stato e su campo (valori separati da virgola).

### 4.12 Checklist e luoghi (manuale §4.11 e §4.12)
- [ ] Checklist: titolo e campo del nome usabili (A e W); crea una checklist, aggiungi voci fino a superare lo schermo (il campo resta visibile), spunta, elimina.
- [ ] Luoghi: aggiungi, modifica ed elimina un luogo; aggiungi ed elimina uno spostamento; nell'editor scegli Luogo e Luogo successivo, chiudi e riapri (restano), rimetti Nessuno; eliminando un luogo l'attività resta senza (A e W, e sull'altro dispositivo dopo la sync).

## 5. Strumenti

### 5.1 Notifiche
- [ ] Step 12 A: promemoria ad app chiusa, schermo spento, dopo riavvio telefono; azioni Completa e Rinvia dalla notifica.
- [ ] Step 12 W: toast e suono dalla tray.
- [ ] Ore di silenzio: senza suono tranne Importante; fascia oltre mezzanotte.
- [ ] PR #43 ritardi: riepilogo e notifica singola; apertura diretta dell'attività; A Completa dalla notifica; senza attività in ritardo non arriva nulla; ore di silenzio.
- [ ] Centro notifiche: filtri, Rinvia, Apri, Segna come lette, Elimina le lette.
- [ ] Impostazioni > Promemoria e notifiche dopo P3.2 (A e W): orario predefinito e orario delle attività in ritardo, con conferma e annulla; il selettore parte dal valore attuale.
- [ ] Dialog Aggiungi promemoria dopo P3.3 (A e W): scelta della data di riferimento, anticipi pronti, Personalizzato con numero e unità, orario per le voci senza ora, interruttore Importante, Aggiungi e Annulla.

### 5.2 Impostazioni
- [ ] R6 (#188): date e orari come prima in Oggi, Calendario, Planner, Timer e Registro, Progetti (calendario, storico, diario), Obiettivi (dettaglio), Cestino, Backup, Sincronizzazione e tema Programmato; su Android notifica del timer e widget Oggi e Timer, su Windows il suggerimento della tray. Poi cambia fuso orario con l'app aperta e riapri le schermate: orari e "oggi" seguono il nuovo fuso (A e W).
- [ ] R4 (#185): Impostazioni mostra le stesse categorie di prima e nello stesso ordine; ogni categoria si apre; la ricerca trova "etichette", "ritardo", "conflitti", "promemoria"; "Mostra avanzate" funziona; Checklist e Luoghi si aprono e salvano (A e W).
- [ ] Cerca nelle impostazioni; Mostra avanzate; Ripristina valori predefiniti per sezione.
- [ ] Tema Sistema/Chiaro/Scuro, AMOLED, densità, Riduci movimento.
- [ ] Tema Programmato: scegli "Chiaro dalle"/"Chiaro fino alle"; il tema è chiaro tra i due orari e scuro fuori; cambia da solo all'orario anche con l'app aperta (prova con orari vicini). Per Sistema non cambia nulla.
- [ ] Impostazioni "uguale su tutti i dispositivi" (Home, Attività in ritardo) → si propagano; "solo questo dispositivo" no.
- [ ] Categorie e tag: crea, modifica, elimina.
- [ ] Sincronizzazione, Google Calendar, Windows: vedi §7, §11, §13.
- [ ] Aspetto (PR #123): cambia densità e colore principale; su Windows prova tutti i colori, su Android verifica che Menta non sia disponibile; controlla testi e grafici in tema chiaro e scuro.
- [ ] Layout (PR #123): su finestra larga Oggi e l'editor eventi mostrano due colonne; riducendo la larghezza tornano a una colonna senza tagliare o sovrapporre i campi.
- [ ] Cestino (PR #146, ADR 0014): elimina un'attività con checklist e tempo nel Registro, un progetto, un evento, una routine, un obiettivo e una voce dell'Inbox; nel Cestino compaiono con tipo e data. Ripristina li riporta al loro posto. Elimina definitivamente: l'elemento sparisce, il Registro conserva le voci senza collegamento. Con due dispositivi sincronizzati l'eliminazione definitiva sparisce anche sull'altro e non torna dopo una nuova sync.
- [ ] Backup su Google Drive (ADR 0015, dopo aver abilitato la Drive API e lo scope `drive.file`): Collega Google Drive su Android e Windows, Salva ora su Drive, controlla il file nella cartella MyRoutines del Drive; riavvia il giorno dopo e verifica la copia automatica; Backup su Drive elenca le copie dei due dispositivi; Ripristina mostra l'anteprima e ripristina; Scollega toglie il permesso.

### 5.3 Errori e diagnostica (PR #122)
- [ ] Salvataggio con titolo o nome vuoto e intervallo orario non valido: il messaggio spiega il problema in italiano.
- [ ] Esporta diagnostica su Android e Windows: il file contiene versione, fuso orario e registro, senza dati di attività, eventi o note; il sistema permette di salvarlo nella destinazione scelta.

## 6. Annotare, cercare, comandi

- [ ] Annota al volo (A pulsante, W Ctrl+N e globale Ctrl+Alt+Spazio).
- [ ] Cerca: 2 lettere → risultati in tutte le aree; Anche archivio; comandi eseguibili dalla palette; W frecce/Invio/Esc.

## 7. Sync Firebase (Impostazioni > Account e sincronizzazione)

Serve APK firmato di release. Step 21.

### Accesso
- [x] A: Accedi con Google → scelta account → collegato.
- [x] W: Accedi con Google → browser → account → pagina "Fatto" → torna all'app.
- [x] Prima sync con dati già presenti su entrambi: si uniscono, niente cancellato.

### Flusso base
- [x] Modifica su A → arriva su W (entro pochi secondi con RTDB, altrimenti ≤10 min) e viceversa.
- [x] Offline: spegni rete, modifica, controlla "modifiche in attesa"; riaccendi → partono.
- [x] Cosa viaggia: attività, progetti, routine, eventi, obiettivi, timer, promemoria, impostazioni condivise. Cosa no: aspetto, impostazioni Windows, promemoria, centro notifiche.

### Conflitti
- [x] Stesso elemento cambiato sui due dispositivi offline → vince il più recente; l'altro in "Versioni messe da parte".
- [x] Ripristina riporta la versione scartata; Ignora la toglie.

### Esci / rientro
- [x] Esci: i dati restano; il dispositivo sparisce dall'elenco (con rete). Nuovo accesso → ok.
- [x] Esci senza rete: logout completato, voce che può restare nell'elenco.

### Errori
- [x] Senza rete: messaggio chiaro. Sessione scaduta: invito a riaccedere.
- [x] (Difficile da provare) quota gratuita finita: sync ferma fino alle 9:00 italiane, locale ok.

### Backup e sync
- [x] Dopo un ripristino da backup, la sync successiva reinvia i dati; dove il cloud è più recente vince il cloud.
- [x] ADR 0021: aggiorna tutti i dispositivi a questa versione e sincronizza ciascuno prima di modificare; attività con inizio e difficoltà restano uguali ovunque, senza conflitti inattesi.

## 8. Sync in background Android (step 21b, PR #40)

- [x] Modifica da un widget ad app chiusa, in modalità aereo → riattiva rete → parte la sync senza aprire l'app.
- [x] Sync periodica 30 min: `adb shell cmd jobscheduler` (cerca il pacchetto dell'app) oppure log "Sync" (`adb logcat`).
- [x] Coda piena → sync una tantum parte da sola.
- [x] Con risparmio energetico/Doze il controllo può slittare (atteso, annotare quanto).
- [x] Riaprire l'app → sync al ritorno in primo piano.
- [ ] "Sincronizza in background solo con Wi-Fi" (Attivo): con i soli dati mobili la sync periodica ad app chiusa non parte; con il Wi-Fi sì. La sync manuale (Sincronizza ora) e quella all'apertura funzionano anche con i dati mobili. Riattivando l'interruttore i lavori vengono ripianificati. Con una modifica in coda e senza rete, accendi "solo Wi-Fi" e torna sui dati mobili: la sync in background non parte.

## 9. Realtime Database (PR #46, step 21c)

Con `MYROUTINES_FIREBASE_DATABASE_URL` configurato.

- [x] Due dispositivi con app attiva: modifica su uno → l'altro fa pull Firestore subito (secondi, non 10 min).
- [x] Stesso test con app A in background: dopo il ritorno in primo piano la modifica c'è.
- [x] Console Firebase: nodo segnali con solo un segnale minimo (nessun dato applicativo).
- [x] Regole: lettura/scrittura solo per l'UID autenticato (prova con account diverso, se possibile).
- [x] **Fallback:** build senza URL → nessun errore, sync periodica ogni 10 min funziona.
- [x] RTDB irraggiungibile (rete assente o URL errato): l'app non si blocca, la sync Firestore continua.
- [x] Android ad app chiusa: resta WorkManager (§8), nessun segnale realtime atteso.
- [x] Console: connessioni simultanee ≪ 100 (limite Spark); uso dati a fine giornata trascurabile.

## 10. Dispositivi collegati e revoca

Dispositivi collegati dal manuale §5.2.1. "Revoca accesso" (ADR 0026) richiede le regole Firestore aggiornate e pubblicate (`firebase/firestore.rules`, `docs/setup-account.md` §2.4) e telefono e PC con la versione che la contiene.

- [ ] Prima di tutto: pubblica le regole, apri l'app su entrambi i dispositivi e sincronizza; "Mostra i dispositivi" li elenca.
- [ ] Revoca accesso: dal PC, revoca il telefono. Nella console Firestore compare `users/<uid>/revoked/<numero>` e la voce del telefono sparisce dall'elenco.
- [ ] Il telefono, alla prossima sincronizzazione (Sincronizza ora), mostra "sessione scaduta o dispositivo revocato" e chiede di accedere; i suoi dati locali restano.
- [ ] Il PC continua a sincronizzare e non mostra errori.
- [ ] Il telefono accede di nuovo con Google: sincronizza e compare di nuovo nell'elenco (nuovo accesso, non bloccato).
- [ ] Se il telefono resta revocato e non accede, non produce richieste a ripetizione (console Firestore, grafico delle richieste).
- [ ] Se la revoca non blocca nulla (il telefono continua a sincronizzare) controlla in "Rules" che la funzione `revoked` ci sia e che il numero della voce in `revoked` sia l'`auth_time` del token; segnalalo a Claude con il dettaglio.
- [ ] Revoca su una voce senza sessione (dispositivo con la versione precedente): l'app dice che l'ha solo tolta dalla lista.
- [ ] Mostra i dispositivi: elenca telefono e PC con ultima sync.
- [ ] Due dispositivi con lo stesso nome → compare parte dell'ID.
- [ ] Esci su un dispositivo → sparisce dall'elenco (con rete).
- [ ] Letture Firestore del giorno (console, Usage) coerenti con la stima dell'ADR 0026 (circa +800 al giorno con tre dispositivi).

## 11. Google Calendar (step 22, ADR 0008)

Per dispositivo; prova su **A firmato** e su **W**.

### Collegamento
- [x] A: Collega → richiesta permessi Google; account giusto.
- [x] W: Collega → browser → consenso → "Fatto".
- [x] Elenco calendari; Mostra, Nel Planner, privacy (Tutti i dettagli / Solo il titolo / Solo "Occupato").
- [x] Di default nessun calendario è Modificabile dall'app.
- [x] Permesso dopo 7 giorni: se il progetto è ancora in prova, ricollegare (atteso); in production non deve scadere.
- [x] Errori leggibili (A e W): nel consenso togli la spunta al calendario → messaggio "lascia spuntate le caselle del calendario", nessun collegamento. A con APK debug della CI: Collega e Accedi con Google dicono che l'installazione non è registrata. Senza rete: messaggio di connessione.

### Lettura
- [ ] Eventi in Calendario, Oggi, Planner, Settimana con il colore del calendario.
- [ ] Libero/occupato: "libero" più chiaro e non toglie tempo.
- [ ] Evento tutto il giorno su più giorni; fusi orari corretti.
- [ ] Offline: gli eventi restano visibili.
- [ ] 22i, A ad app chiusa: crea o cambia un evento su Google dal web, chiudi l'app (anche dai recenti) e aspetta circa 30-40 minuti con rete: riaprendo, l'evento è già aggiornato in Oggi e nel widget prima del controllo all'apertura (in Impostazioni > Google Calendar l'ultimo aggiornamento è di prima della riapertura). Cambia un evento Google nell'app offline, chiudi l'app, riattiva la rete: entro un minuto circa la modifica arriva su Google senza riaprire. Scollega Google Calendar: i controlli ad app chiusa si fermano.

### Importa da Google
- [ ] Dalla scheda, Copia in MyRoutines crea un evento interno indipendente; Importa e mantieni aggiornata è un'azione separata e segue solo l'occorrenza selezionata, anche se proviene da una serie.
- [ ] Cambia titolo e orario dell'evento Google: la copia collegata si aggiorna al passaggio successivo, senza sovrascrivere progetto, colore o altri campi interni; l'evento importato si sincronizza e compare nei backup, ma il collegamento con Google no.
- [ ] Cambia un campo tracciato nell'app e lo stesso evento su Google prima del passaggio: entrambe le versioni sono conservate e il conflitto compare in Impostazioni > Google Calendar. Prova sia Usa la versione Google sia Tieni la versione dell'app; la seconda scollega l'evento.
- [ ] Elimina da Google la sorgente di una copia collegata: l'evento interno resta e il collegamento sparisce. Ripetendo l'importazione della stessa occorrenza non devono comparire copie duplicate.
- [ ] Elimina un evento interno importato: il collegamento sparisce ma la sorgente Google non viene cancellata; se l'evento interno era stato eliminato su un altro dispositivo, puoi importarlo di nuovo.

### Scrittura (calendario Modificabile)
- [ ] Crea (Nuovo → scegli Calendario), modifica, elimina, Annulla.
- [ ] Evento con invitati: chiede conferma prima di modificare/eliminare.
- [ ] Occorrenza di una serie: modifica e, al salvataggio, Solo questo e Tutti (titolo, luogo e note su Google).
- [ ] Modifica offline → rete → arriva su Google.
- [ ] Conflitto: cambia lo stesso evento su Google e nell'app prima della sync → vince Google; la tua versione in Modifiche messe da parte; Riapplica la mia / Lascia stare.
- [ ] Calendario di sola lettura: scheda in sola lettura con Apri in Google Calendar.

### Trascinamento e spostamento (22b, 22c)
- [ ] Trascina un evento modificabile senza invitati (Calendario e Planner): su Google cambia; Annulla lo rimette.
- [ ] Evento con invitati non si trascina; si sposta dalla scheda con conferma.
- [ ] Serie: si sposta solo l'occorrenza.
- [ ] Step 6c: scheda di un evento Google modificabile spostato sopra un appuntamento: riga rossa, orari liberi (un tocco sposta), conferma Salva lo stesso, poi l'eventuale conferma per gli invitati.
- [ ] Con due calendari modificabili: sposta evento nell'altro (stesso link su Google); spostalo e riportalo indietro prima della sync; caso rifiuto Google → torna dov'era, modifica messa da parte.

### Modifiche a una serie intera (22d, 22f, 22g, 22h)
- [ ] 22d: da un'occorrenza, salvando per Tutti si aggiornano titolo, luogo e note; Solo questo modifica quell'occorrenza. Le modifiche fatte restano quando compare la domanda; senza modifiche la domanda non compare.
- [ ] 22f: cambia gli orari e salva per Tutti; le occorrenze mantengono il proprio giorno, incluse quelle modificate a parte. Cambiando "tutto il giorno" è offerto solo Solo questo.
- [ ] 22g: cambia la ripetizione di una serie settimanale aggiungendo un giorno e impostando Fino a una data; Google conserva le date escluse. Le regole create con "Dopo N volte" restano modificabili da Google Calendar.
- [ ] 22h: da un'occorrenza sposta la data di un giorno e salva per Tutti; controlla che si spostino anche il primo giorno, i giorni settimanali, Fino a e le date escluse/incluse della stessa quantità. Prova anche una serie tutto il giorno e una regola non riconosciuta, che resta da modificare da Google Calendar.

- [ ] Questo e i successivi (calendario di prova): da un'occorrenza in mezzo cambia titolo e orario; su Google la vecchia serie finisce prima e la nuova parte da lì, una volta eliminata più avanti resta eliminata. Ripeti con una serie "Dopo N volte" (il totale resta N), una di tutto il giorno, la prima occorrenza (come Tutti) e una con un invitato di prova.

### Copia su Google (22e)
- [ ] Scegli calendario in Copia su Google; evento settimanale con un giorno tolto → su Google ripetizione e giorno escluso corretti, niente promemoria Google, nessun doppione nell'app.
- [ ] Imposta Non copiare su una categoria collegata all'attività o al progetto → i relativi eventi non vengono copiati e le copie già presenti vengono rimosse; senza regole resta il comportamento globale.
- [ ] Escludi una categoria e imposta Copia sul progetto specifico → il progetto prevale; imposta poi Non copiare sul progetto → prevale l'esclusione. Verifica eventi collegati al progetto e all'attività.
- [ ] Cambia categoria dell'attività/progetto o collega e scollega un evento a un progetto → la copia Google si aggiorna senza modificare l'evento interno. Verifica che le regole siano uguali su un secondo dispositivo.
- [ ] Modifica e cancella → su Google si aggiorna.
- [ ] Modifica/cancella la copia su Google → alla modifica successiva nell'app torna come nell'app (un solo verso).
- [ ] Copia anche i blocchi: i blocchi compaiono. Margini e spostamenti non si copiano.
- [ ] Due dispositivi: spegni il principale oltre il timeout → subentra la riserva, nessun doppione. Frecce cambiano l'ordine; stati "Di riserva", "Non si fa sentire".
- [ ] Togli le copie da Google: cancella le copie su Google.

### Scollegamento
- [ ] Scollega (con modifiche non inviate l'app avvisa) → eventi Google spariscono dal dispositivo, su Google niente cambia. Ricollega → tornano.
- [ ] Gli eventi Google non finiscono in backup né sync (ripristina un backup: si riscaricano).
- [ ] Ad app chiusa non si aggiorna (atteso).

### Google Tasks (ADR 0016)

Prima: abilita la Tasks API e aggiungi lo scope (setup-account §3).

- [ ] Collega su Android (APK di release) e su Windows: consenso, liste che compaiono.
- [ ] Le liste compaiono già accese (§88); con una predefinita le attività senza durata compaiono su Google, con scadenza nel giorno giusto.
- [ ] Legame lista-progetto e lista-categoria; sotto-attività sotto la principale.
- [ ] Dare una durata la toglie da Google; toglierla la riporta.
- [ ] Modifica e completamento nei due versi, anche di un'attività ricorrente e dopo "Elimina completati" su Google.
- [ ] Eliminata su Google va nel Cestino; ripristinata torna su Google.
- [ ] Importazione: Accetta e Scarta; con conferma spenta entrano subito; nessun doppione.
- [ ] Stesso campo cambiato nei due posti: Valori messi da parte.
- [ ] Due dispositivi con sync: lavora uno solo, nessun doppione; Fallo da questo dispositivo.
- [ ] Ad app chiusa su Android si aggiorna; con solo Wi-Fi aspetta il Wi-Fi.
- [ ] Scollegare Tasks non scollega Calendar né Drive, in particolare su Windows.

## 12. Android: widget, riquadri, condivisione (step 17)

- [ ] Widget Oggi: spunta attività; numero di righe al ridimensionamento.
- [ ] Widget Timer: avvia Focus e Cronometro, Pausa, Riprendi, Ferma, tempo che scorre.
- [ ] Widget Annota.
- [ ] Widget configurabili (ADR 0028): aggiungendo Oggi, In arrivo, Routine e Timer il widget funziona subito; tenendolo premuto si apre la scelta; due copie con scelte diverse restano diverse; dopo un riavvio le scelte restano.
- [ ] Riquadro Focus tenuto premuto: scegli un preset a Intervalli, il tocco avvia quello; gli altri riquadri tenuti premuti aprono l'app.
- [ ] Impostazioni > Scorciatoie: crea una scorciatoia per ogni azione e usale ad app chiusa; prova anche dall'elenco widget del launcher; due nomi diversi per la stessa azione danno due icone.
- [ ] Riquadri Impostazioni rapide: Timer, Focus, Annota.
- [ ] Riquadro Sincronizza: senza account è disattivato e mostra "Non collegato"; con account collegato un tocco avvia la sync e il sottotitolo mostra l'esito (In corso, Tutto aggiornato, Offline, Errore).
- [ ] Riquadro Attività: un tocco apre la sezione Attività.
- [ ] Scorciatoie dall'icona: Annota, Cronometro, un Focus per preset (anche su build debug).
- [ ] File su Drive (ADR 0029): con Drive collegato condividi una foto e un PDF: compaiono "In attesa", poi nome e collegamento; il file è in MyRoutines Inbox e si apre. In modalità aereo il file aspetta e parte tornando la rete, anche ad app chiusa. Senza Drive collegato compare l'avviso e il file parte dopo il collegamento. Oltre 25 MB dà l'avviso. Una voce modificata prima del caricamento non viene sovrascritta.
- [ ] Condividi un file .txt e un .csv da Drive e da un gestore file: nell'Inbox nome e testo; un file lunghissimo si taglia; un file di testo non UTF-8 dà "Non riesco a leggere questo file come testo"; condividere testo e link funziona come prima.
- [ ] Condividi testo/link da un'altra app → Inbox (oggetto prima del link).

## 13. Windows: tray, scorciatoie, mini finestra (step 18)

Mai provato su Windows reale.

- [ ] Tray: menu Apri / Annota al volo / Esci.
- [ ] Chiusura: Resta nel tray (X nasconde, notifica) e Chiudi l'app.
- [ ] Avvio con Windows: Non avviare, Solo nel tray, Finestra aperta (riavvia il PC per provare).
- [ ] W: Mini finestra: completa dal menu nella tray: si annota (il campo si svuota e la finestra resta), si usa il timer, si spunta un'attività; con testo ingrandito l'elenco resta raggiungibile; clic fuori ed Esc la chiudono.
- [ ] Scorciatoie globali di serie (Ctrl+Alt+Spazio/T/F/D/P/K); conflitto con altro programma segnalato; Scorciatoie predefinite.
- [ ] Mini finestra: annota e timer, sempre sopra le altre.
- [ ] Tray: a timer fermo Avvia cronometro; a timer attivo i comandi; Focus, Oggi, Planner; Mini finestra: Oggi con spunta; togli e rimetti voci in Impostazioni > Windows.
- [ ] A: widget Routine di oggi e In arrivo: contenuto, tocco che apre la sezione, aggiornamento a cavallo della mezzanotte.
- [ ] Aspetto > Dimensione del testo Molto grande (A e W, anche la mini finestra): niente testi tagliati o comandi irraggiungibili.
- [ ] Timer attivo con finestra chiusa nel tray.

## 14. Scorciatoie da tastiera W (§9) e accessibilità (step 19)

- [ ] Ctrl+N, Ctrl+K, Ctrl+1..9, Ctrl+Z, Ctrl+/, Ctrl+A, Canc, Esc, Alt+frecce.
- [ ] Dopo l'ADR 0028: le righe che si toccano sono annunciate come pulsanti, i passi delle routine come caselle, i colori delle etichette come "Colore N"; l'ordine di lettura ha senso (A e W); le righe di testo diventate alte almeno 48 dp (modelli, etichette, dipendenze, sotto-progetti, registro) non hanno il testo fuori posto.
- [ ] Riduci movimento attivo: niente animazioni di scorrimento.
- [ ] Contrasto tema chiaro/scuro/AMOLED a vista.

## 15. Backup e dati (§10)

- [ ] Salva backup su file; ripristina da file (mostra data e righe, avvisa se da altro dispositivo, copia dei dati attuali prima).
- [ ] File non valido/modificato/da versione più recente → rifiutato senza toccare nulla.
- [ ] Copia automatica giornaliera presente; copia prima di un aggiornamento con migrazione DB.
- [ ] Esporta in CSV apre in Excel; voci eliminate escluse.
- [ ] Ripristino + sync: vedi §7.

## 16. Chiusura

- [ ] Dopo l'ultimo blocco della baseline detekt (A e W): sync tra due dispositivi con un conflitto; sessione di timer chiusa dall'altro dispositivo; suggerimento della variante di una routine nel Planner; ordine delle priorità nel Planner; scorciatoie globali e secondo avvio su Windows; esportazione CSV e ZIP; colori dell'accento e dello stato di sync.
- [ ] Dopo il primo blocco della baseline detekt (A e W): card del timer attivo e Focus; Impostazioni (categorie, ricerca, avanzate); stima singola e a intervallo nell'editor attività; palette comandi con frecce e Invio; Centro notifiche (rimanda, completa, in arrivo); editor eventi e domanda sulle serie; campi personalizzati nei modelli; dialog dell'obiettivo e cronologia; Copia su Google; suggerimenti delle statistiche; documenti del progetto; riga routine nel Planner; Routine (elenco, esecuzione, cronologia); checklist; Oggi largo e stretto; trascinamento in settimana (mouse, Alt e frecce) e nella Timeline; ripetizione di un'attività e regole delle serie Google.
- [ ] Dopo la divisione delle schermate (P3 e P5, A e W): editor routine (intestazione, schede, passi, elimina, duplica); dialog nuova e modifica attività del timer; editor di un evento Google (salva, elimina, domande su serie, conflitti e invitati, cambio calendario); navigazione tra tutte le sezioni, apertura da notifica, cattura rapida, ricerca, scorciatoie, conversione dall'Inbox, Focus; dialog nuovo modello di attività e di progetto; editor attività (ripetizione, checklist, dipendenze, categoria nuova); righe dell'elenco attività; raggruppamento e filtri per campo personalizzato; Planner largo e stretto.
- [ ] Rotazione dello schermo (A) con dialog dei modelli, cattura rapida e ricerca aperti: i valori restano.

- [ ] Annota l'esito in questa checklist e riassumilo in `docs/REGISTRO_ATTIVITA.md`; `docs/STATO.md` resta allineato a `main`.
- [ ] Problemi trovati → apri una task con perimetro e criteri (non fix in blocco).

## 17. Attività e routine avanzate (ADR 0022)

- [ ] Attività con Non prima del nel futuro: fuori dal Planner e dalla Settimana fino a quel giorno; avviso se pianificata prima; avviso se dopo la scadenza.
- [ ] Tempo rimanente: con un timer sull'attività cala; valore scritto a mano; il Planner usa quella durata; panoramica del progetto coerente.
- [ ] Passo condizionale su energia e su orario: richiesto quando vale, Non serve oggi quando non vale, spuntabile comunque.
- [ ] Copia collegata (A e W): Chiedi prima e Aggiorna da sola, passo aggiunto e passo tolto nella copia, Scollega.
- [ ] Due dispositivi aggiornati: le novità arrivano con la sincronizzazione.

## 18. Promemoria insistenti e automazioni (ADR 0023)

- [ ] Promemoria che si ripete ogni 5 minuti, 3 volte: suona di nuovo finché non leggi la notifica; Rinvia e Completa lo fermano; l'ultima suona anche in un'ora di silenzio con l'escalation (A e W).
- [ ] Regola a un orario: parte all'ora e nei giorni scelti, anche con l'app chiusa in tray (W) e dopo il controllo successivo su Android.
- [ ] Regola su attività completata con Crea un'attività: chiede prima, Esegui crea l'attività, Ignora no; poi senza conferma.
- [ ] Regola con condizione di energia o tipo di giornata: non scatta quando la condizione non vale.
- [ ] Regola che cambia dati salvata su un dispositivo: non gira sull'altro; una di sole notifiche gira su entrambi.

## 19. Inbox: appunti e proposte (ADR 0024)

- [x] Tieni come Idea, Nota, Link, Riferimento (A e W): la voce passa agli Appunti; Annulla la riporta nell'Inbox; la scheda Appunti filtra per tipo.
- [x] Un link negli Appunti: Apri lo apre nel browser; modifica di tipo, titolo e indirizzo.
- [x] Voce con un indirizzo o "idea: ...": proposta di tenerla; "Ripassare urgente per 45 minuti a casa": un tocco crea l'attività con priorità alta, 45 minuti e posto Casa.
- [x] Due dispositivi aggiornati: gli appunti arrivano con la sincronizzazione.

## 20. Obiettivi avanzati (ADR 0025)

- [x] Insieme dentro un insieme: l'esterno conta quelli interni raggiunti; un loop e il quinto livello vengono rifiutati.
- [x] Obiettivo con Bonus e Massimo: barra con le tacche, Bonus raggiunto, avviso oltre il Massimo; riquadro Livelli.
- [x] Collegamento Parola: attività e sessioni con la parola contano; riquadro Ritmo con e senza scadenza.
- [x] Due dispositivi aggiornati: i nuovi livelli e collegamenti arrivano con la sincronizzazione.

## 21. Blocco dell'app (ADR 0030)

- [x] Windows: accendi il blocco; la finestra di Windows Hello compare in primo piano (non dietro l'app) e annullando il blocco resta spento.
- [x] Windows: chiudi nel tray, aspetta oltre il tempo scelto e riapri: l'app chiede di sbloccare. Dalla scorciatoia del timer non si apre la mini finestra.
- [x] Windows: blocca la sessione (Win+L) con un promemoria in arrivo: l'avviso è generico.
- [x] Android: sblocca con impronta e con il codice; ruotare lo schermo non richiede di nuovo lo sblocco; le app recenti non mostrano il contenuto.
- [x] Android: con le notifiche sensibili nascoste, a schermo bloccato l'avviso è generico e da sbloccato è completo.
- [x] Android: con l'app bloccata tocca un promemoria: dopo lo sblocco si apre l'elemento.
- [x] Dispositivo senza blocco di sistema: l'interruttore spiega cosa impostare.

## 22. Export e ripristino selettivo (ADR 0031)

- [x] Il file Excel si apre in Excel senza avvisi di riparazione, con un foglio per tabella.
- [x] Il PDF si apre e le lettere accentate sono giuste.
- [x] Il file ICS si importa in Google Calendar con orari, ripetizioni e giorni interi corretti.
- [x] Elimina un'attività, apri un backup, "Solo alcune parti" > Attività: l'attività torna, quelle nuove restano, e arriva anche sull'altro dispositivo.
- [x] Android: gli stessi salvataggi dal selettore file di sistema.

## 23. Lingue (ADR 0032)

- [x] Android: cambia lingua dall'app e dalle impostazioni di sistema; schermate, widget, riquadri e notifiche seguono.
- [x] Windows: scegli English, chiudi dal tray e riapri: finestra, tray, mini finestra e avvisi sono in inglese; "Come il sistema" torna indietro.
- [x] Scorri le schermate principali in spagnolo cercando testi tagliati o rimasti in italiano.

## 24. Privacy Center

- [ ] Impostazioni > Privacy: lo stato dei servizi collegati è giusto e i pulsanti portano alla sezione indicata.
- [ ] Android: "Permessi nelle impostazioni di sistema" apre la pagina di MyRoutines.

## 25. Duplica con nuove date

- [ ] Dal menu di un'attività e di un progetto, "Duplica con nuove date": la copia ha le date spostate, promemoria compresi, e l'originale non cambia.

## 26. Audio del timer (ADR 0033)

- [ ] Android: scegli un file, fai scadere un countdown con l'app chiusa: si sente il tuo suono al volume scelto; col telefono in silenzioso non suona.
- [ ] Android: a volume 100% e senza file gli avvisi sono come prima.
- [ ] Windows: scegli un WAV, premi Prova, cambia volume; un MP3 viene rifiutato con il messaggio.
- [ ] Intervalli brevi con un file lungo: ogni cambio di fase avvisa.

## 27. Cancellare i dati (ADR 0034)

- [ ] Con un account di prova e due dispositivi aggiornati: cancella nel cloud dal PC; il telefono si scollega con l'avviso e tiene i suoi dati.
- [ ] Azzera il dispositivo: le liste sono vuote, tema e lingua restano, il backup di prima si ripristina.
- [ ] Google Calendar e Google Tasks sul web sono identici a prima.
- [ ] Senza rete: la cancellazione nel cloud fallisce e il dispositivo non viene toccato.

## 28. Suono ambientale (ADR 0035)

- [x] Android: avvia un timer con la pioggia, spegni lo schermo: continua; pausa e fine lo fermano.
- [x] Windows: continua con la finestra nel tray e si ferma nelle pause del Pomodoro.

## 29. Criteri e varianti delle routine (ADR 0036)

- [x] Routine con Quantità e Risultato, "Ne basta uno": termina indicando solo la quantità e controlla esito, storico e Registro.
- [x] Aggiungi una variante, togli qualche passo, avviala e cambia variante a metà.
- [x] Serie contata da quando finisci con "Crea in anticipo": compaiono le prossime volte.
- [x] Dopo la sync, nomi delle varianti e criteri sono uguali su telefono e PC.

## 30. Modelli e tappe condizionali (ADR 0037)

- [x] Obiettivo collegato a un modello: crea un'attività dal modello, registra tempo e controlla l'avanzamento.
- [x] Tappa che si apre dopo un'altra: non si spunta finché la prima non è raggiunta.

## 31. Colonne CSV e sovrapposizioni (ADR 0038)

- [x] Importa un CSV con colonne chiamate in altro modo, scegliendole nell'anteprima.
- [x] Due voci sovrapposte: con l'opzione accesa il totale delle Statistiche scende.

## 32. Funzioni, configurazione e punti (ADR 0039)

- [x] Spegni un'area e controlla barra, menu e Ctrl+K su telefono e PC.
- [x] Esporta le impostazioni, cambiane una, importa il file.
- [x] Accendi i punti e confrontali con quello che hai fatto.
- [x] In un progetto scegli di completare le sotto-attività e prova.

## 33. Titolo ricavato dall'Inbox (ADR 0040)

- [x] Scrivi "Chiamare Marco domani al telefono" e applica la proposta: titolo, data e luogo.

## 34. Tempo di tragitto (ADR 0041)

- [x] Crea la chiave su account.heigit.org e salvala in Luoghi su PC e telefono.
- [x] Calcola uno spostamento tra due indirizzi veri in auto e a piedi.
- [x] Senza rete il pulsante avvisa e i minuti si scrivono a mano.

## 35. Merge per campo e revoca sui segnali (ADR 0042)

- [x] Pubblica firebase/database.rules.json e controlla nel simulatore delle regole che un accesso presente in revoked non legga syncSignal.
- [x] Senza rete, cambia il titolo sul telefono e la data sul PC: dopo la sync restano entrambi.
- [x] Cambia lo stesso titolo su entrambi: vince il più recente e compare il conflitto.
- [x] Revoca un dispositivo: la sync degli altri continua a ricevere i segnali.

## 36. Criteri delle attività e regole per modello (ADR 0043)

- [ ] Attività con checklist richiesta: completala con una voce aperta e controlla la conferma.
- [ ] Salva come modello, crea un'attività e controlla i criteri.
- [ ] Automazione limitata a un modello: scatta solo per le attività di quel modello.

## 37. Chiave openrouteservice dalla compilazione

- [x] Con MYROUTINES_OPENROUTESERVICE_KEY in local.properties, la build calcola il tragitto senza chiedere la chiave.

## 38. Correzioni della verifica del 2026-12-07

- [x] Con la sessione Google scaduta (o dopo aver revocato questo dispositivo dall'altro) riapri l'app: in cima c'è l'avviso, non copre il resto, e toccandolo si aprono le Impostazioni. A: controlla anche che non finisca sotto la barra di stato.
- [x] Un evento segnato Non presente: si vede più chiaro, il Planner e la Settimana usano quell'orario, un altro evento sopra non chiede conferma.
- [x] Con la lingua in inglese o spagnolo: la scelta Partecipi è tradotta.

## 39. Notifiche non lette, avviso calendario e lingue

- [x] Con una notifica non letta il numero compare accanto a Notifiche (W) e sul Menu (A); sparisce dopo averla segnata come letta.
- [x] Togli il permesso di modifica a un calendario con una modifica in coda: Impostazioni > Google Calendar mostra l'avviso.
- [x] Con la lingua in inglese: i preset del timer non rinominati sono tradotti; la pagina del browser dopo l'accesso (W) è in inglese.

## 40. Android: batteria e Non disturbare

- [x] Con l'ottimizzazione batteria attiva il riquadro Sistema lo dice; dopo averla tolta, tornando nell'app il testo cambia.
- [x] Consenti l'accesso a Non disturbare e accendi l'interruttore: avviando il timer si attiva, in pausa e a fine timer si spegne.
- [x] Il Non disturbare che avevi acceso a mano resta com'era dopo la fine del timer.
- [x] Con l'app chiusa, alla fine di un conto alla rovescia l'avviso suona o resta silenzioso come previsto dalle eccezioni di Non disturbare.

## 41. Inneschi da evento e da luogo (ADR 0044)

- [ ] Regola "Inizia un evento" con una parola: all'ora di un evento che la contiene arriva l'avviso, per gli altri no. Prova con un evento di MyRoutines e uno Google, anche con l'app chiusa (A).
- [ ] Regola "Segno un luogo": segnando il luogo nel Planner parte una volta sola nella giornata.

## 42. Livelli di automazione del Planner (ADR 0045)

- [ ] Chi aveva "proponi ogni mattina" acceso si ritrova Assistito.
- [ ] Semiautomatico: con poche attività il piano entra da solo con Annulla; con troppe compare la proposta.
- [ ] Automatico: entra da solo; Annulla toglie i blocchi; riaprendo il Planner nello stesso giorno non li rimette.
- [ ] Con blocchi del Planner già presenti oggi (dalla Settimana) non li sostituisce da solo.

## 43. Precedenze e suggerimenti

- [ ] Dai a una categoria "completa le sotto-attività" e al progetto "chiedi": vince il progetto; togliendo la scelta del progetto vale la categoria.
- [ ] Dopo qualche giorno di blocchi del Planner in Manuale compare il suggerimento; Sì passa ad Assistito, No non lo ripropone.
- [ ] Il suggerimento di nascondere un'area la toglie dal menu e si riaccende da Funzioni.

## 44. Aggiornamento alla 0.9.0 alpha e casi non coperti sopra

- [x] Prima di aggiornare salva un backup su file; installa APK, MSI e zip portatile sopra la 0.2.0-alpha.2: dati, impostazioni e promemoria restano (il database passa alla versione 48).
- [x] La versione mostrata in Impostazioni > Informazioni è 0.9.0-alpha.2.
- [x] A: crea una scorciatoia personalizzata (ADR 0028), mettila sulla schermata Home e aprila ad app chiusa.
- [x] Due dispositivi, uno ancora sulla 0.2.0-alpha.2: modifica la stessa attività prima sul nuovo e poi sul vecchio; i campi nuovi restano (ADR 0021). Poi aggiorna anche il secondo.

## 45. Correzioni dei bug bloccanti (2026-12-08)

- [ ] Progetto nuovo e progetto salvato senza categorie: apri il menu Categoria, crea una categoria, riapri il menu. L'app non si chiude e la categoria creata è scelta.
- [ ] A: Menu > Impostazioni > Aspetto, poi indietro: torni a Impostazioni. Lo stesso con una checklist, lo storico di una routine e una sotto-attività.
- [ ] W: appena aperta l'app, senza cliccare: Ctrl+2 cambia sezione; dopo un'azione con Annulla, Ctrl+Z la annulla. AltGr+5 in un campo scrive il simbolo dell'euro.
- [ ] A: countdown di 1 minuto con l'app aperta, poi in sottofondo, poi chiusa: ogni volta suona e arriva la notifica. Ripeti con un Pomodoro (fine lavoro e fine pausa) e con le notifiche negate.
- [ ] A: Impostazioni > Permessi: lo stato è giusto, ogni pulsante apre la schermata di sistema e al ritorno lo stato si aggiorna. Su una prima installazione compare la spiegazione.
- [ ] A: con l'app aperta, premi a lungo l'icona e usa Annota e Cronometro: funzionano, l'app resta dov'era. Ripeti ad app chiusa. Se non va, annota cosa succede.
- [ ] A e W: bacheca, trascina una card su un'altra colonna; "Seleziona" è nel menu della card.
- [ ] A e W: calendario giorno e settimana, trascina un impegno fino a un'ora fuori dallo schermo.

## 46. Tipo e ora delle attività (ADR 0046)

- [ ] Aggiornando dalla alpha.2 i dati restano; le attività con stima di 15 minuti o più risultano Con durata.
- [ ] Editor: Rapida, Normale, Con durata; durata in ore e minuti; ora di scadenza e ora fissata compaiono solo con il giorno.
- [ ] Attività con ora fissata: nel Calendario occupa il suo orario, il Planner non la sposta e non le mette sopra altro.
- [ ] Google Tasks: un'attività senza programmazione resta su Tasks; fissando giorno e ora diventa un evento nel calendario dedicato o generale, e togliendo l'ora resta come evento di giornata intera.
- [ ] Cambiare il giorno su Google Tasks sposta il giorno pianificato (o la scadenza, se non pianificata).

## 47. Pianificazione su Google e Planner (ADR 0046)

- [ ] Con un calendario di destinazione selezionato, un'attività Rapida con giorno e ora compare in Calendar e lascia Google Tasks.
- [ ] Senza calendario di destinazione resta in Google Tasks anche se ha un giorno programmato.
- [ ] Cancellare la copia da Google Calendar: l'attività resta, senza giorno né ora, e torna su Tasks.
- [ ] Il Planner non propone attività con un giorno scelto; propone quelle senza.
- [ ] Oggi: un'attività con ora fissata passata compare in Da riprogrammare entro un minuto, non anche in Da fare oggi.
- [ ] Impostazioni > Google Calendar > Calendario per categoria: la copia va nel calendario scelto e torna nel predefinito togliendo la scelta.

## 48. Impegni trasformati in attività e Planner (ADR 0046)

Con un account Google vero e un calendario modificabile dall'app. **Non ancora provato.**

- [ ] Calendario: impegno di 30 minuti, Trasforma in attività: compare una sola volta, come attività; non è su Google Tasks.
- [ ] Sposta l'attività a un altro giorno e ora: dopo il passaggio l'impegno si sposta su Google, senza doppioni.
- [ ] Togli l'ora (o elimina l'attività): l'impegno sparisce da Google e l'attività torna su Tasks.
- [ ] Impegno con invitati o di giornata intera: il pulsante non c'è.
- [ ] Planner: un'attività di oggi senza ora ha un orario proposto e la scritta "Previsto per questo giorno"; una di domani non compare.
- [ ] Planner: un impegno Google non si trascina; nel Calendario sì.

## 49. Chiusura del blocco 1 (ADR 0046)

Con un account Google vero e un calendario di prova. **Non ancora provato.**

- [ ] Calendario > Impegni: elenco in ordine dei prossimi 30 giorni; un impegno convertito non compare più.
- [ ] Elimina un impegno: due conferme; sparisce da Google ed è nel Cestino.
- [ ] Ripristina dal Cestino: torna su Google con gli stessi dettagli, senza doppioni (anche un'occorrenza di una serie).
- [ ] Elimina e ripristina senza rete: alla riconnessione l'impegno torna una volta sola.
- [ ] Planner: un'attività di ieri ancora aperta è in "Da riprogrammare".
- [ ] Scegli un calendario per un'attività con giorno e ora e per un evento: la copia si sposta lì; "automatico" la riporta.
- [ ] Aggiorna da una versione precedente: l'app si apre e i dati ci sono (database 50).

## 50. Dettaglio, Modifica, Salva e Annulla (2026-12-08)

- [ ] Attività: toccala, vedi i dettagli; Modifica, cambia titolo, scadenza, tag e un campo personalizzato, Salva: tutto c'è anche dopo il riavvio.
- [ ] Attività: Modifica, cambia qualcosa, poi Annulla, freccia e Indietro (Esc sul PC): ogni volta chiede conferma; "Non salvare" lascia tutto com'era. Senza modifiche esce subito.
- [ ] Evento interno, evento Google, evento che si ripete, routine, progetto e obiettivo: stesse prove.
- [ ] Elemento nuovo (anche dall'Inbox): Annulla non crea niente e la voce resta nell'Inbox.
- [ ] A e W: con un modulo aperto cambia sezione e torna: il testo scritto c'è ancora.

## 51. Ctrl+A, Zona pericolosa e apostrofi (2026-12-08)

- [ ] W: apri Attività senza cliccare nell'elenco e premi Ctrl+A: tutte le attività sono selezionate.
- [ ] W: in un campo di testo (anche con un'attività aperta di fianco) Ctrl+A seleziona il testo e non le attività.
- [ ] W: in un'altra sezione Ctrl+A non seleziona attività nascoste.
- [ ] Cestino e "Cancella e ricomincia" hanno la Zona pericolosa e chiedono ancora conferma.
- [ ] Nei testi in italiano e inglese non compaiono barre davanti agli apostrofi.

## 52. Creare dal selettore (2026-12-08)

- [ ] Attività, Modifica: da Progetto, Categoria, Luogo e Luogo successivo crea una voce nuova: resta scelta nel modulo e c'è nella sua sezione.
- [ ] Con zero progetti, categorie e luoghi i menu si aprono senza errori.
- [ ] Tag: scrivi un nome nuovo e tocca Aggiungi; scrivendo un nome esistente non compare.
- [ ] Evento interno e impegno Google: Progetto, Nuovo progetto: l'evento risulta collegato.

## 53. Controlli in tempo reale e ore e minuti (2026-12-08)

- [ ] Obiettivo di tempo: scrivi 0:30 come obiettivo giornaliero, Salva, riapri: c'è 0:30. Prova anche 1,5.
- [ ] A: la tastiera dei livelli di tempo permette di scrivere i due punti.
- [ ] Minimo sopra l'obiettivo, ideale sotto l'obiettivo, testo "0:", scadenza prima dell'inizio: il motivo compare subito.
- [ ] Registrazione a mano su un obiettivo di tempo: 0:20 e 20 valgono venti minuti.
- [ ] Attività con stima: tempo rimanente scritto in ore e minuti; spostamento tra luoghi in ore e minuti.

## 54. Chiusura del blocco 2 (2026-12-08)

- [ ] Attività senza checklist, prerequisiti e sottoattività: ci sono solo i tre pulsanti; aggiungendo compare la sezione.
- [ ] Elenco Attività: stima e tempo registrato sotto il titolo.
- [ ] Modifica di un'attività e di un progetto: Aggiungi campo, scrivi un valore, Salva; il campo non compare altrove; Togli campo lo elimina.
- [ ] Un campo definito per tutti con un valore si vede ancora sull'elemento.
- [ ] Aggiorna da una versione precedente (database 51) e sincronizza due dispositivi: il campo arriva sull'altro.

## 55. Planner, blocco 3 (2026-12-08)

- [ ] Telefono: la giornata a ore occupa quasi tutto lo schermo; l'ingranaggio apre le impostazioni del giorno.
- [ ] Trascina un'attività dalla fila sopra la giornata su un'ora; trascina un blocco proposto; tocca un'ora libera.
- [ ] Conferma tutto: i blocchi cambiano colore e compaiono su Google Calendar una volta sola.
- [ ] Tocca un'attività: la pagina si apre sul Planner e il tasto indietro torna al giorno.
- [ ] Orari senza proposte su ogni giorno e su un giorno solo; il Planner non ci propone nulla.
- [ ] Completa un'attività prevista più avanti: chiede quando, e l'evento si sposta.
- [ ] Un'attività Anticipabile e una bloccata compaiono nelle loro sezioni.

## 56. Checklist e progetti, blocco 4 (2026-12-08)

- [ ] A e W: trascina una voce di checklist dalle tre righe, in un'attività e in Checklist; l'ordine resta riaprendo.
- [ ] Sotto-passaggi su due livelli: spuntando il padre si spuntano; il contrario no. Svuota le spunte.
- [ ] Sezioni: creane due, sposta una voce, rinomina; controlla sull'altro dispositivo dopo la sincronizzazione.
- [ ] Progetto con sottoprogetti: totali e Mostra tutte le attività.
- [ ] Completa l'ultima attività e apri il progetto: chiede se chiuderlo; Non ora non chiude.
- [ ] A e W: Carica un file su Drive da Documenti, aprilo dal collegamento; senza Drive collegato compare l'avviso.
- [ ] Aggiorna da una versione precedente (database 52): le checklist esistenti ci sono ancora.

## 57. Checklist collegate ai progetti (2026-12-08)

- [ ] In un progetto, Documenti, Collega una checklist: la checklist compare tra i collegamenti e non è più proposta.
- [ ] Toccando il collegamento si apre quella checklist; indietro torna all'elenco delle checklist.
- [ ] Rinominata la checklist, il collegamento mostra il nuovo nome; eliminata, mostra "Checklist eliminata".
- [ ] Il collegamento compare anche sull'altro dispositivo dopo la sincronizzazione.

## 58. Routine e attività ripetute, blocco 5 (2026-12-08)

- [ ] Routine in corso: nessun modo di aggiungere, spostare o togliere passi; Termina elenca i passi non fatti.
- [ ] Routine con un solo passo: spunta e togli la spunta dall'elenco e da Oggi.
- [ ] Storico: aggiungi un giorno fatto, cambia esito e passi, elimina un'esecuzione; controlla serie e Registro.
- [ ] Cambia i giorni di una routine: chiede da quando; i giorni passati restano.
- [ ] Attività ogni martedì e giovedì: da una volta cambia in lunedì e mercoledì; restano solo i nuovi giorni dopo quella.
- [ ] Salva su un'attività ripetuta: Solo questa non passa alla successiva; Questa e le successive sì.
- [ ] Modello con ripetizione (attività e progetto): chiede la fine; di default una settimana.
- [ ] Aggiorna da una versione precedente (database 52 o 53) e sincronizza i due dispositivi.

## 59. Obiettivi, blocco 6 (2026-12-08)

- [ ] Crea un obiettivo a condizioni: 20 minuti al giorno, 4 giorni a settimana, 20 al mese; le condizioni impossibili sono segnalate subito.
- [ ] Limite "Meno di" 3 volte a settimana: alla terza risulta fuori strada.
- [ ] Registra tempo due volte nello stesso giorno: due attività, due eventi (anche in Google Calendar), l'obiettivo mostra la somma.
- [ ] Cambia tipo e ripetizione di un obiettivo esistente e salva.
- [ ] Crea un tag dal collegamento e controlla che un'attività con quel tag conti.
- [ ] Aggiorna da una versione precedente (database 55) e sincronizza i due dispositivi, aggiornati entrambi.

## 60. Luoghi e spostamenti, blocco 7 (2026-12-09)

- [ ] Con almeno due luoghi con indirizzo e la chiave, salva un luogo: i tempi appaiono da soli; cambia l'indirizzo e si rifanno.
- [ ] Nel Planner di oggi e di domani imposta sveglia e partenza: un impegno con quel luogo propone il tragitto con il 20% in più; confermalo e controlla calendario e Google Calendar.
- [ ] Evento di tipo Spostamento (Da, A) e Margine (senza titolo); luoghi scelti con un tocco.
- [ ] Un evento passato con tragitto non cambia dopo aver cambiato l'indirizzo.

## 61. Mezzi di viaggio e attività vicine, blocco 7b (2026-12-09)

- [ ] In Luoghi aggiungi un tragitto Treno o Aereo scrivendo la durata; cambia l'indirizzo di uno dei due luoghi e controlla che resti com'era.
- [ ] Nella scheda Sveglia e spostamenti cambia un tragitto da Auto a Bici e A piedi: il tempo cambia.
- [ ] Con un impegno in un luogo diverso da Casa e un'attività con luogo vicino, compare Vicino a… con i minuti; un'attività a casa o lontana non compare.

## 62. Inbox, Appunti e ricerca, blocco 8 (2026-12-09)

- [ ] In Inbox tocca il testo di una voce: si apre la modifica; Salva cambia il testo, Annulla no.
- [ ] In Appunti, Nuova nota crea un appunto; la busta lo rimette in Inbox e Annulla lo riporta in Appunti.
- [ ] La spunta su un appunto crea un'attività con titolo e testo; Annulla elimina l'attività e riporta l'appunto.
- [ ] La ricerca trova un appunto per titolo o testo e un'attività dal testo di un passo della sua checklist.

## 63. Notifiche e timer, blocco 9 (2026-12-09)

- [ ] Android: Impostazioni > Promemoria e notifiche > Suono dei promemoria apre le impostazioni del canale; cambia il suono e controlla un promemoria. Lo stesso per il timer.
- [ ] Android: fai scadere un timer senza toccare la notifica: sparisce da sola dopo circa un minuto.
- [ ] Avvia un timer sul PC: sul telefono, nel Timer, compare "Avviato su un altro dispositivo" (e viceversa).

## 64. Un solo dispositivo suona, sincronizzazione (2026-12-09)

- [ ] Avvia un timer di 2 minuti sul telefono, poi apri il Timer sul PC: il PC dice "Suona questo dispositivo", il telefono "Suona un altro dispositivo". Alla fine suona solo il PC.
- [ ] Avvia un timer sul PC, apri il Timer sul telefono e premi "Passa a questo dispositivo": suona solo il telefono.
- [ ] Avvia un timer sul telefono, apri il Timer sul PC e chiudi l'app del PC prima della fine: il telefono suona con circa 30 secondi di ritardo.
- [ ] Cambia il titolo di un'attività sul PC: sul telefono arriva dopo circa un secondo (con le regole del segnale immediato pubblicate).

## 65. Stile unico e tablet, ri-design G1 (2026-12-09)

- [ ] Android: apri l'app: i colori sono quelli del Cruscotto (sfondo scuro blu-grigio, pulsante Menta) e i testi in Commissioner; nei titoli grandi Space Grotesk.
- [ ] Android: Impostazioni > Aspetto > Colore principale mostra tutti gli otto colori, Menta compreso; con Blu già scelto resta Blu.
- [ ] Tema Chiaro: il Menta sui pulsanti resta leggibile (testo scuro o scurito).
- [ ] Tema Scuro con AMOLED: sfondo nero, schede grigie.
- [ ] Windows: le scorciatoie (Ctrl+/) sono scritte in carattere a spaziatura fissa.
- [ ] Tablet o finestra stretta: da 840 dp le pagine (Inbox, Attività, Oggi) passano a due pannelli; sotto, una colonna.

## 66. Oggi a fascia oraria e Notifiche, ri-design G2 (2026-12-09)

- [ ] Oggi (Windows e Android): la scaletta mostra eventi, routine e attività con orario in ordine di ora; gli eventi di tutto il giorno stanno in cima con "Tutto il giorno".
- [ ] Oggi: con una routine in corso compare in alto il riquadro "Adesso" con "Passo X di Y" e Riprendi riapre l'esecuzione.
- [ ] Oggi: su finestra larga (o tablet) Inbox, ritardo e obiettivi stanno nella colonna a destra; su telefono sono sopra la scaletta.
- [ ] Impostazioni > Home > Vista di Oggi: "A blocchi" riporta la vista di prima; la scelta vale anche sull'altro dispositivo.
- [ ] Notifiche: il filtro "In arrivo" mostra solo i promemoria delle prossime 24 ore, o "Niente in arrivo nelle prossime 24 ore."

## 67. Checklist, ri-design G2 (2026-12-09)

- [ ] Checklist: l'elenco mostra ogni checklist con il suo contesto e l'avanzamento "2/4"; su finestra larga il dettaglio sta a destra, su telefono sostituisce l'elenco e Indietro torna all'elenco.
- [ ] "Nuova checklist" apre un modulo separato: nome, Contesto (Studio, Lavoro, Viaggi, Casa, Generale), Note, Ripristina spunte, prime voci; "Salva checklist" la crea e la apre.
- [ ] "Modifica" nel dettaglio apre lo stesso modulo con i valori attuali; Annulla con modifiche chiede conferma; "Elimina" chiede conferma.
- [ ] Ripristina spunte "Ogni giorno": spunta una voce, il giorno dopo aprendo l'app è di nuovo da fare; "Ogni settimana" lo fa dal lunedì; "Solo manuale" non cancella mai.
- [ ] Dopo l'aggiornamento le checklist esistenti si aprono come prima (senza contesto, Solo manuale).

## 68. Scelte rapide nel modulo dell'attività, ri-design G3 (2026-12-09)

- [ ] Modifica di un'attività: in cima alla pianificazione "Scelta rapida" con Oggi, Domani, Non pianificata; toccare Oggi imposta "Pianificata per" a oggi, Non pianificata la toglie (e toglie l'ora).
- [ ] "Durata rapida" 0:15, 0:30, 0:45, 1:00, 2:00: toccarne una imposta la stima fissa; ritoccarla la toglie.
- [ ] Salva e riapri: i valori scelti sono quelli mostrati nel dettaglio.

## 69. Blocca fascia nel Planner, ri-design G4 (2026-12-09)

- [ ] Planner: tocca un orario libero della linea del tempo: tra le scelte compare "Blocca fascia"; scegli "Fino a che ora" e la fascia si colora come orario senza proposte solo per quel giorno.
- [ ] Il Planner non propone più attività dentro la fascia bloccata, ma puoi metterci attività a mano.
- [ ] Impostazioni del giorno > Orari senza proposte: la fascia appena bloccata compare in elenco e si può rimuovere.

## 70. Impostazioni a due pannelli, ri-design G5 (2026-12-09)

- [ ] Windows (finestra larga) e tablet: Impostazioni mostra le categorie a sinistra e la pagina scelta a destra; all'apertura c'è già una categoria aperta.
- [ ] La ricerca in alto a sinistra filtra le voci e i risultati compaiono a destra; "Mostra impostazioni avanzate" aggiunge le voci avanzate.
- [ ] Telefono o finestra stretta: come prima, un elenco di categorie e Indietro per tornare.
- [ ] Android: da Menu > Impostazioni > Aspetto il tasto Indietro torna alle categorie e poi al Menu (se non succede, segnalarlo).

## 71. Contatore Inbox (2026-12-09)

- [ ] Windows: accanto a Inbox nella barra laterale compare il numero di voci da sistemare; sparisce a zero.
- [ ] Android: lo stesso numero sull'icona Inbox della barra in basso; salvando un appunto al volo sale, convertendolo scende.

## 72. Planner a elenco, fasce con nome, Conferma piano da ora (2026-12-09)

- [ ] Planner: il giorno si vede a elenco in ordine di orario (tutto il giorno, eventi, attività proposte, fasce bloccate, "ADESSO hh:mm" oggi); "Griglia" riporta la griglia oraria con il trascinamento.
- [ ] Tra due cose c'è "Tempo libero (hh:mm–hh:mm · durata)" con "Inserisci" (sceglie cosa metterci) e "Blocca fascia" (la tiene libera solo per quel giorno).
- [ ] Blocca fascia dalla griglia o dall'elenco: dopo l'ora di fine chiede un nome facoltativo (es. "Pausa pranzo"); la fascia compare con quel nome e "Rinomina" lo cambia.
- [ ] Le fasce già salvate prima (senza nome) compaiono come "Tempo bloccato" e restano in Impostazioni del giorno > Orari senza proposte.
- [ ] Oggi: il pulsante è "Conferma piano da ora" e sotto c'è "Giornata già iniziata: i blocchi prima delle hh:mm restano invariati."; domani o dopo resta "Conferma tutto".

## 73. Impegni con invitati e modifiche fatte su Google (2026-12-09, B1.3; con un account Google vero)

- [ ] Calendario > impegno Google con invitati > "Trasforma in attività": compare l'avviso con il numero di invitati; confermando diventa un'attività che tiene giorno e ora.
- [ ] Sposta quell'attività: l'evento si sposta su Google e gli invitati ricevono l'aggiornamento.
- [ ] Cambia su Google titolo, note, orario o durata di un impegno già convertito: dopo la sincronizzazione l'attività mostra i nuovi valori.
- [ ] Cambia la stessa cosa su Google e nell'app prima della sincronizzazione: vince l'app.
- [ ] Un impegno convertito senza invitati a cui Google aggiunge invitati dopo non viene più spostato dall'app.

## 74. Aggiornamento alla 0.10.0 alpha 1 (2026-12-09)

- [ ] Prima di aggiornare salva un backup su file; installa APK, MSI e zip portatile sopra la 0.9.0-alpha.2: dati, impostazioni e promemoria restano (il database passa alla versione 59).
- [ ] La versione mostrata in Impostazioni > Informazioni è 0.10.0-alpha.1.
- [ ] Le prove delle sezioni §52-§73 non ancora spuntate vanno fatte su questa versione.

## 75. Calendario: crea e ridimensiona trascinando, colori Google (2026-12-09)

- [ ] Windows, vista Settimana: trascina con il mouse su uno spazio libero; il riquadro segue a scatti di 15 minuti e, al rilascio, si apre il nuovo evento con quell'orario. Un clic semplice propone ancora l'ora intera sotto il cursore.
- [ ] Android: tieni premuto su uno spazio libero e trascina; la griglia non scorre mentre disegni il tratto, e scorre normalmente se non tieni premuto.
- [ ] Apri Nuovo evento e cambia data, ora di inizio e fine: il riquadro sulla griglia si sposta e si allunga in tempo reale; chiudendo il modulo scompare.
- [ ] Trascina il bordo inferiore di un evento: l'evento si allunga o si accorcia, mai sotto 15 minuti; Annulla riporta la durata di prima. Prova anche su un evento Google modificabile e a cavallo della mezzanotte.
- [ ] Crea un evento oggi a un orario già passato (clic o trascinamento): si apre e si salva senza blocchi. Fissa nel Planner un'attività a un orario passato di oggi.
- [ ] Google: cambia il colore di un evento nell'editor (uno dei colori e poi "Colore del calendario"); su Google Calendar compare lo stesso colore e poi torna quello del calendario. Cambia il colore da Google: nell'app l'evento lo prende alla sincronizzazione.
- [ ] Impostazioni > Calendario > Colori degli eventi: dai un nome a un colore e associa una categoria; il nome compare nel selettore dell'evento. Una nuova attività di quella categoria, con giorno e ora, ha su Google il colore associato.
- [ ] Aggiorna da un database 0.10.0-alpha.1: gli eventi Google restano, la colonna dei colori si riempie alla prima sincronizzazione.

## 76. Impostazioni a gruppi e Planner a griglia (2026-12-09)

- [ ] Impostazioni su Windows: sette gruppi a sinistra, il gruppo scelto a destra con tutte le sue pagine; la ricerca trova ancora le voci e apre il gruppo giusto.
- [ ] Impostazioni su Android: l'elenco mostra sette gruppi; il tasto indietro dal gruppo torna all'elenco.
- [ ] Planner su Windows (finestra larga): si apre sulla griglia; allunga un blocco dal bordo; trascina su un tratto libero e scegli cosa inserire; conferma il piano e sposta un blocco.


## 77. Grafica fedele ai mockup: Calendario e Attività (2026-12-09)

- [ ] Calendario: la griglia sta in una scheda con bordo; l'intestazione mostra "Lun 30" e oggi è evidenziato; il selettore delle viste è a segmenti; la riga "Tutto il giorno" ha l'etichetta.
- [ ] Attività: scrivi nella ricerca un titolo, poi #tag, poi un progetto: la lista si restringe e torna intera cancellando; funziona anche in Bacheca e Timeline.
- [ ] Attività: filtri nella scheda con bordo; riga selezionata con bordo Menta; stesso aspetto in tema chiaro, scuro e AMOLED.

## 78. Aggiornamento alla 0.10.0 alpha 2 (2026-12-09)

- [ ] Prima di aggiornare salva un backup su file; installa APK, MSI e zip portatile sopra la 0.10.0-alpha.1: dati, impostazioni e promemoria restano (il database resta alla versione 60).
- [ ] La versione mostrata in Impostazioni > Informazioni è 0.10.0-alpha.2.
- [ ] Le prove delle sezioni §75-§77 e quelle non ancora spuntate vanno fatte su questa versione.

## 79. Editor in pagine separate (2026-12-09)

- [ ] Attività, Progetti, Obiettivi, Routine, Checklist (Windows, finestra larga): toccando un elemento il dettaglio compare a destra dell'elenco in sola visualizzazione; «Modifica» e «Nuovo» aprono una pagina a schermo intero, Annulla o Salva tornano al dettaglio con l'elenco. Sul telefono ogni passaggio è una pagina.
- [ ] Attività: nella vista non ci sono pulsanti per aggiungere checklist, prerequisiti o sottoattività; compaiono in «Modifica» (sezione «Aggiungi altro»). Lo stato mostrato segue l'attività: con giorno e ora è «Programmata», con un prerequisito aperto «Bloccata».
- [ ] Elenco Attività: in attesa o bloccate, completate, annullate e archiviate sono gruppi distinti. Elenco Progetti: in pausa, completati, annullati e archiviati idem.
- [ ] Progetto: lo stato mostrato è «Completato» se tutte le attività sono fatte; in «Modifica» si sceglie in pausa, annullato, archiviato. Documenti, link ed eventi del calendario nella vista non hanno pulsanti di aggiunta o rimozione.
- [ ] Progetto: nella vista tappe e attività non hanno campi di aggiunta né modifica; compaiono in «Modifica».
- [ ] Attività, "Nuova attività": il modulo mostra titolo, quando e durata, note e "Aggiungi altro"; Salva la tiene, Annulla la scarta del tutto, senza Cestino.
- [ ] Progetto > Tappe e Obiettivo > Nuova tappa: la modifica è una pagina con Annulla e Salva, non una finestrella.
- [ ] Calendario: creare un evento mostra la pagina dell'editor con la griglia del giorno (accanto su schermo largo, sopra sul telefono) e il blocco fantasma che si aggiorna mentre cambi gli orari; Indietro torna alla griglia.

## 80. Luoghi e indirizzi su Google (2026-12-09)

- [ ] Editor attività: non c'è più «Luogo successivo».
- [ ] Attività con ora e luogo salvato (con indirizzo in Luoghi): dopo la sincronizzazione, l'evento su Google Calendar ha come luogo l'indirizzo, non il nome.
- [ ] Evento con luogo scelto dai suggerimenti: su Google compare l'indirizzo salvato; con un indirizzo scritto a mano compare quello.

## 81. Planner: orari riservati e luogo (2026-12-10)

- [ ] Planner: il menu «Parti da» è sempre visibile e cambiarlo aggiorna i tragitti.
- [ ] Orario riservato con nome e luogo: compare nel Calendario con l'etichetta e si modifica da lì.
- [ ] Impegno con luogo nel pomeriggio e attività dello stesso luogo: il Planner la propone subito prima dell'impegno.

## 82. Oggi: adesso, completate, riepilogo (2026-12-10)

- [ ] La barra ADESSO mostra la voce in corso (due se sovrapposte) e il prossimo impegno con l'ora.
- [ ] La linea dell'ora sta tra le voci già iniziate e quelle successive.
- [ ] Completando un'attività compare in «Attività completate».
- [ ] Un tocco su evento o attività mostra il riepilogo a lato (telefono: foglio dal basso); doppio tocco o «Dettaglio» apre l'attività in Attività o l'evento nel Calendario.

## 83. Calendari Google e conferme (2026-12-10)

- [ ] Un evento con colore proprio mostra la barretta del calendario a sinistra (griglia, mese, elenco).
- [ ] Elimina un impegno Google: una sola conferma; «Elimina» lo toglie anche da Google, «Solo dall'app» lo lascia su Google e non ricompare dopo la sincronizzazione.
- [ ] Eliminando un evento dell'app o un'attività compare la conferma.

## 84. Sincronizza e Google Tasks (2026-12-10)

- [ ] «Sincronizza»: un cambiamento fatto su Google Calendar o Tasks compare subito nell'app.
- [ ] Attività con ora e durata 10 o 15 minuti: sta su Google Tasks, non su Calendar. Con 30 minuti: sta su Calendar.
- [ ] Esporta in CSV le attività e apri il file.

## 85. Pagine di esecuzione (2026-12-10)

- [ ] «Avvia» e «Riprendi» su una routine (anche da Oggi) aprono la pagina di esecuzione senza elenco; indietro torna all'elenco.
- [ ] «Esegui» su una checklist apre la pagina con tutte le voci; spunta, «Svuota le spunte», indietro.
- [ ] Le stesse prove su telefono.

## 86. Spostamenti proposti (2026-12-10)

- [ ] Planner con due impegni in luoghi diversi: lo spostamento compare come Suggerito (elenco e griglia).
- [ ] Toccalo e premi Approva: resta nel giorno e compare nel Calendario.
- [ ] Con Copia su Google accesa, compare nel calendario e col colore scelti per gli spostamenti.

## 87. Aggiornamento alla 0.11.0 alpha 1 (2026-12-10)

- [ ] Prima di aggiornare salva un backup su file; installa APK, MSI e zip portatile sopra la 0.10.0-alpha.2: dati, impostazioni e promemoria restano (il database resta alla versione 60).
- [ ] La versione mostrata in Impostazioni > Informazioni è 0.11.0-alpha.1.
- [ ] Le prove delle sezioni §79-§86 vanno fatte su questa versione.

## 88. Google Tasks: liste e importazione automatiche (2026-12-10)

- [ ] Crea una lista nuova su Google con un task con data: al passaggio dopo (o con Aggiorna ora) l'attività è nell'app, normale, con la scadenza in quel giorno, senza chiedere conferma.
- [ ] Spegni una lista, aggiungi un task su Google in quella lista: non entra; la lista resta spenta anche dopo il riavvio.
- [ ] I task che stavano in Da confermare entrano al primo passaggio (se non avevi toccato l'interruttore).
- [ ] Nessun doppione con due dispositivi sincronizzati.

## 89. Da sistemare e liste dei progetti (2026-12-10)

- [ ] Prima di aggiornare salva un backup (il database passa alla versione 61).
- [ ] Un task nuovo da Google compare in Attività, gruppo Da sistemare; se è per oggi si vede anche in Oggi.
- [ ] Modificalo e salva: esce da Da sistemare, anche sull'altro dispositivo.
- [ ] Lega una lista a un progetto: un task scritto lì entra nel progetto; un'attività nuova del progetto compare in quella lista.
- [ ] Assegna il progetto a un task arrivato da un'altra lista: si sposta su Google, senza doppioni nell'app né su Google.
- [ ] Un'attività con sotto-attività su Google resta nella sua lista.

## 90. Etichette di Google Calendar (2026-12-10)

- [ ] Fai un backup (il database passa alla versione 62), poi scollega e ricollega Google Calendar.
- [ ] Impostazioni > Calendario > Etichette dei calendari: aggiungi "Scadenze" rossa a un calendario tuo e salva; compare anche sul sito di Google Calendar.
- [ ] Un'etichetta creata sul sito compare nell'app dopo l'aggiornamento.
- [ ] Nuovo evento in quel calendario: scegli Scadenze; nell'app e su Google è rosso.
- [ ] Rimetti Colore del calendario e salva: l'etichetta sparisce anche su Google.
- [ ] Modifica il titolo di un evento con etichetta: l'etichetta resta.

## 91. Aggiornamento alla 0.11.0 alpha 2 (2026-12-10)

- [ ] Prima di aggiornare salva un backup su file; installa APK, MSI e zip portatile sopra la 0.11.0-alpha.1: dati, impostazioni e promemoria restano (il database passa dalla versione 60 alla 62).
- [ ] La versione mostrata in Impostazioni > Informazioni è 0.11.0-alpha.2.
- [ ] Le prove delle sezioni §88-§90 vanno fatte su questa versione.

## 92. Scadenze rigide nel Planner (2026-12-10)

- [ ] Attività con scadenza rigida oggi a un'ora vicina, con altre attività in lista: nel piano sta prima della scadenza.
- [ ] Occupa tutto il tempo prima della scadenza con un evento: il Planner avvisa "Finisce dopo la scadenza" e segna l'attività.
- [ ] Fissa a mano giorno e ora oltre la scadenza rigida: l'avviso compare.
- [ ] Un'attività con scadenza flessibile si comporta come prima.
- [ ] La stessa attività in ritardo mostra l'avviso in Oggi e in Attività e il ⚠ nel Calendario; completandola sparisce.

## 93. Attività nello stesso luogo (2026-12-10)

- [ ] Luogo salvato con indirizzo, attività in quel luogo, impegno Google con quell'indirizzo: il Planner la propone subito prima dell'impegno.
- [ ] Riempi il tempo prima: la propone subito dopo.
- [ ] Attività in un luogo a pochi minuti (tragitto noto in Luoghi): è proposta accanto all'impegno lasciando il tempo del tragitto.

## 94. Ricalcolo e suggerimenti del Planner (2026-12-10)

- [ ] Cambia energia, luogo di partenza o un impegno: proposte e spostamenti si aggiornano subito.
- [ ] Premi «Aggiorna pianificazione»: messaggio di conferma e piano ricalcolato da adesso.
- [ ] Posiziona un'attività dopo la sua scadenza rigida: compare il suggerimento; «Sposta» la porta prima.
- [ ] Posiziona un'attività lontano dall'impegno nello stesso luogo: viene suggerito di farla accanto.
- [ ] Nessuna attività posizionata si sposta senza il tuo tocco.
- [ ] Livello Automatico, piano applicato: una modifica nel Planner aggiorna i blocchi nel Calendario; un blocco spostato a mano resta.
- [ ] Livelli Manuale, Assistito e Semiautomatico: dopo una modifica il Calendario resta com'era finché non premi Applica.

## 95. Giorni esclusi dalle routine (2026-12-10)

- [ ] Editor di una routine, «Scegli sul calendario»: i giorni toccati diventano rossi, ritoccati tornano normali.
- [ ] Cambia mese, escludi un periodo a cavallo di due mesi, premi «Fatto» e salva: compare come un periodo e la routine non è in Oggi in quei giorni.
- [ ] «Annulla» non cambia nulla; toccare il periodo nell'editor lo toglie.

## 96. Colori dei calendari (2026-12-10)

- [ ] Impostazioni > Calendario > Colori dei calendari: scegli un calendario; le etichette sono in alto, gli altri colori sotto.
- [ ] Tocca un colore, dagli un nome e salva: compare tra le etichette e su Google Calendar.
- [ ] Modifica ed elimina un'etichetta; aggiungine una con un codice colore tuo.
- [ ] Con più di 8 etichette la ricerca filtra per nome.
- [ ] Senza rete la modifica resta a schermo con «Riprova a salvare».
- [ ] «Colori classici di Google e categorie» si apre e funziona come prima.

## 97. Calendario delle attività programmate (aggiornato 2026-12-12)

- [ ] Impostazioni > Google Calendar, «Calendario attività programmate»: «Crea il calendario» lo crea su Google e lo seleziona.
- [ ] Un'attività con solo giorno diventa un evento di giornata intera nel calendario scelto e lascia Google Tasks.
- [ ] Un'attività con giorno e ora, breve o lunga, diventa un evento con orario nel calendario scelto e lascia Google Tasks.
- [ ] «Usa il calendario generale» manda l'attività nella destinazione generale.
- [ ] Una destinazione impostata sul singolo elemento prevale su quella della categoria; la categoria prevale sul calendario dedicato.
- [ ] L'evento non compare due volte nel Calendario dell'app.

## 98. Partecipo / non partecipo (2026-12-10)

- [ ] Un evento Google, anche con invito rifiutato, risulta «partecipo».
- [ ] Metti «non partecipo»: appare sbiadito, il Planner usa quell'ora e non propone lo spostamento.
- [ ] Su Google l'evento non cambia; sull'altro dispositivo la scelta arriva con la sincronizzazione.

## 99. Calendario del nuovo evento (2026-12-10)

- [ ] Con il calendario principale «Modificabile dall'app», «Nuovo» lo ha già selezionato; così anche trascinando sulla griglia.
- [ ] Scrivi titolo, luogo e note, poi cambia calendario (anche Solo MyRoutines): restano.
- [ ] Salva: l'evento è nel calendario scelto, anche su Google.
- [ ] Senza calendari modificabili compare la frase che spiega come attivarne uno.
- [ ] Un'idea dell'Inbox trasformata in evento resta un evento dell'app.

## 100. Progetti sulle etichette (2026-12-10)

- [ ] Tocca un'etichetta con nome, scegli due progetti, salva: i nomi compaiono accanto.
- [ ] Un evento dell'app collegato al progetto, copiato in quel calendario, ha l'etichetta su Google.
- [ ] Un evento Google senza colore, collegato al progetto, prende l'etichetta entro il passaggio successivo.
- [ ] Un evento Google con colore scelto a mano resta com'è.
- [ ] Elimina l'etichetta: nessun errore di sincronizzazione.

## 101. Grafica dei moduli (2026-12-10)

- [ ] Windows: crea e modifica attività, routine, progetto e obiettivo; Salva e Annulla fanno quello che dicono.
- [ ] Stringi la finestra: le due colonne diventano una e non si taglia niente.
- [ ] Telefono: gli stessi quattro moduli si leggono e le barre di scelta non vanno a capo male.
- [ ] Obiettivo a condizioni: cambia tipo di condizione e periodo, salva e riapri.
- [ ] Calendario, tema chiaro e scuro: con il testo più grande eventi e orari restano leggibili.
- [ ] Con il testo di sistema ingrandito (Android) i moduli restano usabili.

## 102. Planner, filtri delle attività e voci vuote (2026-12-10)

- [ ] Planner di oggi: compare la domanda sugli orari; Va bene la fa sparire e domani ripropone lo stesso orario.
- [ ] Ingranaggio: cambia A letto alle e Sveglia alle (anche dopo mezzanotte) e controlla la fascia Riposo nella giornata.
- [ ] Il Planner non propone niente durante il riposo.
- [ ] Barra in alto su finestra stretta e su telefono: va a capo senza tagliare i pulsanti.
- [ ] Attività: con Filtri chiuso il numero corrisponde alle scelte attive, anche dopo una vista salvata.
- [ ] Nuova attività, senza scrivere niente, poi un'altra voce del menu: non resta nessuna attività vuota.
- [ ] Modifica un progetto, un obiettivo o un evento e cambia sezione dal menu: chiede conferma.

## 103. Inserimento e modifica rapida dal Calendario (2026-12-10)

- [ ] Tocca un'ora libera: crea un'attività, un evento (anche su un calendario Google) e un blocco.
- [ ] Trascina su uno spazio libero: il riquadro parte con quella durata.
- [ ] Altre opzioni da un evento e da un blocco: la pagina completa ha titolo, orari, tipo e colore.
- [ ] Modifica un evento Google: cambia calendario ed etichetta, controlla il risultato su Google.
- [ ] Modifica un'attività: passa da Con durata a Breve e viceversa; controlla Google Tasks e Calendar.
- [ ] Trascina il bordo di un'attività con orario, poi Annulla.
- [ ] Un evento che si ripete o con invitati apre la pagina come prima.
- [ ] Telefono: il riquadro sta nello schermo anche con la tastiera aperta.

## 104. Leggibilità di Settimana e Revisione (2026-12-10)

- [ ] Settimana: Distribuisci le attività accanto al titolo; il riquadro della proposta compare con Metti nei giorni e Scarta.
- [ ] Settimana su telefono: la barra Giorni / Senza giorno cambia elenco.
- [ ] Revisione di un giorno pieno: sezioni in riquadri, azioni a destra del titolo, voto da 1 a 5.

## 105. Leggibilità di Impostazioni e Luoghi (2026-12-10)

- [ ] Luoghi: aggiungi, modifica ed elimina un luogo; aggiungi uno spostamento scegliendo Da e A dai menu.
- [ ] Luoghi su telefono: nome e indirizzo uno sotto l'altro, menu Da e A leggibili.
- [ ] Impostazioni: i menu "Quanto fa da solo", suono di sottofondo e sottoattività (anche per categoria e per progetto) salvano la scelta.
- [ ] Impostazioni con Google collegato: titoli e riquadri di account, calendari e attività.

## 106. Indirizzo dei luoghi in tre caselle (2026-12-10)

- [ ] Modifica un luogo salvato prima: via, civico e comune sono nelle caselle giuste.
- [ ] Aggiungi un luogo e calcola il tempo di uno spostamento.
- [ ] Telefono: le tre caselle vanno a capo senza tagli.

## 107. Ricerca dei luoghi e tragitti con Google Maps (2026-12-10)

- [ ] Con la chiave Google: cerca un'attività per nome, scegli il risultato, controlla nome e caselle; sotto i risultati c'è Google Maps.
- [ ] Cerca un indirizzo con civico.
- [ ] Calcola un tragitto in auto, in bici e a piedi.
- [ ] Senza la chiave Google: la ricerca risponde con OpenStreetMap.
- [ ] Telefono: campo di ricerca e risultati si leggono senza tagli.
- [ ] Dopo qualche giorno: in Google Cloud la spesa è zero e le quote sono quelle impostate.
- [ ] CAP, provincia e paese: un luogo salvato prima si apre nelle caselle giuste, e dopo il salvataggio resta uguale.

## 108. Leggibilità di Inbox, Timer e Checklist (2026-12-10)

- [ ] Inbox e filtri di Attività su finestra larga: non si estendono su tutta la larghezza.
- [ ] Timer: i due riquadri, anche con un timer in corso e con sessioni nel registro.
- [ ] Checklist: con più liste, quella aperta è evidenziata.
- [ ] Telefono: le tre schermate si leggono come prima.

## 109. Ordine del menu (2026-12-10)

- [ ] Impostazioni > Home > Ordine del menu: spostare una voce e una sezione; barra laterale e Menu del telefono seguono subito.
- [ ] Dopo il riavvio l'ordine resta, e arriva sull'altro dispositivo con la sincronizzazione.
- [ ] Con un'area spenta, la sua voce non compare; una sezione rimasta vuota non mostra il titolo.
- [ ] Ripristina il menu.
- [ ] Windows: Ctrl+1 ... 9 seguono il nuovo ordine.

## 110. Tragitti calcolati solo quando servono (2026-12-10)

- [ ] Aggiungere un luogo con indirizzo: in Luoghi non compaiono spostamenti nuovi.
- [ ] Nel Planner, due impegni in luoghi diversi: compare il tragitto tra quei due e in Luoghi se ne vede solo quello.
- [ ] Cambiare l'indirizzo di un luogo: il suo tragitto in auto sparisce e torna aprendo il Planner; gli eventi di viaggio già in calendario non cambiano.

## 111. Modifica rapida del Calendario nella barra laterale (2026-12-10)

- [ ] Finestra larga: tocca un evento, un evento Google e un'attività: il riquadro si apre a destra e Salva scrive la modifica.
- [ ] Scrivi la durata in ore e minuti, anche sotto un quarto d'ora; prova -15 e +15.
- [ ] Con il riquadro aperto trascina la stessa cosa su un altro giorno e allungala: il riquadro segue.
- [ ] Trascina un blocco di 15 minuti: si sposta, e dal bordo inferiore si allunga; sul bordo cambia il puntatore.
- [ ] Un clic senza muovere il mouse apre il riquadro e non sposta niente.
- [ ] Altre opzioni apre la pagina completa; Nuovo apre l'editor a destra come prima.
- [ ] Telefono: resta la finestra piccola; tenendo premuto si sposta e scorrendo non si sposta niente.

## 112. Planner e tragitti, Settimana (2026-12-11)

- [ ] Due impegni in luoghi diversi: nessuna proposta copre il tragitto.
- [ ] Settimana > Riposo e blocchi: cambiare il riposo per solo un giorno, per quel giorno della settimana e per tutti; controllare il Planner e la capienza.
- [ ] Settimana > Apri nel Planner: si apre il giorno scelto; tornando al Planner dal menu non salta di nuovo lì.

## 113. Modifica rapida e ripetizioni (2026-12-11)

- [ ] Calendario e Planner: modificare un'attività e un evento dal riquadro (titolo, giorno, orari, durata, luogo, colore).
- [ ] Impostazioni: calendario predefinito; un evento nuovo ci finisce.
- [ ] Evento e attività che si ripetono: provare Solo questo, Questo e i successivi, Tutti, e chiudere la domanda.
- [ ] La stessa prova con una serie vera di Google Calendar, dopo il passaggio con Google.
- [ ] Telefono: il riquadro si usa per intero.

## 114. Luoghi, storico, routine, menu e checklist (2026-12-11)

- [ ] Nuovo luogo da un'attività: nome noto, nome con più risultati, nome inesistente.
- [ ] Un luogo vecchio senza indirizzo ha l'avviso e "Cerca indirizzo".
- [ ] Visualizza storico in attività, progetto, obiettivo e routine.
- [ ] Toccare una routine, poi Modifica; avviarla e uscire senza segnare nulla.
- [ ] Windows: scorrere il menu laterale con la finestra bassa.
- [ ] Aprire ed eseguire una checklist: non sfarfalla.

## 115. Avvisi sugli spostamenti, Annulla sulle serie, calendario rapido (2026-12-11)

- [ ] Planner: due impegni in luoghi diversi troppo vicini, e un orario fissato sopra un tragitto: compaiono gli avvisi.
- [ ] Modificare un evento e un'attività che si ripetono, poi Annulla, con ognuna delle tre scelte.
- [ ] Lo stesso su una serie di Google Calendar (Solo questo e Tutti), controllando su Google; con Questo e i successivi Annulla non c'è.
- [ ] Modifica rapida: scegliere il calendario di un evento nuovo e di un evento Google.

## 116. Partenza, soluzioni agli avvisi, Calendario e Settimana (2026-12-11)

- [ ] Evento in un altro luogo tra poco: su PC e telefono arriva "È ora di partire" una sola volta; con l'app chiusa su Android arriva comunque; spento l'interruttore non arriva.
- [ ] Planner: provare "Sposta ... alle ..." e Annulla, poi "Inserisci il tragitto".
- [ ] Calendario (Giorno, 3 giorni, Settimana): la riga degli avvisi si apre, sposta e non copre la griglia sul telefono.
- [ ] Settimana: riposo, blocchi con nome e avvisi sotto ogni giorno.

## 117. Tragitto alla conferma dell'attività (2026-12-11)

- [ ] Planner: confermare un'attività proposta in un altro luogo: nel giorno compaiono l'attività e il suo tragitto.
- [ ] Eliminare quel tragitto: non ritorna, neppure riaprendo il Planner.
- [ ] Con Conferma piano da ora e più attività in luoghi diversi: un tragitto per ogni cambio di luogo.
- [ ] Togliere l'orario all'attività dal Planner: il tragitto sparisce. Cambiare l'ora: il tragitto si sposta.
- [ ] Orario scelto a mano subito dopo il riposo o un blocco: il tragitto non ci finisce sopra.

## 118. Ripetizioni future in Calendario e Planner (2026-12-11)

- [ ] Attività ogni settimana con giorno e ora: nel Calendario (Mese, Settimana, Giorno) compare ogni settimana anche tra 6 mesi, su PC e telefono.
- [ ] Planner di un giorno futuro: la volta prevista c'è, una sola volta, e il piano non ci mette sopra altro.
- [ ] Toccare una volta futura, cambiare il titolo con Solo questa: le altre restano com'erano. Ripetere con Questa e le successive e con Tutte.
- [ ] Trascinare una volta futura su un altro giorno: scegliere Solo questa, poi (su un'altra) Questa e le successive; provare Annulla.
- [ ] Eliminare dalla pagina una volta futura con ciascuna delle tre scelte: quelle eliminate non ricompaiono, neppure il giorno dopo.
- [ ] Ripetizione contata dal completamento: le future ci sono e si aprono.
- [ ] Ripetizione con data di fine o numero di volte: dopo l'ultima non compare più nulla.
- [ ] Evento ripetuto di MyRoutines e di Google Calendar: le volte ci sono per almeno 6 mesi (Google dopo la sincronizzazione).

## 119. Luoghi dagli eventi di Google Calendar (2026-12-11)

Serve la chiave di Google Maps nella build. Prima, un backup (database 63).

- [ ] Evento futuro su Google con un indirizzo completo: dopo la sincronizzazione compare in Luoghi con via e comune, e in Calendario l'evento mostra il nome del luogo.
- [ ] Evento con il nome di un'attività e il comune: il luogo ha il nome dell'attività e l'indirizzo giusto.
- [ ] Indirizzo di un luogo che hai già (per esempio casa): nessun doppione.
- [ ] Testo che non è un luogo (per esempio "Sala 2"): compare in Luoghi in Da Google Calendar, senza indirizzo. Provare Aggiungi e Ignora.
- [ ] Planner di un giorno con quell'evento: il tragitto verso il luogo viene proposto.
- [ ] Su Google Calendar il testo del luogo è rimasto com'era.
- [ ] Con PC e telefono collegati: i luoghi arrivano su entrambi, senza doppioni.

## 120. Attività ripetute in Google Calendar (2026-12-11)

Aggiornare tutti i dispositivi prima di provare; copia su Google accesa.

- [ ] Attività ogni giorno con ora e 30 minuti: dopo il passaggio, in Google Calendar c'è anche nei mesi futuri, una sola volta per giorno.
- [ ] Cambiare l'ora di una volta futura con Solo questa: cambia solo quella.
- [ ] Cambiare il titolo con Questa e le successive da una volta futura: prima il vecchio, da lì il nuovo.
- [ ] Cambiare con Tutte: i giorni da oggi hanno il nuovo, il passato resta.
- [ ] Eliminare una volta (Solo questa), poi le successive: spariscono anche in Google.
- [ ] Attività breve e lunga: entrambe usano il calendario scelto per le attività programmate, senza doppioni in Google Tasks.
- [ ] Dopo l'aggiornamento nessun doppione per le attività ripetute già copiate, e nessuna perde giorno e ora.

## 121. Impostazioni uguali sui dispositivi, rapide sopra gli eventi, telefono (2026-12-11)

Aggiornare PC e telefono, prima un backup.

- [ ] Cambiare colore principale, orari del Planner e riposo sul PC: dopo la sincronizzazione sono uguali sul telefono, e viceversa.
- [ ] Lingua, blocco dell'app, volume del timer e promemoria attivi restano diversi tra i due.
- [ ] Attività rapida senza luogo trascinata sopra un evento: si vede sopra l'evento, che resta largo, e l'evento si salva senza avviso.
- [ ] La stessa attività con un luogo, o di tipo Normale: l'avviso di sovrapposizione c'è ancora.
- [ ] Planner sul telefono: titolo con aggiorna e ingranaggio, Piano/Priorità ed Elenco/Griglia su una riga, Priorità in schede nei due gruppi.
- [ ] Telefono: in Calendario, Statistiche e Timer le opzioni in alto si leggono tutte; in Calendario c'è Filtri.
- [ ] Windows: le chip scelte e i pulsanti con bordo si distinguono bene.

## 122. Completare e riordinare dal Planner e dal Calendario (2026-12-11)

- [ ] Planner, Priorità: trascinare la maniglia con il dito e con il mouse, anche da Da pianificare in alto; il piano cambia e Ordine automatico lo riporta com'era.
- [ ] L'ordine fatto sul PC si ritrova sul telefono dopo la sincronizzazione.
- [ ] Casella in Priorità, Piano e Calendario (griglia, tutto il giorno, Mese, Agenda): l'attività risulta fatta, Annulla la riapre.
- [ ] Attività con sottoattività aperte o dipendenze: la casella apre l'attività invece di completarla.
- [ ] Attività che si ripete completata dalla casella: nasce la successiva.

## 123. Spunta sulle attività completate (2026-12-11)

- [ ] Completare un'attività con ora nel Calendario: titolo barrato con "✓" davanti, anche nelle celle strette.
- [ ] Dopo la sincronizzazione, su Google Calendar la copia ha "✓ " davanti al titolo; riaprendo l'attività sparisce.
- [ ] Il titolo dell'attività nell'app non contiene mai "✓" salvato (aprire la scheda e controllare).

## 124. Serie su Google, Annulla sulle serie, Vicino a (2026-12-11)

- [ ] Completare una volta di un'attività che si ripete con ora: su Google quella volta ha "✓ " davanti, le altre no; riaprendola sparisce.
- [ ] Salvare dalla pagina di un evento ricorrente (Solo questa, Tutte): compare Annulla e riporta la serie com'era; lo stesso per un evento Google e per un'attività che si ripete.
- [ ] Planner con un impegno in un luogo e attività ancora da pianificare in altri: Vicino a mostra i suggerimenti anche senza tempi salvati prima, e la seconda volta senza nuove richieste a Maps.

## 125. Prima volta di una serie spostata (2026-12-11)

- [ ] Creare un'attività, renderla ripetuta (ogni giorno fino a una data) e poi darle domani con "Solo questa": domani compare una volta sola in Calendario e Planner, e le volte dopo seguono.
- [ ] Per "Antibiotico" già creata con l'errore: aprire l'attività e spostare la data scegliendo "Tutte".

## 126. Attività programmate: evento e ritorno su Tasks (2026-12-11)

- [ ] Un'attività rapida con giorno e ora: compare nel calendario dedicato alle attività programmate, oppure nel calendario generale se si sceglie il fallback, e sparisce da Google Tasks.
- [ ] Un'attività ripetuta con ora: un solo evento ricorrente, niente task per le singole volte.
- [ ] Togliere l'ora o il giorno: l'evento sparisce e l'attività torna su Tasks con il solo giorno.
- [ ] Un'attività programmata e non completata: il giorno dopo è su Tasks come scaduta e l'evento resta nel passato; riprogrammarla la riporta evento.

## 127. Liste dei progetti, scadute, Togli dal calendario (2026-12-11)

- [ ] Un'attività con un progetto senza lista su Google Tasks: compare in una lista con il nome del progetto (creata dall'app).
- [ ] Un'attività scaduta: su Google Tasks è segnata scaduta con la scadenza impostata.
- [ ] Dalla scheda rapida di un'attività nel Calendario, Togli dal calendario: sparisce dal calendario e da Google Calendar, torna tra le attività; Annulla la rimette.

## 128. Serie con ora e creazione di una serie (2026-12-11)

- [ ] Creo un'attività con giorno e ora che si ripete ogni giorno per qualche giorno: salvando non compare la domanda Solo questa, successive, tutte, e la serie parte dal giorno scelto.
- [ ] La serie sta su Google Calendar (evento ricorrente o un evento al giorno) e non su Tasks.
- [ ] Una serie già creata con la scadenza e l'ora (come Antibiotico): dopo la manutenzione le occorrenze non sono più su Tasks.

## 129. Ripetizioni senza «Crea in anticipo» (2026-12-11)

- [ ] Nell'editor di una ripetizione, Altre opzioni non ha più «Crea in anticipo».
- [ ] Una serie con fine mostra tutte le volte in Calendario e nel Planner; senza fine, almeno sei mesi.
- [ ] Una serie con ora è un solo evento ricorrente su Google Calendar.
- [ ] Una ripetizione con il solo giorno: su Google Calendar è un solo evento ricorrente di giornata intera e le sue task spariscono da Google Tasks; completandone una compare «✓ » su quel giorno.

## 130. Programmazione tra Google Calendar e Tasks (2026-12-12)

- [ ] Attività senza giorno: compare in Google Tasks nella lista del progetto, se collegata; conserva solo l'eventuale scadenza esplicita.
- [ ] Attività con solo giorno: diventa un evento di giornata intera e sparisce da Google Tasks; togliere il giorno la riporta tra i task.
- [ ] Attività con giorno e ora, breve o lunga: diventa un evento con orario. Togliere l'ora la trasforma in giornata intera.
- [ ] Attività non completata: il giorno seguente torna in Google Tasks, senza data se non ha una scadenza esplicita; l'evento resta in Calendar senza spunta.
- [ ] Scadenza esplicita passata: il task tornato in Google Tasks mostra la scadenza originale e risulta scaduto; pianificarlo nel futuro non lo mostra come scaduto prima di quella data.
- [ ] Eliminare un evento singolo in Google Calendar rende l'attività non programmata senza mandarla nel Cestino.
- [ ] Eliminare un'occorrenza di una serie lascia le altre attive; una volta saltata resta in Calendar senza spunta e non compare in Tasks. Completandola retroattivamente compare la spunta.
- [ ] Eliminare «questa e le successive» da Google Calendar interrompe la serie locale e porta tra le attività future già create, senza programmazione e senza cancellarle.
- [ ] Importare un task Google con data: l'attività entra in Da sistemare, conserva la data come scadenza e non come programmazione; senza data resta priva di scadenza.
- [ ] Eliminare l'attività da Tasks o dall'app la sposta nel Cestino; eliminare solo la sua copia Calendar la lascia attiva e non programmata.

## 131. Calendario dedicato e dispositivi equivalenti (2026-12-12)

- [ ] Scegli un calendario generale e uno dedicato alle attività programmate: gli eventi interni usano il generale, le attività con data usano quello dedicato.
- [ ] Per l'attività, imposta una destinazione per categoria e poi per elemento: prevale l'elemento, poi la categoria; togliendo ciascuna scelta torna al livello successivo.
- [ ] Con due dispositivi entrambi pronti, solo uno copia e l'altro compare come riserva; spegni il dispositivo attivo e verifica il subentro dopo il timeout.
- [ ] Aggiorna il primo dispositivo e poi l'altro prima di verificare: non devono esserci due dispositivi che applicano elezioni di versioni diverse.

## 132. Coda cloud, failover ed esclusione dei writer Google (2026-12-12)

- [ ] Fai un backup, aggiorna da database 63 a 65 e ripristina il backup: attività, collegamenti Google e dispositivi esclusi restano leggibili.
- [ ] Con Calendar e Tasks collegati su due dispositivi, crea, modifica e cancella attività/eventi dal primo: la modifica appare subito in locale, poi nel cloud e infine una sola volta sul servizio Google.
- [ ] Togli la rete al dispositivo che modifica: la modifica resta locale e non viene scritta su Google; ripristina la rete e verifica l'invio dopo la sync cloud.
- [ ] Lascia che l'altro dispositivo riceva lo stato prima del passaggio Google; verifica che entrambi non creino due copie e che l'ID/collegamento risultante arrivi poi al cloud.
- [ ] Spegni o scollega il writer mentre possiede una presa: l'altro dispositivo riprova e subentra dopo la scadenza, senza doppioni Calendar/Tasks.
- [ ] Escludi un dispositivo da Dispositivi per la copia (Impostazioni > Google Calendar oppure Google Tasks): continua a sincronizzare i dati app nel cloud ma non scrive più in Google; Riattiva lo rende eleggibile. Verifica che Revoca continui a bloccare la sync cloud.
- [ ] Verifica che un dispositivo assente da oltre 30 giorni sparisca dall'elenco e che uno escluso resti elencato.
- [ ] Importa task con stesso titolo e stessa scadenza ma note diverse: riusa il collegamento o mostra il doppione; senza scadenza non deduplicare solo per titolo.
- [ ] Lascia due task Google storici, con ID diversi e collegati a due attività: vengono segnalati; rimuovine uno con l'azione esplicita e verifica che non venga ricreato.
- [ ] Controlla retry con token scaduto, errore di rete, sincronizzazione cloud in quota e due dispositivi che tentano la presa contemporaneamente.

## 133. Storico delle non eseguite, tocco sul calendario e arresti Android (2026-12-15)

- [ ] **A**: nel Calendario (Giorno, 3 giorni, Settimana) scorri la griglia partendo dal bordo basso di un evento: la griglia scorre e l'evento non si allunga. Tieni premuto un evento finché vibra e trascinalo: si sposta. Con il mouse su Windows il bordo basso allunga ancora.
- [ ] Un'attività che si ripete con "Si salta": lascia passare un giorno senza farla; la volta saltata resta nel Calendario nel suo giorno, senza spunta, non torna tra le attività da fare e si può completare dalla casella.
- [ ] Un'attività giornaliera con "Si salta" alle 23:45: non spuntarla; dopo mezzanotte non è più tra le attività da fare né nel Planner, ma resta nel Calendario del giorno prima e si spunta da lì. La stessa con "Resta in ritardo": dopo mezzanotte è tra le attività in ritardo e il Planner la propone.
- [ ] Metti in calendario Casa → Palestra 17:30-17:55, Palestra 18-19 con luogo Palestra, Palestra → Casa 19:00-19:25. Trascina Palestra alle 19: i due tragitti si spostano con lei e il messaggio dice "insieme al tragitto"; Annulla rimette tutto com'era. Allunga Palestra fino alle 20 (con il mouse, o dalla scheda): si sposta solo il tragitto del ritorno. Rifai lo spostamento dalla scheda rapida e dalla pagina dell'evento.
- [ ] **A** e Windows: tocca un'ora libera nel Calendario e scegli Tragitto: Da e A propongono il luogo dell'ultimo impegno e Casa, la durata si calcola. Salva: nel Calendario compare "Da → A". Rifallo nel Planner. Apri un evento con un luogo e premi Tragitto dopo: si apre un tragitto da quel luogo all'ora in cui finisce, diretto a Casa.
- [ ] Elimina "Tutte" (e, a parte, "Questa e le successive" da una volta passata) di un'attività che si ripete con volte passate non fatte: quelle passate restano nel Calendario senza spunta, quelle future spariscono.
- [ ] Una routine con giorni in programma passa a Solo a mano: i giorni passati restano nel Calendario; con la copia delle routine su Google Calendar attiva, la serie su Google finisce il giorno prima e non sparisce.
- [ ] Un evento MyRoutines che si ripete da qualche settimana: da una volta futura scegli Non si ripete e Tutti. Le volte passate restano, la volta modificata resta da sola, le altre future spariscono.
- [ ] **A**: con Google Calendar e Google Tasks collegati, metti il telefono in modalità aereo, apri l'app e premi Sincronizza, poi lasciala aperta qualche minuto: l'app non si chiude e in Impostazioni > Diagnostica compaiono solo righe "Offline", nessun "Crash". Togli la modalità aereo: la sincronizzazione riparte da sola.
- [ ] **A**: avvia un timer con suono di sottofondo e lascialo finire con l'app chiusa; avvia e metti subito in pausa; riavvia il telefono con un timer in corso. L'app non si chiude da sola e in Impostazioni > Diagnostica il registro non riporta "Crash".


## 134. Giornata, revisione, offline e Planner sul telefono (2026-12-15)

- [ ] Programma un'attività alle 10:00 e non farla: a giornata finita compare in «Da riprogrammare» in Oggi con «10:00» accanto alla data. Una che si ripete con «Si salta» alle 10:00 non finisce in «Da riprogrammare»: resta alle 10:00 in Oggi e nel Planner, e nel Calendario nel suo giorno.
- [ ] In Oggi, **Giorni scorsi**: scegli «ieri» e un giorno di sei giorni fa; si apre il Calendario in vista Giorno su quel giorno con eventi, attività fatte, non fatte e «Si salta» (e le routine) al loro orario.
- [ ] Calendario: crea tre eventi di fila (10-11, 11-12, 12-13), allunga il primo fino alle 11:30 (anche dalla scheda rapida): compare «Spostare a catena…»; Sposta fa scorrere gli altri due e Annulla li rimette; senza rispondere non cambia nulla. Un evento Google, un tragitto o un evento che si ripete non si muovono.
- [ ] Revisione: con un'attività rimasta indietro scegli **Scegli > Fatta** (spunta con Annulla), **Salta** (sparisce dal Planner di domani, Annulla la riporta), **Domani**, **Togli la data**. Un'attività che chiede domande al completamento apre la sua pagina.
- [ ] **A**: metti il telefono in modalità aereo con l'account collegato e fai una modifica: in alto compare «Sei offline… Modifiche in attesa: 1» e tocca per aprire Impostazioni; togli la modalità aereo: il banner sparisce dopo l'invio.
- [ ] Impostazioni > Account e sincronizzazione: la pagina **Cosa finisce dove** c'è, si trova con la ricerca e il testo è corretto in italiano, inglese e spagnolo.
- [ ] **A**: Planner su telefono: le schede dicono «In programma (N)» e «Da inserire (M)» con numeri giusti; gli avvisi stanno dietro la riga «Avvisi e suggerimenti (n)» che si apre e si chiude; su Windows il Planner è come prima.

## 135. Notifiche che seguono gli elementi (2026-12-15)

- [ ] **A**: disinstalla e reinstalla (o cancella i dati): al primo avvio Android chiede il permesso per le notifiche. Rifiutalo: in Impostazioni > Promemoria e notifiche > Sistema compare «Le notifiche di MyRoutines sono bloccate…» con **Consenti le notifiche**, che apre le impostazioni del telefono; consentile e torna all'app: l'avviso sparisce.
- [ ] Crea un evento tra 20 minuti con promemoria 10 minuti prima: la notifica arriva. Eliminalo, o spostalo di un'ora: la notifica sparisce dal telefono e dal centro entro pochi secondi.
- [ ] Un evento di mezz'ora con promemoria 5 minuti prima: lascia la notifica senza toccarla; a evento finito sparisce da sola.
- [ ] Un'attività con scadenza e promemoria: quando suona, spunta l'attività dall'app o dal Calendario: la notifica sparisce. Rifallo togliendo il promemoria o cambiando la scadenza.
- [ ] Con il telefono spento durante il promemoria di un evento: all'accensione, a evento in corso il promemoria arriva (silenzioso); a evento finito non arriva.

## 136. Promemoria automatici per categoria e calendario (2026-12-15)

- [ ] Impostazioni > Promemoria e notifiche > Promemoria automatici: compaiono «Attività, per categoria» (le tue categorie e «Senza categoria») e «Eventi, per calendario» («Eventi di MyRoutines» e ogni calendario Google mostrato).
- [ ] Scegli «10 minuti prima» per un calendario Google: un evento di quel calendario tra 15 minuti, senza alcun promemoria impostato, ti notifica dopo 5 minuti. Aggiungi due anticipi (10 minuti e 1 ora): arrivano entrambi.
- [ ] Scegli «All'inizio» per una categoria: un'attività di quella categoria con giorno e ora programmati suona all'ora; una con la sola scadenza suona all'ora predefinita dei promemoria.
- [ ] Metti a mano un promemoria diverso su un evento coperto da una regola: suona solo quello, non quello automatico.
- [ ] Spegni l'anticipo mentre la notifica è visibile: sparisce. Sposta l'evento o completa l'attività: la notifica sparisce.
- [ ] Un calendario o una categoria senza anticipi non produce notifiche. Altro dispositivo: le regole sono solo di questo dispositivo.

## 137. Doppioni di notifiche e ripetizioni (2026-12-17)

- [ ] Un'attività con scadenza oggi e in programma oggi alle 9:30, con i promemoria automatici accesi sulla sua categoria: arriva una sola notifica, con l'ora nel testo.
- [ ] Un'attività e un impegno con lo stesso nome lo stesso giorno: una sola notifica; a due ore diverse ne arrivano due.
- [ ] PC e telefono aggiornati, una ripetizione giornaliera: il giorno dopo, aperti entrambi e sincronizzati, in Calendario c'è una sola volta per orario.
- [ ] I doppioni già presenti spariscono dopo la sincronizzazione e la manutenzione giornaliera (riaprire l'app); quello tolto è nel Cestino.

## 138. Completate divise per periodo (2026-12-17)

- [ ] In Attività le completate compaiono in tre sezioni (24 ore, 7 giorni, precedenti) con il numero; le precedenti sono chiuse.
- [ ] Ogni sezione si chiude e si apre toccando il titolo, e resta così cambiando pagina e tornando.
- [ ] Sotto ogni attività completata c'è "Completata:" con giorno e ora giusti; segnandone una come fatta adesso finisce nelle ultime 24 ore.
- [ ] Cercando il nome di un'attività vecchia la trovi anche se la sua sezione era chiusa; "Seleziona tutto" prende anche quelle.
- [ ] Raggruppando per Progetto o Priorità le completate restano divise allo stesso modo; le annullate restano in Chiuse.

## 139. Attività dal Calendario e conversione dall'Inbox (2026-12-17)

- [ ] Nel Calendario, toccare un'attività: il riquadro ha Elimina, chiede conferma, l'attività finisce nel Cestino, compare Annulla; la copia su Google Calendar sparisce.
- [ ] Elimina su una ripetizione chiede Solo questa, Questa e le successive, Tutte.
- [ ] Altre opzioni apre l'attività sopra il Calendario; Indietro (anche tasto indietro di Android) torna al Calendario nella stessa settimana.
- [ ] Modifica e poi Salva o Annulla tornano al Calendario; salvando una serie compare la domanda e poi Annulla.
- [ ] Lo stesso da "Apri attività" nella pagina di un evento: si torna all'evento con quello che si stava scrivendo.
- [ ] Inbox, Trasforma in Attività (anche dalla proposta): si apre la pagina di modifica; Salva tiene le aggiunte, Annulla lascia l'attività com'era.

## 140. Sync, Google e promemoria dopo la revisione (2026-12-18)

- [ ] Con due dispositivi e Google Calendar collegato, creare un evento mentre la rete cade a metà invio (modalità aereo subito dopo Salva): al ritorno della rete su Google c'è un solo evento.
- [ ] Come sopra con un'attività senza scadenza e Google Tasks: una sola attività su Google.
- [ ] Spegnere la rete a metà di una sincronizzazione Google su un dispositivo e controllare, al ritorno, che l'altro dispositivo riprenda senza doppioni.
- [ ] Se il cloud rifiuta una modifica (difficile da provocare a mano): compare l'avviso in Account e sincronizzazione e le altre modifiche arrivano; «Sincronizza ora» la riprova.
- [ ] Promemoria: dopo un errore (per esempio memoria piena) i promemoria arrivano comunque dopo pochi minuti.

## 141. Scorciatoie Windows, luoghi, sovrapposizioni e scadenze (2026-12-18)

- [ ] W: Impostazioni > Windows > Scorciatoie globali, toccare la combinazione di una azione: si apre «Nuova scorciatoia» e resta aperta; premere una combinazione nuova (per esempio Ctrl+Alt+Y) la salva e la mostra nell'elenco.
- [ ] W: nella stessa finestra premere la combinazione che l'azione ha già, o una di un'altra azione (per esempio Ctrl+Alt+K), e anche Ctrl+N o Ctrl+K: non succede niente dietro (nessuna finestra Annota o Cerca si apre), la finestra la riceve; con una già usata da un'altra azione compare l'avviso.
- [ ] W: Esc e Annulla chiudono senza cambiare; senza Ctrl, Alt o Win compare l'avviso che serve almeno uno. Dopo la chiusura le scorciatoie globali tornano a funzionare (provare quella nuova da un'altra app).
- [ ] Luoghi: cercare con Google Maps un'attività (per esempio una palestra): scegliendola il nome diventa quello di Maps e si può cambiare prima di salvare; scegliendo solo un indirizzo il nome scritto resta.
- [ ] Aggiungere un luogo dal menu Luogo di un'attività: stessa cosa, il nome di Maps compare nella casella e si salva con Salva luogo.
- [ ] Luoghi: l'elenco è diviso in Paese, Provincia e Comune (con il numero di luoghi per comune); un luogo senza indirizzo sta in fondo sotto «Non indicato». La casella Cerca filtra per nome e per indirizzo, anche con maiuscole diverse; senza risultati compare «Nessun luogo corrisponde».
- [ ] Luoghi > Da Google Calendar, senza indirizzo: Unisci a un luogo, cercare e scegliere un luogo salvato: il testo sparisce dall'elenco e l'evento mostra il nome di quel luogo.
- [ ] Planner, o Calendario con Avvisi sugli spostamenti, con un'attività sopra un tragitto: Approva sovrapposizione fa sparire l'avviso, compare «Sovrapposizione approvata» e Annulla lo riporta; l'avviso non torna ricaricando l'app e non compare su un altro giorno. Sull'altro dispositivo, dopo la sincronizzazione, è approvato anche lì.
- [ ] Un'attività con scadenza oggi e senza orario: nel Calendario è nella riga «tutto il giorno». Pianificarla oggi alle 10: la riga «tutto il giorno» sparisce e resta il blocco alle 10 (con scadenza rigida, segno ⚠ come prima). Toglierle l'orario: torna nella riga «tutto il giorno». Pianificata in un giorno prima della scadenza: blocco con ora nel suo giorno e scadenza nel giorno di scadenza.

## 142. Attività non completata e scadenza doppia su Google Calendar (2026-12-18)

- [ ] Attività con scadenza e giorno programmato oggi, senza ora (evento di giornata intera su Google Calendar), non completata: il giorno dopo, dopo la sincronizzazione, su Google Calendar resta solo la scadenza di Tasks; l'evento di giornata intera non c'è più.
- [ ] Come sopra ma con l'ora: l'evento resta nel passato come storico. Con scadenza in un altro giorno, o già completata, l'evento di giornata intera resta.
- [ ] Riprogrammare l'attività a un giorno futuro: torna evento su Calendar.

## 143. Correzioni S1 del rapporto errori (2026-12-19)

- [ ] Senza rete, con la sync attiva: modificare qualche attività. In Account e sincronizzazione l'errore resta e la sync non riparte a ogni modifica; «Sincronizza ora» riprova subito. Tornata la rete, entro qualche minuto si sincronizza da sola.
- [ ] Due dispositivi: ripristinare dal Cestino un progetto su uno, poi aprire l'altro dopo giorni senza averlo usato: il progetto resta ripristinato e non sparisce.
- [ ] Google Tasks: una sottoattività e un task con lo stesso titolo e la stessa scadenza in liste o genitori diversi: dopo la sincronizzazione restano entrambi.
- [ ] Dipendenza condizionale su un campo con un valore come «Alta (1)» o «a;b»: si salva, si riapre uguale e la lista delle attività non si chiude.
- [ ] Google Calendar, «questa e le successive» su una serie senza rete, poi un'altra modifica alla stessa volta, poi la rete: su Google c'è una sola serie nuova, con l'ultimo titolo.
- [ ] Due dispositivi con la copia su Google: cambiare una serie di attività su uno; sull'altro le volte future restano programmate.
- [ ] Planner automatico su due dispositivi aperti quasi insieme, uno senza rete: dopo la sincronizzazione ogni blocco c'è una volta sola, nell'app e su Google.

## 144. Correzioni S2 del rapporto errori (2026-12-19)

Prima delle prove un backup. Servono due dispositivi aggiornati a database 66.

- [ ] Due dispositivi: rinominare un'attività sul telefono senza rete, eliminarla sul PC, poi la rete al telefono: la versione del telefono compare tra le versioni messe da parte, non si perde.
- [ ] Google Tasks: un'attività con scadenza passata tornata su Tasks, completata su Google: resta tra i completati di Tasks e non torna su Calendar.
- [ ] Backup: scegliere come backup un file di testo salvato in UTF-16 o un'immagine: l'app dice che non è un backup e non si chiude.
- [ ] Riepilogo delle attività in ritardo e «È ora di partire»: restano nel centro notifiche dopo il passaggio successivo dei promemoria.
- [ ] Serie: spostare una volta «Si salta» a un giorno dopo: resta aperta fino a quel giorno e si chiude solo dopo.
- [ ] Planner automatico su due dispositivi con due attività uguali per punteggio e titolo: stesso ordine su entrambi.
- [ ] Sync completa con molti dati e la rete che cade a metà: alla ripresa continua da dove era arrivata (nel registro meno pagine scaricate) e alla fine i dati ci sono tutti.
- [ ] Google Calendar: un'attività con un'etichetta non valida o un calendario diventato in sola lettura: la scheda di Google Calendar dice «Eventi non accettati da Google Calendar: N» e il motivo è nella Diagnostica.
- [ ] Ripristinare un backup vecchio con Google Tasks collegato: completamenti fatti su Google dopo quel backup tornano nell'app al passaggio successivo.
- [ ] Cancellare su Google Tasks la lista di un progetto con attività aperte: la lista viene ricreata e le attività tornano su Google.
- [ ] Regole: una regola con una condizione nuova creata su una versione più recente, letta su una più vecchia: non scatta, dice «Creata con una versione più nuova dell'app» e disattivarla non la cambia sull'altro dispositivo.
- [ ] Windows: timer di 1 minuto che finisce da solo, finestra nella tray: suono, toast e voce «Timer» nel centro.
- [ ] Timer passato al PC («Passa a questo dispositivo»), PC chiuso prima della fine: il telefono suona con 30 secondi di ritardo. Con il PC acceso che suona: il telefono non suona.
- [ ] Windows: avviare MyRoutines una seconda volta (doppio clic o avvio automatico più manuale): resta una sola icona nella tray e si apre la finestra già aperta.
- [ ] Revocare un dispositivo da un altro: alla prima sync il dispositivo revocato esce e in Google Calendar, Tasks e Drive risulta scollegato.
- [ ] Luoghi > Spostamenti, Promemoria > periodo di silenzio, Centro notifiche > «Elimina le lette»: ciascuno chiede conferma prima di eliminare.
- [ ] Google Calendar > Calendario attività programmate: senza toccare nulla le attività non hanno testo davanti; accendendo «Scrivi «Attività: » prima del titolo» e scegliendo un colore, le copie cambiano al passaggio successivo; spegnendolo il testo sparisce.

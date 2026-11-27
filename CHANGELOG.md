# Changelog

Formato basato su [Keep a Changelog](https://keepachangelog.com/it/1.1.0/), versioni [SemVer](https://semver.org/lang/it/).

## [Unreleased]

Le novità in corso stanno in `changelog.d/`, un file per PR (vedi `changelog.d/README.md`). Si uniscono qui al rilascio.

## [0.1.0-alpha.2] - 2026-11-26

### Aggiunto
- Android, widget: Oggi (attività da spuntare al volo, il numero di righe segue l'altezza), Timer (tempo che scorre, pausa, riprendi, ferma, avvia Focus o cronometro) e Annota. Seguono il database finché l'app è in vita e si aggiornano ogni 30 minuti.
- Android, riquadri di Impostazioni rapide: Timer, Focus (ferma il Pomodoro in corso, altrimenti avvia l'ultimo preset) e Annota.
- Android, scorciatoie: Annota e Cronometro sempre presenti, più un Focus per ogni preset (l'ultimo usato per primo) che segue le modifiche ai preset.
- Android, condivisione: testo e link da altre app finiscono nell'Inbox, con l'oggetto prima del link.
- Nessuna migrazione del database e nessuna nuova dipendenza.
- Windows: scorciatoie globali (Ctrl+Alt+Spazio annota, T timer, F Focus, D Oggi, P Planner, K comandi), funzionano anche con l'app in secondo piano. Si possono cambiare dalle Impostazioni; se un altro programma usa già la combinazione, lo dice. Avvio con Windows (spento, solo tray, finestra aperta), pulsante di chiusura (resta nel tray o chiude), mini finestra per annotare e usare il timer, voce "Annota al volo" nel tray. Nessuna migrazione. Dipendenza nuova: JNA (ADR 0005).
- Attività ricorrenti: ogni giorno, settimana (anche in giorni scelti), mese o anno, ogni N. La prossima volta conta dal calendario o dal giorno in cui la finisci. Fine mai, a una data o dopo N volte. Ogni volta è un'attività a sé, con checklist (da rispuntare), tag e promemoria copiati.
- Ripetizione, altre opzioni: crea in anticipo fino a 30 giorni, occorrenze rimaste indietro lasciate in ritardo o saltate da sole, quanto tenere le volte completate. Nell'editor: Salta questa volta e Non ripetere più. Annullare un completamento toglie la volta successiva appena creata.
- Dipendenze tra attività: obbligatorie, consigliate o facoltative, più di una per attività. Le bloccate lo dicono nell'elenco e il Planner le lascia fuori. Completarle prima del tempo chiede conferma, con un motivo facoltativo che resta nella storia. Le dipendenze circolari vengono rifiutate.
- Attività in ritardo: in Oggi un riquadro propone di spostarle a oggi o a domani. In Impostazioni si sceglie tra solo segnate, proponi di spostarle e spostale da sole (solo le scadenze flessibili). La prima scadenza resta salvata e si vede nell'editor.
- Database versione 12 con migrazione: ripetizioni e dipendenze (sincronizzate), motivo nei cambi di stato, prima scadenza. Backup ed export CSV le coprono.
- Attività: selezione multipla (pulsante Seleziona, pressione lunga, Ctrl+clic o Ctrl+A) e azioni in blocco: completa, riapri, elimina, scadenza, priorità, progetto, livello nel piano. Prima di scrivere si vede l'anteprima di cosa cambia e cosa è già a posto; dopo c'è un solo Annulla per tutto il gruppo.
- Android: scorri una riga a destra per completarla o a sinistra per eliminarla, con Annulla.
- Calendario e Planner: trascina un evento o un blocco (pressione lunga) per spostarlo di giorno e orario, a passi di 15 minuti, con Annulla. Alt+frecce da tastiera e azioni di spostamento per i lettori di schermo. Gli eventi ricorrenti non si trascinano. Un blocco del Planner spostato a mano diventa tuo e il Planner non lo sostituisce.
- Windows: Ctrl+1..9 per le sezioni, Ctrl+Z annulla l'ultima azione, Ctrl+/ mostra le scorciatoie, Canc elimina la selezione.
- Accessibilità: impostazione "Riduci movimento", contrasto dei testi e dei colori con significato verificato da test (WCAG AA), etichette per lettori di schermo su caselle e righe delle attività.
- Promemoria su attività (scadenza o giorno pianificato), eventi del calendario e routine: anche più di uno per elemento, con anticipo libero fino a una settimana ("10 minuti prima", "il giorno prima alle 9:00"). Le attività completate, gli eventi eliminati e le routine già fatte o saltate quel giorno non suonano.
- Ore di silenzio: più fasce, anche a cavallo della mezzanotte, con i giorni della settimana. In silenzio i promemoria arrivano senza suono; quelli segnati come importanti suonano comunque.
- Centro notifiche (sezione Notifiche): storico per giorno con filtri Tutte, Da leggere e Rinviate, azioni Completa, Rinvia (tra 10 minuti, un'ora, tre ore o domani) e Apri, e l'elenco dei promemoria in arrivo nelle prossime 24 ore. Ci finiscono anche gli avvisi del timer. Lo storico resta 60 giorni.
- Android: notifica con Completa e Rinvia, allarme esatto anche ad app chiusa, ripristino dopo riavvio, aggiornamento o cambio di ora e fuso. Un promemoria perso col telefono spento arriva fino a un giorno dopo, senza suono.
- Windows: notifica dalla tray con un suono breve; le azioni sono nel centro notifiche.
- Impostazioni, Promemoria e notifiche: promemoria attivi su questo dispositivo, ora dei promemoria senza orario, durata del rinvio, promemoria predefinito per i nuovi eventi, ore di silenzio.
- Database versione 11 con migrazione: promemoria e ore di silenzio (sincronizzati), storico delle notifiche (solo sul dispositivo). Il backup li copre.
- Impostazioni: hub con ricerca (accenti e maiuscole ignorati), sezioni Aspetto, Home, Categorie e tag, Backup. Le opzioni avanzate (nero pieno, sezioni di Oggi) compaiono con l'interruttore o cercandole. Ogni sezione ha "Ripristina i valori predefiniti".
- Densità compatta, standard o comoda: cambia lo spazio tra schede ed elenchi.
- Home personalizzabile: pagina iniziale Oggi o Planner, e per Oggi sezioni visibili e ordine (Inbox, Eventi, Routine, Obiettivi, Attività).
- Impostazioni marcate come "solo questo dispositivo" (aspetto) o "uguale su tutti i dispositivi" (Home); registro `SettingKeys` pronto per la sync. Nessuna migrazione del database.
- Ricerca universale e Command Palette: Ctrl+K su Windows (anche dal pulsante Cerca nella barra laterale), pulsante lente su Android. Cerca in attività (anche note e tag), progetti, routine, eventi, obiettivi, registro e Inbox, con filtri per tipo e opzione per includere l'archivio. Insieme ai risultati offre comandi: annotare al volo e andare a ogni sezione. Frecce e Invio funzionano da tastiera. Dalle attività si apre il dettaglio, dagli altri risultati la sezione.
- Annota al volo: pulsante + su Android, pulsante "Annota" e Ctrl+N su Windows. Salva subito nell'Inbox.
- Inbox: trasforma una voce in attività o eliminala, con annulla.
- Attività: elenco diviso in In ritardo, Oggi, Appena possibile, Prossime, Senza data e Completate. Su Windows elenco e dettaglio affiancati.
- Editor dell'attività: stato, priorità, ASAP, scadenza (anche rigida), data pianificata, stima, note, checklist ordinabile e sotto-attività. Salva mentre scrivi.
- Oggi: attività in ritardo, in scadenza o pianificate oggi e quelle ASAP, con il numero di voci da sistemare nell'Inbox.
- Database versione 2 con migrazione dalla 1: Inbox, attività, checklist e storico degli stati. Ogni modifica entra nella coda di sync.
- Timer: Pomodoro, cronometro e countdown, uno attivo alla volta. Il tempo si calcola dagli eventi salvati, quindi il timer prosegue anche ad app chiusa e dopo un riavvio. Un countdown o una pausa scaduti mentre l'app era chiusa finiscono all'istante giusto.
- Pomodoro: il lavoro prosegue oltre i 25 minuti finché non avvii la pausa, la pausa finisce da sola, ogni 4 giri una pausa lunga. Il giro successivo aspetta te.
- Registro delle sessioni (Activity Ledger): ogni timer chiuso ci finisce con tempo effettivo e pause. Si possono aggiungere sessioni a mano e correggerle; le correzioni conservano i valori originali.
- "Avvia timer" dall'editor dell'attività. Se c'è già un timer attivo, l'app chiede se fermarlo.
- Timer nella barra in basso su Android.
- Android: notifica del timer con il tempo che scorre e i pulsanti Pausa, Riprendi, Inizia la pausa e Ferma. Un allarme esatto avvisa a fine countdown, a fine pausa e quando il Pomodoro raggiunge l'obiettivo, anche ad app chiusa. Dopo un riavvio la notifica torna. Il permesso per le notifiche viene chiesto la prima volta che avvii un timer.
- Windows: icona nella tray con lo stato del timer e i controlli. Chiudere la finestra lascia l'app nella tray, e per uscire si usa Esci. A fine timer arrivano una notifica e un suono breve.
- Database versione 3 con migrazione: sessioni timer, eventi, registro e correzioni.
- Preset del Pomodoro per tipo di attività: Studio, Programmazione, Lettura, Scrittura e Lavoro già pronti, modificabili, più quelli che crei tu. Ogni preset sceglie durate, giri prima della pausa lunga, pausa automatica e ripresa automatica.
- Con la ripresa automatica il Pomodoro successivo parte da solo a fine pausa, ma solo se l'app se ne accorge entro 2 minuti: non inventa tempo di lavoro.
- Focus: schermata intera con orologio, avanzamento, controlli, note della sessione e checklist dell'attività collegata. La navigazione sparisce finché non esci.
- Interruzioni: in pausa puoi dire cosa ti ha interrotto (persone, telefono, notifiche, pausa personale, altro). Il registro conta le interruzioni di ogni sessione.
- Riepilogo a fine sessione: tempo lavorato, pause, interruzioni, esito e note. Si può disattivare.
- Timer dimenticato: dopo 4 ore di fila, 8 ore in pausa o un'ora oltre l'obiettivo l'app lo segnala e ti fa scegliere quando hai smesso davvero. Non lo chiude mai da sola.
- Database versione 4 con migrazione: preset, interruzioni, note della sessione.
- Routine: modelli con fasi e passi, tipo, giorni della settimana, orario indicativo e note. Ogni passo può essere facoltativo, avere una durata stimata e comparire solo in alcune varianti (breve, standard, completa).
- Esecuzione delle routine guidata, un passo alla volta con il tempo previsto, oppure come lista da spuntare. Si può mettere in pausa, saltare i passi facoltativi e aggiungere passi solo per quella volta. A fine routine il tempo effettivo, pause escluse, va nel registro.
- Le esecuzioni copiano i passi all'avvio: modificare un modello non cambia mai lo storico.
- Serie delle routine: giorni in programma di fila, record e volte negli ultimi 7 giorni. "Salta oggi" non interrompe la serie.
- Oggi mostra le routine in programma o in corso, con Avvia e Riprendi.
- Database versione 5 con migrazione: routine, passi, esecuzioni e collegamento tra registro e routine.
- Progetti: nome, colore, stato, date di inizio e fine e note, con avanzamento calcolato dalle attività. Eliminare un progetto lascia le attività, che restano senza progetto.
- Categorie e tag per le attività, gestiti dalle Impostazioni. Un tag scritto due volte con lo stesso nome è lo stesso tag.
- Editor dell'attività: progetto, categoria e tag. L'elenco mostra i tag di ogni attività.
- Filtro delle attività per progetto o tag. Un'attività creata col filtro attivo finisce in quel progetto.
- Database versione 6 con migrazione: progetti, categorie, tag e collegamenti tra attività e tag.
- Calendario interno con viste giorno, 3 giorni, settimana, mese e agenda. Mostra eventi, blocchi per le attività, scadenze e giorni pianificati delle attività, routine in programma e quello che hai fatto davvero dal registro, ognuno con il suo aspetto. Ogni gruppo si può nascondere, e vista e filtri restano come li hai lasciati.
- Eventi: tutto il giorno o con orario, anche su più giorni, con luogo, note e colore. Tipi: evento, blocco per un'attività (non tocca la scadenza), margine e spostamento. Tocca uno spazio libero della griglia per crearne uno a quell'ora.
- Eventi che si ripetono ogni giorno, settimana (nei giorni scelti), mese o anno, ogni N volte, con data di fine. Si modifica o elimina solo un'occorrenza, quella e le successive, oppure tutte. L'orario resta lo stesso anche al cambio dell'ora legale.
- L'editor avvisa quando un evento si sovrappone ad altri.
- Oggi mostra gli eventi e i blocchi della giornata.
- Database versione 7 con migrazione: eventi del calendario.
- Planner della giornata: propone un piano realistico partendo da attività, impegni del calendario e disponibilità. Ogni attività ha un punteggio spiegato voce per voce (scadenza, pianificazione, ASAP, priorità, già iniziata, livello).
- Tipi di giornata (normale, studio, allenamento, libera, recupero, poco tempo, in viaggio), ognuno con la sua disponibilità: orari, quanto riempire il tempo libero, margine tra un impegno e l'altro, durata quando manca la stima.
- Il Planner lascia libera una parte del tempo, mette un margine dopo ogni blocco e avvisa quando quello che è previsto oggi non ci sta, a partire dalle attività essenziali.
- "Metti nel calendario" salva il piano come blocchi. Ripianificare sostituisce solo i blocchi del Planner da adesso in poi: quelli passati e i tuoi eventi restano. Puoi lasciare fuori un'attività per oggi con "Non oggi".
- Attività: livello nel piano della giornata (Essenziale, Normale, Facoltativa).
- Database versione 8 con migrazione: livello delle attività e origine degli eventi del calendario.
- Revisione della giornata: cosa era nel piano e cosa hai fatto, le attività fatte fuori dal piano, il lavoro fuori programma dal registro, tempo registrato, tempo in Focus, interruzioni, routine fatte, quanto il piano era realistico e quanto erano giuste le stime. Le attività rimaste indietro si spostano a domani o perdono la data, con annulla. Puoi scegliere il tipo di giornata di domani, dare un voto da 1 a 5, scrivere una nota, oppure saltare la revisione.
- Pianificazione della settimana: per ogni giorno impegni, attività previste e tempo disponibile secondo il tipo di giornata, con avviso quando un giorno è troppo pieno. "Distribuisci le attività" propone i giorni per quelle che non ne hanno, tenendo conto delle scadenze e del carico; la proposta si rivede e si applica, con annulla. Ogni attività si può spostare a mano, e la settimana ha le sue note.
- Database versione 9 con migrazione: revisioni della giornata e piani della settimana, sincronizzabili.
- Backup: copia automatica dei dati ogni giorno, con rotazione (ultime 7, più una a settimana), e una copia prima di ogni aggiornamento del database. Backup su file JSON completo, copia nell'app e ripristino da file o dalle copie salvate.
- Ripristino sicuro: il file viene controllato (integrità, versione, chiavi tra le righe) e provato prima di toccare i dati. I dati di adesso vengono salvati prima di essere sostituiti, e un backup buono non viene mai sovrascritto. Backup di versioni più vecchie dell'app si aggiornano da soli.
- Esporta in CSV a scelta: una tabella è un CSV, più tabelle uno ZIP. Si apre in Excel, le voci eliminate non ci sono.
- Obiettivi: misurano tempo, frequenza (giorni attivi), quantità o completamento, una volta sola con scadenza facoltativa oppure ogni giorno, settimana, mese o anno. Ognuno ha un obiettivo e, se vuoi, un minimo e un ideale.
- I progressi arrivano da soli da progetti, attività, routine e categorie collegati, attraverso il registro delle sessioni e le attività completate. Si possono aggiungere o correggere a mano, con annulla.
- Previsione: ritmo attuale, dove arrivi alla scadenza, quanto serve al giorno, quando ci arrivi e quanto è affidabile la stima. Il rischio (in linea, a rischio, fuori strada) è spiegato a parole e porta proposte: abbassare l'obiettivo, spostare la scadenza, chiuderlo se raggiunto. Niente cambia finché non confermi.
- Tappe con soglia che si raggiungono da sole, oppure da spuntare, con scadenza facoltativa.
- Pausa, completamento, abbandono e archivio con motivo facoltativo, e riattivazione. Gli obiettivi iniziali restano: ogni cambio di livelli, scadenza e stato finisce nello storico. Per gli obiettivi che si ripetono ci sono i risultati dei periodi precedenti.
- Database versione 10 con migrazione: obiettivi, collegamenti, tappe, progressi a mano e storico, sincronizzabili.
- Statistiche (nuova voce nel menu): periodo a scelta (giorno, settimana, mese, trimestre, anno o date tue) confrontato con quello prima. Mentre il periodo è in corso si confronta con lo stesso numero di giorni del precedente.
- Statistiche: tempo registrato, Focus, media e mediana al giorno, attività completate, interruzioni e giorni attivi. Andamento a barre (ore, giorni, settimane o mesi secondo la lunghezza) e mappa di calore per giorno e ora, disegnati senza librerie.
- Statistiche: dove va il tempo, scendendo da categoria a progetto, attività e singole sessioni. Una categoria o un progetto hanno lo stesso colore in tutte le liste e nei grafici.
- Statistiche: Focus (durata tipica, sessione più lunga, interruzioni all'ora, cause, come sono finite le sessioni), piano contro realtà (blocchi del Planner, attività pianificate, in ritardo, accuratezza delle stime con mediana e sforamenti maggiori), routine e revisioni della giornata.
- Suggerimenti spiegati: ogni frase dice se è un dato, un'ipotesi o un consiglio, quanto è affidabile e come è stata calcolata. Compaiono solo con dati sufficienti. Si possono nascondere per un periodo, per tipo o del tutto.
- Le statistiche sono calcolate sul dispositivo, senza telemetria e senza cambiare lo schema del database. Le definizioni delle metriche hanno una versione (1).
- Oggi: sezione "Obiettivi da seguire" con quelli a rischio o fuori strada e gli obiettivi giornalieri, al massimo tre. Un tocco apre Obiettivi.
- Statistiche: sezione Obiettivi con obiettivi attivi, raggiunti e lasciati nel periodo, ridimensionamenti, pause e tappe segnate a mano. Le tappe raggiunte dal progresso non compaiono perché non hanno una data salvata.
- Guida passo passo per firmare e pubblicare le versioni, creare il progetto Firebase gratuito e i client Google per il calendario (`docs/setup-account.md`).

### Modificato
- Colori più scuri per i testi con significato su Android chiaro e bordo dei campi su Windows scuro, per raggiungere il contrasto AA.
- CI più veloce: lint, test desktop e build Android girano in parallelo, e i job che non servono (solo documentazione, o solo l'altra piattaforma) vengono saltati nelle PR.
- Script `scripts/cloud-setup.sh` per preparare l'ambiente cloud (Android SDK, mirror Maven).
- Il Pomodoro usa il preset scelto invece delle durate fisse. Con la pausa automatica il lavoro finisce allo scadere e la pausa parte subito.
- Messaggi, date e scritture su database spostati nei moduli condivisi, così li usano tutte le funzioni.
- Dopo aver salvato una nuova routine o un nuovo progetto l'editor riparte vuoto.
- Selettore dei colori, scelta della data e dell'ora spostati nei componenti condivisi.

## [0.1.0-alpha.1] - 2026-11-25

### Aggiunto
- Progetto Kotlin Multiplatform con app Android (15+) e Windows (10+).
- Tema dalle linee guida grafiche: stile "Cruscotto" su Windows, grigi neutri su Android, tema chiaro, scuro e AMOLED.
- Navigazione: barra laterale su Windows, barra in basso con Menu su Android. Il tasto e la gesture indietro tornano alla sezione precedente; l'app si chiude solo da Oggi.
- Database SQLite con identità del dispositivo, preferenze locali e coda della sync.
- Impostazioni di aspetto salvate sul dispositivo.
- CI su GitHub Actions: formattazione, test, APK di debug, build desktop.

# Changelog

Formato basato su [Keep a Changelog](https://keepachangelog.com/it/1.1.0/), versioni [SemVer](https://semver.org/lang/it/).

## [Unreleased]

Le novità in corso stanno in `changelog.d/`, un file per PR (vedi `changelog.d/README.md`). Si uniscono qui al rilascio.

## [0.13.3-alpha.5] - 2026-12-15

### Aggiunto
- Oggi: le attività non fatte restano con l'ora a cui erano programmate anche in "Da riprogrammare"; quelle che si ripetono con "Si salta" restano ferme sul loro orario. Il pulsante Giorni scorsi apre la vista Giorno del Calendario per uno degli ultimi sette giorni.
- Calendario: allungando un evento che ne sovrappone altri dopo, un avviso chiede se spostarli a catena (con Annulla).
- Revisione: ogni attività non eseguita ha un menu con Fatta, Domani, Salta (non viene riproposta) e Togli la data, con Annulla.
- Un banner sopra ogni pagina dice quando sei offline o la sincronizzazione è bloccata e quante modifiche aspettano di partire.
- Impostazioni > Account e sincronizzazione > Cosa finisce dove spiega cosa resta nell'app, cosa va su Google Calendar e cosa su Google Tasks.
- Planner sul telefono: le due schede mostrano quante attività sono già fissate e quante restano da inserire; avvisi e suggerimenti stanno dietro una sola riga.
- Impostazioni > Promemoria e notifiche > Promemoria automatici: per ogni categoria di attività e per ogni calendario (anche quelli di Google Calendar) scegli uno o più anticipi (all'inizio, 5, 10, 30, 60 minuti, 1 giorno) e le notifiche arrivano senza impostare un promemoria su ogni elemento.
- Calendario e Planner: nel riquadro rapido c'è il tipo Tragitto, per mettere liberamente "torna a casa" o "vai a..." scegliendo Da e A tra i tuoi luoghi; la durata si calcola dal tempo del tragitto. Su un impegno con un luogo, Tragitto dopo prepara il ritorno a Casa da quando finisce.
- Spostando o allungando un impegno con un luogo, il tragitto che ci porta e quello che parte da lì si spostano con lui; Annulla rimette a posto anche i tragitti.

### Modificato
- Calendario sul telefono: con il dito gli eventi e le attività già in calendario non si allungano più trascinando il bordo, che si prendeva per sbaglio scorrendo la griglia. Si spostano tenendoli premuti finché il telefono vibra; la fine si cambia dal riquadro di modifica rapida. Con il mouse il bordo si trascina come prima.

### Corretto
- Android: senza rete l'app non si chiude più da sola. Con Google Calendar o Google Tasks collegati, la sincronizzazione falliva prima ancora di partire e l'errore chiudeva l'app (era la causa degli arresti nel registro di Diagnostica); ora riprova più tardi come gli altri errori di rete.
- Android: il suono di sottofondo del timer non fa più chiudere l'app quando si ferma subito dopo essere partito (per esempio a fine timer o dopo un riavvio del telefono), e se il suono non può partire l'app resta aperta. Anche un errore nei lavori in background (promemoria, timer, widget, scorciatoie) o un suono di fine timer non leggibile finisce nel registro di Diagnostica invece di chiudere l'app.
- Notifiche: il permesso di Android viene chiesto al primo avvio (prima solo se esisteva già un promemoria) e, se il telefono le blocca, Impostazioni > Promemoria e notifiche lo dice con un pulsante per consentirle. Le notifiche già mostrate spariscono da sole quando l'evento finisce o viene eliminato, o l'attività viene completata, spostata o perde il promemoria; un promemoria che arriverebbe a evento finito non suona.
- Le attività che si ripetono e non sono state fatte non spariscono più dal Calendario: quelle saltate (con "Si salta" o eliminando la serie) restano nel loro giorno senza spunta e si possono ancora completare, e il numero di volte da tenere cancella solo quelle completate.
- Con "Si salta" una volta non fatta entro il suo giorno non entra più nella pianificazione, ma resta nel Calendario e si spunta anche dopo (un'attività delle 23:45 si segna fatta anche a mezzanotte passata); con "Resta in ritardo" viene riproposta nei giorni successivi.
- Eliminando Tutte o Questa e le successive di un'attività che si ripete, le volte passate non fatte restano nel Calendario come saltate; spariscono solo quelle ancora da venire.
- Una routine messa su Solo a mano tiene nel Calendario i giorni in cui era in programma, e la sua copia su Google Calendar finisce il giorno prima invece di essere cancellata.
- Togliendo la ripetizione a un evento già iniziato, con Tutti, le volte passate restano e la volta modificata diventa un evento singolo.

## [0.13.3-alpha.4] - 2026-12-13

### Corretto
- In Oggi gli eventi che terminano esattamente a mezzanotte non compaiono anche nel giorno successivo.

## [0.13.3-alpha.3] - 2026-12-12

### Modificato
- Le modifiche alle attività e agli eventi passano prima dalla sincronizzazione tra dispositivi e poi a Google; se il writer è offline subentra un altro dispositivo collegato. Puoi escludere un dispositivo dalle scritture Google senza revocarne la sincronizzazione cloud, dalle impostazioni Calendar o Tasks. Google Tasks evita nuovi doppioni con stesso titolo e scadenza esplicita e ti permette di risolvere quelli già collegati senza cancellarli automaticamente.

## [0.13.3-alpha.2] - 2026-12-12

### Corretto
- Le attività programmate usano il calendario dedicato scelto nelle impostazioni, con il calendario generale come alternativa; categorie e singole attività possono scegliere una destinazione più specifica. La schermata distingue meglio i due calendari e mostra quale dispositivo copia, scelto automaticamente tra quelli pronti.
- Nei blocchi e nelle attività del Calendario il titolo si riduce quando lo spazio è stretto; nei blocchi molto bassi viene nascosto l'orario per dare più spazio al nome.

## [0.13.3-alpha.1] - 2026-12-12

### Modificato
- Le attività programmate, di qualsiasi durata, passano a Google Calendar; quelle senza giorno restano in Google Tasks con la sola scadenza esplicita.
- Le serie con giorno e ora o con il solo giorno usano eventi ricorrenti Google Calendar; le occorrenze saltate restano nello storico senza essere barrate o riportate tra i task.

## [0.13.2-alpha.1] - 2026-12-11

### Modificato
- Le ripetizioni non chiedono più quanti giorni creare in anticipo: tutte le volte si vedono in Calendario e Planner, e su Google una serie con ora è un solo evento ricorrente.
- Le attività che si ripetono con il solo giorno diventano un unico evento ricorrente di giornata intera su Google Calendar, con la spunta sulle volte completate, e non una task su Google Tasks per ogni volta.

### Corretto
- Una serie con giorno e ora sta su Google Calendar e non più su Tasks giorno per giorno; le occorrenze già create vengono sistemate dalla manutenzione giornaliera.
- Creando una serie e scegliendo il giorno nello stesso salvataggio non compare più la domanda Solo questa, successive, tutte: la serie parte dal giorno scelto.

## [0.13.1-alpha.1] - 2026-12-11

### Modificato
- Un'attività con giorno e ora, anche rapida o breve, diventa sempre un evento su Google Calendar e lascia Google Tasks (senza un calendario dedicato va in quello delle copie).
- Un'attività non completata nella sua giornata torna su Google Tasks con il suo giorno; l'evento resta nel calendario.
- Ogni progetto con attività aperte ha su Google Tasks una lista con il suo nome, creata dall'app se manca.
- Un'attività scaduta e non programmata per un giorno successivo compare su Google Tasks con la sua scadenza, segnata come scaduta.
- Dal Calendario, la scheda rapida di un'attività ha Togli dal calendario: giorno e ora si tolgono e l'attività torna tra le non programmate.

### Corretto
- Un'attività appena resa ripetuta e poi spostata a un altro giorno con "Solo questa" sposta anche l'inizio della serie: il giorno scelto non compare più due volte.

## [0.13.0-alpha.1] - 2026-12-11

### Aggiunto
- Le singole volte completate di una serie su Google Calendar hanno "✓ " davanti al titolo.
- Salvare la modifica di una serie (Solo questa, Questa e le successive, Tutte) dalla pagina dell'evento o dell'attività mostra Annulla.
- Nel Planner, Vicino a ricalcola le distanze mancanti, solo per le attività ancora da pianificare quel giorno, e ricorda i tempi.
- Nel Planner e nel Calendario le attività hanno una casella per segnarle come fatte, con Annulla.
- Nel Planner le priorità del giorno si riordinano trascinando la maniglia; il piano segue il tuo ordine.
- Le impostazioni passano da un dispositivo all'altro: aspetto, Planner, Calendario, promemoria e attività. Restano su ognuno lingua, blocco, Windows, suoni del timer e notifiche attive.
- I luoghi scritti sugli eventi di Google Calendar diventano luoghi dell'app, con il loro indirizzo, e contano per i tragitti. Quelli che la ricerca non trova con certezza sono elencati in Luoghi, per scrivere l'indirizzo a mano o ignorarli.
- Le attività che si ripetono compaiono in Calendario e Planner anche nelle volte future; ognuna si può aprire, spostare e cambiare da sola.
- Cambiando giorno o eliminando dalla pagina un’attività ripetuta scegli solo questa, questa e le successive o tutte.
- In Google Calendar le attività ripetute con giorno e ora sono un evento ricorrente: si vedono anche nelle volte future e seguono Solo questa, Questa e le successive e Tutte. Aggiorna tutti i dispositivi insieme.

### Modificato
- Le attività completate hanno la spunta davanti al titolo, oltre al barrato; su Google Calendar la copia dell'attività completata ha "✓ " davanti al titolo.
- Le attività rapide senza luogo si possono mettere sopra un evento, senza avvisi di sovrapposizione.

### Corretto
- Sul telefono il Planner è più ordinato e nessun selettore è tagliato o sembra disattivato; in Calendario è tornato visibile il pulsante Filtri.

## [0.12.0-alpha.5] - 2026-12-11

### Corretto
- Planner: confermando un'attività in un altro luogo il tragitto non sparisce più. Entra da solo nel calendario; se lo elimini non viene riproposto.

## [0.12.0-alpha.4] - 2026-12-11

### Aggiunto
- Il Planner avvisa se tra due impegni non c'è il tempo di spostarsi o se un orario copre un tragitto.
- "Annulla" anche dopo aver modificato qualcosa che si ripete (non per "questo e i successivi" di una serie Google).
- La modifica rapida di un evento permette di nuovo di scegliere il calendario.
- Notifica "È ora di partire" per il prossimo impegno in un altro luogo (si spegne in Impostazioni > Planner).
- Sotto gli avvisi sugli spostamenti puoi spostare ciò che è di troppo o inserire il tragitto.
- Gli avvisi sugli spostamenti compaiono anche in Calendario e in Settimana.
- Settimana mostra su ogni giorno il riposo e gli orari senza proposte.
- Da Settimana imposti riposo e orari bloccati di ogni giorno e apri il Planner su quel giorno.
- Il riposo può valere per tutti i giorni, per un giorno della settimana o per una sola data.
- Modificando qualcosa che si ripete, ovunque lo fai, scegli se vale per una volta, per le successive o per tutte.
- Scegli nelle Impostazioni il calendario predefinito per gli eventi nuovi.

### Modificato
- La modifica rapida ha titolo, giorno, orari, luogo e tipologia o colore, e c'è anche nel Planner; spariti i pulsanti -15 e +15.
- Lo storico di attività, progetti, obiettivi e routine si apre da "Visualizza storico" nel menu a tre punti.
- Toccando una routine vedi la sua panoramica; si modifica con il suo pulsante.
- Un luogo nuovo cerca subito l'indirizzo e non si salva senza.
- Nel menu laterale restano fissi titolo, Annota, Cerca e il gruppo Principale.

### Corretto
- Il Planner non propone più nulla sopra il tempo dei tragitti.
- La schermata Checklist non sfarfalla più.
- Una routine avviata senza nulla di segnato non conta come avviata.

## [0.12.0-alpha.3] - 2026-12-11

### Modificato
- Nel Calendario, su una finestra larga, inserimento e modifica rapida stanno in una barra a destra della griglia, con la durata in ore e minuti.
- Con il mouse eventi e attività si spostano trascinandoli subito, senza tenere premuto, e sul bordo inferiore il puntatore mostra che si possono allungare.
- I tempi di tragitto si calcolano solo tra luoghi che servono davvero (uno dopo l'altro nella giornata, o per un evento), non più tra tutte le coppie. "Vicino a" nel Planner usa i tempi già salvati.

## [0.12.0-alpha.2] - 2026-12-10

### Aggiunto
- Menu riordinabile (Impostazioni > Home > Ordine del menu), condiviso tra i dispositivi.

### Modificato
- Inbox: campo ed elenco con una larghezza di lettura invece che su tutta la finestra.
- Timer: "Prepara la sessione" e "Registro" in due riquadri con titolo.
- Checklist: elenco in un solo riquadro e invito a sceglierne una sul lato destro.
- Menu diviso in Principale, Pianificazione, Lavoro, Tempo e abitudini, Strumenti; anche il Menu del telefono mostra le sezioni.

## [0.12.0-alpha.1] - 2026-12-10

### Aggiunto
- Planner: con il livello Automatico i blocchi già applicati si aggiornano a ogni modifica; con gli altri livelli non cambia nulla da solo.
- Google Calendar: le attività brevi con giorno e ora possono diventare anche eventi «Attività: …» in un calendario dedicato.
- Routine: i giorni da saltare si scelgono su un calendario (rosso = escluso), anche per periodi di più giorni.
- Calendario: toccando un'ora libera inserisci al volo un'attività, un evento o un blocco; toccando un elemento ne cambi giorno, ora, durata, colore, calendario o tipologia in un riquadro, con Annulla.
- Calendario: anche la durata di un'attività con orario si cambia trascinando il bordo.
- Eventi Google: scelta «partecipo / non partecipo» solo in app; niente spostamenti proposti verso gli eventi a cui non partecipi.
- Colori dei calendari: i progetti si assegnano alle etichette, e i loro eventi prendono quel colore.
- Planner: pulsante «Aggiorna pianificazione» e suggerimenti per spostare le attività già posizionate quando la giornata ne guadagna.
- Luoghi: ricerca per indirizzo o nome di un'attività, che compila le caselle.
- Luoghi: CAP, provincia e paese in caselle separate.
- Ricerca e tempi di tragitto con Google Maps (serve la chiave), con openrouteservice di riserva.

### Modificato
- Nuovo evento: parte dal calendario principale di Google (se modificabile dall'app) e cambiando calendario il testo scritto resta.
- Impostazioni: «Colori dei calendari» riprogettata, con scelta del calendario, etichette in alto, gli altri colori in griglia, ricerca e colore a codice.
- Testo più grande e più leggibile: etichette, note e selettori, titoli delle pagine; orari, durate e date non sono più in grigio.
- I moduli di attività, routine, progetti e obiettivi sono in riquadri con titolo, su due colonne quando c'è spazio, con Annulla e Salva in alto.
- Selettori uguali ovunque: barra quando le scelte sono poche, menu quando sono tante.
- Pulsante principale sempre a destra del titolo, sopra l'elenco; Statistiche e Revisione partono da sinistra come le altre pagine.
- Luoghi: l'indirizzo si inserisce in caselle separate; gli indirizzi già salvati si aprono divisi.
- Impostazioni e Luoghi più leggibili: titoli delle sezioni uguali ovunque, alcune scelte in un menu a tendina, Luoghi a riquadri come nei mockup.
- Settimana e Revisione più leggibili: sezioni in riquadri con righe separate, "Distribuisci le attività" accanto al titolo, "Senza giorno" in un riquadro.
- Planner: niente più tipo di giornata; per ogni giorno chiede da che ora a che ora programmare, e il Riposo (a letto e sveglia) si vede nella giornata e resta libero.
- Planner: una sola barra in alto con giorno, orario, tempo libero e Metti nel calendario; il resto è nell'ingranaggio.
- Attività: in vista solo ricerca ed Elenco, Bacheca, Timeline; tutte le altre scelte sono sotto Filtri.

### Corretto
- Planner: le attività dello stesso luogo di un impegno vengono proposte accanto a esso anche quando l'impegno riporta l'indirizzo; valgono pure i luoghi vicini, con il tempo del tragitto.
- Planner: un'attività con scadenza rigida viene programmata per finire entro la scadenza; se non è possibile, l'avviso «Finisce dopo la scadenza» compare nel Planner, in Oggi, in Attività e nel Calendario.
- Uscire dal menu da una nuova attività senza scrivere niente non lascia più una voce vuota, e le modifiche non salvate di un modulo chiedono conferma anche da lì.

## [0.11.0-alpha.2] - 2026-12-10

### Aggiunto
- Google Calendar: etichette personalizzate per calendario (nome e colore) in Impostazioni > Calendario; nell'evento si sceglie l'etichetta. Serve ricollegare Google Calendar una volta.
- Le attività arrivate da Google Tasks stanno nel gruppo Da sistemare finché non le modifichi.
- Un'attività già su Google Tasks passa nella lista del suo progetto quando glielo assegni.

### Modificato
- Google Tasks: tutte le liste sono usate da sole, anche quelle nuove, e i task che scrivi su Google entrano subito come attività normali con il loro giorno. La conferma resta come interruttore, spento di partenza.

## [0.11.0-alpha.1] - 2026-12-10

### Aggiunto
- Oggi: barra «ADESSO» con quello che è previsto in questo momento (o il prossimo), linea dell'ora nella scaletta, sezione richiudibile «Attività completate», riepilogo a lato della voce toccata (foglio dal basso sul telefono); un secondo tocco o «Dettaglio» la apre in Attività o in Calendario.
- Planner: gli orari riservati hanno nome e luogo, compaiono nel Calendario e si modificano da lì; il Planner propone le attività dello stesso luogo di un impegno subito prima di quell'impegno; il menu «Parti da» è sempre visibile.
- Planner: il punto da cui parte la giornata si sceglie con un tocco dalla barra del Planner, senza aprire la finestra di Sveglia e spostamenti.
- Il Planner mostra subito nel giorno gli spostamenti proposti; toccandone uno lo approvi.
- In Copia su Google scegli calendario e colore degli spostamenti, che vanno su Google anche con i blocchi spenti.

### Modificato
- Calendari Google: ogni evento mostra una barretta sottile del colore del calendario accanto al colore dell'evento.
- Eliminazioni: una sola conferma; per gli impegni Google si può eliminare da app e Google oppure «Solo dall'app». Conferma anche prima di eliminare eventi dell'app e attività.
- Attività, Progetti, Obiettivi, Routine e Checklist: su schermo largo l'elenco sta a sinistra e il dettaglio dell'elemento scelto a destra, in sola visualizzazione (come nei mockup); «Modifica» e «Nuovo» aprono una pagina a schermo intero con Annulla e Salva. Sul telefono ogni passaggio è una pagina.
- Le tappe di un progetto e di un obiettivo si modificano in una pagina propria invece che in una finestrella.
- Attività: nuovo pulsante «Nuova attività» che apre un modulo essenziale (titolo, quando e durata, note) con «Aggiungi altro» per il resto.
- Attività e Progetti, vista in sola lettura: checklist, prerequisiti, sottoattività, promemoria, ripetizione, tappe e attività del progetto si aggiungono e si tolgono solo da «Modifica»; dalla vista si può aprire la cosa collegata (e spuntare checklist e sottoattività).
- Attività: lo stato mostrato è quello reale (bloccata se un prerequisito è aperto, programmata se ha giorno e ora, in corso, completata), non uno scelto a mano; sospendere, annullare o archiviare si fa da «Modifica».
- Elenco Attività e Progetti: gruppi separati per in attesa o bloccate (in pausa per i progetti), completate, annullate, archiviate.
- Progetti: lo stato è quello reale (completato se tutte le attività sono fatte, di nuovo attivo se ne aggiungi una); in pausa, annullato e archiviato si scelgono da «Modifica». Documenti, collegamenti, file ed eventi del calendario si aggiungono e tolgono solo da «Modifica».
- Attività: tolto «Luogo successivo» dall'editor; il Planner ricava il luogo seguente dalla giornata.
- Copie su Google Calendar (eventi e attività con ora): se il luogo è uno dei tuoi luoghi salvati, su Google va l'indirizzo scritto in Luoghi; un indirizzo scritto a mano resta com'è. Vale anche per gli eventi Google creati o modificati dall'app.
- Avviare o riprendere una routine apre una pagina dedicata all'esecuzione.
- Le checklist hanno il pulsante «Esegui»: una pagina con tutte le voci da spuntare, l'avanzamento e «Svuota le spunte».
- «Sincronizza» aggiorna subito anche Google Calendar e Google Tasks.
- Le attività rapide e normali (fino a 15 minuti) restano su Google Tasks; su Google Calendar vanno solo quelle con durata sopra i 15 minuti, con giorno e ora.

## [0.10.0-alpha.2] - 2026-12-09

### Modificato
- Calendario e Planner: la griglia oraria sta in una scheda con bordo sottile, l'intestazione dei giorni è su fondo tonale e il giorno di oggi è evidenziato in Menta chiaro, come nei mockup.
- Calendario: le viste (Giorno, 3 giorni, Settimana, Mese, Agenda) sono un selettore a segmenti; Nuovo è pieno in Menta; la riga degli eventi di tutto il giorno ha la sua etichetta.
- Attività: nuova ricerca per titolo, #tag, progetto e note nella scheda dei filtri; i selettori di vista e di elenco, bacheca e timeline sono a segmenti come nei mockup.
- Selettori a segmenti uniformi in tutta l'app (Inbox, Impostazioni, editor delle attività, promemoria, Timer, stile del calendario): la scelta attiva ha il fondo Menta chiaro come nei mockup.
- Barra laterale di Windows: fondo tonale con bordo a destra, voci a tutta larghezza con la voce attiva su fondo evidenziato e icona colorata, pulsanti Annota e Cerca con gli angoli dei mockup.
- Pulsanti con gli angoli dei mockup (non più a pillola) in tutta l'app, campo di cattura pieno con pulsante Aggiungi separato, selettore Elenco/Griglia del Planner a segmenti.
- Inbox e Appunti: la modifica di una voce o di un appunto si apre in una pagina dedicata con Annulla e Salva, non più in una finestrella. Nuovo progetto, nuovo obiettivo e nuova routine hanno il pulsante pieno in Menta.
- Nuovo modello (attività e progetto), regole di automazione e modifica di una voce del registro del Timer si aprono in una pagina dedicata con Annulla e Salva, non più in una finestrella.
- Statistiche e Notifiche: periodo e filtri a segmenti; i chip dell'app hanno gli angoli dei mockup; negli spostamenti dei luoghi la durata ora riporta l'unità (min).
- Calendario: mentre compili un nuovo evento vedi in tempo reale, sulla griglia, dove finirà. Puoi anche trascinare su uno spazio libero di un giorno per creare un evento su quel tratto (a scatti di 15 minuti; con il dito tieni premuto), e trascinare il bordo inferiore di un evento per cambiarne la durata, con Annulla.
- Calendario e Planner: ora puoi inserire cose a orari già passati, anche oggi, per scrivere ciò che hai già fatto.
- Google Calendar: i colori degli eventi ora sono quelli veri (Pomodoro, Fenicottero, Mandarino, Banana, Salvia, Basilico, Pavone, Mirtillo, Lavanda, Uva, Grafite), letti da Google e mandati a Google quando cambi un evento. In Impostazioni > Calendario > Colori degli eventi dai un nome a ogni colore e, se vuoi, una categoria: le copie su Google di eventi e attività di quella categoria prendono quel colore, e un impegno di quel colore trasformato in attività prende la categoria.
- Impostazioni riorganizzate in sette gruppi: Account e servizi, Aspetto, Pianificazione, Notifiche e suoni, Sicurezza e privacy, Dati, Desktop e informazioni. La ricerca e le pagine di prima ci sono ancora, raccolte nel gruppo che le riguarda.
- Planner su schermo largo: si apre sulla griglia oraria, dove puoi allungare i blocchi dal bordo e trascinare su un tratto libero per inserire qualcosa a quell'ora.
- Impostazioni: le schede hanno un bordo sottile e il contenuto non tocca più i bordi; i titoli delle sezioni usano il carattere dei titoli del resto dell'app e il gruppo aperto è evidenziato in Menta.
- Oggi: la scaletta della giornata è a schede con barra colorata e tipo dell'impegno (Evento, Blocco, Google Calendar), come nei mockup.
- Attività: il pulsante "Filtri" con il numero dei filtri attivi apre contesto/energia, pianificazione e campi personalizzati.
- Sviluppo: avviando il desktop con `-Dmyroutines.style=mobile` si vede l'aspetto di smartphone e tablet su una finestra ridimensionata.

## [0.10.0-alpha.1] - 2026-12-09

### Aggiunto
- Planner: "Blocca fascia" dal tocco su un orario libero, per tenere quel tratto della giornata senza proposte solo per quel giorno.
- Checklist con più livelli e sezioni, riordino con il trascinamento e "Svuota le spunte"; spuntando una voce si spuntano i suoi sotto-passaggi.
- Progetti: panoramica con i totali dei sottoprogetti, proposta di chiusura quando non resta niente da fare, caricamento di file nella cartella Drive del progetto, obiettivi in una scheda propria; "Dentro il progetto" ora è "Sottoprogetto di".
- In Documenti di un progetto si possono collegare anche le checklist: toccando il collegamento si apre la checklist.
- Checklist: elenco con avanzamento ("2/4"), modulo separato per creare e modificare con Contesto, Note e "Ripristina spunte" (solo manuale, ogni giorno, ogni settimana).
- Elenco degli impegni dei prossimi 30 giorni nel Calendario; Cestino e ripristino per gli impegni Google eliminati, con doppia conferma.
- "Da riprogrammare" anche nel Planner e scelta del calendario Google per singolo evento o attività.
- Inbox: il numero di voci da sistemare compare accanto alla voce nella barra laterale e sull'icona della barra in basso.
- Progetti, categorie, luoghi e tag si creano direttamente dal selettore, senza uscire dal modulo.
- Oggi: sezione Da riprogrammare per le attività pianificate e non fatte.
- Google Calendar: calendario di destinazione scelto per categoria.
- Impegni di Google Calendar: si possono trasformare in attività anche con invitati (con conferma), e le modifiche fatte su Google a un impegno già convertito passano nell'attività.
- Un impegno di Google Calendar si può trasformare in attività: spostando o eliminando l'attività si sposta o si toglie anche l'impegno.
- Il Planner propone un orario alle attività con un giorno ma senza ora, evidenziandole; gli impegni si modificano solo dal Calendario.
- Inbox: tocca una voce per modificarne il testo (Salva e Annulla).
- Appunti: Nuova nota, Rimetti in Inbox e Trasforma in attività, con Annulla.
- Ricerca: trova anche gli appunti e il testo dei passi delle checklist.
- Spostamenti: per ogni tragitto scegli auto, bici o a piedi; treno, aereo e nave li inserisci a mano in Luoghi.
- Planner: nella scheda Sveglia e spostamenti, "Vicino a…" suggerisce le attività con un luogo entro 20 minuti in auto e più vicine che tornare a casa.
- Obiettivi a condizioni: minimi, limiti e giorni attivi per giorno, settimana, mese o ultimi giorni, tutto nella schermata di creazione.
- Obiettivi: Registra tempo crea anche l'attività completata e l'evento; tipo e ripetizione si possono cambiare; un tag si crea dal collegamento.
- Oggi: nuova vista "Giornata a fascia oraria" con la scaletta di eventi, routine e attività in ordine di orario e il riquadro della routine in corso; si sceglie in Impostazioni > Home (la vista a blocchi resta). Nelle Notifiche il filtro "In arrivo".
- Su Android, Impostazioni > Permessi dice cosa manca per avere gli avvisi in orario e apre la schermata di sistema.
- Planner: il giorno si vede a elenco con i tempi liberi, "Blocca fascia" con nome (es. Pausa pranzo, Rinomina) e "Conferma piano da ora" a giornata iniziata; la griglia oraria resta come scelta.
- Modulo dell'attività: scelte rapide per il giorno pianificato (Oggi, Domani, Non pianificata) e per la durata (da 15 minuti a 2 ore).
- Planner: scegli sveglia e luogo di partenza; l'app propone gli spostamenti verso gli impegni (con il 20% in più) e li inserisce solo se confermi.
- Luoghi: i tempi di tragitto si calcolano da soli dagli indirizzi e si rifanno se un indirizzo cambia; il passato resta com'era.
- Calendario: Spostamento chiede Da e A, Margine non vuole il titolo, il luogo si sceglie tra quelli salvati; gli spostamenti vanno su Google con i blocchi.
- Android: in Impostazioni > Promemoria e notifiche, scegli il suono di promemoria e timer tra quelli del telefono.
- Timer: l'avviso di fine timer si toglie da solo dopo un minuto; se il timer è stato avviato da un altro dispositivo, lo dice.
- Attività: tipo (Rapida, Normale, Con durata), ora di scadenza e ora fissata; durata inserita in ore e minuti. Le attività con durata a giorno e ora fissati vengono copiate su Google Calendar.
- Timer: di un timer in corso suona un solo dispositivo, quello che lo ha avviato o quello dove apri il Timer; "Passa a questo dispositivo" cambia chi suona, l'altro fa da riserva.
- Sincronizzazione: le modifiche partono dopo un secondo invece di cinque.

### Modificato
- Checklist, prerequisiti e sottoattività compaiono solo quando servono.
- Nell'elenco delle attività si vedono tempo stimato e registrato.
- I campi personalizzati si aggiungono alla singola attività o al singolo progetto.
- Toccando un'attività, un evento, una routine o un progetto vedi i dettagli; per cambiarli tocchi Modifica.
- Ogni modulo ha Salva e Annulla: nelle attività non si salva più niente mentre scrivi, e uscendo con modifiche non salvate l'app chiede conferma.
- Negli obiettivi i livelli sono controllati mentre scrivi, e il tempo si scrive come h:mm.
- Tempo rimanente e durata degli spostamenti si scrivono in ore e minuti.
- Google Tasks: vanno anche le attività con durata non ancora fissate a un'ora; la data mostrata è il giorno pianificato, altrimenti la scadenza.
- Grafica: stesso stile su Windows e Android (colori Cruscotto, font Commissioner e Space Grotesk, Menta di serie); sui tablet le pagine usano due pannelli da 840 dp.
- Impostazioni: su finestre larghe e tablet le categorie stanno a sinistra e la pagina scelta a destra.
- Giorno e ora di ogni attività pianificata compaiono su Google (Calendar se c'è l'ora e la copia è accesa, altrimenti Tasks); cancellare la copia da Google Calendar toglie l'attività dalla pianificazione.
- Il Planner propone da solo soltanto le attività senza un giorno scelto da te.
- Il Planner mostra la giornata a ore come vista principale; le impostazioni del giorno stanno dietro l'ingranaggio.
- Puoi mettere le attività a mano trascinandole sull'ora, confermare gli orari proposti e aprire un'attività senza uscire dal Planner.
- Orari senza proposte (pranzo, notte), priorità a parole invece del punteggio, attività anticipabili e bloccate in sezioni a parte.
- Completando un'attività prevista più avanti l'app chiede quando l'hai fatta.
- Routine: storico correggibile, routine di un passo con la spunta, cambio dei giorni da una data scelta; durante l'esecuzione non si modificano più i passi.
- Attività ripetute: cambiando frequenza si rifanno le volte non ancora arrivate; salvando scegli Solo questa o Questa e le successive; da un modello che si ripete scegli la data di fine.
- Nelle impostazioni, svuotare il cestino e "Cancella e ricomincia" stanno in una Zona pericolosa.
- Tolte le barre che comparivano davanti ad alcuni apostrofi.

### Corretto
- Scegliere una categoria in un progetto non chiude più l'app, e puoi crearne una anche in un progetto nuovo.
- Su Android il tasto indietro torna al passo precedente anche dentro Impostazioni, checklist, routine e sotto-attività.
- Su Windows Ctrl+1..9, Ctrl+Z e le altre scorciatoie funzionano senza dover prima cliccare nella pagina.
- Su Android l'avviso di fine timer non viene più annullato quando l'app è in funzione.
- Su Android puoi trascinare le card in bacheca; nel calendario le ore scorrono mentre trascini.
- Su Android le scorciatoie dall'icona non chiudono più l'app aperta.
- Su Windows Ctrl+A in Attività seleziona le attività anche senza aver prima cliccato nell'elenco; nei campi di testo seleziona il testo.

## [0.9.0-alpha.2] - 2026-12-07

### Corretto
- La build distribuita ha ora l'indirizzo del Realtime Database: con l'app aperta, l'altro dispositivo si aggiorna subito dopo una modifica.

## [0.9.0-alpha.1] - 2026-12-07

### Aggiunto
- Nell'editor di un'attività, con almeno due voci completate nel Registro per la stessa attività o per lo stesso titolo, compare "Di solito ci metti N min" con il pulsante Usa.
- Attività: giorno "Non prima del", che il Planner rispetta. L'editor mostra il tempo già registrato e quello rimanente, che puoi anche scrivere a mano; Planner e panoramica dei progetti usano il rimanente.
- Routine: passi condizionali, richiesti solo quando valgono le condizioni scelte (tipo di giornata, energia, orario, luogo, evento, un'altra routine completata).
- Routine: copie collegate, che seguono i passi della routine di origine chiedendo prima oppure da sole. Aggiorna tutti i dispositivi e sincronizza prima di usare queste novità.
- Puoi usare un tuo file audio per gli avvisi del timer e regolarne il volume, in Impostazioni > Audio del timer.
- Promemoria: puoi farli ripetere ogni 5, 15, 30 o 60 minuti finché non rispondi; con l'opzione dedicata l'ultima volta suona anche nelle ore di silenzio.
- Automazioni: in Impostazioni > Promemoria e notifiche crei regole che partono a un orario, quando completi un'attività o una routine o quando finisce un timer, con condizioni (tipo di giornata, energia, orario) e azioni (avviso, nuova attività, attività nel piano di oggi, avvio di una routine, tipo di giornata). Le regole che cambiano dati chiedono prima. Aggiorna tutti i dispositivi e sincronizza prima di usarle.
- Backup su Google Drive in Impostazioni > Backup: colleghi Drive su ciascun dispositivo, salvi una copia quando vuoi o lasci che l'app ne faccia una al giorno, e ripristini da qualunque copia. Su Drive restano le ultime 10 copie di ogni dispositivo.
- Android: in Impostazioni > Promemoria e notifiche vedi se la batteria limita l'app, con la guida per toglierlo, e puoi attivare Non disturbare mentre il timer è in corso.
- Puoi bloccare MyRoutines con la protezione del dispositivo (impronta, volto, codice o Windows Hello), scegliendolo su ogni dispositivo in Impostazioni > Sicurezza. Con il blocco acceso gli avvisi possono nascondere il contenuto a schermo bloccato.
- Attività: nella nuova sezione Avanzate dell'editor ci sono giorno di inizio, giorno preferito, Opportunistica e difficoltà da 1 a 5; la stima si può indicare fissa o come intervallo tra minima e massima.
- Attività: nuovi filtri Opportunistiche, Non ancora iniziate e Difficoltà, conservati anche nelle viste salvate.
- Planner e Settimana: un'attività non viene proposta prima del suo inizio, nel giorno preferito sale di punteggio, le opportunistiche riempiono solo il tempo che avanza. Aggiorna tutti i dispositivi prima di usare i nuovi campi.
- Da Impostazioni > Privacy puoi cancellare i tuoi dati nel cloud o azzerare un dispositivo per ricominciare, con una copia salvata prima. Google Calendar e Google Tasks non vengono toccati.
- Nuovo Cestino in Impostazioni: ritrovi attività, progetti, eventi, routine, obiettivi e voci dell'Inbox eliminati, puoi ripristinarli o eliminarli definitivamente. Dopo 30 giorni si cancellano da soli, e l'eliminazione definitiva vale su tutti i dispositivi.
- In Impostazioni > Attività puoi scegliere cosa succede quando completi un'attività con sottoattività aperte: Chiedi, Completa anche le sottoattività, oppure Lascia aperte le sottoattività.
- Il numero di notifiche non lette si vede accanto a Notifiche (su telefono anche sul Menu).
- Impostazioni > Google Calendar avvisa quando delle modifiche aspettano perché il loro calendario non è più modificabile.
- Nomi dei preset del timer iniziali, errori di accesso e pagina del browser dopo l'accesso seguono la lingua dell'app.
- Dal menu di un'attività puoi trasformare una sotto-attività in attività indipendente o spostare un'attività sotto un'altra, mantenendo checklist, storico e tempo nel Registro.
- Attività: puoi chiedere che checklist, sotto-attività o tempo stimato siano a posto prima di completarla (altrimenti chiede conferma).
- Automazioni: "attività completata" si può limitare alle attività create da un modello.
- Routine: criteri di completamento per quantità e risultato, anche combinati (tutti o uno solo), e fino a quattro varianti con il nome che vuoi.
- Attività ricorrenti: "Crea in anticipo" si può scegliere anche per le serie contate da quando finisci.
- Impostazioni > Aspetto: puoi scegliere la dimensione del testo (Normale, Grande, Molto grande).
- Puoi duplicare un'attività o un progetto scegliendo nome e giorno di partenza: le date si spostano di conseguenza.
- Puoi esportare i dati in Excel e PDF e il calendario in formato ICS.
- Da un backup puoi recuperare solo alcune parti, senza cancellare quello che hai adesso.
- Su Android puoi condividere foto, PDF e altri file verso l'Inbox: vanno sul tuo Google Drive, nella cartella MyRoutines Inbox, e nell'Inbox resta il collegamento.
- Impostazioni > Funzioni: spegni le aree che non usi, esporta e importa le impostazioni, attiva punti e livelli (spenti all'inizio).
- Un progetto può avere la sua scelta sulle sotto-attività quando completi un'attività.
- Google Tasks, nei due versi (Impostazioni > Google Tasks): le attività senza durata delle liste scelte vanno su Google con titolo, note e scadenza; i task di Google si importano, con conferma; completamenti ed eliminazioni passano nei due versi.
- Dall'Inbox, Trasforma in porta una voce anche in un progetto, un evento, una routine o un obiettivo, con il modulo già compilato e Annulla dopo il salvataggio.
- Sotto le voci dell'Inbox compare una proposta quando il testo contiene un giorno, un'ora o il nome di un progetto; si applica con un tocco.
- Inbox: Tieni come mette una voce tra gli appunti come idea, nota, link o riferimento; la scheda Appunti li elenca per tipo, li modifica, li elimina (con Annulla) e apre i link. L'Inbox propone il tipo quando c'è un indirizzo web o una parola come "idea:", "nota:", "rif.".
- Inbox: le proposte leggono anche priorità (urgente, quando puoi), durata (per 30 minuti, per mezz'ora), categoria, #tag esistenti e posto (a casa, in palestra), e li usano quando crei l'attività con un tocco. Aggiorna tutti i dispositivi prima di usare gli appunti.
- Quando trasformi una voce dell'Inbox in attività, l'editor si apre subito nella sezione Attività per completarla (data, durata, progetto…) senza doverla cercare.
- Inbox: applicando una proposta, data, durata, urgenza, luogo e tag diventano campi ed escono dal titolo.
- Le automazioni possono partire quando inizia un evento del calendario (anche solo con una parola nel titolo) e quando nel Planner segni un luogo per oggi.
- MyRoutines è disponibile anche in inglese e in spagnolo: segue la lingua del sistema oppure quella che scegli in Impostazioni > Aspetto.
- Impostazioni > Planner: scegli quanto fa da solo (Manuale, Assistito, Semiautomatico, Automatico). Sostituisce "Proponi il piano ogni mattina".
- Su Windows il menu nella tray ha la Mini finestra: completa, con annotazione, timer e attività di oggi insieme.
- Su Android puoi condividere un file di testo verso l'Inbox: entrano il nome e il testo.
- Obiettivi: puoi collegare un modello (contano le attività create da quel modello) e creare tappe che si aprono solo dopo un'altra.
- Quando passi un'attivita in Annullata, In pausa o Archiviata puoi scrivere un motivo facoltativo: lo ritrovi nello storico degli stati, in fondo all'editor. Puoi anche saltarlo con Salta.
- Obiettivi: gli insiemi possono stare dentro altri insiemi (fino a quattro livelli); nuovi livelli Bonus e Massimo; collegamento con una parola nel titolo di attività e sessioni; riquadri Ritmo e Livelli nella scheda. Aggiorna tutti i dispositivi prima di usarli.
- Il comportamento delle sotto-attività si può scegliere anche per categoria; vince il progetto, poi la categoria, poi la scelta generale.
- In cima alle Impostazioni compaiono suggerimenti in base a come usi l'app: niente cambia senza il tuo sì.
- In Impostazioni > Privacy vedi dove stanno i tuoi dati, quali servizi sono collegati, cosa è salvato e per quanto, con i collegamenti per esportare, recuperare o cancellare.
- Importazione del registro: per un CSV scegli quale colonna è titolo, inizio, fine, note e quantità.
- Statistiche: puoi contare una volta sola il tempo coperto da due attività.
- Registro delle attività più ricco: quantità, qualità, energia e Conta per (una sessione divisa in percentuale tra attività, progetti, routine e obiettivi, senza contare il tempo due volte).
- Esportazione e importazione del registro in CSV e JSON, con anteprima, doppioni saltati e annullamento (Impostazioni > Backup e esportazione).
- Su Android, due nuovi riquadri nelle Impostazioni rapide: "Sincronizza" avvia un passaggio di sync e mostra l'esito nel sottotitolo (senza account è disattivato e indica "Non collegato"); "Attività" apre la sezione Attività.
- Eventi Google che si ripetono: oltre a Solo questo e Tutti, al salvataggio puoi scegliere Questo e i successivi. La serie si divide su Google; le modifiche fatte a singole volte successive si perdono, quelle eliminate restano eliminate.
- In Impostazioni > Planner puoi scegliere lo stile del punteggio (Bilanciato, Prima le scadenze, Prima gli obiettivi) e, in Avanzate, regolare il peso di ogni gruppo di fattori con quattro cursori da 0% a 200%.
- Mentre il timer è in corso puoi ascoltare rumore bianco, rumore marrone o pioggia, con il suo volume.
- Su Android, in Impostazioni > Account e sincronizzazione, un interruttore "Sincronizza in background solo con Wi-Fi" (per dispositivo): attivo, i lavori in background aspettano il Wi-Fi e non partono con i soli dati mobili; la sincronizzazione manuale e quella all'apertura dell'app funzionano comunque.
- In Impostazioni > Aspetto, nuova voce di tema "Programmato": chiaro tra due orari (predefiniti dalle 7 alle 20) e scuro nel resto del giorno. Gli orari si scelgono con "Chiaro dalle" e "Chiaro fino alle"; il tema cambia da solo all'orario, anche con l'app aperta. Per chi usa Sistema non cambia nulla.
- Luoghi: calcola il tempo di uno spostamento (auto, bici, a piedi) con openrouteservice e la tua chiave gratuita.
- Il timer ha due modalità nuove, Intervalli e Progressivo: giri di lavoro e riposo (per esempio 40 secondi e 20 secondi per 8 giri, oppure un lavoro che cresce a ogni giro), con tre schemi pronti (Intervalli 40/20, Tabata, Progressivo) e schemi tuoi. L'app avvisa a ogni cambio di fase e alla fine, e nel registro entra una voce sola.
- Gli avvisi del timer hanno un profilo audio a scelta per ogni preset e per il Countdown: Standard, Delicato, Deciso, Solo vibrazione, Silenzioso.
- Windows: dal menu nella tray puoi avviare il cronometro, aprire Focus, Oggi e Planner e la nuova mini finestra Oggi; in Impostazioni scegli quali voci tenere.
- Android: due nuovi widget, Routine di oggi e In arrivo (i prossimi impegni del calendario).
- Su Android i widget Oggi, In arrivo, Routine di oggi e Timer e il riquadro Focus si possono configurare tenendoli premuti.
- Su Android puoi creare scorciatoie tue sulla schermata Home (Impostazioni > Scorciatoie): preset, countdown, cronometro, annota, sezioni.
- Le righe che si toccano sono annunciate meglio dai lettori di schermo e sono più facili da premere; i colori delle etichette hanno un nome e un'area più grande.

### Modificato
- Revoca accesso per i dispositivi collegati: da un altro dispositivo puoi togliere a un telefono perso la possibilità di leggere e scrivere nel cloud. Il dispositivo revocato chiede di accedere di nuovo con Google e tiene i suoi dati locali. Serve aggiornare le regole di Firestore del progetto.
- Un evento Google che si ripete si modifica come in Google Calendar: fai le modifiche e al salvataggio scegli se valgono solo per quello o per tutti. Cambiare scelta non cancella più date e ripetizione già impostate.
- Sincronizzazione: se modifichi cose diverse della stessa attività, progetto, obiettivo, appunto o luogo su due dispositivi, restano entrambe.
- La revoca di un dispositivo vale anche per i segnali di sincronizzazione (con le regole del Realtime Database pubblicate).

### Corretto
- Android: un errore in un'azione di widget, riquadri o scorciatoie non chiude più l'app.
- Nelle Checklist il titolo della pagina e il campo per il nome ora hanno la larghezza giusta, le liste lunghe non spingono più il campo fuori dallo schermo e le voci si spuntano con una casella.
- In Impostazioni > Google Calendar i conflitti degli eventi importati si vedono anche quando non ci sono altri conflitti, e non si ripetono più sotto ciascuno di essi.
- Eliminando una lista di Checklist, anche le sue voci ora vengono eliminate sugli altri dispositivi.
- La scelta di Luogo e Luogo successivo in un'attività ora viene salvata, e si può togliere con Nessuno.
- In Luoghi puoi modificare un luogo e aggiungere gli spostamenti tipici con la loro durata.
- Eliminando un luogo, le attività e gli spostamenti che lo usavano si aggiornano anche sugli altri dispositivi.
- La sincronizzazione di Google Calendar non reagisce più ai segnali del dispositivo stesso: meno passate inutili.
- L'avviso di sessione Google scaduta ora si vede in cima a tutte le schermate, nella lingua scelta, e toccandolo si aprono le Impostazioni.
- La scelta "Partecipi" degli eventi, la richiesta di conferma delle automazioni e gli errori di accesso a Google sono tradotti in inglese e spagnolo.
- Un evento segnato Non presente non occupa più tempo nel Planner, nella Settimana e nelle sovrapposizioni.
- Sincronizzazione tra versioni diverse: un dispositivo rimasto indietro o appena aggiornato non cancella più i campi nuovi. Vale da questa versione in poi: aggiorna tutti i dispositivi e, dopo l'aggiornamento, sincronizza prima di modificare.
- Android: quando cambi "Sincronizza in background solo con Wi-Fi", anche un invio già in attesa rispetta subito la nuova scelta.
- Corretti i tre test del calendario (`CalendarCoordinatorTest`, `GoogleCalendarSyncTest`, `GoogleCopierTest`) che non compilavano dopo l'aggiunta dei parametri `presence`, `place_id`, `next_place_id` e `auth`.

## [0.2.0-alpha.2] - 2026-12-01

### Corretto
- Le lettere accentate tornano a vedersi correttamente nei testi dell'app (per esempio "Attività" invece di "AttivitÃ ").
- Aprire un'attività non dà più l'errore di scorrimento nella sezione Luogo.

## [0.2.0-alpha.1] - 2026-11-30

### Aggiunto
- Checklist standalone: sezione indipendente dagli impegni, con proprie voci e stato di completamento (modello dati, DB, repository, ViewModel, UI lista + dettaglio).
- Luoghi e spostamenti: luoghi dove si svolgono le attività e dove andare dopo, con spostamenti tipici e durate (tabelle place/movement, selettore nell'editor task, schermata dedicata).

### Corretto
- Doppio EditorCard annidato nell'editor task: DateRow e campi successivi erano dentro il primo card anziché in uno separato.
- Timer multi-dispositivo: stato derivato dai comandi, una sola voce di registro per sessione, transizioni automatiche con ID derivati, avviso altro timer acceso (punti 28-30).
- Su Windows una sola istanza: un secondo avvio riporta in primo piano la finestra esistente (anche dal tray o da minimizzata) invece di aprire una copia.
- Su Windows le scorciatoie da tastiera funzionano di nuovo: Ctrl+K per la ricerca, Ctrl+Z per annullare l'ultima azione dallo snackbar, Ctrl+N, Ctrl+/ e Ctrl+1…9.
- Nella barra laterale di Windows c'è il pulsante Sincronizza: parte subito e dice com'è finita (fatto, senza rete, quota, sessione scaduta, errore).

## [0.1.0-alpha.7] - 2026-11-29

### Modificato
- Impostazioni organizzate in categorie con sottomenu: all'ingresso un elenco di schede, ognuna apre le sue opzioni con un pulsante per tornare indietro; la ricerca e le impostazioni avanzate restano disponibili.

### Corretto
- Corretto l'avvio degli scorciatoi globali su Windows: la struttura dei messaggi Win32 usata da JNA ora è pubblica, evitando l'errore di lettura del campo che impediva la registrazione degli hotkey.
- Rendi chiaro l'errore di accesso Google quando Firebase blocca la creazione di nuovi account (ADMIN_ONLY_OPERATION), spiegando come creare l'account o abilitare le registrazioni.

## [0.1.0-alpha.6] - 2026-11-29

### Corretto
- Risolto l'accesso con Google su Windows: il login usa il client Web con un URI di redirect su porta fissa (`http://127.0.0.1:8770`, da registrare nel client Web) ed evita l'errore `redirect_uri_mismatch`.

## [0.1.0-alpha.5] - 2026-11-29

### Corretto
- Risolto l'accesso con Google su Windows: l'app ora usa il client Web come audience del token, quello che Firebase Authentication accetta, invece del client Desktop che veniva rifiutato.

## [0.1.0-alpha.4] - 2026-11-29

### Modificato
- Su Windows l'app si installa insieme alle altre app (per impostazione predefinita in C:\Program Files\MyRoutines); l'installer chiede l'autorizzazione di amministratore e lascia comunque scegliere una cartella diversa. I dati restano al loro posto e non si perdono aggiornando o reinstallando.

### Corretto
- Corretti i messaggi di accesso Google quando Firebase restituisce HTTP 200 senza identificativo utente; chiarita la pubblicazione OAuth richiesta per usare Calendar oltre i tester.
- L'app si apre in un'unica schermata: ogni avvio riusa quella già aperta invece di aprirne una nuova.
- Se una build non ha la sincronizzazione cloud configurata, l'accesso Google ora spiega che serve l'APK della release o una build con i parametri impostati, invece di mostrare un errore generico.

## [0.1.0-alpha.3] - 2026-11-29

### Aggiunto
- Gli obiettivi indietro che si misurano in tempo, volte o giorni di fila e non hanno attività aperte ricevono un blocco nel Planner. Nella scheda del blocco, Segna come fatto conta il suo tempo per l'obiettivo.
- Nel Calendario di un progetto puoi collegare eventi MyRoutines e singole occorrenze Google, anche dall'editor. Scollegarli o eliminare il progetto non elimina gli eventi; per Google si sincronizza solo il riferimento, non i dettagli.
- Impostazioni > Aspetto > Colore principale: scegli il colore di pulsanti, menu e grafici (Menta, Blu, Verde, Rosso, Marrone, Ambra, Petrolio, Ardesia; su Android senza Menta). Ogni colore resta leggibile su chiaro, scuro e AMOLED.
- Con una finestra larga Oggi si divide in due colonne (attività a sinistra; eventi, routine e obiettivi a destra) e l'editor degli eventi mette i dettagli occasionali in una colonna a destra.
- La densità Compatta o Comoda ora cambia gli spazi in tutte le pagine, non solo i margini delle schede.
- In Impostazioni puoi scegliere quando chiedere conferma per le sovrapposizioni negli editor degli eventi: solo quelle gravi (predefinito), tutte o nessuna. La scelta si sincronizza tra dispositivi; avvisi e orari liberi restano visibili.
- Calendario: la scheda di un evento Google ti dice con cosa si sovrappone, propone orari liberi e chiede conferma prima di salvare sopra un impegno; trascinando un evento sopra un impegno l'avviso lo dice, con Annulla.
- Calendario: quando un evento si sovrappone a qualcosa, l'app dice se è un impegno vero o qualcosa che puoi spostare, conta anche eventi Google e routine, propone fino a tre orari liberi della stessa durata e chiede conferma prima di salvare sopra un impegno.
- Attività: puoi dire dove si fa un'attività (Casa, Università, Palestra, Biblioteca, Al computer, Al telefono, Online, Senza rete) e quanta energia chiede. Nella lista le filtri per posto ed energia.
- Planner: in Come stai e dove sei indichi l'energia di oggi e dove sei; le attività adatte salgono, quelle per altri posti o troppo faticose scendono, e il Perché lo spiega.
- Gli eventi di MyRoutines si possono copiare in un calendario Google (Impostazioni > Google Calendar > Copia su Google). Copia un dispositivo alla volta, il primo dell'elenco; se non risponde subentra il successivo.
- Impostazioni > Diagnostica: Esporta diagnostica salva un file di testo con versione dell'app e del database, fuso orario e registro locale (avvisi, errori, arresti improvvisi). Il registro resta sul dispositivo, occupa al massimo circa mezzo megabyte e non contiene i tuoi dati.
- Quando una modifica non si salva, il messaggio dice perché (manca il titolo, la fine è prima dell'inizio, valore fuori dai limiti, giro chiuso, nome già usato, elemento non più presente o cambiato nel frattempo) invece del solo "Non sono riuscito a salvare".
- Nelle dipendenze di un'attività puoi creare **gruppi AND/OR annidati** (per esempio "A e (B o C)") e **regole condizionali** ("Se un'altra attività è in un certo stato"): usa **Trasforma in gruppi** o **Aggiungi regola** nell'editor. Il Planner esclude le attività bloccate da un gruppo non soddisfatto.
- Nella lista Attività puoi filtrare per i valori dei campi personalizzati, anche insieme, e ritrovare i filtri nelle viste salvate.
- Android: Google Calendar si aggiorna anche ad app chiusa, ogni mezz'ora circa, e le modifiche agli eventi Google rimaste da inviare partono appena torna la rete. Solo con rete e batteria non in riserva.
- Google Calendar: colleghi l'account da Impostazioni > Google Calendar e scegli calendario per calendario cosa mostrare, cosa conta nel Planner, cosa l'app può modificare e quanti dettagli far vedere.
- Gli eventi di Google compaiono nel calendario, in Oggi, nel Planner e nella Settimana, anche offline. Quelli dei calendari modificabili si cambiano o si eliminano dall'app; con invitati l'app chiede prima.
- Nuovo evento: puoi crearlo direttamente in uno dei tuoi calendari Google.
- Se una modifica non arriva su Google perché l'evento è cambiato lì nel frattempo, la tua versione resta da parte e la puoi riapplicare.
- Dalla scheda Google Calendar puoi importare una singola occorrenza e mantenerla aggiornata; le modifiche concorrenti mostrano un conflitto risolvibile senza perdere l'evento interno.
- Le serie di Google Calendar supportano anche il numero di occorrenze e alcune regole mensili avanzate. Dalla scheda puoi salvare l'occorrenza visibile come evento indipendente in MyRoutines.
- Per le dipendenze obbligatorie puoi scegliere se devono essere completate tutte (AND) o se ne basta una (OR); il Planner, gli avvisi di completamento e le occorrenze generate dalle serie seguono la scelta.
- Puoi copiare su Google anche le routine programmate, usando ora preferita e durata stimata, con un'opzione separata nelle impostazioni.
- Manuale d'uso in `docs/manuale.md`: installazione, sezioni dell'app nell'ordine del menu, differenze tra Android e Windows, scorciatoie, backup e funzioni non ancora disponibili.
- Campi personalizzati su attività e progetti: testo, numero, sì o no, data, data e ora, scelta, voto, durata, percentuale, calcolato con formula e collegamento ad attività, progetti, obiettivi o routine.
- Modelli di attività e di progetto: Salva come modello dall'editor e Da modello in Attività e Progetti, con checklist, sotto-attività, ripetizione, promemoria, tappe, documenti e date spostate dal giorno in cui li usi.
- Progetti dentro altri progetti, tag sui progetti e Storico del progetto con cambi, tappe e attività completate.
- Impostazioni > Modelli e campi per creare, ordinare ed eliminare campi e modelli.
- Puoi creare da zero modelli minimi di attività e progetto, senza dover partire da un elemento esistente.
- Routine ogni tot settimane o ogni tot giorni a partire da una data, con i giorni di eccezione in cui non sono in programma.
- Passi consigliati: si possono saltare e non bloccano la routine, ma l'app li mette in evidenza.
- Per ogni routine scegli quando conta come fatta: passi obbligatori, tempo minimo, tutte e due o quando la termini.
- Durante una routine cambi variante, sposti e togli i passi; Salva nel modello porta le modifiche nelle prossime volte. Se il modello cambia mentre è in corso, l'app ti chiede se aggiornare i passi ancora da fare.
- Serie con giorni saltati tollerati e obiettivo di volte a settimana; durata abituale dalla storia; Storico della routine con completamento, durata media, interruzioni e varianti usate.
- Duplica una routine come copia indipendente.
- La copia su Google Calendar delle routine programmate segue anche le ripetizioni ogni tot settimane o giorni e le eccezioni.
- In Impostazioni > Promemoria e notifiche puoi ricevere il riepilogo giornaliero delle attività in ritardo oppure una notifica separata per ogni attività, con apertura diretta e azione Completa su Android.
- Il Planner dà più punti alle attività che aiutano un obiettivo a rischio o fuori strada, e nel Perché dice quale.
- Obiettivi di tipo Giorni di fila, Risultato misurato (anche in percentuale, che può salire o scendere) e Insieme di obiettivi, con sotto-obiettivi da raggiungere tutti o almeno in parte.
- Gli obiettivi si possono collegare anche a un tag.
- Google Calendar: da un evento che si ripete, con Tutta la serie ora cambi anche l'ora di inizio e di fine di tutte le volte, ognuna nel suo giorno.
- L'Inbox conserva l'origine delle catture (Quick Capture, condivisione Android, widget, riquadri Quick Settings e scorciatoie) durante la sincronizzazione.
- Progetti: aprendo un progetto vedi la panoramica: se è in linea, a rischio o in ritardo e perché, quante attività sono aperte, fatte, in ritardo o ferme, il tempo registrato, la stima rimasta, le prossime scadenze e da quale attività partire. Le attività chiuse stanno in fondo, sotto Chiuse.
- Progetti a sezioni: Panoramica, Attività, Tappe, Calendario, Registro, Documenti e Analisi.
- Tappe del progetto con data, avanzamento dalle attività collegate e segno di tappa raggiunta; ogni attività può entrare in una tappa dal suo editor.
- Attività del progetto raggruppate per tappa o stato, e un tasto per aprire Bacheca e Timeline già filtrate sul progetto.
- Calendario del mese del progetto, registro del tempo e analisi delle ultime 8 settimane.
- Documenti del progetto: link a pagine e a file o cartelle di Google Drive, routine collegate e obiettivi che contano il progetto.
- In Account e sincronizzazione si possono rimuovere dalla lista i dispositivi non più usati. Il logout prova a ripulire la voce corrente; la rimozione non disconnette dispositivi né cancella dati.
- Attività: nuovo menu Raggruppa per (Data, Priorità, Progetto, Durata, Stato) e vista a Bacheca con le colonne affiancate. In bacheca, raggruppando per priorità, progetto o stato, Sposta in cambia il campo con un tocco e si può annullare.
- Nella lista Attività puoi raggruppare per un campo personalizzato e vedere le attività senza valore in una corsia dedicata.
- In Impostazioni > Google Calendar puoi regolare la copia degli eventi per categoria e progetto: la regola del progetto prevale su quella di categoria, mentre senza regole specifiche resta il comportamento attuale. La scelta si sincronizza tra dispositivi.
- Google Calendar: da un evento che si ripete, con Tutta la serie ora cambi anche come si ripete (giorni della settimana, ogni quanto, fino a quando).
- Attività che si ripetono ogni mese anche per giorno della settimana: "il secondo giovedì" o "l'ultimo venerdì".
- Riepilogo giornaliero delle attività in ritardo, all'ora che scegli in Impostazioni > Promemoria e notifiche. Arriva solo se qualcosa è in ritardo.
- Il Planner propone un giorno nella settimana per le attività in ritardo che oggi non ci stanno, e le sposta con un tocco.
- Nella scheda di un obiettivo, Altre azioni > Personalizza la scheda sceglie quali sezioni vedere e in che ordine, con i modelli Completa ed Essenziale. Vale per tutti gli obiettivi e su tutti i dispositivi.
- Per un evento Google che si ripete puoi cambiare titolo, luogo e note di tutta la serie, non solo di quella volta.
- Sincronizzazione tra telefono e PC con l'account Google, in Impostazioni > Account e sincronizzazione: le modifiche partono da sole, offline restano in coda, al primo accesso i dati si uniscono a quelli del cloud.
- Quando lo stesso elemento cambia su due dispositivi vince la modifica più recente; l'altra resta in "Versioni messe da parte" e si può ripristinare.
- Elenco dei dispositivi collegati, con l'ultima sincronizzazione di ciascuno.
- Le impostazioni segnate "uguale su tutti i dispositivi" (Home, attività in ritardo, suggerimenti delle statistiche) ora lo sono davvero.
- Un evento di Google Calendar si può spostare in un altro dei tuoi calendari modificabili, dalla sua scheda.
- Google Calendar: da un'occorrenza, con Tutta la serie puoi spostare la data dell'intera serie; regole settimanali e scadenza si spostano insieme.
- In Statistiche, Personalizza sceglie quali sezioni vedere e in che ordine, con i modelli Completa ed Essenziale. Vale su tutti i dispositivi.
- Android: la sincronizzazione parte anche ad app chiusa, ogni mezz'ora circa e appena torna la rete se ci sono modifiche in coda (per esempio fatte dai widget). Solo con rete e batteria non in riserva.
- Facoltativo: le modifiche inviate a Firestore possono avvisare subito gli altri dispositivi attivi tramite Firebase Realtime Database; i dati e i conflitti restano su Firestore.
- Attività: nuova disposizione Timeline, con le attività come barre dal giorno pianificato alla scadenza, giorni da scorrere e conteggio di quelle fuori dal periodo.
- Attività: viste salvate. Vista, filtri, raggruppamento e disposizione si salvano con un nome, tornano con un tocco e passano agli altri dispositivi.
- Gli eventi di Google Calendar si spostano trascinandoli, nel Calendario e nel Planner, se il calendario è modificabile dall'app e non ci sono invitati.
- In Timeline, con raggruppamento per priorità, progetto o stato, tieni premuta una barra e trascinala su un'altra corsia visibile per spostare l'attività; puoi annullare lo spostamento.
- Attività: nella Bacheca tieni premuta una scheda e trascinala su un'altra colonna per cambiarne priorità, progetto o stato; ai bordi la bacheca scorre da sola. Nella Timeline trascini una barra di lato per spostare insieme giorno pianificato e scadenza. Entrambi hanno Annulla.
- Nell'editor della routine puoi aggiungere un **Trigger**: la routine è dovuta anche quando una condizione è vera (tipo di giornata, energia, orario o completamento di un'altra routine), combinando le condizioni con Tutte (AND) o Almeno una (OR). La routine compare nel Planner quando la condizione è vera; nel Calendario e nei promemori contano orario e completamento. Il modello non cambia.
- Nel Planner il blocco **Routine del giorno** mostra le routine in programma e consiglia la variante più adatta (Breve, Standard o Completa) in base a sovraccarico, tempo libero, profilo della giornata ed energia, spiegandone il motivo e usando la durata abituale quando disponibile.
- Puoi cambiare la variante per la sola giornata nel Planner per liberare tempo nella timeline e avviare o riprendere la routine direttamente da lì, senza modificare il modello.
- Attività: nuove viste Pronte, In attesa e Bloccate sotto il campo in alto, combinabili con i filtri per progetto e tag. Pronte mostra solo quello che puoi fare adesso.
- Nella scheda dell'obiettivo c'è la nuova sezione **Note**: mostra le note dell'obiettivo sotto Progressi, come gli altri blocchi puoi spostarla o nasconderla da Personalizza la scheda.
- **Personalizza la scheda** ora vale per il singolo obiettivo: puoi avere layout diversi per obiettivo. Con **Applica a tutti gli obiettivi** la modifica diventa la base per tutti; **Ripristina predefinita** riporta l'obiettivo alla base.

### Modificato
- I modelli di attività creati da zero possono contenere valori per i campi personalizzati esistenti, compresi quelli a scelta e i collegamenti. I campi calcolati si aggiornano in base ai valori dell'attività creata.
- I modelli di progetto creati da zero possono includere valori per i campi personalizzati esistenti, compresi quelli a scelta e i collegamenti. I campi calcolati si aggiornano in base ai valori del nuovo progetto.
- Ora puoi definire titolo, dettagli, date relative, checklist e sotto-attività mentre crei da zero un modello di attività.
- I modelli di progetto si possono creare da zero con obiettivo, note, priorità, scadenza relativa, tappe e attività iniziali. La scadenza è calcolata dalla data di inizio scelta quando si usa il modello.
- Le serie contate dal completamento possono ora creare in anticipo le prossime attività; quando ne chiudi una, quelle future non modificate si riallineano, mentre quelle che hai ritoccato restano.

### Corretto
- Condizioni "Evento in calendario": contano anche le volte di un evento che si ripete, tutti i giorni di un evento lungo e gli eventi di Google Calendar. Prima contava solo il primo giorno della serie e solo gli eventi dell'app. I blocchi messi dal Planner non contano.
- Condizioni "Luogo" su ripetizioni e dipendenze: dopo mezzanotte valgono i luoghi del nuovo giorno, non più quelli di ieri.
- Su Android, se dopo la scelta dell'account Google chiude la richiesta per un errore, l'app ora lo dice invece di fermarsi senza messaggi.
- Collegare Google Calendar o accedere con Google ora spiega cosa non va: permesso del calendario non spuntato, installazione non riconosciuta da Google (APK di prova), Google Calendar API non attiva o rete assente, invece di un codice incomprensibile.
- Se l'accesso al calendario manca o è scaduto, Impostazioni > Google Calendar chiede di ricollegarlo invece di riprovare in continuazione.
- Timer su più dispositivi: se telefono e PC chiudono la stessa sessione, o un Pomodoro arriva al traguardo su tutti e due, il tempo finisce nel registro una volta sola e parte una sola pausa. Un comando arrivato tardi non riapre una sessione già chiusa.
- Se avvii due timer su due dispositivi senza connessione, quando si ritrovano compare l'avviso C'è un altro timer acceso: fermalo all'ultima azione, adesso, oppure scartalo.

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




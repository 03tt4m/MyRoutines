# Schermate di MyRoutines per Google Stitch

Elenco delle schermate, dei dialog e dei fogli di MyRoutines così come sono nel codice su `main` (comprese le funzioni fino alla PR 224, la revoca dei dispositivi). Serve a ridisegnare la grafica con Google Stitch: ogni blocco descrive una schermata con scopo, contenuti ed elementi, senza nomi di classi del codice, così da poter essere incollato come prompt.

MyRoutines è un'app personale di produttività in italiano (attività, calendario, routine, timer, progetti, obiettivi, statistiche) per telefono Android 15+ e per computer Windows 10+. Il codice è lo stesso su entrambe le piattaforme: cambiano disposizione e modo di interagire, non le funzioni.

## Come usare questo documento

1. Incolla in Stitch la sezione "Design system" e quella "Navigazione" come contesto comune, una volta sola per progetto.
2. Poi incolla il blocco di una schermata alla volta. Ogni blocco ha le stesse voci: dove si trova, scopo, contenuto, azioni, dialog collegati, stati (vuoto, caricamento, errore), differenze tra Android e Windows.
3. Quando un blocco dice "da verificare", il codice non permette di essere sicuri del dettaglio.
4. I testi tra virgolette sono le etichette reali dell'app, tutte in italiano con le maiuscole all'italiana ("Nuova attività", non "Nuova Attività").

## Design system

Fonti: il tema nel codice (modulo del design system) e le regole di stile di [linee-guida-stile.md](linee-guida-stile.md). Dove i due divergono vale il codice, riportato qui sotto.

### Idea di fondo

Grafica sobria e densa, pochi colori. Sfondi neutri, un solo colore principale scelto dall'utente, nessuna ombra: le schede si staccano dalla pagina con un tono di grigio. I colori che hanno un significato (fatto, in ritardo, in programma, scadenza) non seguono mai il colore principale. Il rosso di errore è riservato agli errori veri. Niente emoji, niente illustrazioni: icone Material arrotondate e frasi semplici.

Esistono due stili, scelti dalla piattaforma e non dall'utente:

- Windows, detto "Cruscotto": pagina quasi nera, schede un tono più chiare, titoli in un carattere geometrico, layout largo a più colonne.
- Android: grigi neutri puri, sobrio, pensato per aprire l'app di corsa dal telefono.

Ogni stile ha il tema scuro e quello chiaro. Il tema si sceglie in Impostazioni: segue il sistema, sempre chiaro, sempre scuro oppure scuro a orari programmati. Con "AMOLED" attivo in tema scuro solo lo sfondo della pagina diventa nero puro, le schede restano grigie.

### Colori neutri

| Ruolo | Windows scuro | Windows chiaro | Android scuro | Android chiaro |
|---|---|---|---|---|
| Sfondo della pagina | #0E1116 | #F3F5F8 | #1C1C1C | #EDEDED |
| Schede (primo livello) | #171B22 | #FFFFFF | #222222 | #F5F5F5 |
| Pannelli secondari, barre, fogli | #1C222B | #F8F9FB | #262626 | #F1F1F1 |
| Voce selezionata, hover | #222832 | #EDEFF3 | #2C2C2C | #EAEAEA |
| Campi, barre di avanzamento vuote | #252C36 | #E6E9EE | #2E2E2E | #E0E0E0 |
| Divisori | #2A313C | #D5D9DF | #464646 | #C8C8C8 |
| Bordi dei campi | #707B88 | #7A828E | #8C8C8C | #7A7A7A |
| Testo principale | #E8EAED | #121417 | #E6E6E6 | #1C1C1C |
| Testo secondario (etichette, note, date) | #9AA3AE | #4A5260 | #C4C4C4 | #4A4A4A |

Errore (uguale su entrambe): scuro #FFB4AB con contenitore #93000A; chiaro #BA1A1A con contenitore #FFDAD6.

### Colore principale

Uno solo, scelto dall'utente in Impostazioni > Aspetto. Va su pulsante principale, voce attiva del menu, interruttori, link, linee e barre di avanzamento neutre. Non va su titoli né su cifre.

- Colori disponibili: Menta #7BE0B0 (predefinito su Windows, non disponibile su Android), Blu #3F5BA9 (predefinito su Android), Verde #2F7A4F, Rosso #B03A47, Marrone #7A5A3A, Ambra #B4762B, Petrolio #2C6E8F, Ardesia #4A5D75.
- Il colore si adatta allo sfondo: in tema scuro uno scuro viene schiarito (mescolato al 38% con il bianco) per restare leggibile; in tema chiaro su Windows un colore chiaro come il menta viene scurito; il contenitore del colore (sfondo di chip e voce selezionata) è il colore mescolato con lo sfondo.
- Su Android è disponibile anche il colore di sistema (Material You), spento di partenza: se acceso si tiene solo l'accento e si rimettono i grigi dell'app.

### Colori con un significato

Non seguono il colore principale. Lo stesso significato ha sempre lo stesso colore in tutte le schermate.

| Significato | Windows scuro | Windows chiaro | Android scuro | Android chiaro |
|---|---|---|---|---|
| Positivo: fatto, in linea con il piano | #7BE0B0 | #127A55 | #5CBF8E | #167548 |
| Negativo: in ritardo, sotto il piano | #FFAA6B (arancio) | #B4441B | #F07A70 (corallo) | #C42B2B |
| Neutro: in programma, informativo | #9AB0CC | #4F6B8F | #9AB0CC | #4F6B8F |
| Avviso: scadenza vicina | #FFD36B | #9A6A00 | #F0B54A | #8F5A00 |

Su Windows il "negativo" è arancio per non confonderlo con il rosso degli errori sul fondo quasi nero; su Android è un rosso corallo.

### Colori delle etichette e dei grafici

Categorie, tag, progetti, luoghi e le serie dei grafici usano la stessa tavolozza di 12 colori, uguale su entrambe le piattaforme, così un'etichetta ha lo stesso colore in elenco e nei grafici: #3B82F6 blu, #10B981 smeraldo, #F59E0B ambra, #EF4444 corallo, #A16207 bronzo, #EC4899 rosa, #06B6D4 ciano, #84CC16 lime, #F97316 arancio, #0369A1 blu profondo, #14B8A6 turchese, #64748B ardesia.

### Tipografia

- Windows: titoli, titoli di pagina e numeri grandi in Space Grotesk, grassetto, spaziatura leggermente stretta; tutto il resto nel carattere di sistema, con le etichette di sezione in semigrassetto.
- Android: solo il carattere di sistema (Roboto) con la scala di Material 3, nessun carattere speciale per i titoli.
- Su entrambe le piattaforme le cifre sono a larghezza fissa (tabellari): orari, contatori e durate non fanno ballare il testo accanto.
- Gerarchia: titolo di pagina (Windows titolo grande, Android titolo medio), numero in evidenza molto grande, cifre delle schede, testo normale, note e date più piccole in colore secondario, etichette di sezione piccole in colore secondario.
- L'utente può ingrandire il testo: Normale, Grande (115%), Molto grande (130%).

### Forme, spazi e densità

- Angoli arrotondati: 6 dp per chip e piccoli elementi, 10 dp per campi e pulsanti, 14 dp per schede, 18 dp (Windows) o 20 dp (Android) per riquadri grandi e fogli, 28 dp per i dialog.
- Nessuna ombra: la separazione è data dal tono della superficie.
- Margini laterali della pagina: 28 dp su Windows, 16 dp su Android; margine in alto 24 dp. Spazio tra schede: 12 dp su Windows, 8 dp su Android; tra sezioni 24 dp su Windows, 20 dp su Android; dentro una scheda 16 dp; tra righe fitte 6 dp.
- Densità scelta dall'utente: Compatta (spazi all'80%), Standard, Comoda (spazi al 125%). Cambia solo lo spazio tra e dentro gli elementi, non i margini della pagina.
- Disposizioni larghe: da 1000 dp di larghezza una pagina passa a due pannelli (elenco a sinistra, fino a 580 dp, e dettaglio a destra; oppure modulo su due colonne con i campi fissi a sinistra, fino a 720 dp, e quelli occasionali a destra, fino a 460 dp). Sotto i 1000 dp tutto torna a una colonna, larga al massimo 720 dp. Su telefono è sempre una colonna.

### Componenti ricorrenti

- Intestazione di pagina: titolo a sinistra, azioni e indicatore di sincronizzazione discreto a destra. Su Windows non c'è il pulsante indietro: ci si sposta dal menu. Su Android compare la freccia indietro quando serve.
- Scheda: superficie di primo livello con angoli da 14 dp, senza ombra, con titolo, contenuto e azioni; è il mattone di quasi ogni pagina.
- Etichetta di sezione: piccola, in colore secondario, sopra un gruppo di righe.
- Riga di elenco: icona o casella a sinistra, titolo e riga secondaria con data, tag, luogo, stima; azioni o menu a tre puntini a destra. Le voci selezionate prendono il colore di selezione.
- Pulsanti: un solo pulsante pieno per pagina (l'azione principale), gli altri contornati o solo testo, in minuscolo all'italiana ("Nuova attività").
- Chip filtro: per le scelte rapide, segmentati quando le opzioni si escludono.
- Interruttori per le preferenze sì/no; caselle di spunta Material; menu a tendina in riga con etichetta a sinistra e valore a destra.
- Barre di avanzamento sottili (4 dp): vuoto grigio, pieno nel colore del significato.
- Stato vuoto: una sola frase in colore secondario che dice cosa manca e a cosa serve la sezione, centrata in alto, senza illustrazione né icona. Il pulsante per creare resta dove sta sempre.
- Scorrimento laterale di una riga (touch): azioni dietro la riga, ogni gesto ha anche un controllo visibile.
- Selezione multipla: nelle liste si attiva con "Seleziona" o con pressione lunga su Android; compare una barra con il numero di elementi e le azioni di gruppo.
- Dialog di conferma: finestre con angoli da 28 dp, titolo, testo che dice cosa si perde, pulsanti "Annulla" e conferma.
- Selettori di data e di ora: dialog standard Material, ora in formato 24 ore digitata.
- Messaggi brevi (snackbar) in basso al centro: conferma dopo un'azione; quando l'azione si può annullare offre il pulsante "Annulla" e resta visibile più a lungo. Gli errori usano frasi in italiano semplice che dicono perché, mai messaggi tecnici.
- Movimento ridotto: se attivo, le righe non si animano ma saltano al loro posto.

## Navigazione

### Voci dell'app

Le sezioni hanno gli stessi nomi e lo stesso ordine su telefono e computer. Sono divise in tre gruppi:

- Principale: Oggi, Inbox.
- Pianificazione: Planner, Settimana, Revisione, Attività, Progetti, Obiettivi, Calendario, Timer, Routine, Statistiche, Checklist, Luoghi.
- Strumenti: Notifiche, Impostazioni.

La descrizione di barra laterale, barra in basso, menu, ricerca e annotazione rapida è nella parte "Navigazione e componenti di sistema" più sotto.

## Navigazione e componenti di sistema

### Barra laterale (Windows)
- **Dove si trova**: sempre a sinistra della finestra Windows, in tutte le sezioni. Sparisce solo in modalità Focus.
- **Scopo**: navigare tra le sezioni, annotare al volo, cercare e sincronizzare con un tocco.
- **Contenuto** (dall'alto in basso):
  - Larghezza 232 dp; sotto i 1200 dp di larghezza finestra diventa compatta, 72 dp, con sola icona (il passaggio è animato, circa un quarto di secondo). La barra scorre in verticale se non sta tutta.
  - Solo nella versione larga: titolo "MyRoutines" in grande, a sinistra.
  - Pulsante pieno "Annota" con icona più (compatta: solo bottone tondo pieno con il più). È l'azione principale, sempre in cima.
  - Pulsante con bordo "Cerca" con icona lente e, a destra, la scritta "Ctrl+K" (compatta: solo icona lente).
  - Voci di navigazione a righe alte 40 dp, spigoli vivi, icona 20 dp più etichetta; la voce attiva ha sfondo evidenziato (colore secondario) e icona nel colore principale. Tre gruppi con intestazione piccola (nella versione compatta le intestazioni diventano solo un po' di spazio):
    - "Principale": Oggi (icona casa), Inbox (busta).
    - "Pianificazione": Planner (stella), Settimana (matita), Revisione (spunta), Attività (cerchio con spunta), Progetti (elenco), Obiettivi (icona obiettivo), Calendario (calendario), Timer (play), Routine (frecce circolari), Statistiche (icona grafico), Checklist (elenco), Luoghi (casa).
    - "Strumenti": Notifiche (campanella), Impostazioni (ingranaggio).
  - In fondo, sotto l'ultima voce: pulsante "Sincronizza" (sincronizzazione rapida, vedi sotto).
- **Azioni**:
  - Clic su una voce: apre la sezione. Clic su Annota: apre la finestra "Annota al volo". Clic su Cerca: apre la tavolozza.
  - Ctrl+1 … 9 aprono le prime nove voci nell'ordine della barra (Oggi, Inbox, Planner, Settimana, Revisione, Attività, Progetti, Obiettivi, Calendario). Ctrl+N annota, Ctrl+K cerca, Ctrl+/ mostra le scorciatoie, Ctrl+Z annulla l'azione offerta dall'avviso in basso.
  - Il tasto indietro del sistema o Esc riporta alla sezione visitata prima; dalla pagina iniziale scelta (Oggi o Planner) l'indietro esce dall'app.
- **Dialog e fogli collegati**: Annota al volo, Cerca e comandi, Scorciatoie da tastiera (descritti sotto).
- **Stati**:
  - Sincronizzazione rapida: pulsante con bordo, icona + testo (versione compatta: solo icona). Etichette e colori:
    - a riposo: "Sincronizza" (icona frecce circolari, colore normale);
    - in corso: "Sincronizzo…";
    - riuscita: "Tutto sincronizzato" (icona spunta in cerchio, verde menta);
    - senza rete: "Sei senza rete: riprovo quando torna." (icona avviso, giallo);
    - quota del cloud finita: "Il cloud gratuito è a riposo per oggi. I dati restano qui." (avviso giallo);
    - sessione scaduta: "La sessione è scaduta: accedi di nuovo dalle impostazioni." (avviso arancione);
    - server: "Il cloud non risponde. Riprovo più tardi." (avviso arancione);
    - errore locale: "Non sono riuscito a sincronizzare. Controlla il registro." (avviso rosso chiaro).
  - Se non si è collegati ad alcun account, un tocco mostra "sessione scaduta"; se il cloud non è configurato mostra "errore locale".
  - Focus attivo: la barra scompare e la sezione occupa tutta la finestra.
- **Android e Windows**: solo Windows. Su Android la stessa navigazione è nella barra in basso (vedi sotto) e non esiste un pulsante di sincronizzazione nella barra (c'è il pulsante nelle impostazioni e il riquadro rapido).

### Barra in basso e pulsanti flottanti (Android)
- **Dove si trova**: in basso su ogni schermata, telefono.
- **Scopo**: raggiungere le quattro sezioni più usate e il Menu con le altre; annotare e cercare da qualsiasi punto.
- **Contenuto**:
  - Barra di navigazione con cinque voci, icona sopra e etichetta sotto: "Oggi" (casa), "Inbox" (busta), "Attività" (cerchio con spunta), "Timer" (play), "Menu" (tre righe).
  - Se ci si trova in una sezione che non è nella barra (per esempio Planner o Calendario), la voce "Menu" resta evidenziata.
  - In basso a destra, sopra la barra, due pulsanti flottanti impilati: sopra uno piccolo con lente ("Cerca"), sotto uno grande con più ("Annota").
  - Gli avvisi (snackbar) compaiono in basso sopra la barra.
- **Azioni**: tocco sulle voci; tocco sul più apre "Annota al volo", sulla lente apre la tavolozza; gesto o tasto indietro del telefono torna alla sezione precedente (dalla pagina iniziale scelta chiude l'app).
- **Dialog e fogli collegati**: Annota al volo, Cerca e comandi.
- **Stati**: in modalità Focus (timer Focus attivo) la barra in basso e i due pulsanti flottanti spariscono.
- **Android e Windows**: solo Android. Nessuna scorciatoia da tastiera.

### Menu (solo Android)
- **Dove si trova**: ultima voce della barra in basso.
- **Scopo**: elencare le sezioni che non stanno nella barra.
- **Contenuto**: titolo "Menu" e una lista verticale di righe a tutta larghezza su sfondo leggermente rialzato, con icona a sinistra e nome: Planner, Settimana, Revisione, Progetti, Obiettivi, Calendario, Routine, Statistiche, Notifiche, Impostazioni, Checklist, Luoghi (stesse icone della barra laterale Windows). Oggi, Inbox, Attività e Timer non sono ripetuti perché già in barra.
- **Azioni**: tocco apre la sezione; la voce Menu resta evidenziata nella barra anche dentro quelle sezioni.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: nessuno.
- **Android e Windows**: solo Android; su Windows le stesse voci sono nella barra laterale.

### Avvisi in basso (snackbar), banner di sessione e modalità Focus (comuni)
- **Dove si trova**: striscia in basso in ogni sezione (Android: sopra la barra; Windows: centrata in basso con margine di 24 dp).
- **Scopo**: dare un riscontro breve dopo un'azione e, quando possibile, annullarla.
- **Contenuto**: testo breve (esempi: "Salvato nell'Inbox", "Ripristinato", "Cestino svuotato", "Versione ripristinata"); se l'azione è annullabile c'è il pulsante testuale "Annulla" e l'avviso resta più a lungo.
- **Azioni**: tocco su "Annulla" annulla l'ultima azione. Windows: Ctrl+Z fa lo stesso.
- **Dialog e fogli collegati**: nessuno.
- **Stati**:
  - Errori di salvataggio con frasi tipo "Non salvato: manca il titolo o il nome.", "Non salvato: è cambiato nel frattempo. Riapri e riprova.", "Non sono riuscito a salvare. Riprova.".
  - Banner di sessione scaduta: quando la sessione Google è scaduta all'apertura compare in alto la riga in rosso "La sessione Google è scaduta. Accedi di nuovo per sincronizzare." (aspetto molto spoglio, solo testo rosso: da verificare la posizione esatta).
  - Modalità Focus: mentre gira un Focus dal Timer, navigazione e pulsanti di annotazione e ricerca spariscono.
- **Android e Windows**: identico nel contenuto; cambia la posizione dell'avviso.

### Cerca e comandi (tavolozza)
- **Dove si trova**: Android, pulsante flottante con la lente; Windows, pulsante "Cerca" nella barra laterale, Ctrl+K nell'app o scorciatoia globale (di serie Ctrl+Alt+K) da qualunque programma. Si apre sopra la sezione corrente.
- **Scopo**: cercare in tutti i dati e lanciare comandi o saltare a una sezione da un'unica casella.
- **Contenuto** (finestra centrata, larga al massimo 640 dp, alta al massimo 560 dp, angoli molto arrotondati, sfondo rialzato):
  - Casella di testo con icona lente a sinistra e placeholder "Cerca o scrivi un comando"; a destra una X "Cancella" quando c'è testo. Parte già con il cursore dentro.
  - Fila di chip che scorre di lato, visibile solo quando si sono scritte almeno due lettere: "Tutto" (selezionato se nessun tipo scelto), poi un chip per tipo, selezionabili anche insieme: "Attività", "Progetto", "Routine", "Evento", "Obiettivo", "Registro", "Inbox"; infine "Anche archivio".
  - Elenco risultati che scorre. Prima i comandi che corrispondono: "Annota al volo" (icona più) e una riga per ogni sezione (stessa icona della barra: Oggi, Inbox, Planner, Settimana, Revisione, Attività, Progetti, Obiettivi, Calendario, Timer, Routine, Statistiche, Notifiche, Impostazioni, Checklist, Luoghi); a destra di ogni comando l'etichetta piccola "Comando". Poi i risultati dai dati: icona del tipo (cerchio con spunta per attività, elenco per progetto, frecce circolari per routine, calendario per evento, stella per obiettivo, play per registro, busta per inbox), titolo su una riga, riga di dettaglio fatta di "Scade il gg/mm/aaaa" (per le attività) o data, luogo, "Chiusa" o "In archivio", e a destra l'etichetta del tipo.
  - La riga selezionata ha lo sfondo evidenziato; di partenza è la prima.
  - Solo Windows: riga di aiuto in fondo "Frecce per scegliere, Invio per aprire, Esc per chiudere".
- **Azioni**:
  - Scrivere filtra i comandi (ogni parola deve comparire nel titolo o nelle parole chiave, in qualsiasi ordine, per esempio "nuova attività" trova "Annota al volo") e cerca nei dati da due lettere in su.
  - Tocco/clic su una riga: chiude la tavolozza ed esegue il comando o apre il risultato (le attività si aprono nel loro dettaglio nella sezione Attività; gli altri tipi aprono la rispettiva sezione nella vista abituale).
  - Windows: frecce su/giù spostano la selezione, Invio apre, Esc chiude. Android: tasto Cerca della tastiera apre la riga selezionata.
- **Dialog e fogli collegati**: il comando "Annota al volo" apre la finestra di annotazione.
- **Stati**:
  - Casella vuota: solo l'elenco dei comandi.
  - Una sola lettera: "Scrivi almeno due lettere per cercare nei tuoi dati."
  - Nessun risultato: "Non trovo niente per «testo»." seguito, se l'archivio non è incluso, da "Prova a includere l'archivio."
  - Caricamento: nessun indicatore dedicato (i risultati compaiono quando arrivano).
- **Android e Windows**: stessa finestra centrata; su Android è un dialog a tutta larghezza con margini, senza riga di aiuto sulla tastiera; su Windows ha la riga di aiuto e la navigazione da tastiera.

### Scorciatoie da tastiera (dialog)
- **Dove si trova**: solo Windows, con Ctrl+/ da qualsiasi sezione. Non c'è un pulsante che lo apra.
- **Scopo**: ricordare le scorciatoie dell'app.
- **Contenuto**: finestra con titolo "Scorciatoie da tastiera" e un elenco a due colonne (combinazione a sinistra in grassetto, azione a destra):
  - Ctrl+N: "Annota al volo"
  - Ctrl+K: "Cerca e comandi"
  - Ctrl+1 … 9: "Vai alla sezione"
  - Ctrl+Z: "Annulla l'ultima azione"
  - Ctrl+/: "Questo elenco"
  - Ctrl+A: "Seleziona tutte le attività"
  - Canc: "Elimina le attività selezionate"
  - Esc: "Chiudi la selezione o torna indietro"
  - Alt+frecce: "Sposta l'evento selezionato nel calendario"
  - Pulsante "Chiudi" in basso a destra.
- **Azioni**: Chiudi, clic fuori o Esc.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: nessuno particolare.
- **Android e Windows**: solo Windows.

### Annota al volo (finestra)
- **Dove si trova**: Android, pulsante flottante "+"; Windows, pulsante "Annota" nella barra laterale, Ctrl+N, comando nella tavolozza, voce del tray, scorciatoia globale (di serie Ctrl+Alt+Spazio, apre la mini finestra).
- **Scopo**: salvare un appunto nell'Inbox senza lasciare la sezione in cui ci si trova.
- **Contenuto**: dialog con titolo "Annota al volo"; campo di testo su una riga con placeholder "Annota qualcosa…" (iniziale maiuscola automatica, cursore già dentro); sotto il suggerimento "Finisce nell'Inbox. Lo sistemi quando hai tempo."; pulsanti "Annulla" e "Salva" (disattivato finché il testo è vuoto).
- **Azioni**: Invio salva, Esc chiude (Windows).
- **Dialog e fogli collegati**: nessuno.
- **Stati**: dopo il salvataggio avviso "Salvato nell'Inbox" con "Annulla".
- **Android e Windows**: identico come contenuto; su Windows può comparire nella mini finestra (vedi sotto) senza pulsanti.

## Oggi, Inbox, Checklist e Luoghi

### Oggi
- **Dove si trova**: primo voce del gruppo "Principale"; prima voce della barra in basso su Android; Ctrl+1 su Windows. È la pagina iniziale se non si cambia (Impostazioni, Home, "Pagina iniziale": Oggi o Planner). Si raggiunge anche dai pulsanti "Oggi" del tray e dalla scorciatoia globale Ctrl+Alt+D su Windows.
- **Scopo**: la giornata in una pagina: cosa è in ritardo, cosa scade o è previsto oggi, più eventi, routine, obiettivi e quante voci aspettano nell'Inbox.
- **Contenuto**: in alto il titolo "Oggi". Poi i blocchi, nell'ordine scelto dall'utente (Impostazioni, Home, "Sezioni di Oggi": "Scegli cosa vedere e in che ordine.", per ognuno frecce su e giù e interruttore). L'ordine di partenza è:
  1. Blocco Inbox da smistare: un solo pulsante di testo "Nell'Inbox: N da sistemare" (con N = voci da sistemare). Compare solo se N è maggiore di zero.
  2. Blocco Eventi: titolo piccolo "In calendario oggi", poi una riga per ogni evento o blocco di oggi (prima quelli di tutto il giorno, poi per orario, compresi gli eventi di Google Calendar). Ogni riga ha a sinistra l'orario "inizio–fine" oppure "Tutto il giorno", poi un puntino colorato, il titolo (barrato se annullato) e sotto in piccolo il tipo ("Evento", "Blocco", "Google Calendar", ecc.) seguito da " · " e dal luogo se c'è; a destra una piccola icona di frecce circolari se l'evento si ripete. Se oggi non c'è nulla il blocco non compare.
  3. Blocco Routine: titolo piccolo "Routine di oggi", poi una scheda per ogni routine prevista oggi o in corso. Ogni scheda ha: titolo; riga grigia con tipo, ripetizione, ora preferita, durata e "di solito N min"; riga in colore principale con lo stato ("In corso: X di Y passi", "Fatta oggi", "Fatta in parte oggi", "Saltata oggi", "Interrotta oggi"); eventualmente "La routine di origine è cambiata"; pulsanti: "Avvia" (con icona play) e a fianco "Variante" con freccia in giù che apre un menu con le varianti e i minuti, e "Salta oggi" se è prevista oggi e non ancora fatta; se è già in corso c'è solo "Riprendi". Se non ci sono routine oggi il blocco non compare.
  4. Blocco Obiettivi: titolo piccolo "Obiettivi da seguire", poi una scheda per obiettivo che richiede attenzione o è giornaliero. Ogni scheda: puntino colorato, titolo, a destra un'etichetta di stato (colore secondo il rischio); sotto "valore di traguardo · periodo · finestra di tempo" (per esempio avanzamento su obiettivo); in fondo una barra a livelli con avanzamento. Se non ce ne sono il blocco non compare.
  5. Blocco Attività: prima, se la gestione dei ritardi è "Proponi di spostarle" e ci sono attività in ritardo, un riquadro con titolo in rosso "N in ritardo", testo piccolo "Le scadenze di partenza restano salvate nella storia dell'attività." e tre pulsanti: "Sposta a oggi" (pieno tonale), "A domani" (con bordo), "Non ora" (solo testo). Poi, se c'è lavoro, titolo piccolo "Da fare oggi" e le righe attività (in ritardo, in scadenza oggi, segnate appena possibile, ordinate per urgenza).
  - Riga attività: casella da spuntare a sinistra; titolo (massimo due righe, barrato e grigio se completata); sotto, in piccolo, la riga dei dettagli: "Scade …" (in rosso se in ritardo, in arancione se oggi) oppure "Per …", avanzamento "X di Y", dipendenze ("Bloccata: N da finire prima", "Bloccata: basta finirne una fra N", "Prima ne consiglia N"), "Si ripete", luogo, energia, tag con "#nome" nel loro colore; a destra la priorità come testo ("Alta" in arancione, "Media" in grigio, niente per bassa o nessuna).
- **Azioni**: tocco sulla casella completa l'attività (altro tocco la riapre); tocco sulla riga apre l'attività nella sezione Attività; tocco sul pulsante Inbox porta alla sezione Inbox; tocco su una riga evento apre il Calendario; tocco su una scheda routine apre la sezione Routine; "Avvia" o "Riprendi" aprono la sessione della routine; tocco su una scheda obiettivo apre la sezione Obiettivi. Non ci sono scorrimenti laterali né trascinamento in questa pagina. I pulsanti del riquadro dei ritardi spostano tutte le scadenze in ritardo insieme (messaggio "Scadenze spostate") oppure nascondono il riquadro finché l'app resta aperta. La pagina scorre in verticale. Il timer non ha un blocco in Oggi: si usa dalla sezione Timer.
- **Dialog e fogli collegati**: compaiono quando si completa un'attività:
  - "Non è ancora il momento" (se mancano prerequisiti obbligatori) oppure "Prima ne consigliava altre" (se mancano prerequisiti solo consigliati): testo "Restano da finire: … Vuoi segnarla come completata lo stesso?", campo "Perché (facoltativo)" (massimo 200 caratteri), pulsanti "Completa lo stesso" e "Annulla".
  - "Completamento del padre": testo «titolo» ha sottoattività aperte. Completo anche quelle?; pulsanti "Completa anche le sottoattività" (conferma), "Lascia aperte le sottoattività" e "Annulla".
  - Dialog del motivo di un cambio di stato (titolo "Cambio di stato" con il nome dello stato, campo di motivo facoltativo, "Salva" e "Salta"): da Oggi non è raggiungibile perché da qui si può solo completare o riaprire. Da verificare nel testo esatto delle risorse se serve.
- **Stati**: vuoto, con testo "Niente in ritardo e niente in scadenza oggi. Le attività con scadenza oggi o segnate come urgenti compaiono qui." (nel blocco Attività, sotto l'eventuale riquadro dei ritardi). Mentre carica non mostra nulla sotto il titolo. I blocchi eventi, routine e obiettivi, se vuoti, non mostrano nulla. Errori di salvataggio: striscia in basso con "Non sono riuscito a salvare. Riprova." oppure le altre frasi di errore.
- **Android e Windows**:
  - Android: una sola colonna a pagina intera, con margini laterali, titolo piccolo ("titleLarge"). In basso c'è spazio libero sotto l'ultima riga per i due pulsanti fluttuanti.
  - Windows (e qualunque finestra larga, da circa 1000 punti in su): due colonne. A sinistra, larghezza massima circa 720: titolo grande "Oggi", blocco Inbox e blocco Attività. A destra, larghezza massima circa 460: blocchi Eventi, Routine e Obiettivi nell'ordine scelto, allineati sotto il titolo. Sotto i 1000 punti una sola colonna come su Android, con tutti i blocchi nell'ordine scelto. Titolo con carattere più grande su Windows.

### Inbox
- **Dove si trova**: gruppo "Principale", seconda voce; seconda voce della barra in basso su Android; Ctrl+2 su Windows; pulsante "Nell'Inbox: N da sistemare" in Oggi; dopo l'annullamento di una conversione si torna qui.
- **Scopo**: raccogliere ciò che hai annotato e trasformarlo con calma in attività, progetto, evento, routine, obiettivo oppure conservarlo come appunto.
- **Contenuto**: titolo "Inbox"; campo di inserimento a una riga con testo guida "Annota qualcosa…" e a destra un pulsante con il più ("Annota") attivo solo con testo; poi due schede affiancate a pulsanti segmentati: "Da sistemare" e "Appunti". Sotto:
  - Scheda "Da sistemare": elenco di schede, una per ogni voce aperta. Ogni scheda ha il testo della voce a sinistra (grande), a destra due icone: una freccia verso destra ("Trasforma in") e un cestino ("Elimina"). Sotto il testo, se le regole locali riconoscono qualcosa, un chip con la proposta, per esempio "Proposta: Evento domani alle 15:00" oppure "Proposta: Attività per il 15/12 nel progetto Tesi", con eventuali "priorità alta", "priorità bassa", "N min", "posto: …", categoria e tag; oppure "Proposta: tienila come Idea/Nota/Link/Riferimento". Le date si leggono "oggi", "domani", "dopodomani" o "il G/M".
  - Menu "Trasforma in" (apre dalla freccia): intestazione "Trasforma in", poi "Attività" (icona cerchio con spunta), "Progetto" (icona tre righe), "Evento" (calendario), "Routine" (frecce circolari), "Obiettivo" (stella); intestazione "Tieni come", poi "Idea" (stella), "Nota" (matita), "Link" (condividi), "Riferimento" (info).
  - Scheda "Appunti": riga di chip di filtro "Tutti", "Idea", "Nota", "Link", "Riferimento"; poi una scheda per appunto con icona del tipo a sinistra, titolo, cestino a destra, sotto fino a tre righe di testo in grigio e, se c'è un indirizzo, un pulsante di testo "Apri indirizzo" con l'indirizzo.
- **Azioni**: scrivere e premere Invio o il più aggiunge una voce. Tocco sul chip di proposta applica la proposta. "Attività" crea subito l'attività dalla voce e apre i suoi dettagli. Progetto, Evento, Routine, Obiettivo portano alla sezione corrispondente con l'editor già aperto e precompilato con il testo (e data, ora, progetto se riconosciuti): la voce risulta convertita solo quando si salva, con la striscia "Convertita" e "Annulla" (che elimina il nuovo elemento e riporta la voce nell'Inbox). "Tieni come" sposta la voce negli appunti ("Tenuta negli appunti", con "Annulla"). "Attività" mostra "Spostata nelle attività" con "Annulla". Cestino: "Voce eliminata" con "Annulla". Nell'elenco appunti tocco sulla scheda apre l'editor dell'appunto, tocco sul cestino lo elimina ("Appunto eliminato"), tocco sull'indirizzo lo apre nel browser. Non ci sono scorrimenti laterali; le righe si riposizionano con animazione.
- **Dialog e fogli collegati**: "Modifica appunto" (vedi sotto). Gli editor di progetto, evento, routine, obiettivo sono nelle rispettive sezioni (altre aree).
- **Stati**: scheda "Da sistemare" vuota: "L'Inbox raccoglie tutto quello che annoti al volo. Lo trasformi in attività quando hai tempo." Scheda "Appunti" vuota: "Nessun appunto. Dall'Inbox, Tieni come mette qui idee, note, link e riferimenti." (anche con un filtro che non trova nulla). Durante il caricamento non mostra elementi.
- **Android e Windows**: stessa struttura. Android: pagina intera, margini laterali, righe a tutta larghezza, pulsanti fluttuanti in basso a destra. Windows: contenuto allineato a sinistra con larghezza massima circa 720 punti, barra laterale a sinistra. Il menu "Trasforma in" è un menu a comparsa su entrambi.

### Modifica appunto (dialog)
- **Dove si trova**: Inbox, scheda "Appunti", tocco su un appunto.
- **Scopo**: cambiare tipo, titolo, testo e indirizzo di un appunto conservato.
- **Contenuto**: titolo del dialog uguale al tipo ("Idea", "Nota", "Link" o "Riferimento"); riga di chip di scelta del tipo (Idea, Nota, Link, Riferimento); campo "Titolo"; campo "Testo" (almeno due righe); campo "Indirizzo" (una riga); pulsanti "Salva" (disattivato se il titolo è vuoto) e "Annulla".
- **Azioni**: tocco su un chip cambia il tipo; "Salva" conferma; "Annulla" o tocco fuori chiude.
- **Stati**: titolo vuoto blocca il salvataggio.
- **Android e Windows**: identico, cambia solo la larghezza del dialog.

### Checklist (elenco)
- **Dove si trova**: Pianificazione, "Checklist" (Windows: barra laterale; Android: Menu). Non è nella barra in basso.
- **Scopo**: elenchi di voci da spuntare che vivono per conto loro: non sono attività, non hanno date e non compaiono nel Planner.
- **Contenuto**: in alto una freccia indietro (icona freccia a sinistra, "Indietro") e il titolo "Checklist". Sotto un elenco di righe, una per checklist, con icona di spunta a sinistra, il nome e a destra un cestino ("Elimina"). In fondo, una riga fissa con campo "Nome checklist" e pulsante "Aggiungi".
- **Azioni**: tocco sulla riga apre la checklist. Tocco sul cestino chiede conferma. "Aggiungi" crea una nuova checklist (campo vuoto non fa nulla; dopo l'aggiunta il campo si svuota). Freccia indietro porta a Oggi. Niente rinomina né riordino.
- **Dialog e fogli collegati**: "Eliminare la checklist?" con testo "La checklist e tutte le sue voci verranno eliminate.", pulsanti "Elimina" e "Annulla".
- **Stati**: elenco vuoto: non c'è un testo dedicato, si vedono solo il campo e il pulsante in fondo. Nessun messaggio di errore dedicato.
- **Android e Windows**: identico, cambia solo la larghezza (pagina senza il titolo di sezione standard, con propria barra in alto; margini di 16 punti).

### Checklist (dettaglio)
- **Dove si trova**: tocco su una checklist nell'elenco.
- **Scopo**: vedere e spuntare le voci di una checklist.
- **Contenuto**: freccia indietro e titolo con il nome della checklist; elenco di righe con casella a sinistra, testo della voce, cestino a destra ("Elimina"); in fondo campo "Nuova voce" e pulsante "Aggiungi".
- **Azioni**: tocco sulla casella segna fatta o riapre; "Aggiungi" inserisce una voce; cestino chiede conferma; freccia indietro torna all'elenco. Il testo della voce non si modifica.
- **Dialog e fogli collegati**: "Eliminare la voce?" con testo "La voce verrà tolta dalla checklist.", pulsanti "Elimina" e "Annulla".
- **Stati**: vuota: solo campo e pulsante. Le voci fatte non sono barrate né spostate (da verificare in uso: nel codice la riga non cambia aspetto, cambia solo la casella).
- **Android e Windows**: identico, cambia solo la larghezza.

### Luoghi e spostamenti
- **Dove si trova**: Pianificazione, "Luoghi" (Windows: barra laterale; Android: Menu).
- **Scopo**: tenere l'elenco dei propri luoghi (con indirizzo facoltativo) e i tempi di spostamento abituali fra due luoghi. I luoghi si scelgono poi nell'editor di un'attività.
- **Contenuto**: una sola pagina che scorre, dall'alto in basso:
  1. Freccia indietro (con "Indietro") e titolo "Luoghi".
  2. Una riga per luogo: nome, sotto l'indirizzo oppure "Nessun indirizzo"; a destra una matita ("Modifica") e un cestino ("Elimina").
  3. Modulo luogo: campo "Nome del luogo", campo "Indirizzo (facoltativo)", pulsante "Aggiungi luogo" (disattivato con nome vuoto). In modifica il pulsante diventa "Salva" e compare "Annulla".
  4. Titolo di sezione "Spostamenti" e una riga per spostamento: "Luogo A → Luogo B" e sotto "Durata in minuti: N"; a destra un cestino ("Elimina spostamento").
  5. Modulo spostamento: se i luoghi sono meno di due, solo il testo "Per aggiungere uno spostamento servono almeno due luoghi." Altrimenti: riga "Da" con a destra un pulsante con bordo e freccia in giù che mostra "Scegli" (o il luogo scelto) e apre un menu con i luoghi; riga "A" uguale; campo numerico "Durata in minuti" (solo cifre, massimo 4); pulsante "Aggiungi spostamento", attivo solo con Da e A diversi e durata maggiore di zero.
- **Azioni**: la matita carica il luogo nel modulo; "Salva" lo aggiorna; il cestino apre la conferma; "Aggiungi spostamento" crea il collegamento (poi la durata si svuota); il cestino di uno spostamento lo elimina subito, senza conferma. La freccia indietro porta a Oggi.
- **Dialog e fogli collegati**: "Eliminare [nome luogo]?" con testo "Le attività che lo usano restano senza quel luogo e gli spostamenti che lo toccano vengono eliminati.", pulsanti "Elimina" e "Annulla".
- **Stati**: senza luoghi si vede solo il modulo vuoto. Messaggi brevi in basso per errori di salvataggio (stesse frasi degli altri salvataggi).
- **Android e Windows**: identico, cambia solo la larghezza (colonna unica di larghezza massima circa 720 punti, a sinistra su Windows).

### Editor degli elementi da conversione (nota di raccordo)
- **Dove si trova**: Inbox, menu "Trasforma in" (Progetto, Evento, Routine, Obiettivo).
- **Scopo**: aprire l'editor normale della sezione di destinazione già compilato con il testo della voce; i campi e i pulsanti sono quelli descritti nelle sezioni Progetti, Calendario, Routine, Obiettivi (altre aree). Dal punto di vista dell'Inbox cambia solo che all'apertura il titolo è precompilato e, dopo il salvataggio, compaiono "Convertita" e "Annulla".
- **Android e Windows**: come le rispettive sezioni.

## Attività

### Elenco attività
- **Dove si trova**: voce "Attività" (icona: cerchio con spunta) nel gruppo Pianificazione. Su Android è la terza voce della barra in basso (Oggi, Inbox, Attività, Timer, Menu); su Windows è nella barra laterale. Si arriva qui anche toccando un'attività in Oggi, un risultato di ricerca o "Bacheca e timeline" dalla pagina di un progetto (in quel caso l'elenco si apre già filtrato su quel progetto).
- **Scopo**: vedere tutte le attività divise in sezioni, aggiungerne al volo, filtrarle, raggrupparle e aprirne i dettagli.
- **Contenuto** (dall'alto in basso):
  - Titolo pagina "Attività" a sinistra; a destra due pulsanti di testo: "Da modello" (solo se esiste almeno un modello di attività) e "Seleziona" (solo se c'è almeno un'attività, non in Timeline e non durante la selezione).
  - Campo di testo a una riga, placeholder "Cosa devi fare?", con a destra un pulsante "+" (descrizione "Nuova attività"), attivo solo se c'è testo. Si conferma col "+" o con Invio/Fine. Il campo si svuota subito, pronto per la voce successiva; l'attività nasce nell'elenco senza aprire l'editor (se è attivo il filtro di un progetto, entra in quel progetto).
  - Riga delle viste salvate (solo se esistono attività): un chip per ogni vista salvata (il chip della vista in uso è evidenziato e ha una piccola "x" per eliminarla) e il chip "Salva vista" con icona "+" (compare solo quando nessuna vista salvata è in uso).
  - Barra a segmenti delle viste: "Tutte", "Pronte", "In attesa", "Bloccate" (solo se esistono attività).
  - Chip dei filtri progetto e tag (solo se esiste almeno un progetto aperto o un tag): "Tutte" (selezionato quando nessun filtro), poi un chip per progetto con pallino del suo colore, poi un chip per tag scritto "#nome". Se ne sceglie uno solo; toccarlo di nuovo lo toglie.
  - Chip di contesto ed energia (solo per i valori usati da almeno un'attività): posti "Casa", "Università", "Palestra", "Biblioteca", "Al computer", "Al telefono", "Online", "Senza rete"; energie "Poca energia", "Energia media", "Molta energia". Un posto e un'energia insieme, ognuno si toglie ritoccandolo.
  - Chip di pianificazione (solo se servono): "Opportunistiche", "Non ancora iniziate", "Difficoltà 1" ... "Difficoltà 5" (solo i livelli presenti).
  - Chip dei campi personalizzati (uno per ogni campo che ha valori nelle attività): mostra il nome del campo; scelto un valore diventa "Nome: valore". Toccandolo si apre un menu a tendina con "Tutti i valori" e i valori possibili (per i campi Sì o no: "Sì" e "No"). Più campi insieme si combinano.
  - Riga di visualizzazione (solo se esistono attività): pulsante di testo con freccia in giù "Raggruppa per: Data" (menu: "Data", "Priorità", "Progetto", "Durata", "Stato", poi una voce "Campo: <nome>" per ogni campo personalizzato) e, accanto, la barra a segmenti "Elenco", "Bacheca", "Timeline".
  - Le sezioni dell'elenco: titoli piccoli e grigi sopra gruppi di righe. Con raggruppamento per data: "In ritardo" (in rosso), "Oggi", "Appena possibile", "Prossime", "Senza data", "Completate". Per priorità: "Alta", "Media", "Bassa", "Senza priorità". Per progetto: nome dei progetti, in fondo "Nessun progetto". Per durata: "Fino a 15 minuti", "Fino a un'ora", "Più di un'ora", "Senza stima". Per stato: "Da fare", "In corso", "In attesa" ecc. Per campo personalizzato: un gruppo per valore e "Nessun valore". Le attività chiuse vanno in "Chiuse" (tranne con raggruppamento per data e per stato). Compaiono solo i gruppi con qualcosa dentro.
  - Righe attività (vedi la scheda "Riga attività").
  - In selezione multipla: barra flottante in basso (vedi "Selezione multipla").
- **Azioni**: toccare una riga apre l'editor; spuntare la casella completa o riapre; "Seleziona" o pressione lunga su una riga avvia la selezione; scegliere vista, filtro, raggruppamento e disposizione cambia subito l'elenco; toccare un chip delle viste salvate rimette tutto com'era. Raggruppamento e disposizione restano ricordati su quel dispositivo. Scorciatoie Windows: Ctrl+A seleziona tutto, Canc elimina la selezione (con anteprima), Esc chiude la selezione.
- **Dialog e fogli collegati**: "Salva questa vista"; anteprima azione di gruppo; editor attività; menu "Da modello"; dialog di conferma del completamento (vedi schede dedicate).
- **Stati**:
  - Nessuna attività: "Qui trovi le attività, divise per scadenza e priorità. Aggiungine una dal campo in alto."
  - Filtri o vista senza risultati: "In questa vista non c'è niente. Prova un'altra vista o togli il filtro."
  - Caricamento: finché i dati non sono pronti si vede solo l'intestazione, senza elenco (nessun indicatore dedicato).
  - Nell'elenco non c'è un campo di ricerca testuale: il campo in alto serve solo ad aggiungere.
  - Messaggi in basso con "Annulla": "Attività completata", "Attività eliminata", "Attività spostata", "Date spostate", "Vista «nome» salvata", "Vista «nome» eliminata".
- **Android e Windows**: Android (telefono): pagina intera; toccando un'attività l'editor sostituisce l'elenco e il tasto Indietro torna all'elenco; righe scorrevoli di lato. Windows (finestra larga, almeno 1000 dp): due colonne, elenco a sinistra (circa metà finestra, al massimo 580 dp) e editor a destra; finché nessuna attività è aperta a destra compare "Scegli un'attività per vederne i dettagli."; nessuna riga scorrevole; Ctrl+clic su una riga la seleziona; scorciatoie da tastiera sopra. Con Bacheca e Timeline la larghezza intera va alla vista e l'editor compare a destra solo quando un'attività è aperta. Una finestra Windows stretta si comporta come il telefono.

### Riga attività
- **Dove si trova**: dentro l'elenco, le sezioni, le colonne della Bacheca, le sotto-attività dell'editor (qui senza scorrimento né selezione).
- **Scopo**: mostrare un'attività con le informazioni essenziali e permettere di completarla o aprirla.
- **Contenuto** (da sinistra a destra): casella da spuntare; a centro il titolo (massimo 2 righe, barrato e grigio se completata) e sotto una riga di piccoli dati; a destra, solo per priorità Media e Alta e solo se l'attività non è completata, la parola "Media" o "Alta" ("Alta" in colore di avviso). La riga ha fondo chiaro e angoli arrotondati; quella aperta nell'editor o selezionata ha fondo evidenziato. Riga di piccoli dati (non appare per le attività completate), nell'ordine: "Scade <data>" (rosso se scaduta, colore di avviso se oggi) oppure "Per <data>" se c'è solo il giorno pianificato; avanzamento della checklist "1 di 3"; blocchi "Bloccata: N da finire prima" o "Bloccata: basta finirne una fra N" (colore di avviso), oppure "Prima ne consiglia N"; "Si ripete"; posto; energia; tag "#nome" nel loro colore.
- **Azioni**: tocco apre l'editor; casella completa/riapre; pressione lunga seleziona. Android: scorrimento verso destra sfondo verde con spunta (completa) o con freccia circolare se già completata (riapre), scorrimento verso sinistra sfondo rosso con cestino (elimina). Windows: Ctrl+clic seleziona. Durante la selezione la casella diventa di selezione e un tocco seleziona o deseleziona (descrizione "Seleziona: <titolo>"; altrimenti "Completa: <titolo>").
- **Dialog e fogli collegati**: completando possono comparire "Non è ancora il momento" / "Prima ne consigliava altre", "Completamento del padre", "Motivo" (vedi schede).
- **Stati**: completata (titolo barrato, niente dati); selezionata (fondo evidenziato e casella spuntata); bloccata (riga di avviso).
- **Android e Windows**: scorrimento laterale solo su Android; Ctrl+clic solo su Windows; altrimenti identico.

### Selezione multipla e barra delle azioni di gruppo
- **Dove si trova**: "Seleziona" in alto, pressione lunga su una riga, Ctrl+clic (Windows) o Ctrl+A.
- **Scopo**: cambiare più attività insieme.
- **Contenuto**: barra flottante a fondo schermo, arrotondata, con da sinistra a destra: "x" (descrizione "Chiudi la selezione"), contatore "N selezionate", pulsante di testo "Tutte", icona spunta ("Completa"), icona calendario ("Scadenza": menu "Oggi", "Domani", "Senza scadenza"), icona stella ("Priorità": menu "Alta", "Media", "Bassa", "Nessuna"), icona cestino ("Elimina"), tre puntini ("Altre azioni": "Riapri"; intestazione "Nel piano della giornata" con "Essenziale", "Normale", "Facoltativa"; intestazione "Progetto" con "Nessun progetto" e l'elenco dei progetti aperti). Le righe mostrano la casella di selezione.
- **Azioni**: ogni azione apre prima l'anteprima (scheda successiva) e scrive solo alla conferma. Android: tasto Indietro chiude la selezione. Windows: Esc chiude la selezione, Canc chiede di eliminare, Ctrl+A seleziona tutto.
- **Dialog e fogli collegati**: anteprima dell'azione.
- **Stati**: durante la selezione le righe non sono scorrevoli, le schede della Bacheca non si trascinano e le attività non si aprono con un tocco. Non esiste in Timeline.
- **Android e Windows**: identico, cambiano solo scorciatoie da tastiera (Windows) e tasto Indietro (Android).

### Anteprima azione di gruppo (dialog)
- **Dove si trova**: compare scegliendo un'azione dalla barra di selezione.
- **Scopo**: far vedere quali attività verranno toccate prima di scrivere.
- **Contenuto**: titolo che dipende dall'azione: "Completare N attività?", "Riaprire N attività?", "Eliminare N attività?", "Priorità «Alta» a N attività?", "Scadenza <giorno> per N attività?", "Togliere la scadenza a N attività?", "Spostare N attività in «nome»?", "Piano «Essenziale» per N attività?". Testo: fino a 6 titoli con punto elenco, poi "e altre N"; "Altre N sono già a posto e restano come sono."; "Dopo puoi annullare con un tocco." Se non cambierebbe nulla: "Sono già tutte a posto, non cambia niente." Pulsanti: "Annulla" e "Applica" (per l'eliminazione "Elimina"; disattivato se non cambia niente).
- **Azioni**: Applica esegue e mostra il messaggio con "Annulla": "Attività completate: N", "Attività riaperte: N", "Attività eliminate: N", "Attività modificate: N".
- **Stati**: caso "niente da cambiare" descritto sopra.
- **Android e Windows**: identico.

### Vista Bacheca
- **Dove si trova**: nell'elenco, scegliendo "Bacheca" nella barra a segmenti accanto a "Raggruppa per".
- **Scopo**: vedere i gruppi come colonne affiancate, stile kanban, e spostare le attività tra le colonne.
- **Contenuto**: sopra, la stessa intestazione dell'elenco (campo, viste salvate, filtri, raggruppamento). Sotto, colonne larghe 300 dp, una per gruppo, scorrevoli di lato, con angoli arrotondati e fondo chiaro. Ogni colonna ha in alto: pallino colore del progetto (solo raggruppando per progetto), titolo del gruppo (in rosso per "In ritardo") e a destra il numero di attività. Sotto, le schede, che sono le stesse righe attività con a destra, quando spostabili, un'icona a tre puntini.
- **Azioni**: tocco apre l'editor; casella completa. Tre puntini: menu con intestazione "Sposta in" e le colonne di destinazione (descrizione "Sposta «titolo»"); cambia solo quel campo (priorità, progetto o stato) con messaggio "Attività spostata" e "Annulla". Pressione lunga e trascinamento di una scheda su un'altra colonna: la scheda diventa un riquadro flottante col titolo, la colonna sotto è evidenziata da un bordo marcato; rilasciando l'attività si sposta; vicino al bordo sinistro o destro la bacheca scorre da sola. Spostare in "Chiuse" o "Completata" completa l'attività (con le conferme di dipendenze e padre se servono); spostare una chiusa in un'altra colonna la riapre.
- **Dialog e fogli collegati**: "Non è ancora il momento", "Completamento del padre", "Motivo" se lo spostamento chiude o cambia stato; editor.
- **Stati**: con raggruppamento per Data, Durata o Campo personalizzato le colonne non sono spostabili: niente tre puntini né trascinamento. In selezione multipla niente trascinamento né tre puntini. Vuoto: stessi testi dell'elenco.
- **Android e Windows**: Android: tre puntini o pressione lunga con trascinamento col dito; l'editor sostituisce la bacheca. Windows: tre puntini o tenere premuto e trascinare col mouse; l'editor si apre in un pannello a destra largo al massimo 480 dp (circa il 40% della finestra) accanto alla bacheca.

### Vista Timeline
- **Dove si trova**: "Timeline" nella barra a segmenti accanto a "Raggruppa per".
- **Scopo**: vedere le attività con data come barre su una griglia di giorni e spostarne le date.
- **Contenuto**: stessa intestazione dell'elenco. Sotto: riga di navigazione con freccia sinistra ("Giorni prima"), pulsante "Oggi" (disattivato se la finestra parte già da oggi), freccia destra ("Giorni dopo") e l'intervallo di date; riga dei giorni con sigla e numero ("lun 12", oggi evidenziato in colore principale); per ogni gruppo scelto con "Raggruppa per", un titolo di corsia e sotto una barra per attività, larga dal giorno pianificato alla scadenza (un solo giorno se c'è una sola data), con titolo dentro. La griglia ha linee verticali sottili e la colonna di oggi leggermente tinta. Barra in rosso chiaro se scaduta; se continua prima o dopo i giorni mostrati ha "‹" a sinistra o "›" a destra del titolo; barra aperta nell'editor con bordo marcato. In fondo "Fuori da questi giorni: N prima · N dopo · N senza data". I giorni mostrati sono 7 sul telefono e fino a 14 su finestra larga.
- **Azioni**: tocco su una barra apre l'attività; trascinamento orizzontale di una barra sposta insieme giorno pianificato, scadenza, inizio e giorno preferito di tanti giorni quanti ne attraversi, con messaggio "Date spostate" e "Annulla". Con raggruppamento per Priorità, Progetto o Stato, pressione lunga e trascinamento di una barra su un'altra corsia (in corrispondenza di una barra o del titolo della corsia, che si evidenzia) la sposta, con "Attività spostata" e "Annulla".
- **Dialog e fogli collegati**: editor.
- **Stati**: vuoto: "Nessuna attività aperta con una data in questi giorni." Le scadenze rigide e le attività chiuse non si trascinano (da usare l'editor). Nessuna selezione multipla; "Seleziona" non compare. Le corsie derivate da Data, Durata o Campo personalizzato non accettano spostamenti.
- **Android e Windows**: stesso schema; cambia il numero di giorni (7 su telefono, fino a 14 su finestra larga), l'editor a destra solo su Windows largo, e il trascinamento col mouse al posto del dito.

### Salva questa vista (dialog)
- **Dove si trova**: chip "Salva vista" (con "+") nella riga delle viste salvate.
- **Scopo**: ricordare la combinazione di vista, filtri, raggruppamento e disposizione.
- **Contenuto**: titolo "Salva questa vista"; testo "Tiene vista, filtri, raggruppamento e disposizione. La ritrovi su tutti i dispositivi."; campo "Nome" a una riga con lunghezza limitata; se il nome esiste già, piccolo avviso "C'è già una vista con questo nome: la aggiorno."; pulsanti "Annulla" e "Salva" (disattivato a nome vuoto).
- **Azioni**: Salva crea (o aggiorna) il chip e mostra «Vista «nome» salvata». La "x" sul chip attivo elimina la vista con «Vista «nome» eliminata» e "Annulla".
- **Stati**: il chip "Salva vista" scompare quando una vista salvata è in uso.
- **Android e Windows**: identico.

### Menu "Da modello"
- **Dove si trova**: pulsante di testo "Da modello" in alto nell'elenco, solo se esiste almeno un modello di attività.
- **Scopo**: creare un'attività da un modello.
- **Contenuto**: menu a tendina con una voce per modello: nome in grande e, sotto in piccolo, il riepilogo (per esempio "2 sotto-attività · 3 voci di checklist · si ripete").
- **Azioni**: scegliere una voce crea l'attività e apre l'editor; se è attivo il filtro di un progetto l'attività entra in quel progetto. In caso di errore: messaggio "Non sono riuscito a usare il modello."
- **Android e Windows**: identico.

### Editor attività
- **Dove si trova**: toccando un'attività (elenco, bacheca, timeline, Oggi, sotto-attività, dipendenze, ricerca, progetto). Su Android sostituisce la pagina; su Windows largo è il pannello a destra.
- **Scopo**: vedere e cambiare tutti i dati di un'attività. Non c'è pulsante "Salva": ogni modifica si salva mentre si scrive o si sceglie.
- **Contenuto** (dall'alto in basso, colonna scorrevole larga al massimo 760 dp; i gruppi di campi stanno in riquadri chiari con angoli arrotondati):
  - Barra in alto: freccia indietro (descrizione "Chiudi"), spazio, pulsante di testo con icona play "Avvia timer" (solo se l'attività è aperta), cestino ("Elimina attività"), tre puntini ("Altre azioni": "Salva come modello"; "Rendi attività indipendente" se è una sotto-attività; "Sposta sotto un'altra attività" se non ha padre né figli).
  - Campo "Titolo" (grande, a contorno).
  - Riquadro 1: "Stato" (pulsante a tendina col valore; menu: "Da fare", "Pianificata", "In corso", "In attesa", "Bloccata", "Delegata", "Sospesa", "Completata", "Annullata", "Archiviata"); "Priorità" con barra a segmenti "Nessuna", "Bassa", "Media", "Alta"; "Nel piano della giornata" con segmenti "Essenziale", "Normale", "Facoltativa" e nota "Se la giornata è troppo piena, il Planner lascia fuori prima le facoltative e non tocca le essenziali."; interruttore "Appena possibile" con nota "Entra in cima alle priorità, senza occupare spazio nel calendario."
  - Riquadro 2: "Dove si fa" (pulsante a tendina: "Ovunque", "Casa", "Università", "Palestra", "Biblioteca", "Al computer", "Al telefono", "Online", "Senza rete"); "Energia che serve" a segmenti "Non so", "Poca", "Media", "Molta"; nota "Se nel Planner dici dove sei e come stai, le attività adatte salgono e quelle che non puoi fare scendono."
  - Riquadro 3: "Luogo" e "Luogo successivo", ciascuno un pulsante a tendina con "Nessuno" e i luoghi dell'utente (disattivati se non ci sono luoghi, con nota "Crea i tuoi luoghi in Pianificazione, Luoghi.").
  - Riquadro 4 (pianificazione): riga "Scadenza" con pulsante data ("Nessuna data" o la data) e "x" ("Togli") se c'è una data; sotto, se la scadenza è stata spostata, "Prima scadenza: <data>"; interruttore "Scadenza rigida" (solo se c'è scadenza); riga "Pianificata per" con data e "x"; blocco "Stima": segmenti "Fissa" / "Intervallo"; con Fissa un campo numerico "Stima (minuti)" e, se nota, la riga "Di solito ci metti N min" con pulsante "Usa"; con Intervallo due campi affiancati "Minima (minuti)" e "Massima (minuti)" e la nota "Il Planner usa il valore a metà tra minima e massima." (se la massima è sotto la minima, errore rosso "La massima è sotto la minima: finché resta così la stima non viene salvata."); quando c'è una stima o tempo registrato: "Tempo registrato: N minuti", "Rimanente: N minuti", campo "Rimanente scritto a mano (minuti)" e nota "Vuoto: stima meno tempo registrato. Un valore scritto cala con il tempo registrato da quel momento."; in fondo il campo "Promemoria" (vedi scheda).
  - Riquadro "Avanzate" (chiuso, riga con freccia su/giù; si apre da solo se c'è un errore): "Inizio" (data), "Non prima del" (data), "Giorno preferito" (data), interruttore "Opportunistica" con nota "Da fare solo se avanza tempo.", "Difficoltà" con segmenti 1 2 3 4 5 e nota "1 facile, 5 difficile. Tocca di nuovo per togliere." Avvisi rossi: "L'inizio è dopo la scadenza: finché resta così le due date non vengono salvate.", "Il giorno è dopo la scadenza: finché resta così le due date non vengono salvate.", "È pianificata prima del giorno in cui si può fare."
  - Riquadro "Ripetizione": icona di frecce circolari, titolo "Ripetizione", riassunto ("Non si ripete" oppure per esempio "Ogni settimana, lunedì, mercoledì, fino al 30/12"), pulsante "Imposta" (o "Modifica"); se c'è una regola, sotto "Salta questa volta" (a contorno, solo se l'attività è aperta) e "Non ripetere più". Per le sotto-attività il riassunto è "Le sotto-attività non si ripetono: imposta la ripetizione sull'attività principale." e non c'è pulsante.
  - Intestazione "Checklist" e riquadro con le voci: casella, testo (barrato se fatta), frecce su e giù ("Sposta su", "Sposta giù"), "x" ("Rimuovi"); in fondo campo "Aggiungi voce" con "+".
  - Riquadro "Dipendenze" (vedi scheda).
  - Riquadro organizzazione: "Progetto" (pulsante a tendina con pallino colore, "Nessuno" e i progetti), "Categoria" ("Nessuna" e le categorie), "Tappa" (solo se il progetto ha tappe; "Nessuna tappa" e le tappe), "Tag": chip dei tag assegnati con pallino colore e "x" (descrizione "Togli il tag <nome>"), chip suggeriti dei tag esistenti (fino a 8, filtrati mentre si scrive), campo "Aggiungi un tag, nuovo o esistente" (Invio crea o assegna). Cambiando progetto la tappa si toglie.
  - Se esistono campi personalizzati delle attività: intestazione "Campi personalizzati" e riquadro (vedi scheda).
  - Intestazione "Sotto-attività": righe attività (tocco apre la sotto-attività nello stesso editor) e campo "Aggiungi sotto-attività" con "+".
  - Intestazione "Note" e campo di testo multiriga (4 righe minime).
  - Se l'attività ha cambiato stato: intestazione "Storico degli stati" con righe "Da fare → In corso" e, sotto, "Motivo: ..." in piccolo.
- **Azioni**: tutti i campi si salvano subito (titolo, note e numeri dopo una breve pausa). Cambiare lo Stato in Completata può aprire i dialog di dipendenze e padre; in Annullata, Sospesa o Archiviata apre il dialog del motivo. "Avvia timer" porta al Timer già collegato all'attività. Il cestino elimina e chiude l'editor (con messaggio "Attività eliminata" e "Annulla"). Toccare una dipendenza o una sotto-attività apre quell'attività. Il mouse non ha scorciatoie dedicate.
- **Dialog e fogli collegati**: selettore di giorno; "Si ripete"; "Prima di questa serve…"; "Sposta sotto"; "Salva come modello"; "Nuovo promemoria"; "Motivo"; "Completamento del padre"; "Non è ancora il momento".
- **Stati**: l'editor non mostra nulla finché l'attività non è caricata; errori di dati in rosso sotto il campo (vedi avvisi sopra); messaggi in basso: "Saltata: arriva la prossima", "La ripetizione è finita. Le volte passate restano.", "Controlla l'intervallo e la fine: la fine non può venire prima dell'inizio.", "Non si può: quell'attività aspetta già questa, e nessuna delle due potrebbe partire."
- **Android e Windows**: Android: pagina intera con freccia indietro; Windows largo: pannello a destra dell'elenco (o della bacheca/timeline), stesso contenuto in una sola colonna larga al massimo 760 dp. Finestra Windows stretta: come Android.

### Ripetizione (dialog "Si ripete")
- **Dove si trova**: pulsante "Imposta" o "Modifica" nel riquadro Ripetizione dell'editor.
- **Scopo**: scegliere come l'attività si ripete.
- **Contenuto** (colonna scorrevole): riga "Ogni" con campo numerico (2 cifre) e barra a segmenti "giorni", "settimane", "mesi", "anni"; "La prossima volta conta" con segmenti "Dal calendario" / "Da quando la finisci" e nota ("Torna nei giorni stabiliti, anche se la finisci in ritardo." / "Torna dopo l'intervallo scelto, contato dal giorno in cui la completi o la salti."); se settimanale e dal calendario: "Nei giorni" con chip L M M G V S D (almeno uno resta selezionato); se mensile e dal calendario: "Quale giorno" con chip tra "Il giorno 14", "Il secondo giovedì", "L'ultimo venerdì" (solo quelli possibili per la data); "Fine" con segmenti "Mai", "Il giorno", "Dopo": con "Il giorno" un pulsante con la data scelta (apre il calendario), con "Dopo" un campo numerico e la parola "volte"; pulsante di testo "Altre opzioni" con freccia, che apre: "Crea in anticipo" (chip "Solo la prossima", "7 giorni", "14 giorni", "30 giorni", solo per serie dal calendario, con nota "Le prossime volte compaiono già tra le attività, anche per le serie dal completamento."), "Se resta indietro" (segmenti "Resta in ritardo" / "Si salta", con nota), "Tieni le volte completate" (chip "Sempre", "30 giorni", "90 giorni", "365 giorni"). Titolo del dialog "Si ripete"; pulsanti "Annulla" e "Salva".
- **Azioni**: Salva applica la regola; se non valida compare il messaggio di controllo dell'intervallo.
- **Stati**: scegliere "Il giorno" senza data apre subito il calendario; annullandolo si torna a "Mai".
- **Android e Windows**: identico (dialog al centro).

### Dipendenze (riquadro dell'editor)
- **Dove si trova**: nell'editor, dopo Checklist.
- **Scopo**: dire da quali attività questa dipende e quali dipendono da lei.
- **Contenuto**: titolo "Dipendenze" con a destra pulsante "+ Aggiungi". Senza dipendenze: "Nessuna. Aggiungi le attività da finire prima di questa." Con dipendenze: intestazione "Prima serve"; se ce n'è una obbligatoria, "Come si combinano le obbligatorie" con chip "Tutte (AND)" e "Almeno una (OR)"; una riga per dipendenza con icona lucchetto (colore di avviso se obbligatoria e aperta) o cerchio con spunta (descrizione "Fatta"), titolo, pulsante a tendina del tipo ("Obbligatoria", "Consigliata", "Facoltativa") e "x" ("Togli la dipendenza da <titolo>"); note "Con OR basta completarne una per sbloccare l'attività; le consigliate continuano a mostrare un avviso." (solo con OR) e "Obbligatoria: il Planner aspetta che sia finita. Consigliata: te lo ricorda. Facoltativa: solo un promemoria qui."; intestazione "Serve per" con le attività che aspettano questa (sola lettura, col tipo a destra); pulsante di testo "Trasforma in gruppi (AND/OR)".
  - Modalità a gruppi: titolo "Dipendenze a gruppi" con pulsante "Semplifica"; un riquadro "Prima serve" (e, per i gruppi interni, "Gruppo") con chip "Tutte (AND)" / "Almeno una (OR)" e "x" ("Togli il gruppo"); dentro, righe con il titolo dell'attività (toccandolo si riapre la scelta) e il tipo; pulsanti di testo "Aggiungi condizione", "Aggiungi gruppo", "Aggiungi regola". Una regola ha fondo colorato e dice "Se <attività> · <condizione>" con dentro la sua attività; per le regole su un campo c'è un campo di testo coi valori separati da virgola. Il testo della condizione sullo stato può comparire col nome interno dello stato (per esempio "TODO"): da verificare.
- **Azioni**: toccare un titolo apre quell'attività; "Aggiungi" apre la scelta attività.
- **Dialog e fogli collegati**: "Prima di questa serve…".
- **Stati**: dipendenza circolare rifiutata con messaggio ("Non si può: quell'attività aspetta già questa, e nessuna delle due potrebbe partire."). Nella riga dell'elenco le dipendenze compaiono come "Bloccata: N da finire prima".
- **Android e Windows**: identico.

### Scegli attività (dialog "Prima di questa serve…")
- **Dove si trova**: "+ Aggiungi" nelle dipendenze, o il titolo di una condizione nella modalità a gruppi.
- **Scopo**: scegliere un'attività aperta.
- **Contenuto**: titolo "Prima di questa serve…"; campo di ricerca con placeholder "Cerca un'attività"; elenco scorrevole (altezza massima circa 360 dp) con i titoli (max 2 righe), un tocco sceglie; vuoto: "Nessuna attività aperta con questo nome."; solo pulsante "Annulla".
- **Azioni**: tocco su un titolo la aggiunge e chiude il dialog.
- **Android e Windows**: identico.

### Sposta sotto un'altra attività (dialog)
- **Dove si trova**: tre puntini dell'editor, "Sposta sotto un'altra attività" (solo per attività senza padre e senza figli).
- **Scopo**: trasformare un'attività in sotto-attività di un'altra.
- **Contenuto**: titolo "Sposta sotto"; nota "Scegli l'attività che fa da padre. Restano un solo livello di sottoattività."; campo "Cerca un'attività"; elenco dei titoli; vuoto: "Nessuna attività disponibile."; pulsante "Annulla".
- **Azioni**: tocco su un titolo sposta; messaggio "Attività spostata" con "Annulla". "Rendi attività indipendente" (nel menu, per le sotto-attività) fa il contrario con lo stesso messaggio.
- **Android e Windows**: identico.

### Salva come modello (dialog)
- **Dove si trova**: tre puntini dell'editor, "Salva come modello".
- **Scopo**: copiare l'attività in un modello riusabile.
- **Contenuto**: titolo "Salva come modello"; nota "Copia priorità, durata, contesto, checklist, sotto-attività aperte, ripetizione, promemoria, tag e campi personalizzati. Le date diventano giorni a partire da quando lo usi."; campo "Nome del modello" (precompilato col titolo); campo "Descrizione"; pulsanti "Annulla" e "Salva" (disattivato a nome vuoto).
- **Azioni**: Salva crea il modello; messaggio "Modello salvato".
- **Android e Windows**: identico.

### Promemoria dell'attività
- **Dove si trova**: in fondo al riquadro di pianificazione dell'editor.
- **Scopo**: impostare quando ricevere un avviso prima della scadenza o del giorno pianificato.
- **Contenuto**: etichetta "Promemoria"; una riga per promemoria con icona campanella (o triangolo di avviso se "Importante"), testo (per esempio "Il giorno prima alle 9:00", con prefisso "Scadenza:" o "Giorno pianificato:" se le date sono due, e "si ripete ogni 15 min, 3 volte al massimo") e "x" ("Togli promemoria"); pulsante "+ Aggiungi promemoria". Se non ci sono date: "Aggiungi una scadenza o un giorno pianificato per impostare un promemoria." (niente pulsante). Se un promemoria punta a una data tolta: "(senza data, per ora non suona)". Se le notifiche sono disattivate: "I promemoria sono disattivati su questo dispositivo: li riattivi in Impostazioni."
- **Dialog "Nuovo promemoria"**: titolo "Nuovo promemoria"; scelta della data di riferimento a segmenti ("Scadenza" / "Giorno pianificato", solo se ce ne sono due); chip dei preset in giorni: "Il giorno stesso", "Il giorno prima", "2 giorni prima", "Una settimana prima" e "Altro"; con "Altro" un campo "Quanto prima" e unità; pulsante di testo "Alle HH:MM" (apre il selettore "Ora del promemoria"); interruttore "Importante" con nota "Suona anche nelle ore di silenzio"; gruppo "Ripeti se non rispondo" con chip "No", intervalli ("Ogni 5 min", "Ogni 15 min", "Ogni 30 min", "Ogni ora") e numero di volte ("1 volte", "3 volte", "5 volte"), con nota "L'ultima suona anche nelle ore di silenzio"; pulsanti "Annulla" e "Aggiungi".
- **Azioni**: tocco sulla "x" toglie; il promemoria si salva subito.
- **Android e Windows**: identico; la riga e il dialog hanno gli stessi campi.

### Campi personalizzati (riquadro dell'editor)
- **Dove si trova**: nell'editor, solo se in Impostazioni > Modelli e campi esistono campi delle attività.
- **Scopo**: compilare i campi creati dall'utente.
- **Contenuto**: intestazione "Campi personalizzati" e riquadro con un controllo per campo, secondo il tipo: Testo (campo di testo multiriga), Numero (campo decimale), Durata (campo numerico con suffisso "Minuti"), Percentuale (suffisso "%"), Sì o no (interruttore), Data (riga con data e "x"), Data e ora (riga data, poi riga "Ora" con pulsante dell'ora, parte alle 9:00), Scelta (pulsante a tendina con "Nessuno" e le voci), Voto (cinque stelle, quella scelta e le precedenti nel colore principale; ritoccare la stessa stella toglie il voto), Calcolato (solo lettura: nome e risultato, oppure "Manca qualche valore"), Collegamento (tendina con "Nessuno" e gli elementi del tipo scelto: attività, progetto, obiettivo, routine).
- **Azioni**: ogni valore si salva mentre si scrive.
- **Stati**: valore non valido: campo rosso con testo "Valore non valido" e non si salva.
- **Android e Windows**: identico.

### Motivo del cambio di stato (dialog)
- **Dove si trova**: compare dopo aver scelto Annullata, Sospesa o Archiviata come stato (dall'editor o da un trascinamento in bacheca/timeline).
- **Scopo**: scrivere un motivo facoltativo.
- **Contenuto**: titolo "Motivo: <stato>"; nota "Il motivo è facoltativo. Compare nello storico degli stati, solo su questo dispositivo."; campo "Motivo (facoltativo)" (massimo 200 caratteri); pulsanti "Salta" (il cambio avviene comunque) e "Salva".
- **Azioni**: Salva registra il motivo, visibile poi nello "Storico degli stati".
- **Android e Windows**: identico.

### Completamento del padre (dialog)
- **Dove si trova**: completando un'attività con sotto-attività aperte, se in Impostazioni la scelta è "Chiedi".
- **Scopo**: decidere se completare anche le sotto-attività.
- **Contenuto**: titolo "Completamento del padre"; testo «<titolo>» ha sottoattività aperte. Completo anche quelle?"; sotto il testo un pulsante "Lascia aperte le sottoattività"; pulsanti in basso "Annulla" e "Completa anche le sottoattività".
- **Azioni**: la scelta completa il padre con o senza figli; messaggio "Attività completata" con "Annulla" (riapre padre e figli).
- **Android e Windows**: identico.

### Bypass delle dipendenze (dialog "Non è ancora il momento")
- **Dove si trova**: completando un'attività che aspetta altre attività non finite.
- **Scopo**: chiedere conferma per completare lo stesso.
- **Contenuto**: titolo "Non è ancora il momento" (dipendenza obbligatoria) oppure "Prima ne consigliava altre" (consigliata); testo "Restano da finire: <elenco titoli>. Vuoi segnarla come completata lo stesso?"; campo "Perché (facoltativo)" (massimo 200 caratteri); pulsanti "Annulla" e "Completa lo stesso".
- **Android e Windows**: identico.

### Impostazioni: Attività in ritardo e completamento del padre
- **Dove si trova**: Impostazioni, sezione "Attività in ritardo" (descrizione "Attività in ritardo e come gestirle."), con voce nella ricerca delle impostazioni (parole come ritardo, scadenza, spostare).
- **Scopo**: scegliere come comportarsi con le scadenze passate e con i padri completati.
- **Contenuto**: due gruppi, ciascuno con titolo piccolo e un riquadro chiaro di opzioni radio con titolo e spiegazione. "Attività in ritardo": "Solo segnate" (Restano nella sezione In ritardo, in cima alla lista.), "Proponi di spostarle" (In Oggi trovi un riquadro per spostarle a oggi o a domani.), "Spostale da sole" (Ogni mattina le scadenze flessibili passano a oggi. Quelle rigide te le propone e basta.). "Quando completi un'attività con sottoattività aperte": "Chiedi" (Mostra un dialogo per scegliere se completare anche le sottoattività.), "Completa anche le sottoattività" (Completa il padre e tutte le sottoattività aperte in un colpo solo.), "Lascia aperte le sottoattività" (Completa solo il padre; le sottoattività restano aperte.).
- **Azioni**: toccare una riga cambia subito l'opzione.
- **Dialog e fogli collegati**: nessuno. Con "Proponi di spostarle" compare in Oggi il riquadro "N in ritardo" con "Sposta a oggi", "A domani", "Non ora" (descritto nell'area Oggi).
- **Android e Windows**: identico; su Windows la pagina impostazioni sta nella colonna dei contenuti accanto alla lista delle sezioni.

### Impostazioni: Modelli e campi
- **Dove si trova**: Impostazioni, sezione "Modelli e campi" (descrizione "Modelli di attività e progetti, campi su misura.").
- **Scopo**: creare campi personalizzati e modelli di attività e di progetto.
- **Contenuto**: se non c'è niente: "Nessun campo. Aggiungine uno per annotare quello che ti serve su ogni attività o progetto." e "Non ci sono modelli salvati. Puoi crearne uno da zero qui o salvare un'attività o un progetto esistente." Poi quattro blocchi con intestazione: "Campi delle attività" e "Campi dei progetti" (ogni campo è una riga con nome, tipo in piccolo, frecce su e giù per riordinare; in fondo "+ Aggiungi campo"); "Modelli di attività" e "Modelli di progetto" (pulsante "+ Crea da zero"; ogni modello è una riga con nome, descrizione e riepilogo in piccolo e cestino).
- **Azioni**: tocco su un campo apre "Modifica campo"; tocco su un modello apre "Modifica modello"; cestino apre la conferma di eliminazione.
- **Dialog e fogli collegati**:
  - "Nuovo campo" / "Modifica campo": campo "Nome", "Tipo" (chip: "Testo", "Numero", "Sì o no", "Data", "Data e ora", "Scelta", "Voto", "Durata", "Percentuale", "Calcolato", "Collegamento"; per un campo esistente il tipo è solo testo fisso "…. Il tipo non si cambia dopo averlo creato."); per Scelta il campo "Scelte, una per riga"; per Calcolato il campo "Formula" con nota "Usa i nomi dei campi numerici tra graffe, per esempio {Ore} * {Costo orario}." e chip dei campi numerici da inserire; per Collegamento "Collega a" con chip "Attività", "Progetto", "Obiettivo", "Routine". Pulsanti: cestino (solo in modifica), "Annulla", "Salva" (disattivato a nome vuoto). Errori: "Dai un nome al campo, senza graffe.", "C'è già un campo con questo nome.", "Scrivi almeno una scelta.", "La formula non torna: controlla i nomi tra graffe e i segni."
  - "Eliminare il campo <nome>?": "Spariscono anche i valori già scritti su attività e progetti." con "Annulla" e "Elimina".
  - "Nuovo modello di attività": campi "Nome del modello", "Descrizione", intestazione "Attività del modello" con "Titolo" e "Note"; selettori "Priorità" e "Nel piano della giornata"; interruttore "Appena possibile"; "Dove si fa" ed "Energia che serve"; campi personalizzati; "Stima (minuti)"; nota "Le date partono dal giorno in cui usi il modello. Lascia vuoto per non impostarle."; "Scadenza tra (giorni)" (con "Scadenza rigida" se compilata); "Pianificata tra (giorni)"; "Checklist, una voce per riga"; "Sotto-attività, una per riga". Pulsanti "Annulla" e "Salva". Errore: "Inserisci il titolo dell'attività."
  - "Nuovo modello di progetto": "Nome del modello", "Descrizione", "Obiettivo", "Note", campi personalizzati, "Priorità", nota sulle date, "Scadenza del progetto dopo (giorni)", "Tappe, una per riga", "Attività iniziali, una per riga"; "Annulla" e "Salva".
  - "Modifica modello": nome e descrizione, con il riepilogo di cosa contiene come nota; "Annulla" e "Salva". Errore: "Dai un nome al modello."
  - "Eliminare il modello <nome>?": "Le attività e i progetti già creati restano come sono." con "Annulla" e "Elimina".
- **Stati**: vuoti descritti sopra.
- **Android e Windows**: identico; i dialog con molti campi scorrono in verticale.

## Pianificazione e calendario

### Planner
- **Dove si trova**: Pianificazione > Planner (Android: Menu > Planner; Windows: barra laterale; scorciatoia Ctrl+Alt+P). Si può impostare come pagina iniziale da Impostazioni. Dalla scheda Oggi e dalla Revisione ("Apri il Planner") si arriva qui.
- **Scopo**: propone come riempire una giornata con le attività aperte, tenendo conto degli impegni già in calendario e del tempo libero. Mostra la giornata come linea del tempo oraria accanto alla classifica delle attività con i motivi del punteggio.
- **Contenuto** (dall'alto in basso):
  - Titolo "Planner".
  - Riquadro colorato (colore secondario) "Piano proposto per oggi" con il testo "Blocchi proposti: N, in tutto X. Nel calendario non entra niente finché non confermi.", pulsante pieno "Applica" e pulsante testuale "Non ora". Compare solo se l'impostazione "Proponi il piano ogni mattina" è accesa, guardando il piano di oggi e c'è qualcosa da mettere in calendario; una volta al giorno.
  - Barra del giorno: pulsante con bordo "Oggi", freccia sinistra ("Periodo precedente"), freccia destra ("Periodo successivo"), e a destra la data lunga, per esempio "giovedì 26 novembre" (con l'anno solo se non è quello corrente).
  - Etichetta piccola "Tipo di giornata" e riga di chip a scelta singola: "Normale", "Studio", "Allenamento", "Libera", "Recupero", "Poco tempo", "In viaggio". Dopo i chip il pulsante testuale "Disponibilità".
  - Etichetta "Come stai e dove sei" e riga con: tre chip energia "Poca energia", "Media energia" (etichetta mostrata "Energia media"), "Molta energia" (un secondo tocco sul chip scelto lo toglie), poi un pulsante testuale con freccina in giù "Dove sei: Non indicato" (o l'elenco dei posti scelti separati da virgola). Al tocco si apre un menu con caselle da spuntare: "Casa", "Università", "Palestra", "Biblioteca", "Al computer", "Al telefono", "Online", "Senza rete", e in fondo la voce "Fatto" che chiude il menu. Il menu resta aperto mentre si spuntano più posti.
  - Riquadro riepilogo (sfondo chiaro, angoli arrotondati) con:
    - Testo "Tempo libero X. Ne pianifico al massimo Y, nel piano ce ne sono Z." (durate tipo "4 h 25 min", "45 min", "2 h").
    - Avviso con icona triangolo giallo: "Mancano X per quello che è previsto oggi." (se manca tempo).
    - Avviso con icona triangolo rosso: "Essenziali che non ci stanno: titolo1, titolo2".
    - Blocco di ripianificazione con icona triangolo giallo: "In ritardo e fuori dal piano: N. Proposta: titolo: data; titolo: data" (oppure "titolo: nessun giorno libero in settimana"), con pulsante con bordo "Sposta così" (solo se almeno una attività ha un giorno proposto) e pulsante testuale "Non ora".
    - Sezione "Routine del giorno (N)" (solo se ci sono routine in programma o avviate quel giorno), vedi sotto.
    - Pulsante pieno "Metti nel calendario", che diventa disabilitato con testo "Già nel calendario" quando il piano è già stato scritto.
    - Se il giorno è passato, al posto di tutto il riquadro: "Questo giorno è passato: il piano resta com'era."
  - Due aree affiancate: la linea del tempo e la classifica (vedi sotto).
- **Linea del tempo**: griglia oraria di un solo giorno (stessa del Calendario, vedi "Calendario - viste giorno, 3 giorni e settimana") con intestazione del giorno, ore da 01:00 a 23:00 a sinistra, riga sottile all'inizio di ogni ora, linea colorata orizzontale per "adesso" se è oggi. Mostra gli impegni reali del giorno (eventi, eventi Google, blocchi, routine, scadenze, attività pianificate) e, sovrapposti, i blocchi proposti dal Planner (stile "Blocco": colore primario chiaro). All'apertura scorre vicino all'ora attuale (un'ora prima) se il giorno è oggi, altrimenti alle 07:00. Toccare uno spazio libero non fa niente (non si crea un evento da qui).
- **Classifica ("Priorità")**: elenco scorrevole di tutte le attività candidate, dalla più alta. Ogni riga ha: titolo (massimo 2 righe, in grassetto medio se è nel piano), sotto una riga piccola "Alle 09:30 · 85 punti" (colore primario se è nel piano) oppure "Fuori dal piano · 40 punti", e due pulsanti testuali "Perché" e "Non oggi". "Perché" apre sotto la riga l'elenco dei fattori, uno per riga con rientro: motivo (e dettaglio tra parentesi) seguito da due punti e dai punti con segno, per esempio "Scade oggi: +30". Motivi possibili: "In ritardo", "Scade oggi", "Scadenza rigida", "Scade a breve", "Scade questa settimana", "Pianificata per oggi", "Era pianificata per un giorno passato", "Preferita per oggi", "Appena possibile", "Priorità", "Già iniziata", "Essenziale", "Facoltativa", "Aiuta un obiettivo fuori strada", "Aiuta un obiettivo a rischio", "Si fa dove sei", "Si fa altrove", "Adatta alla tua energia", "Chiede più energia di quella che hai". In fondo, se ci sono attività escluse, intestazione di sezione "Lasciate fuori oggi" con righe titolo + pulsante testuale "Rimetti".
- **Sezione "Routine del giorno (N)"** (dentro il riquadro riepilogo):
  - Se ci sono suggerimenti e la sezione è chiusa: righe con icona "i" blu, testo "NomeRoutine: consigliata Breve (motivo)" e pulsante con bordo "Usa Breve" (o Standard, Completa).
  - Riga cliccabile con il titolo "Routine del giorno (N)", a destra "Mostra"/"Nascondi" in colore primario con freccia su/giù.
  - Aperta: una scheda per routine (sfondo leggermente più scuro) con: titolo in grassetto medio (toccandolo si apre la pagina Routine) e sotto lo stato ("In corso · Standard", "Già fatta" oppure la durata effettiva, per esempio "25 min"); a destra l'azione: icona verde cerchio con spunta se già fatta; pulsante con bordo "Riprendi" se in corso e il giorno è oggi; pulsante con bordo "Avvia Standard" (nome della variante scelta) se oggi e non avviata; nessun pulsante nei giorni futuri. Sotto, chip a scelta singola delle varianti disponibili (solo se più di una e la routine non è fatta né in corso): "Breve · 10 min", "Standard · 25 min", "Completa · 40 min". Se la variante consigliata è diversa dalla predefinita: riga in colore primario "Consigliata: Breve (risparmi 15 min) · poca energia oggi" (o "(+10 min)" se più lunga, o solo "Consigliata: Breve") con pulsante testuale "Usa Breve". Motivi possibili: "giornata in sovraccarico", "poca energia oggi", "molta energia oggi", "profilo Recupero", "profilo Poco tempo", "profilo Libera", "profilo In viaggio", "profilo Studio per questa routine", "profilo Allenamento per questa routine", "poco tempo libero rimasto".
- **Azioni**:
  - Tocco sui chip tipo giornata, energia, posti; sul pulsante "Metti nel calendario" (scrive i blocchi del piano nel calendario, avviso "Piano salvato nel calendario").
  - Tocco su un blocco della linea del tempo: se è un'attività apre la scheda attività; se è una routine apre la pagina Routine; altrimenti apre il Calendario.
  - Trascinamento (pressione lunga e poi trascinamento) di eventi spostabili sulla linea del tempo, con avviso "Evento spostato" e "Annulla". Vedi "Spostare" nel Calendario.
  - Tocco su una riga della classifica: apre l'attività (non fa niente per i blocchi legati a un obiettivo, che non hanno attività dietro).
  - "Non oggi" mette fuori la riga dal piano per questa giornata (si azzera cambiando giorno); "Rimetti" la riporta.
  - Frecce e "Oggi" cambiano giorno. Se l'app resta aperta oltre la mezzanotte si tocca "Oggi" per passare al giorno nuovo.
  - Windows: nessuna scorciatoia propria oltre a Ctrl+Alt+P per aprire la pagina e a Alt+frecce per spostare l'elemento selezionato.
- **Dialog e fogli collegati**:
  - "Disponibilità: Normale" (il titolo contiene il nome del tipo di giornata corrente): finestra di dialogo con "Dalle" + pulsante con l'ora (per esempio "08:00"), "Alle" + pulsante con l'ora, testo "Quanto riempire il tempo libero: 80 per cento" con cursore (da 10 a 100, a passi di 5), "Margine tra un impegno e l'altro: 10 min" con cursore (da 0 a 30, a passi di 5), "Durata se manca la stima: 30 min" con cursore (da 15 a 120, a passi di 15). Pulsanti "Annulla" e "Salva" (Salva disabilitato se l'intervallo orario non è valido). Il tocco sull'ora apre un selettore orario con campi ora e minuto in formato 24 ore, titolo "Dalle"/"Alle", pulsanti "Annulla" e "OK".
  - Nessun altro dialog: i dettagli sulle routine e sul perché dei punteggi sono in linea nella pagina.
- **Stati**:
  - Vuoto: nella classifica "Nessuna attività da pianificare."
  - Giorno passato: "Questo giorno è passato: il piano resta com'era." al posto del riepilogo; la linea del tempo resta visibile.
  - Avvisi: "Mancano X per quello che è previsto oggi." (giallo), "Essenziali che non ci stanno: ..." (rosso), proposta di spostamento delle attività in ritardo.
  - Caricamento: la pagina mostra solo il titolo finché i dati non arrivano (nessun indicatore dedicato).
  - Dopo "Sposta così": avviso "Attività spostate. Le scadenze di partenza restano nella storia."
  - Dopo "Avvia" su una routine già in corso: avviso "Questa routine è già in corso."
- **Android e Windows**: stessi contenuti e stesse funzioni. Larghezza minore di 900 dp (telefono): sotto il riquadro riepilogo compaiono due chip a scelta singola "Piano" e "Priorità" e si vede una sola area alla volta (linea del tempo oppure classifica) a tutta larghezza. Larghezza di 900 dp o più (finestra Windows, tablet): la linea del tempo occupa lo spazio a sinistra e la classifica sta a destra in una colonna fissa larga 420 dp, senza chip. Il resto (barra del giorno, chip, riepilogo) sta sempre sopra a tutta larghezza.

### Proposta del mattino (riquadro nel Planner)
- **Dove si trova**: in alto nella pagina Planner, sopra la barra del giorno. Si attiva da Impostazioni > Planner con l'interruttore "Proponi il piano ogni mattina".
- **Scopo**: offre una volta al giorno il piano di oggi da confermare, senza scrivere niente nel calendario finché non si accetta.
- **Contenuto**: riquadro con sfondo "secondario" a tutta larghezza, titolo "Piano proposto per oggi", testo "Blocchi proposti: N, in tutto X. Nel calendario non entra niente finché non confermi.", pulsante pieno "Applica" e pulsante testuale "Non ora".
- **Azioni**: "Applica" fa lo stesso di "Metti nel calendario"; "Non ora" lo chiude. In entrambi i casi non riappare fino al giorno dopo.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: compare solo guardando il piano di oggi e solo se c'è qualcosa da mettere in calendario.
- **Android e Windows**: identico, cambia solo la larghezza.

### Priorità (classifica del Planner)
- **Dove si trova**: nel Planner. Telefono: chip "Priorità" sotto il riepilogo. Larghezza grande: colonna destra sempre visibile.
- **Scopo**: mostra tutte le attività candidate con il punteggio e permette di capire perché sono dentro o fuori dal piano.
- **Contenuto, azioni, stati**: vedi "Classifica" nella scheda Planner (righe con titolo, "Alle ..."/"Fuori dal piano", punteggio, "Perché", "Non oggi", sezione "Lasciate fuori oggi" con "Rimetti", stato vuoto "Nessuna attività da pianificare.").
- **Dialog e fogli collegati**: nessuno (il "Perché" si apre in linea).
- **Android e Windows**: come sopra (chip su telefono, colonna destra su finestra larga).

### Come stai e dove sei (situazione del giorno nel Planner)
- **Dove si trova**: nel Planner, sotto "Tipo di giornata".
- **Scopo**: dire al Planner quanta energia hai e dove puoi stare, per far salire o scendere le attività adatte. Vale solo per il giorno scelto; finché non si indica nulla non ha effetto.
- **Contenuto**: etichetta "Come stai e dove sei"; chip energia "Poca energia" / "Energia media" / "Molta energia"; pulsante "Dove sei: Non indicato" con freccina che apre un menu a caselle: "Casa", "Università", "Palestra", "Biblioteca", "Al computer", "Al telefono", "Online", "Senza rete", più la voce "Fatto".
- **Azioni**: tocco sul chip attivo lo toglie; il menu resta aperto durante la selezione multipla.
- **Dialog e fogli collegati**: il menu a tendina descritto sopra.
- **Stati**: nessun posto scelto = "Non indicato".
- **Android e Windows**: identico, cambia solo la larghezza (la riga va a capo su due righe se stretta).

### Disponibilità (dialog del Planner)
- **Dove si trova**: Planner > pulsante "Disponibilità" accanto ai chip del tipo di giornata.
- **Scopo**: impostare per quel tipo di giornata le ore in cui si può pianificare e quanto riempirle.
- **Contenuto, azioni, stati**: vedi "Dialog e fogli collegati" del Planner (titolo "Disponibilità: <tipo di giornata>", ore "Dalle" e "Alle", tre cursori, "Annulla", "Salva").
- **Dialog e fogli collegati**: selettore orario in formato 24 ore ("OK"/"Annulla").
- **Android e Windows**: identico (dialog centrato; su Windows il selettore orario è con campi di testo ora/minuto).

### Routine del giorno (nel Planner)
- **Dove si trova**: nel riquadro riepilogo del Planner, solo se ci sono routine in programma o già avviate in quel giorno.
- **Scopo**: scegliere per il giorno la variante della routine (Breve, Standard, Completa) senza cambiare il modello della routine, e avviarla o riprenderla.
- **Contenuto, azioni, stati**: vedi la sezione "Routine del giorno (N)" nella scheda Planner.
- **Dialog e fogli collegati**: nessuno. "Avvia" e "Riprendi" aprono la pagina di esecuzione della routine.
- **Android e Windows**: identico, cambia solo la larghezza.

### Settimana
- **Dove si trova**: Pianificazione > Settimana (Android: Menu > Settimana; Windows: barra laterale).
- **Scopo**: distribuire le attività sui giorni della settimana, vedendo per ogni giorno il carico rispetto al tempo disponibile, e sistemare quelle ancora senza giorno.
- **Contenuto** (dall'alto):
  - Titolo "Settimana".
  - Barra settimana: pulsante con bordo "Questa settimana", freccia sinistra ("Settimana precedente"), freccia destra ("Settimana successiva"), a destra il periodo (per esempio "23 – 29 novembre 2026" o "30 nov – 6 dic 2026").
  - Riquadro proposta (sfondo chiaro). Tre varianti: settimana passata, testo "Questa settimana è passata: puoi solo guardarla."; nessuna proposta, pulsante pieno "Distribuisci le attività" (disabilitato se non ci sono attività senza giorno); proposta presente, testo "Proposta da rivedere: N attività nei giorni con più spazio." con pulsante pieno "Metti nei giorni" e pulsante con bordo "Scarta la proposta".
  - Telefono: chip "Giorni" e "Da pianificare (N)".
  - Elenco dei sette giorni (da lunedì a domenica), uno per scheda:
    - Intestazione: data lunga ("lunedì 23 novembre"; oggi in grassetto, giorni passati in grigio) e a destra un pulsante testuale con freccina che mostra il tipo di giornata (Normale, Studio, Allenamento, Libera, Recupero, Poco tempo, In viaggio) e apre un menu con le sette voci (disabilitato nei giorni passati).
    - Barra di avanzamento orizzontale (giallastra se sovraccarico, altrimenti colore primario) e testo "Impegni 2 h. Attività 3 h su 5 h disponibili." (giorni futuri e oggi).
    - Avviso con triangolo giallo "Mancano X" se sovraccarico.
    - Se vuoto: "Nessuna attività in questo giorno."
    - Righe attività: titolo (massimo 2 righe) e sotto "45 min" oppure "45 min · Proposta" (in colore primario se è una proposta), a destra pulsante testuale "Sposta" che apre un menu con i giorni da oggi in avanti (data lunga) e in fondo "Togli dalla settimana".
  - In fondo ai giorni: eventuale testo "Settimana pianificata. Puoi sempre cambiare i giorni.", campo di testo a più righe "Obiettivi e note della settimana" e pulsante pieno "Settimana pianificata".
  - Elenco "Senza giorno" (se c'è una proposta si intitola "Non ci stanno questa settimana"): righe attività con titolo e sotto "30 min · giovedì 26 novembre · 70 punti" (durata, scadenza se c'è, punteggio) e pulsante testuale "Scegli il giorno" con menu dei giorni da oggi in avanti.
- **Azioni**: tocco su una riga attività apre la scheda dell'attività; "Distribuisci le attività" crea la proposta (le righe proposte compaiono nei giorni con "· Proposta"); "Metti nei giorni" la applica (avviso "Giorni aggiornati" con "Annulla"); "Scarta la proposta" la cancella; "Sposta"/"Scegli il giorno" spostano una singola attività; "Togli dalla settimana" la toglie dal giorno; "Settimana pianificata" salva il testo e segna la settimana come pianificata (avviso "Pianificazione salvata"). Frecce e "Questa settimana" cambiano settimana; una settimana passata si può solo guardare.
- **Dialog e fogli collegati**: nessuna finestra. Solo menu a tendina: tipo di giornata, "Sposta"/"Scegli il giorno".
- **Stati**:
  - Vuoto: "Nessuna attività in questo giorno." (per giorno) e "Ogni attività aperta ha già un giorno." (elenco senza giorno).
  - Settimana passata: "Questa settimana è passata: puoi solo guardarla." e tipo di giornata disabilitato.
  - Sovraccarico: barra gialla e "Mancano X".
  - Caricamento: solo il titolo finché i dati non arrivano.
- **Android e Windows**: sotto 900 dp (telefono) si vede un solo elenco alla volta, scelto dai chip "Giorni" e "Da pianificare (N)". Da 900 dp in su (finestra Windows) i giorni stanno a sinistra e "Senza giorno" / "Non ci stanno questa settimana" in una colonna a destra larga 400 dp, senza chip. Il resto identico.

### Revisione
- **Dove si trova**: Pianificazione > Revisione (Android: Menu > Revisione; Windows: barra laterale). Si usa in genere la sera.
- **Scopo**: rivedere la giornata (di solito oggi) con i numeri veri, spostare le attività rimaste indietro, scegliere il tipo di giornata di domani e chiudere con un voto e una nota.
- **Contenuto** (dall'alto; colonna centrata larga al massimo 720 dp):
  - Titolo "Revisione".
  - Barra del giorno: "Oggi", freccia sinistra, freccia destra (disabilitata se il giorno è oggi o oltre), data lunga a destra.
  - Se già fatta: riquadro con sfondo secondario e icona (cerchio con spunta se chiusa, "i" se saltata) con testo "Revisione chiusa." oppure "Revisione saltata. Puoi farla lo stesso quando vuoi."
  - Se non c'è nulla: "Niente da rivedere per questo giorno."
  - Intestazione "Com'è andata, in numeri" e riquadro con pastiglie: "Piano: 3 fatte su 5" (solo se c'è un piano), "Tempo registrato: 2 h 10 min", "In Focus: 45 min" (se > 0), "Interruzioni: 2" (se > 0), "Routine: 1 su 2" (se attese). Sotto, righe di testo: "Tempo registrato rispetto ai blocchi del piano: 80 per cento" e "Tempo effettivo rispetto alle stime: 120 per cento" (solo se calcolabili).
  - Sezione "Rimaste indietro" (se ce ne sono) con a destra pulsante testuale "Sposta tutte a domani"; righe con icona cerchio con spunta grigia, titolo e pulsanti testuali "Domani" e, se l'attività ha un giorno pianificato, "Togli la data".
  - Sezione "Nel piano": righe attività con icona cerchio con spunta (verde se fatta, grigia se da fare) e titolo.
  - Sezione "Fatte fuori dal piano": stesse righe.
  - Sezione "Fuori programma": righe titolo + durata a destra (per il tempo registrato su cose non in attività).
  - Sezione "Stime": righe titolo + "Stima 30 min, effettivo 45 min".
  - Sezione "Domani": etichetta "Tipo di giornata", chip "Normale", "Studio", "Allenamento", "Libera", "Recupero", "Poco tempo", "In viaggio" e pulsante testuale "Apri il Planner".
  - Sezione "Com'è andata": testo "Voto alla giornata, da 1 a 5", cinque chip numerati 1-5 (un secondo tocco toglie il voto), campo a più righe "Note per te", pulsante pieno "Chiudi la revisione" e, se non ancora fatta, pulsante con bordo "Salta".
- **Azioni**: tocco su una riga attività apre l'attività; "Domani" e "Sposta tutte a domani" pianificano per il giorno dopo (avviso "Spostate a domani" con "Annulla"); "Togli la data" (avviso "Data tolta" con "Annulla"); "Chiudi la revisione" (avviso "Revisione salvata"); "Salta" (avviso "Revisione saltata"); "Apri il Planner" porta al Planner.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: vuoto "Niente da rivedere per questo giorno."; chiusa "Revisione chiusa."; saltata "Revisione saltata. Puoi farla lo stesso quando vuoi."; le icone di spunta distinguono fatte e da fare. Non si può andare oltre oggi.
- **Android e Windows**: identico, cambia solo la larghezza (colonna centrata su finestra larga, a tutta larghezza su telefono).

### Calendario
- **Dove si trova**: Pianificazione > Calendario (Android: Menu > Calendario; Windows: barra laterale). Si raggiunge anche dalla scheda "Oggi" (sezione "In calendario oggi", pulsante di apertura "Apri il calendario") toccando un evento, e da un blocco del Planner. Si apre anche quando si trasforma una voce della Inbox in evento.
- **Scopo**: il calendario dell'app, con eventi, blocchi per le attività, scadenze, attività pianificate, routine e cosa è stato fatto davvero (dal timer), più gli eventi di Google Calendar se collegato.
- **Contenuto** (dall'alto):
  - Titolo "Calendario" e a destra il pulsante tonale con icona "+" "Nuovo".
  - Barra di navigazione: pulsante con bordo "Oggi", freccia sinistra ("Periodo precedente"), freccia destra ("Periodo successivo"), periodo corrente a destra (per esempio "giovedì 26 novembre 2026", "23 – 29 novembre 2026", "30 nov – 6 dic 2026", "novembre 2026").
  - Riga di chip a scelta singola: "Giorno", "3 giorni", "Settimana", "Mese", "Agenda", e il pulsante testuale "Filtri" ("Nascondi filtri" quando aperti).
  - Se aperti i filtri: chip a scelta multipla (accesi = visibili) "Eventi", "Blocchi", "Attività", "Routine", "Fatto davvero".
  - Area principale, secondo la vista (vedi sotto).
- **Colori e aspetto degli elementi** (uguali in tutte le viste): evento = colore scelto dall'utente (testo nero o bianco secondo la luminosità); blocco = colore primario chiaro; margine e spostamento = grigio chiaro; scadenza = giallo trasparente, scadenza rigida = rosso trasparente; attività pianificata = colore secondario chiaro; routine = colore terziario chiaro; fatto davvero = verde trasparente; evento Google = colore del suo calendario (o primario), "libero" su Google = versione molto più chiara. Cose fatte (attività, routine) barrate e sbiadite. Evento con "Non presente" = più trasparente con la scritta "Non presente".
- **Vista Giorno, 3 giorni e Settimana (griglia oraria)**:
  - Intestazione dei giorni: nella vista Giorno una sola colonna col nome lungo ("giovedì 26 novembre"); nelle altre le colonne hanno sigla ("lun", "mar"...) e sotto il numero del giorno in un cerchio (pieno colore primario per oggi). Toccando l'intestazione si apre quel giorno in vista Giorno.
  - Riga "tutto il giorno" (solo se ci sono elementi): fino a 3 etichette per colonna e poi "+N" cliccabile.
  - Griglia con ore a sinistra da "01:00" a "23:00", una riga sottile per ora (altezza 56 dp per ora), linea orizzontale spessa in colore primario per l'ora attuale nella colonna di oggi. Scorrimento verticale; all'apertura la griglia si posiziona un'ora prima di adesso (se oggi è visibile) altrimenti alle 07:00.
  - Ogni elemento è un rettangolo arrotondato colorato che riempie la sua fascia oraria (altezza minima 20 minuti) con titolo (2 righe), eventuale "Non presente" e orario "09:00 – 10:30"; gli elementi sovrapposti si dividono la larghezza in colonne affiancate. Un elemento a cavallo della mezzanotte mostra "23:00 – 01:00 (27 nov)".
  - All'apertura la vista predefinita è "Settimana" se la finestra è larga almeno 720 dp, altrimenti "3 giorni"; poi vale l'ultima scelta fatta.
- **Vista Mese**: intestazione con le sigle dei giorni (lun-dom), poi 6 settimane (42 celle) con il numero del giorno in un cerchio (pieno per oggi, grigio per i giorni di altri mesi). Ogni cella mostra fino a 3 etichette di una riga col colore dell'elemento e "+N" per gli altri. Toccando una cella si apre quel giorno in vista Giorno.
- **Vista Agenda**: elenco dei prossimi 30 giorni, solo i giorni con qualcosa. Per ogni giorno intestazione ("giovedì 26 novembre", in colore primario se oggi) e righe: a sinistra l'orario ("09:00 – 10:30" o "Tutto il giorno"), un pallino del colore, titolo (2 righe) e sotto "Evento · Aula 3" (tipo e luogo), a destra un'icona di frecce circolari (Si ripete) se ricorrente. Tipi mostrati: "Evento", "Blocco", "Margine", "Spostamento", "Scadenza", "Scadenza rigida", "Pianificata", "Routine", "Fatto", "Google Calendar", "Google Calendar, libero".
- **Azioni**:
  - Tocco su un elemento: evento dell'app e evento Google aprono il rispettivo editor; attività con scadenza o pianificata aprono la scheda attività; routine apre la pagina Routine; "Fatto davvero" apre il Timer.
  - Tocco su uno spazio libero della griglia (giorno, 3 giorni, settimana): apre "Nuovo" con inizio sulla mezz'ora sotto il dito (non nel passato di oggi).
  - Pulsante "Nuovo": apre l'editor evento vuoto.
  - "Oggi", frecce: spostano di un periodo (1 giorno, 3 giorni, 1 settimana, 1 mese, 30 giorni per l'agenda).
  - Spostare: pressione lunga su un evento, blocco, margine o spostamento (non ricorrenti) e trascinamento a un altro orario o giorno (scatti di 15 minuti); anche gli eventi Google modificabili senza invitati. Con la tastiera su Windows: elemento selezionato e Alt + frecce su/giù (15 minuti) o sinistra/destra (un giorno). Per lettori di schermo azioni "Anticipa di 15 minuti", "Posticipa di 15 minuti", "Sposta al giorno prima", "Sposta al giorno dopo". Dopo lo spostamento avviso "Evento spostato" con "Annulla"; se finisce sopra un impegno vero (evento, evento Google, spostamento) avviso "Spostato sopra un impegno: Esame" con "Annulla".
  - Gli elementi di tipo scadenza, pianificata, routine, fatto, e gli eventi che si ripetono non si trascinano.
  - Scelta della vista e filtri sono ricordati tra una sessione e l'altra.
- **Dialog e fogli collegati**: vedi le schede "Editor evento", "Editor evento Google", "Scelta ambito di modifica", "Conferma sovrapposizioni" e "Ospiti".
- **Stati**:
  - Vuoto: nella vista Agenda "Niente in programma in questi giorni."; nelle altre viste la griglia è semplicemente vuota.
  - Caricamento: sotto il titolo e il pulsante "Nuovo" non appare nulla finché lo stato non è pronto.
  - Offline: gli eventi dell'app restano; gli eventi Google si vedono dalla copia locale (da verificare se c'è un indicatore esplicito).
- **Android e Windows**: stesse viste e stessi filtri. Telefono: se si apre un evento l'editor prende tutta la pagina (il tasto Indietro lo chiude); vista predefinita "3 giorni" sotto 720 dp. Windows e finestre larghe: vista predefinita "Settimana" da 720 dp; da 1000 dp in su l'editor si apre in una colonna a destra larga 440 dp affiancata al calendario, che resta visibile. Trascinamento col mouse (tenere premuto) e scorciatoia Alt + frecce solo su Windows (da verificare l'effetto con tastiera esterna su Android). Il calendario Google e il suo colore sono gli stessi.

### Vista Giorno, 3 giorni, Settimana (griglia oraria)
- **Dove si trova**: Calendario, chip "Giorno", "3 giorni" o "Settimana". Un'altra griglia a una colonna è usata nel Planner per la giornata.
- **Scopo**: vedere gli impegni sulle ore, spostarli, crearne di nuovi toccando.
- **Contenuto, azioni, stati**: descritti nella scheda "Calendario" (intestazioni, riga "tutto il giorno" con "+N", ore, linea dell'ora attuale, elementi affiancati se sovrapposti, trascinamento).
- **Dialog e fogli collegati**: editor evento (vedi sotto).
- **Android e Windows**: stessa griglia; cambia solo il numero di colonne predefinito (3 giorni sotto 720 dp, settimana oltre).

### Conflitti e sovrapposizioni (pannello nell'editor)
- **Dove si trova**: dentro l'editor evento (locale e Google), sotto le righe "Inizio" e "Fine".
- **Scopo**: avvisare, mentre si scelgono gli orari, con cosa l'evento si sovrappone e proporre orari liberi della stessa durata.
- **Contenuto**: riga con icona triangolo rosso "Si sovrappone a un impegno: Esame, Dentista" per gli impegni veri (eventi, eventi Google, spostamenti) che si accavallano per più di 15 minuti; riga con icona "i" gialla "Si sovrappone a: Blocco studio, Routine mattina" per il resto (blocchi, routine, margini); poi, se ci sono orari liberi, il testo "Orari liberi della stessa durata" e fino a tre pulsanti a pillola (per esempio "oggi, 15:00–16:00", "domani, 09:00–10:00"): il primo più tardi nella giornata, il più vicino prima, lo stesso orario del giorno dopo (o il primo libero di quel giorno); stanno nelle ore disponibili del Planner.
- **Azioni**: tocco su un orario proposto sposta l'evento in quell'orario. Il pannello si aggiorna dopo un breve ritardo (150 ms) mentre si cambiano gli orari.
- **Dialog e fogli collegati**: vedi "Conferma sovrapposizioni".
- **Stati**: se non ci sono sovrapposizioni il pannello non compare.
- **Android e Windows**: identico.

### Conferma sovrapposizioni
- **Dove si trova**: compare premendo "Salva" nell'editor evento (locale o Google) quando l'orario si sovrappone, secondo l'impostazione scelta.
- **Scopo**: chiedere conferma prima di salvare sopra altri impegni.
- **Contenuto**: finestra di dialogo con titolo "Salvo con sovrapposizioni?", testo "Questo orario si sovrappone a Esame. Puoi salvarlo lo stesso oppure scegliere uno degli orari liberi.", pulsanti "Salva lo stesso" e "Annulla".
- **Azioni**: "Salva lo stesso" prosegue (e, se l'evento si ripete, passa poi alla scelta dell'ambito); "Annulla" torna all'editor.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: con la scelta "Nessuna" nelle impostazioni la finestra non compare; con "Solo gravi" compare solo per le sovrapposizioni oltre i 15 minuti con eventi, eventi Google e spostamenti; con "Tutte" anche per blocchi e routine.
- **Android e Windows**: identico (dialog centrato).

### Editor evento (evento locale, con ricorrenze)
- **Dove si trova**: Calendario > pulsante "Nuovo", tocco su una fascia libera, tocco su un evento esistente; Planner > tocco su un evento nella linea del tempo (porta al Calendario). Si apre anche dalla Inbox per trasformare una voce in evento (campi precompilati).
- **Scopo**: creare, modificare ed eliminare eventi, blocchi per le attività, margini e spostamenti dell'app, anche ripetuti.
- **Contenuto** (nell'ordine; su finestra stretta tutto in una colonna, su finestra larga a due colonne):
  - Barra in alto: freccia indietro a sinistra ("Chiudi"), a destra icona cestino ("Elimina", solo per eventi già salvati) e pulsante pieno "Salva".
  - Scheda "Calendario" (solo per un evento nuovo e se esiste almeno un calendario Google modificabile): chip "Solo MyRoutines" e un chip per ogni calendario Google con pallino colorato; scegliendo un calendario Google si passa all'editor Google.
  - Colonna sinistra (campi di ogni volta):
    - Campo grande "Titolo".
    - Scheda con "Tipo" e chip a scelta singola "Evento", "Blocco", "Margine", "Spostamento". Se "Blocco": riga "Attività" con pulsante testuale "Scegli un'attività" (o il titolo scelto) che apre un menu con le attività; pulsante "Apri l'attività" se già scelta; testo "Il blocco riserva tempo per l'attività. Non cambia la sua scadenza." Se il blocco è legato a un obiettivo ed è già salvato: testo "Il Planner ha messo questo blocco per un obiettivo indietro. Quando l'hai fatto, segnalo: il tempo conta per l'obiettivo." e pulsante con bordo, icona cerchio con spunta, "Segna come fatto" (avviso "Tempo registrato per l'obiettivo").
    - Scheda orari: riga "Tutto il giorno" con interruttore; riga "Inizio" con pulsante data (per esempio "oggi", "gio 26 nov") e, se non è tutto il giorno, pulsante ora (per esempio "09:00"); riga "Fine" idem. Spostando l'inizio la durata si mantiene. Sotto, il pannello conflitti.
    - Scheda "Ripeti": chip "Mai", "Ogni giorno", "Ogni settimana", "Ogni mese", "Ogni anno". Se ripete: riga "Ogni 2 settimane" (o "Ogni giorno", "Ogni 3 mesi"...) con due frecce (giù = "Più spesso", su = "Meno spesso", intervallo da 1 a 99); per "Ogni settimana" chip dei giorni "lun" "mar" "mer" "gio" "ven" "sab" "dom" a scelta multipla; riga "Fino al" con pulsante testuale "Senza fine" (o la data) e, se c'è la data, icona "x" ("Togli la data di fine") che toglie la fine; il tocco sulla data apre il selettore di data.
  - Colonna destra (dettagli occasionali):
    - Scheda "Promemoria" con titolo "Promemoria", righe (icona campanella o triangolo se importante, testo tipo "10 minuti prima", icona "x" "Togli promemoria") e pulsante testuale con "+" "Aggiungi promemoria". Se i promemoria sono spenti: "I promemoria sono disattivati su questo dispositivo: li riattivi in Impostazioni." Dialog "Nuovo promemoria" (chip di quantità, campi "Quanto prima" con unità "Minuti", "Ore", "Giorni", "Giorni prima", "Alle ...", interruttore "Importante" con "Suona anche nelle ore di silenzio", ripetizione; pulsanti "Aggiungi" e "Annulla").
    - Scheda con campo "Luogo"; per i soli eventi, selettore "Colore" (cerchi colorati con spunta sul selezionato) e "Partecipi" con chip "Presente", "Non presente", "Non sicuro".
    - Campo a più righe "Note".
    - Scheda "Progetto" con pulsante con bordo "Nessun progetto" (o il nome) che apre un menu con "Nessun progetto" e i progetti: collega l'evento a un progetto.
- **Azioni**: "Salva" salva (con eventuale conferma sovrapposizioni e scelta ambito se ricorrente) e chiude con avviso "Evento salvato"; "Elimina" chiede l'ambito se ricorrente, poi avviso "Evento eliminato" con "Annulla"; tocco su una data apre un selettore di data, su un'ora un selettore orario; cambiare il tipo a qualcosa che non sia "Blocco" scollega attività e obiettivo.
- **Dialog e fogli collegati**: selettore di data (calendario Material con "OK" e "Annulla"); selettore orario (titolo "Inizio"/"Fine", campi ora e minuti 24 ore, "OK"/"Annulla"); "Modifichi un evento che si ripete" / "Elimini un evento che si ripete" (vedi scheda dedicata); "Salvo con sovrapposizioni?"; "Nuovo promemoria".
- **Stati**:
  - Errori mostrati come avviso: "Scrivi un titolo.", "La fine deve venire dopo l'inizio.", "Scegli almeno un giorno della settimana.", "La ripetizione deve finire dopo l'inizio.", "Scegli un intervallo tra 1 e 99."
  - Il pulsante "Salva" è disabilitato finché l'editor non ha caricato la bozza.
  - Evento che si ripete: al salvataggio o all'eliminazione compare la scelta dell'ambito.
- **Android e Windows**: telefono (e finestre sotto 1000 dp): l'editor occupa la pagina intera, il tasto Indietro lo chiude, tutte le schede in una colonna scorrevole. Windows con finestra da 1000 dp: l'editor è una colonna a destra larga 440 dp accanto al calendario. All'interno, se la colonna è larga almeno 1000 dp, due colonne (sinistra: titolo, tipo, orari, sovrapposizioni, ripetizione; destra: promemoria, luogo, colore, presenza, note, progetto); altrimenti una colonna.

### Editor evento Google
- **Dove si trova**: Calendario > tocco su un evento Google, oppure "Nuovo" scegliendo un calendario Google nella scheda "Calendario" dell'editor locale.
- **Scopo**: modificare o creare un evento su Google Calendar (se il calendario è modificabile e l'evento è dell'utente), oppure consultarlo in sola lettura, copiarlo in MyRoutines o importarlo.
- **Contenuto** (colonna scorrevole, larghezza massima 640 dp):
  - Barra: freccia indietro ("Chiudi"), icona cestino "Elimina" (solo se modificabile e già esistente), pulsante pieno "Salva" (solo se modificabile).
  - Riga del calendario: per un evento nuovo, scheda "Calendario" con chip "Solo MyRoutines" e calendari Google (pallino colorato); per un evento esistente con più calendari modificabili, scheda "Calendario" con un chip per calendario (cambiare calendario sposta l'evento; non vale per le singole volte di una serie); altrimenti una riga con pallino e "Da Google Calendar · Nome del calendario".
  - Scheda "Progetto" (solo per eventi Google già importati nell'app).
  - Campi se modificabile: "Titolo"; scheda orari ("Tutto il giorno", "Inizio", "Fine" come nell'editor locale); se è una volta di una serie, scheda della ripetizione con chip "Ogni giorno", "Ogni settimana", "Ogni mese", "Ogni anno", intervallo con frecce, giorni della settimana, per le serie mensili i chip "Giorno del mese" con "Primo", "Secondo", "Terzo", "Quarto", "Quinto", "Ultimo" e "Ultimo giorno feriale", "Posizione tra i giorni scelti" con chip "Posizione 1".."Posizione 5" e "Posizione -1".."Posizione -5", "Numero di volte" con testo "Dopo l'ultima occorrenza la serie termina.", "Fino al" con "Senza fine"; sotto il testo "Al salvataggio scegli se cambiare solo questo evento o tutti. Una nuova ripetizione vale per tutti; cambiare "tutto il giorno" vale solo per questo." Se la regola non è rappresentabile: "Questa ripetizione usa una regola che l'app non riesce a rappresentare. Cambiala da Google Calendar."; pannello conflitti; scheda "Luogo"; campo "Note"; pulsante con bordo, icona freccia in uscita, "Apri in Google Calendar"; pulsante con bordo "Copia in MyRoutines" (diventa "Copiato in MyRoutines" e disabilitato dopo l'uso); se l'evento è già nell'app, pulsante con bordo "Importa e mantieni aggiornata" (poi "Importata e mantenuta aggiornata", disabilitato).
  - In sola lettura (calendario non modificabile o evento di altri o compleanni): scheda con titolo grande (o "(senza titolo)"), riga "gio 26 nov · 09:00 – 10:00" (o "· Tutto il giorno"), luogo, note e il testo "Questo evento si cambia solo da Google Calendar: il calendario è in sola lettura per l'app, oppure l'evento è di qualcun altro." Se i dettagli sono nascosti dalle impostazioni del calendario: "I dettagli sono nascosti dalle impostazioni di questo calendario." (in tal caso niente copia/importazione). Poi i pulsanti "Apri in Google Calendar", "Copia in MyRoutines" e, se importabile, "Importa e mantieni aggiornata".
- **Azioni**: "Salva" salva su Google (poi eventuale scelta dell'ambito e avviso agli invitati); "Elimina" elimina (con avviso agli invitati se ci sono) con avviso "Evento eliminato" e "Annulla"; "Apri in Google Calendar" apre il collegamento nel browser; spostamento per trascinamento direttamente nel calendario per gli eventi senza invitati.
- **Dialog e fogli collegati**: "Salvo con sovrapposizioni?" come sopra; "Modifichi un evento che si ripete" con le sole scelte possibili (se nessuna è possibile, il testo "Ripetizione e "tutto il giorno" (o il giorno di una serie con una regola che l'app non riconosce) non si possono cambiare insieme. Annulla una delle due modifiche.") e, se compare "Questo e i successivi", la nota "Con Questo e i successivi, le modifiche fatte a singole volte successive si perdono. Le volte eliminate restano eliminate."; avviso agli invitati (vedi "Ospiti").
- **Stati**: sola lettura (testo sopra), dettagli nascosti, evento già copiato o importato (pulsante disabilitato), "Salva" disabilitato fino al caricamento della bozza. Errori come avvisi ("Scrivi un titolo.", "La fine deve venire dopo l'inizio.").
- **Android e Windows**: telefono: pagina intera, tasto Indietro chiude. Finestra da 1000 dp: colonna a destra larga 440 dp accanto al calendario. Contenuto identico.

### Ospiti (avviso nell'editor Google)
- **Dove si trova**: quando si salva o si elimina un evento Google che ha invitati.
- **Scopo**: avvisare che Google manderà un messaggio agli invitati.
- **Contenuto**: finestra di dialogo con titolo "C'è un invitato" o "Ci sono 3 invitati", testo "Google manderà agli invitati l'aggiornamento dell'evento. Salvo lo stesso?" (salvataggio) oppure "Google avviserà gli invitati che l'evento è annullato. Lo elimino lo stesso?" (eliminazione); pulsanti "Salva" o "Elimina" e "Annulla".
- **Azioni**: il pulsante conferma l'operazione; "Annulla" chiude senza fare nulla. Non c'è una lista dei nomi degli invitati nell'interfaccia (da verificare se mostrata altrove). Gli eventi con invitati non si trascinano: si spostano dall'editor.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: compare solo se ci sono invitati.
- **Android e Windows**: identico (dialog centrato).

### Scelta ambito di modifica (eventi che si ripetono)
- **Dove si trova**: premendo "Salva" o "Elimina" su un evento che si ripete (editor locale o Google).
- **Scopo**: decidere a quali volte della serie si applica la modifica o l'eliminazione.
- **Contenuto**: finestra di dialogo con titolo "Modifichi un evento che si ripete" (salvataggio) o "Elimini un evento che si ripete" (eliminazione), tre pulsanti testuali in colonna "Solo questo", "Questo e i successivi", "Tutti" (nell'editor Google solo quelle possibili), e in basso il pulsante testuale "Annulla".
- **Azioni**: toccare una scelta applica subito; "Annulla" chiude.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: se per un evento Google nessuna scelta è possibile, il dialog mostra il testo di spiegazione al posto dei pulsanti (vedi editor Google).
- **Android e Windows**: identico (dialog centrato).

### Collegamento a attività e progetto (nell'editor evento)
- **Dove si trova**: editor evento locale. L'attività solo per il tipo "Blocco", il progetto sempre (anche per eventi Google già importati).
- **Scopo**: legare un blocco alla sua attività (il titolo si precompila con quello dell'attività se vuoto) e collegare un evento a un progetto.
- **Contenuto**: riga "Attività" con pulsante testuale "Scegli un'attività" (o titolo) che apre un menu con l'elenco delle attività, e pulsante testuale "Apri l'attività" una volta scelta; scheda "Progetto" con pulsante "Nessun progetto" (o nome) che apre un menu con "Nessun progetto" e i progetti.
- **Azioni**: "Apri l'attività" chiude l'editor e apre la scheda attività; scegliere un progetto lo collega all'evento.
- **Dialog e fogli collegati**: i due menu a tendina.
- **Stati**: senza attività scelta: "Scegli un'attività"; senza progetto: "Nessun progetto".
- **Android e Windows**: identico, cambia solo la larghezza.

### Impostazioni del Planner
- **Dove si trova**: Impostazioni > Planner (descrizione: "Piano del mattino, stile del punteggio e pesi dei fattori.").
- **Scopo**: scegliere se proporre il piano ogni mattina e come pesare i fattori del punteggio che ordina le attività.
- **Contenuto**:
  - Interruttore con titolo "Proponi il piano ogni mattina" e sotto "Una volta al giorno il Planner ti mostra il piano di oggi da confermare. Vale solo su questo dispositivo."
  - Titolo "Stile del punteggio" e testo "Scegli quanto pesa ogni gruppo di fattori nel punteggio del Planner."
  - Pulsanti segmentati a scelta singola: "Bilanciato", "Prima le scadenze", "Prima gli obiettivi". Se i cursori sono stati toccati compare sotto la scritta "Personalizzato".
  - Pulsante testuale "Avanzate" (poi "Nascondi avanzate") che mostra quattro cursori con valore a destra (per esempio "100%"), da 0% a 200% a passi del 10%: "Scadenze", "Priorità", "Obiettivi", "Contesto ed energia".
- **Azioni**: scegliere uno stile imposta i cursori; muovere un cursore porta lo stile a "Personalizzato". Lo stile "Prima le scadenze" porta le scadenze al 150% e gli obiettivi al 60%; "Prima gli obiettivi" porta gli obiettivi al 200% e le scadenze all'80%.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: nessuno stato vuoto; l'interruttore è spento all'inizio.
- **Android e Windows**: stesso contenuto nella pagina impostazioni (colonna di larghezza massima 720 dp). Su Windows l'impostazione è nella barra laterale delle impostazioni; su telefono è una pagina intera raggiungibile dalla lista delle impostazioni.

### Impostazioni del calendario: Conferma per sovrapposizioni
- **Dove si trova**: Impostazioni > Google Calendar (categoria Calendario), sopra la connessione a Google.
- **Scopo**: scegliere quando gli editor degli eventi chiedono conferma prima di salvare sopra altri impegni (vale per eventi dell'app e per eventi Google, ed è condiviso con gli altri dispositivi).
- **Contenuto**: titolo "Conferma per sovrapposizioni"; tre opzioni con pulsante radio, titolo e sottotitolo: "Solo gravi" ("Chiede conferma per eventi, eventi Google e spostamenti che si sovrappongono per più di 15 minuti.") scelta di default, "Tutte" ("Chiede conferma anche per sovrapposizioni lievi, per esempio con blocchi o routine."), "Nessuna" ("Non chiede conferma. Gli avvisi e gli orari liberi restano visibili."); in fondo, in piccolo: "La scelta si sincronizza con gli altri dispositivi collegati."
- **Azioni**: tocco su una riga seleziona l'opzione.
- **Dialog e fogli collegati**: nessuno (il dialog di conferma è descritto in "Conferma sovrapposizioni").
- **Stati**: nessuno stato vuoto.
- **Android e Windows**: identico, cambia solo la larghezza.

### Scheda "In calendario oggi" (riquadro nella schermata Oggi)
- **Dove si trova**: schermata Oggi, in una sezione dedicata; non è una schermata propria.
- **Scopo**: mostrare gli eventi di oggi e portare al Calendario.
- **Contenuto**: intestazione di sezione "In calendario oggi" e righe nello stesso stile dell'Agenda (orario, pallino colore, titolo, tipo e luogo, icona "Si ripete" se ricorrente). Il testo "Apri il calendario" è disponibile come etichetta di apertura.
- **Azioni**: tocco su una riga apre il Calendario.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: se non c'è niente oggi la sezione non compare.
- **Android e Windows**: identico, cambia solo la larghezza.

## Routine e Timer

### Elenco Routine
- **Dove si trova**: Android: Menu, voce "Routine". Windows: barra laterale, gruppo Pianificazione, voce "Routine". Si apre anche toccando una routine nella sezione "Routine di oggi" della pagina Oggi, dal Planner e dal Calendario.
- **Scopo**: mostra tutte le routine con il loro stato di oggi e permette di avviarle, riprenderle, saltarle o aprirle per modificarle.
- **Contenuto**:
  - Intestazione con il titolo "Routine" a sinistra e a destra il pulsante tonale con icona più "Nuova routine".
  - Una scheda per ogni routine (fondo grigio chiaro, angoli arrotondati; la scheda selezionata ha bordo colore principale, solo nella disposizione larga):
    - Nome della routine (massimo due righe).
    - Riga grigia con elementi separati da un puntino centrale: tipo ("Mattina", "Sera", "Studio", "Allenamento", "Preparazione", "Revisione", "Lavoro", "Abitudine", "Checklist", "Altro"), giorni ("Ogni giorno", "Nei giorni feriali", "Nel fine settimana", "lun, mer, ven", "Ogni 3 giorni", "Nei giorni feriali, ogni 2 settimane", "Solo quando la avvii"), orario indicativo (per esempio "07:00"), durata stimata della variante di solito (per esempio "25 min", "1 h 5 min"), "di solito 20 min" (compare dopo almeno tre esecuzioni completate).
    - Riga di stato in colore principale: "In programma oggi", "In corso: 2 di 5 passi", "Fatta oggi", "Fatta in parte oggi", "Saltata oggi", "Interrotta oggi".
    - Se è una copia collegata e l'origine è cambiata: riga in colore principale "La routine di origine è cambiata".
    - Riga della serie (solo se la routine ha giorni o un obiettivo settimanale): "Serie: 4 · record 9 · 5 negli ultimi 7 giorni", oppure con obiettivo settimanale "Settimana: 2 di 3 · 6 settimane di fila".
    - Pulsanti: se è in corso, pulsante pieno "Riprendi". Altrimenti (solo se ha almeno un passo vero e proprio, non solo fasi): pulsante pieno con triangolo "Avvia" (usa la variante di solito), pulsante testuale "Variante" con freccia in giù che apre un menu, e, se è in programma oggi e non ha ancora un esito, pulsante testuale "Salta oggi".
  - Menu a tendina "Variante": tre voci "Breve", "Standard", "Completa", ciascuna con la durata se nota (per esempio "Breve · 10 min").
  - In fondo un po' di spazio vuoto per non finire sotto i pulsanti fluttuanti.
- **Azioni**: tocco sulla scheda apre l'editor di quella routine; "Avvia" apre direttamente l'esecuzione; "Riprendi" riapre l'esecuzione in corso; "Salta oggi" toglie la routine dalla giornata (stato "Saltata oggi"); "Nuova routine" apre l'editor vuoto. Nessun trascinamento o scorrimento laterale.
- **Dialog e fogli collegati**: nessuno direttamente; le azioni aprono editor o esecuzione.
- **Stati**: vuoto: "Nessuna routine. Creane una per la mattina, lo studio o l'allenamento: passi, varianti e giorni li decidi tu." Messaggi: "Questa routine è già in corso." (se si preme Avvia su una già attiva), "Routine eliminata. Lo storico resta." (dopo l'eliminazione, con Annulla da verificare). Nessuno stato di errore dedicato.
- **Android e Windows**: Android: elenco a pagina intera; toccando una routine o Avvia, l'editor o l'esecuzione sostituiscono l'elenco e il gesto/tasto indietro torna all'elenco. Windows (larghezza almeno 1000 dp): due colonne, elenco a sinistra (circa il 46 per cento, massimo 580 dp) e a destra l'editor, l'esecuzione o lo storico della routine scelta; finché non si sceglie nulla la colonna destra mostra "Scegli una routine da modificare o avviala." Sotto i 1000 dp anche su Windows si comporta come su Android.

### Routine di oggi (sezione nella pagina Oggi)
- **Dove si trova**: dentro la pagina Oggi (Android: voce Oggi della barra in basso; Windows: voce Oggi della barra laterale), sotto le altre sezioni.
- **Scopo**: mostrare e far partire al volo le routine in programma oggi o in corso.
- **Contenuto**: titolo di sezione "Routine di oggi" e le stesse schede dell'elenco Routine, ma senza riga della serie (stessi pulsanti "Avvia", "Variante", "Salta oggi", "Riprendi"). Larghezza massima 720 dp.
- **Azioni**: tocco sulla scheda apre la sezione Routine; Avvia o Riprendi aprono direttamente l'esecuzione.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: se non c'è nessuna routine di oggi la sezione non compare affatto.
- **Android e Windows**: identico, cambia solo la larghezza.

### Editor routine (Nuova routine / Modifica routine)
- **Dove si trova**: dall'elenco Routine, toccando una routine o "Nuova routine"; anche dalla conversione di una voce dell'Inbox in routine (i campi arrivano precompilati). Dopo il salvataggio resta aperto sulla routine salvata.
- **Scopo**: definire una routine: nome, tipo, giorni, orario, promemoria, regole di completamento, serie, trigger, passi, note, copie collegate.
- **Contenuto** (colonna scorrevole, larghezza massima 760 dp, schede grigie raggruppate):
  - Riga in alto: freccia indietro a sinistra (descrizione "Chiudi"); a destra, solo per una routine già salvata, pulsanti testuali "Storico" e "Duplica" e icona cestino ("Elimina"); sempre il pulsante pieno "Salva".
  - Campo di testo con etichetta "Nome della routine" (carattere grande, una riga).
  - Scheda "Quando e come":
    - Etichetta "Tipo" e chip a scelta singola: "Mattina", "Sera", "Studio", "Allenamento", "Preparazione", "Revisione", "Lavoro", "Abitudine", "Checklist", "Altro".
    - Etichetta "Quando: <riepilogo>" e chip: "Giorni della settimana", "Ogni tot giorni", "Solo a mano".
      - Con "Giorni della settimana": etichetta "Giorni" e sette chip lun, mar, mer, gio, ven, sab, dom (almeno uno resta sempre selezionato); riga con "Ogni settimana" oppure "Ogni 2 settimane" e a destra i pulsanti "−" e "+"; se l'intervallo è maggiore di uno, riga "A partire da <data>" con pulsante "Cambia data".
      - Con "Ogni tot giorni": riga "Ogni 3 giorni" con "−" e "+", e riga "A partire da <data>" con "Cambia data".
      - Con "Solo a mano": nessun altro campo.
      - Se la routine ha giorni: sezione "Eccezioni", testo guida "Giorni in cui la routine non è in programma, per esempio una vacanza.", un chip per ogni giorno escluso con crocetta (descrizione "Togli <data> dalle eccezioni") e pulsante testuale "Aggiungi un giorno".
    - Riga "Orario indicativo" con a destra un pulsante col valore (per esempio "07:00" o "Nessun orario") e, se impostato, una crocetta per toglierlo.
    - Etichetta "Variante di solito" e chip "Breve", "Standard", "Completa", ciascuno con la durata se nota (per esempio "Standard · 25 min").
  - Scheda "Promemoria" (componente condiviso con le attività): titolo "Promemoria"; elenco dei promemoria già aggiunti, ciascuno con crocetta "Togli promemoria"; pulsante testuale con più "Aggiungi promemoria" (compare solo se la routine ha almeno un giorno); altrimenti il testo guida "Scegli almeno un giorno per ricevere un promemoria."; se i promemoria sono spenti: "I promemoria sono disattivati su questo dispositivo: li riattivi in Impostazioni."
  - Scheda "Quando conta come fatta": chip "Passi obbligatori", "Tempo", "Passi e tempo", "Quando la termino"; con Tempo o Passi e tempo compare una riga "Almeno 15 min" con "−" e "+" (a passi di 5 minuti).
  - Scheda "Serie": riga "Giorni saltati tollerati di fila: 0" con "−" e "+"; testo guida "Con 1, un giorno in programma mancato non interrompe la serie; due di fila sì."; riga "Volte a settimana: Nessun obiettivo" (oppure "3 a settimana") con "−" e "+".
  - Scheda "Trigger": etichetta "Trigger"; se vuoto testo "Nessun trigger: la routine segue solo i giorni." e pulsante con bordo "Aggiungi trigger". Con un trigger: etichetta "Combina le condizioni" con chip "Tutte (AND)" e "Almeno una (OR)"; poi un riquadro per ogni condizione (fondo leggermente più scuro) con in alto i chip di tipo "Tipo di giornata", "Energia", "Completamento di un'altra routine", "Orario", "Dove sei", "Evento in calendario" e a destra una crocetta ("Togli condizione"); sotto, il campo specifico:
    - Tipo di giornata: chip multipli "Normale", "Studio", "Allenamento", "Libera", "Recupero", "Poco tempo", "In viaggio".
    - Energia: chip a scelta singola "Poca", "Media", "Molta".
    - Completamento di un'altra routine: un chip per ogni altra routine (con il suo nome), oppure "Nessun'altra routine disponibile."
    - Orario: pulsante testuale con l'ora (per esempio "09:00") che apre il selettore dell'ora.
    - Dove sei: chip multipli con i nomi dei luoghi mostrati in inglese maiuscolo (HOME, UNIVERSITY, GYM, LIBRARY, COMPUTER, PHONE, ONLINE, OFFLINE): da verificare, sembra un testo non tradotto.
    - Evento in calendario: pulsante testuale con la data in formato anno-mese-giorno che apre il selettore della data.
    - In fondo pulsante con bordo "Aggiungi condizione".
  - Sezione "Passi" (intestazione di sezione) con testo guida "Le fasi raggruppano i passi che le seguono. Per ogni passo scegli in quali varianti compare e se è obbligatorio, consigliato o facoltativo. Le modifiche valgono per le prossime esecuzioni, non per quelle già fatte."
    - Per ogni passo una scheda: campo di testo col nome, a destra tre icone: freccia su ("Sposta su"), freccia giù ("Sposta giù"), crocetta ("Elimina"; le frecce sono spente al primo e all'ultimo elemento). Sotto, a righe che vanno a capo: chip a scelta singola "Obbligatorio", "Consigliato", "Facoltativo", "Condizionale"; stepper dei minuti con "−", valore ("nessuna stima", "1 min", "5 min", "10 min"...) e "+" (a passi di 5 sopra i 5 minuti, di 1 sotto); chip multipli "Breve", "Standard", "Completa" per dire in quali varianti compare il passo. Con "Condizionale" compare in più la sezione "Serve quando" (stessa struttura dei trigger, con il testo "Aggiungi almeno una condizione: il passo è richiesto solo quando vale." e il pulsante "Aggiungi trigger").
    - Una fase ha scheda di colore diverso (secondario), etichetta del campo "Fase", nome in grassetto, solo le tre icone (su, giù, elimina) e nessun chip.
    - In fondo: campo di testo con segnaposto "Nuovo passo o fase" (il tasto Fatto/Invio aggiunge un passo) e due pulsanti: pieno "Aggiungi passo" e con bordo "Aggiungi fase", entrambi spenti finché il campo è vuoto.
  - Per una routine già salvata, scheda copia collegata: se è una copia, riga "Copia collegata a «Nome»" (oppure "La routine da cui è stata copiata non c'è più."), chip "Chiedi prima" e "Aggiorna da sola", testo guida "Valgono quando salvi. I passi che hai aggiunto restano; quelli ereditati tornano come nella routine di origine."; se l'origine è cambiata: "La routine di origine è cambiata" con pulsanti "Aggiorna i passi" (pieno) e "Tieni com'è" (testuale); pulsante testuale "Scollega". Per tutte le routine salvate: pulsante con bordo "Crea una copia collegata" e testo guida "La copia segue i passi di questa routine e ha nome, orario e programmazione propri."
  - Campo multi-riga "Note" (almeno due righe).
- **Azioni**: tocco per cambiare chip e valori; "Salva" conferma e resta nell'editor; "Duplica" crea una copia indipendente e la apre (messaggio "Copia creata: è indipendente dall'originale."); "Storico" apre lo storico; il cestino apre il dialog di eliminazione; la freccia indietro chiude senza salvare (nessun avviso di modifiche non salvate: da verificare). Nessun trascinamento: i passi si spostano solo con le frecce.
- **Dialog e fogli collegati**:
  - "Eliminare la routine?": testo "Non sarà più in programma. Le esecuzioni passate restano nel registro."; pulsanti "Elimina" e "Annulla".
  - Selettore data (calendario Material con "OK" e "Annulla"): usato per "A partire da", per "Aggiungi un giorno" delle eccezioni e per la condizione "Evento in calendario".
  - Selettore ora (campo a digitazione in 24 ore, titolo "Orario indicativo" per l'orario della routine, senza titolo per la condizione Orario; "OK" e "Annulla").
  - "Nuovo promemoria" (dialog condiviso, dettagli di campi non rilevati qui: da verificare): opzioni di anticipo con "Quanto prima" in Minuti, Ore o Giorni, "Ora del promemoria", interruttore "Importante" con testo "Suona anche nelle ore di silenzio".
- **Stati**: errori di compilazione mostrati come messaggio in basso: "Dai un nome alla routine.", "C'è un passo senza nome.", "Ogni passo deve stare in almeno una variante.", "L'intervallo della ripetizione è fuori misura.", "Indica per quanto tempo va fatta.", "Le regole della serie sono fuori misura.", "Controlla le condizioni: un passo condizionale ne vuole almeno una e una routine non può aspettare se stessa." Nuova routine: niente pulsanti Storico, Duplica, cestino e niente scheda copia collegata.
- **Android e Windows**: stessi contenuti. Android: pagina intera che sostituisce l'elenco. Windows largo: colonna destra accanto all'elenco, con la routine selezionata evidenziata a sinistra.

### Storico di una routine
- **Dove si trova**: dall'editor, pulsante "Storico". La freccia indietro riporta all'editor.
- **Scopo**: mostrare le statistiche degli ultimi 30 giorni e le esecuzioni passate.
- **Contenuto**:
  - Riga in alto: freccia indietro e titolo "Storico di <nome routine>".
  - Scheda di metriche, righe etichetta a sinistra e valore a destra: "Fatta nei giorni in programma" ("80% negli ultimi 30 giorni (12 su 15)" oppure "Nessun giorno in programma negli ultimi 30 giorni"); "Serie" ("4, record 9", solo se la routine ha giorni); con obiettivo settimanale una riga "Settimana: 2 di 3" con "6 settimane di fila"; "Durata media" ("25 min" o "Non ancora"); "Interruzioni" ("2 negli ultimi 30 giorni"); "Varianti usate" ("Standard 8, Breve 3") se ce ne sono.
  - Intestazione di sezione "Esecuzioni" e un elenco di righe (scheda grigia) con: "<data breve> · <esito>" (esiti: "In corso", "In pausa", "Completata", "Fatta in parte", "Saltata", "Interrotta"); sotto riga grigia "Standard · 4:05 · 5 di 6 passi · fuori programma"; eventuale riga di note (massimo due righe). Massimo 200 esecuzioni.
- **Azioni**: tocco su una riga apre quell'esecuzione in sola lettura. Nessun filtro né ordinamento.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: vuoto "Ancora nessuna esecuzione."
- **Android e Windows**: Android pagina intera; Windows nella colonna destra accanto all'elenco. Contenuto identico, larghezza massima 760 dp.

### Esecuzione guidata di una routine
- **Dove si trova**: da "Avvia" o "Riprendi" nell'elenco Routine o in Oggi; anche toccando una riga dello storico, dal Planner (blocco di routine) e dal widget Android. La freccia indietro esce senza terminare (l'esecuzione resta in corso).
- **Scopo**: percorrere i passi della routine uno alla volta, con tempo e avanzamento.
- **Contenuto**:
  - Intestazione: freccia indietro; titolo della routine; sotto il titolo un pulsante testuale con freccia in giù "Standard · Cambia variante" (menu con "Breve", "Standard", "Completa", la variante attuale è spenta); a destra il cronometro del tempo attivo in carattere grande (per esempio "4:05", "1:02:03").
  - Se il modello è cambiato mentre la routine è in corso: riquadro colorato "Il modello di questa routine è cambiato mentre era in corso." con testo "I passi già fatti o saltati restano come sono." e pulsanti "Aggiorna i passi da fare" (pieno) e "Tieni com'è".
  - Testo "2 di 5 passi fatti" e barra di avanzamento orizzontale.
  - Riga con due chip a scelta singola "Guidata" e "Lista" e a destra il pulsante "Pausa" (testuale) oppure, in pausa, "Riprendi" (tonale con triangolo); in pausa compare anche il testo "In pausa".
  - Modalità Guidata: una scheda grande con, dall'alto: nome della fase corrente (colore principale), nome del passo in carattere grande, etichetta "Consigliato" / "Facoltativo" / "Condizionale" se non obbligatorio, riga del tempo ("Mancano 3:20", oppure in colore di avviso "Previsti 10 min: prenditi il tempo che serve"), pulsante pieno "Fatto" e, se il passo si può saltare, pulsante con bordo "Salta", infine "Poi: <prossimo passo>". Quando i passi sono finiti: "Hai fatto tutti i passi." con pulsante "Termina".
  - Modalità Lista: scheda con tutti i passi; le fasi sono titoli in colore principale; ogni passo ha una casella da spuntare, il nome (barrato e attenuato se fatto o saltato), una riga di dettagli ("Consigliato · 10 min · saltato" oppure "Non serve oggi" per i condizionali non necessari), un pulsante testuale "Salta" (solo per passi consigliati, facoltativi o condizionali ancora da fare) e tre icone: freccia su, freccia giù, crocetta ("Togli il passo", spenta per i passi fatti).
  - Campo di testo con segnaposto "Aggiungi un passo solo per questa volta" e pulsante testuale "Aggiungi passo".
  - Riga di pulsanti: "Termina" (pieno con segno di spunta), "Salva nel modello" (con bordo, solo se la routine esiste ancora), "Interrompi" (testuale).
- **Azioni**: tocco sulla casella o sulla riga alterna fatto e da fare; "Fatto"/"Salta" avanzano; frecce riordinano; crocetta toglie; cambio variante a metà (messaggio "Variante cambiata: i passi già fatti restano."). Il cronometro corre solo in esecuzione, si ferma in pausa. Nessuna scorciatoia da tastiera dedicata.
- **Dialog e fogli collegati**:
  - "Terminare la routine?": messaggio che dipende dalla regola, per esempio "Tutti i passi obbligatori sono fatti: la routine conta come completata.", "Mancano 2 passi obbligatori: la routine conta come fatta in parte.", "Mancano 5 min per il tempo minimo: la routine conta come fatta in parte.", "Mancano 2 passi obbligatori e 5 min di tempo: la routine conta come fatta in parte.", "Hai raggiunto il tempo minimo: la routine conta come completata.", "La routine conta come completata quando la termini."; campo multi-riga "Note"; pulsanti "Termina" e "Annulla".
  - "Interrompere la routine?": "Il tempo già speso va nel registro come interrotto. La serie di oggi non conta."; pulsanti "Interrompi" e "Annulla".
  - "Salvare nel modello?": "Ordine, nomi e passi aggiunti o tolti in questa esecuzione diventano il modello per le prossime volte. I passi aggiunti entrano in tutte le varianti; quelli delle altre varianti restano come sono."; pulsanti "Salva nel modello" e "Annulla". Esito: "Modello aggiornato."
- **Stati**: in pausa (testo "In pausa"); modello cambiato (riquadro sopra); finita: vedi la schermata successiva. Terminando o interrompendo si torna all'elenco.
- **Android e Windows**: Android pagina intera; Windows nella colonna destra accanto all'elenco. Contenuto identico, larghezza massima 760 dp.

### Esecuzione chiusa (sola lettura)
- **Dove si trova**: aprendo una riga dello storico, o una routine già terminata.
- **Scopo**: rivedere com'è andata una esecuzione passata.
- **Contenuto**: freccia indietro, titolo, riga "Standard · Completata" e a destra il tempo attivo; testo "Questa esecuzione è chiusa."; eventuali note; la lista dei passi come nella modalità Lista ma senza caselle attive, senza "Salta" e senza frecce.
- **Azioni**: solo lettura, nessuna azione sui passi.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: stati dell'esito nel sottotitolo: "In corso", "In pausa", "Completata", "Fatta in parte", "Saltata", "Interrotta".
- **Android e Windows**: identico, cambia solo la larghezza.

### Timer
- **Dove si trova**: Android: voce "Timer" della barra in basso. Windows: barra laterale, gruppo Pianificazione, "Timer"; scorciatoia globale Ctrl+Alt+T (apre la mini finestra se attiva, altrimenti questa sezione). Si apre anche da "Avvia timer" su un'attività (il titolo e il collegamento arrivano precompilati) e dai widget, riquadri e scorciatoie Android.
- **Scopo**: avviare e controllare un solo timer alla volta (Pomodoro, Cronometro, Countdown) e consultare il registro del giorno.
- **Contenuto**: titolo di pagina "Timer", poi due blocchi (timer in alto, registro sotto; nella disposizione larga timer a sinistra con larghezza massima 620 dp e registro a destra, ciascuno con scorrimento proprio):
  - Eventuali avvisi in cima (vedi "Altro timer acceso" e "Timer dimenticato").
  - Se un timer è attivo: scheda "Timer attivo" (vedi sotto). Altrimenti: eventualmente la scheda "Prossimo Pomodoro" e la scheda di impostazione.
  - Blocco "Registro" (vedi sotto).
- **Azioni**: tocco sui comandi; scorrimento verticale. Nessuna pressione lunga né trascinamento. Windows: Ctrl+Alt+F porta in Focus il timer in corso.
- **Dialog e fogli collegati**: "C'è già un timer attivo", Modifica/Nuovo preset, "Com'è andata?", Nuova/Modifica sessione (descritti sotto).
- **Stati**: durante il caricamento la parte timer non mostra nulla; messaggi "Timer scartato. Non finisce nel registro." (dopo Scarta), "C'è già un timer attivo. Fermalo prima di avviarne un altro.", "Quell'orario non va bene: deve stare tra l'ultima azione sul timer e adesso.", "Serve almeno un preset: creane un altro prima di eliminare questo."
- **Android e Windows**: Android: una colonna scorrevole (timer, poi registro, con spazio in fondo per i pulsanti fluttuanti). Windows da 1000 dp in su: due colonne affiancate con intestazione in cima. Il timer continua con la finestra chiusa se il pulsante di chiusura è su "Resta nel tray".

### Impostazione di una sessione (scheda in alto nel Timer)
- **Dove si trova**: nella schermata Timer quando nessun timer è attivo.
- **Scopo**: scegliere modalità, durata, titolo e attività collegata e avviare.
- **Contenuto** (scheda grigia, dall'alto):
  - Selettore a segmenti con quattro voci: "Pomodoro", "Intervalli", "Cronometro", "Countdown".
  - Con Pomodoro: fila di chip dei preset (di serie "Studio", "Programmazione", "Lettura", "Scrittura", "Lavoro"; quello scelto è evidenziato), pulsante testuale "Modifica" (sul preset scelto), pulsante testuale con più "Nuovo preset"; sotto un riepilogo grigio, per esempio "25 min di lavoro e 5 di pausa. Ogni 4 giri una pausa lunga di 15 min."
  - Con Countdown: riga con pulsante tondo tonale "−" ("Meno 5 minuti"), durata in carattere grande ("25 min"), pulsante tondo tonale con più ("Più 5 minuti"); sotto chip rapidi "5 min", "10 min", "15 min", "25 min", "45 min", "60 min".
  - Con Intervalli: fila di chip dei preset a schema (di serie "Intervalli 40/20", "Tabata", "Progressivo"), "Modifica" e "Nuovo preset" come per il Pomodoro; sotto un riepilogo grigio, per esempio "Giri: 8. Lavoro 40 s, riposo 20 s. In tutto 7 min 40 s." (nel Progressivo "Giri: 5. Lavoro da 1 min, con 30 s in più a ogni giro, riposo 30 s."). "Avvia" è spento se non c'è nessun preset a schema.
  - Con Countdown, in fondo ai campi: pulsante a tendina "Suono: Standard" con menu "Standard", "Delicato", "Deciso", "Solo vibrazione", "Silenzioso".
  - Con Cronometro: nessun campo extra.
  - Campo di testo "Su cosa lavori?" (una riga).
  - Pulsante a tendina "Collega a un'attività" (mostra il titolo dell'attività scelta): menu con "Nessuna attività collegata" e l'elenco delle attività; le sotto-attività sono rientrate.
  - Pulsante pieno a tutta larghezza con triangolo "Avvia".
- **Azioni**: tocco sui segmenti e sui chip; "Avvia" parte subito. Se un'altra sessione è attiva compare il dialog di conflitto.
- **Dialog e fogli collegati**: vedi "Modifica preset", "C'è già un timer attivo".
- **Stati**: i valori scelti (modalità, durata, preset) vengono ricordati per il prossimo avvio e dal mini timer.
- **Android e Windows**: identico, cambia solo la larghezza.

### Scheda "Prossimo Pomodoro"
- **Dove si trova**: sopra la scheda di impostazione, dopo la fine di una pausa se la ripresa non è automatica.
- **Scopo**: far ripartire il ciclo quando vuoi tu.
- **Contenuto**: testo "Pausa finita. Quando vuoi, parte il Pomodoro 2 di 4."; titolo dell'attività in corsivo normale se c'è; pulsante pieno "Inizia il Pomodoro" e pulsante testuale "Chiudi la serie".
- **Azioni**: tocco sui due pulsanti.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: compare solo nella pausa tra due Pomodori.
- **Android e Windows**: identico, cambia solo la larghezza.

### Timer attivo (scheda nel Timer)
- **Dove si trova**: nella schermata Timer al posto della scheda di impostazione, quando una sessione è in corso o in pausa.
- **Scopo**: vedere il tempo che scorre e controllare la sessione.
- **Contenuto** (scheda grigia):
  - Etichetta di tipo in colore principale: "Cronometro", "Countdown", "Pomodoro 2 di 4", "Pausa", "Pausa lunga", "Lavoro: giro 3 di 8", "Riposo: dopo il giro 3 di 8" (Intervalli e Progressivo; l'orologio scende fino alla fine della fase e la barra mostra l'intero schema).
  - Titolo della sessione (massimo due righe).
  - Orologio gigante: cronometro sale (per esempio "4:05"), countdown e Pomodoro scendono; oltre l'obiettivo mostra "+0:35" in colore di avviso.
  - Barra di avanzamento orizzontale quando c'è un obiettivo.
  - Riga di stato: "In pausa" oppure "Oltre l'obiettivo".
  - Interruzioni: se la sessione è in pausa, la domanda "Cosa ti ha interrotto?" con chip "Persone", "Telefono", "Notifiche", "Pausa personale", "Altro"; se corre e ci sono state interruzioni, testo piccolo "1 interruzione" / "2 interruzioni".
  - Fila di pulsanti che va a capo: per il lavoro Pomodoro "Inizia la pausa" (pieno), per le pause "Salta la pausa" (pieno); "Pausa" (tonale con icona di pausa) oppure "Riprendi" (tonale con triangolo); "Ferma" (con bordo e icona di stop; non compare nelle pause); "Focus" (pieno in colore contenitore primario); "Scarta" (testuale).
- **Azioni**: "Ferma" chiude e salva nel registro; "Scarta" butta via senza registrare; "Focus" apre la modalità a schermo intero.
- **Dialog e fogli collegati**: dopo "Ferma" può comparire "Com'è andata?".
- **Stati**: in pausa, oltre l'obiettivo (orologio color avviso), pausa del Pomodoro. Se la sessione sembra dimenticata compare sopra la scheda "Timer dimenticato?".
- **Android e Windows**: stesso aspetto. Android: il timer in corso ha anche una notifica persistente con pulsanti "Pausa" o "Riprendi", "Inizia la pausa" (solo lavoro Pomodoro) e "Ferma", titolo con il nome della sessione e riga come "In corso dalle 9:40", "Finisce alle 10:25", "Obiettivo alle 10:25" o "In pausa". Windows: icona nel tray con menu (vedi sotto) e mini finestra.

### Modalità Focus (schermo intero)
- **Dove si trova**: pulsante "Focus" sulla scheda del timer attivo; scorciatoia Windows Ctrl+Alt+F; su Android anche dal riquadro Focus delle Impostazioni rapide e dalle scorciatoie dell'icona (un Focus per preset).
- **Scopo**: lasciare sullo schermo solo la sessione, senza distrazioni.
- **Contenuto** (colonna centrata, larghezza massima 560 dp, la navigazione e i pulsanti fluttuanti spariscono):
  - Riga in alto: etichetta di tipo in colore principale ("Pomodoro 2 di 4") a sinistra e crocetta a destra ("Esci dal Focus").
  - Titolo della sessione centrato (fino a tre righe).
  - Anello di avanzamento circolare di circa 260 dp (si riempie verso l'obiettivo, diventa colore di avviso oltre), con dentro l'orologio gigante e sotto "In pausa" o "Oltre l'obiettivo".
  - Pulsanti centrati: "Pausa" (tonale con icona) oppure "Riprendi" (pieno con triangolo); poi "Inizia la pausa" (Pomodoro di lavoro), "Salta la pausa" (pausa) oppure "Ferma" con icona (cronometro e countdown), tutti con bordo.
  - In pausa: "Cosa ti ha interrotto?" con i cinque chip.
  - Se non è una pausa: campo multi-riga "Note" (almeno tre righe, segnaposto "Idee, cose da fare dopo, a che punto sei") e, se la sessione è collegata a un'attività, sotto la lista di controllo di quell'attività (componente dell'attività).
- **Azioni**: la crocetta o il gesto/tasto indietro (e Esc su Windows) escono dal Focus senza fermare il timer. Il Focus resta aperto tra le fasi del Pomodoro e si chiude da solo quando non c'è più un timer.
- **Dialog e fogli collegati**: "Com'è andata?" e il dialog dei preset restano disponibili.
- **Stati**: in pausa, oltre l'obiettivo, pausa Pomodoro (senza note).
- **Android e Windows**: stessa schermata a larghezza contenuta; Windows: ampia area vuota ai lati. Su Android la navigazione e i pulsanti fluttuanti sono nascosti; su Windows sono nascosti barra laterale e pulsanti.

### Modifica preset / Nuovo preset
- **Dove si trova**: dalla scheda di impostazione con Pomodoro, pulsanti "Modifica" e "Nuovo preset".
- **Scopo**: creare o cambiare i preset del Pomodoro e quelli a Intervalli o Progressivo (si apre il tipo giusto dalla modalità scelta).
- **Contenuto** (dialog scorrevole): titolo "Nuovo preset" o "Modifica preset"; campo "Nome"; pulsante a tendina "Tipo di attività: Personalizzato" con menu "Studio", "Programmazione", "Lettura", "Scrittura", "Lavoro", "Palestra", "Routine", "Personalizzato"; righe con "−" e "+" tondi tonali per "Lavoro" (passi di 5 min), "Pausa breve" (passi di 1 min), "Pausa lunga" (passi di 5 min), "Pomodori prima della pausa lunga" (passi di 1, senza unità); due interruttori con testo guida: "Pausa automatica" ("Allo scadere del lavoro la pausa parte da sola.") e "Ripresa automatica" ("Finita la pausa, il Pomodoro successivo parte da solo.").
- **Preset a Intervalli**: al posto delle righe del Pomodoro, selettore a segmenti "Intervalli" / "Progressivo", righe con "−" e "+" per "Lavoro" ("Lavoro del primo giro" nel Progressivo), "Aumento a ogni giro" (solo Progressivo), "Riposo" e "Giri"; i passi sono di 5 secondi sotto il minuto, 15 secondi fino a 5 minuti, un minuto oltre; riga "In tutto: 7 min 40 s" (in colore di errore con "Lo schema è troppo lungo: riduci i giri o le durate."). In fondo a ogni preset il pulsante a tendina "Suono: Standard" con le cinque voci.
- **Azioni**: "Salva" (spento se i valori non sono validi), "Annulla"; in modifica anche "Elimina" in colore di errore (per il Pomodoro solo se ce n'è più di uno).
- **Dialog e fogli collegati**: nessuno.
- **Stati**: l'ultimo preset Pomodoro non si elimina ("Serve almeno un preset: creane un altro prima di eliminare questo."); quelli a Intervalli si possono eliminare tutti.
- **Android e Windows**: identico, dialog centrato.

### "C'è già un timer attivo" (conflitto)
- **Dove si trova**: quando si avvia un timer (per esempio da "Avvia timer" di un'attività) mentre un'altra sessione è in corso.
- **Scopo**: chiedere se fermare la sessione attuale.
- **Contenuto**: titolo "C'è già un timer attivo"; testo "Per avviarne uno nuovo devo fermare "<nome>". Il tempo fatto finisce nel registro."; pulsanti "Ferma e avvia" e "Annulla".
- **Azioni**: tocco sui due pulsanti.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: nessuno.
- **Android e Windows**: identico.

### Timer dimenticato
- **Dove si trova**: scheda in cima al Timer sopra la scheda del timer attivo.
- **Scopo**: aiutare quando una sessione è rimasta accesa troppo (in pausa da oltre 8 ore, oltre l'obiettivo da più di 1 ora, o senza obiettivo da più di 4 ore).
- **Contenuto**: titolo in colore di avviso "Timer dimenticato?"; testo "È partito alle 9:40, 5 h 20 min fa. Se l'hai lasciato acceso, scegli quando hai smesso davvero."; pulsante tonale "Scegli quando ho finito" e pulsante testuale "Va bene così".
- **Azioni**: "Scegli quando ho finito" apre il selettore dell'ora, con proposta l'ora dell'ultima azione sul timer; "Va bene così" nasconde l'avviso.
- **Dialog e fogli collegati**: selettore dell'ora (titolo "Scegli quando ho finito", "OK"/"Annulla").
- **Stati**: orario non valido: "Quell'orario non va bene: deve stare tra l'ultima azione sul timer e adesso."
- **Android e Windows**: identico, cambia solo la larghezza.

### Altro timer acceso
- **Dove si trova**: scheda in cima al Timer; compare dopo aver avviato due timer su due dispositivi senza connessione.
- **Scopo**: far decidere cosa fare del timer in più.
- **Contenuto**: titolo in colore di avviso "C'è un altro timer acceso"; testo "<nome>, partito alle 9:40 mentre i dispositivi non si vedevano. Non lo fermo da solo: scegli tu."; pulsante tonale "Fermalo all'ultima azione", testuali "Fermalo adesso" e "Scartalo".
- **Azioni**: tocco sui tre pulsanti.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: finché non si sceglie, quel timer non finisce nel registro.
- **Android e Windows**: identico.

### Registro (sessioni del giorno)
- **Dove si trova**: sotto il timer nella schermata Timer (a destra nella disposizione larga).
- **Scopo**: vedere, aggiungere, correggere ed eliminare le sessioni di un giorno.
- **Contenuto**:
  - Intestazione di sezione "Registro" e a destra pulsante testuale con più "Aggiungi sessione".
  - Riga di navigazione: freccia sinistra ("Giorno prima"), pulsante testuale con la data (per esempio "oggi", oppure data breve; toccandola si torna a oggi), freccia destra ("Giorno dopo", spenta su oggi), e a destra il totale "1 h 25 min in totale".
  - Righe separate da una linea: intervallo "09:40–10:05" in grigio, titolo (una riga) con sotto una riga piccola tipo "Parziale · 5 min di pausa · a mano · corretta" (le etichette possibili: esito diverso da Completata, pausa di almeno un minuto, "a mano", "da routine", "corretta"), e a destra la durata ("25 min").
- **Azioni**: tocco su una riga apre il dialog di modifica; "Aggiungi sessione" apre il dialog di nuova sessione. Nessun trascinamento né scorrimento laterale.
- **Dialog e fogli collegati**: "Nuova sessione" / "Modifica sessione".
- **Stati**: vuoto "Nessuna sessione registrata in questa giornata." Messaggio dopo l'eliminazione: "Sessione eliminata" con pulsante "Annulla" per ripristinare.
- **Android e Windows**: identico, cambia solo la disposizione (sotto il timer su Android, colonna destra su Windows largo).

### Nuova sessione / Modifica sessione (attività manuale)
- **Dove si trova**: dal Registro, "Aggiungi sessione" o tocco su una riga.
- **Scopo**: aggiungere a mano una sessione o correggerne una.
- **Contenuto** (dialog scorrevole):
  - Titolo "Nuova sessione" o "Modifica sessione".
  - Campo "Cosa hai fatto".
  - Selettore attività a tendina (testo "Collega a un'attività", oppure il titolo scelto, oppure "Attività chiusa" se quella collegata non è più disponibile); scegliendo un'attività il titolo si riempie da solo se era vuoto.
  - Due pulsanti affiancati con bordo: "Inizio 09:40" e "Fine 10:05" (aprono il selettore dell'ora).
  - Campo numerico "Pausa (minuti)".
  - Riga informativa "Tempo effettivo: 25 min" (in colore di errore se qualcosa non va).
  - Pulsante a tendina "Esito: Completata" con menu "Completata", "Parziale", "Interrotta", "Abbandonata".
  - Campo multi-riga "Note".
  - Pulsante testuale "Dettagli" / "Nascondi dettagli" (aperto da solo se la sessione ha già dettagli): riga "Quantità" e "Unità" affiancate; "Qualità (1-5)" con cinque chip numerici; "Energia (1-3)" con tre chip numerici (toccare di nuovo il valore scelto lo toglie); blocco "Conta per" con testo guida "Senza scelte il tempo va all'attività collegata. Aggiungendo voci, conta solo per quelle."; per ogni voce una riga con nome ("Attività: …", "Progetto: …", "Routine: …", "Obiettivo: …", oppure "Elemento non più disponibile"), campo percentuale con "%" e crocetta ("Togli"); pulsante testuale "Aggiungi" (menu delle voci disponibili) e, con più di una voce, "Dividi in parti uguali"; se la somma non è 100: "Le parti devono fare 100 (ora 80), con almeno 1 ciascuna" in rosso.
  - Solo in modifica: campo "Perché la correggi (facoltativo)".
- **Azioni**: "Salva" (spento finché ci sono errori) e "Annulla"; in modifica anche "Elimina" in colore di errore.
- **Dialog e fogli collegati**: selettore dell'ora per Inizio e Fine; menu Esito; menu del selettore attività.
- **Stati**: errori: "Scrivi cosa hai fatto.", "La fine deve venire dopo l'inizio.", "La pausa è più lunga della sessione.", "La quantità deve essere un numero da zero in su", "Le parti di Conta per devono fare 100". Una sessione nuova di oggi parte con fine adesso e inizio 30 minuti prima; su un altro giorno con fine alle 10:00.
- **Android e Windows**: identico, dialog centrato.

### Com'è andata? (riepilogo di fine sessione)
- **Dove si trova**: compare subito dopo aver fermato una sessione (Ferma o fine automatica), a meno che sia stato disattivato.
- **Scopo**: registrare in due tocchi l'esito e un commento.
- **Contenuto**: titolo "Com'è andata?"; titolo della sessione; riga grande "Hai lavorato 25 min"; riga grigia con "5 min di pausa · 2 interruzioni" se ci sono; pulsante a tendina "Esito: Completata" (menu "Completata", "Parziale", "Interrotta", "Abbandonata"); campo multi-riga "Note"; casella con testo "Non chiedermelo più".
- **Azioni**: "Salva" (con esito, note e, se spuntata, la rinuncia al riepilogo) e "Annulla".
- **Dialog e fogli collegati**: menu Esito.
- **Stati**: la sessione è già nel registro; il dialog serve solo a completarla.
- **Android e Windows**: identico.

### Selettore attività (collega a un'attività)
- **Dove si trova**: nella scheda di impostazione del Timer e nel dialog della sessione.
- **Scopo**: collegare la sessione a un'attività.
- **Contenuto**: pulsante a tutta larghezza con il titolo scelto (o "Collega a un'attività") e una freccia in giù; menu a tendina con "Nessuna attività collegata" e le attività (testo su una riga, sotto-attività rientrate).
- **Azioni**: tocco sul pulsante apre il menu; tocco su una voce la sceglie.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: attività chiusa: "Attività chiusa".
- **Android e Windows**: identico (menu a tendina ancorato al pulsante).

### Mini timer (finestrella Windows)
- **Dove si trova**: solo Windows. Si apre con la scorciatoia globale Ctrl+Alt+T (o la voce Timer del menu della tray) se in Impostazioni > Windows l'opzione "Mini finestra" è attiva (di serie lo è); altrimenti la scorciatoia apre l'app. Non esiste su Android.
- **Scopo**: avviare, mettere in pausa e fermare il timer senza portare in primo piano l'app.
- **Contenuto**: finestrella senza bordi di 380 per 230 dp al centro dello schermo, sempre sopra le altre, con fondo e colori del tema dell'app. Senza timer attivo: un solo pulsante pieno a tutta larghezza "Avvia" (usa l'ultima impostazione scelta nel Timer). Con un timer: etichetta di tipo in colore principale, titolo (una riga), orologio grande (diventa colore di avviso oltre l'obiettivo), riga di pulsanti "Pausa" o "Riprendi" (pieno) e "Ferma" (con bordo, non nelle pause).
- **Azioni**: Esc o clic fuori dalla finestra la chiude (come una casella di ricerca a comparsa).
- **Dialog e fogli collegati**: nessuno.
- **Stati**: pulsante Avvia spento finché i dati non sono caricati.
- **Android e Windows**: solo Windows; su Android i controlli rapidi sono il widget Timer, i riquadri delle Impostazioni rapide e la notifica.

### Menu della tray e notifiche del timer
- **Dove si trova**: Windows: icona nell'area di notifica. Android: notifica e centro notifiche.
- **Scopo**: controllare il timer fuori dalla finestra principale e avvisare a fine fase.
- **Contenuto**: menu della tray con "Apri MyRoutines", "Annota al volo", "Avvia cronometro" (con timer attivo diventano i comandi di pausa, ripresa, pausa Pomodoro e "Ferma"), "Focus", "Oggi", "Planner", "Mini finestra: Oggi", "Esci"; con nessun timer il testo di stato è "Nessun timer attivo". Avvisi di fine fase (titolo e testo): "Obiettivo raggiunto" / "25 minuti fatti. Avvia la pausa quando vuoi."; "Pausa finita" / "Il prossimo Pomodoro parte quando vuoi tu."; "Tempo scaduto" / "I 25 minuti sono finiti." Gli avvisi finiscono anche nel centro notifiche. Con "Resta nel tray" alla chiusura compare "MyRoutines resta nella tray" / "Il timer continua. Per chiudere davvero, usa Esci dal menu della tray." Canali Android: "Timer in corso" e "Avvisi del timer".
- **Azioni**: tocco sulle voci della tray e sui pulsanti della notifica Android.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: Android: widget Timer (tempo che scorre, "Pausa", "Riprendi", "Ferma", e senza timer "Avvia Focus" e "Cronometro") e riquadri delle Impostazioni rapide Timer e Focus sono fuori dall'area dell'app ma legati a questo timer.
- **Android e Windows**: Windows tray e mini finestra; Android notifica, widget, riquadri e scorciatoie dell'icona.

## Progetti, obiettivi e statistiche

### Progetti (elenco)
- **Dove si trova**: Pianificazione > Progetti (Android: Menu > Progetti). Si arriva qui anche da "Trasforma in > Progetto" dell'Inbox e dal pulsante "Vai agli obiettivi" in senso inverso (vedi Documenti).
- **Scopo**: vedere tutti i progetti, anche annidati, con avanzamento; aprirne uno o crearne uno nuovo.
- **Contenuto**:
  - Intestazione con titolo "Progetti" a sinistra e a destra: pulsante testuale "Da modello" (compare solo se esiste almeno un modello di progetto) e pulsante tonale con icona "+" e testo "Nuovo progetto".
  - Elenco ad albero dei progetti aperti: un sottoprogetto sta subito sotto il suo progetto, rientrato di 20 dp per livello (fino a 4 livelli di rientro).
  - Riga di progetto: scheda con pallino del colore del progetto, nome in grassetto (una riga, troncato), sotto una riga grigia piccola con, separati da " · ": stato (solo se non "Attivo"), nome categoria, tag come "#tesi", avanzamento "3 di 8"; sotto una barra di avanzamento sottile se ci sono attività e il progetto è aperto. La riga selezionata (solo disposizione larga) ha fondo evidenziato.
  - Sezione "Chiusi" (titolo piccolo grigio) con i progetti chiusi (stati Completato, Annullato, Archiviato; da verificare l'esatto confine), senza rientro, senza categoria, senza barra.
- **Azioni**: tocco sulla riga apre il progetto. "Nuovo progetto" apre l'editor vuoto. "Da modello" apre il dialog di creazione da modello. Nessun menu a tre puntini, nessun trascinamento, nessuna selezione multipla.
- **Dialog e fogli collegati**: "Nuovo progetto da modello" (vedi sotto).
- **Stati**: vuoto: "Nessun progetto. Un progetto raccoglie le attività con un obiettivo comune, come la tesi o un trasloco." Nessuno spinner: la lista compare appena i dati sono pronti.
- **Android e Windows**: Android (stretto): l'elenco occupa tutta la pagina, aprire un progetto lo sostituisce con la pagina del progetto, il tasto indietro di sistema torna all'elenco. Windows (largo): elenco a sinistra (45% circa della larghezza, al massimo 580 dp) e dettaglio a destra; a destra, finché non si sceglie nulla, testo centrato in alto "Scegli un progetto o creane uno nuovo."; in finestra stretta si comporta come Android.

### Nuovo progetto da modello (dialog)
- **Dove si trova**: pulsante "Da modello" in cima all'elenco Progetti.
- **Scopo**: creare un progetto copiando tappe, attività iniziali e campi da un modello salvato.
- **Contenuto**: titolo "Nuovo progetto da modello"; riga selettore "Modello" (testo con freccia a tendina, elenco dei modelli); riga grigia di riepilogo di ciò che contiene il modello (per esempio "3 tappe · 5 attività"; assente se il modello ha solo campi semplici); campo "Nome del progetto" (precompilato col nome del modello); riga data "Inizio" (pulsante con la data, apre il selettore di data; di default oggi). Pulsanti "Crea" (attivo solo con modello e nome) e "Annulla".
- **Azioni**: scegliendo un altro modello il nome si aggiorna se non era stato modificato. "Crea" apre il nuovo progetto.
- **Stati**: errore: avviso "Non sono riuscito a usare il modello."
- **Android e Windows**: dialog centrato su entrambi, identico, cambia solo la larghezza.

### Progetto (editor e pagina di dettaglio)
- **Dove si trova**: tocco su un progetto dell'elenco, su un sottoprogetto nella Panoramica, o dopo "Nuovo progetto". Anche "Trasforma in Progetto" dall'Inbox (nome precompilato dalla prima riga, resto nelle note).
- **Scopo**: modificare i dati del progetto e consultare le sue sezioni (panoramica, attività, tappe, calendario, registro del tempo, documenti, analisi, storico). Non esiste una pagina di sola lettura: tutto è editabile, si salva con "Salva".
- **Contenuto** (colonna scorrevole larga al massimo 760 dp):
  - Barra in alto: freccia indietro a sinistra; a destra icona cestino (solo se il progetto esiste già), pulsante pieno "Salva", menu a tre puntini verticali (solo se esiste già) con la voce "Salva come modello".
  - Campo grande "Nome del progetto" (testo in stile titolo).
  - Progetto nuovo: sotto il nome la frase "Salva il progetto per aggiungere attività, tappe e documenti." e solo i campi della Panoramica (senza tag, campi personalizzati, riquadro di avanzamento).
  - Progetto esistente: riga di chip scorrevole di lato (selezione singola): "Panoramica", "Attività", "Tappe", "Calendario", "Registro", "Documenti", "Analisi", "Storico". Parte su "Panoramica".
  - Sotto i chip, il contenuto della sezione scelta (schede qui sotto).
- **Azioni**: "Salva" salva e resta sul progetto; cestino apre la conferma di eliminazione; i chip cambiano sezione; le righe di attività e scadenze aprono l'attività nella sezione Attività.
- **Dialog e fogli collegati**: "Eliminare il progetto?", "Salva come modello", dialog dei tag/categoria nuovi, selettore di data, dialog sulle attività (vedi sotto).
- **Stati**: errori come avvisi in basso: "Dai un nome al progetto.", "La scadenza viene prima dell'inizio.", "Un progetto non può stare dentro sé stesso o dentro un suo sottoprogetto."
- **Android e Windows**: Android: pagina intera sopra l'elenco, indietro di sistema o freccia tornano all'elenco; Windows largo: occupa la colonna destra, la freccia chiude il dettaglio e torna al segnaposto "Scegli un progetto o creane uno nuovo."; in finestra stretta come Android. Contenuto identico, cambia solo la larghezza.

### Progetto, sezione "Panoramica"
- **Dove si trova**: primo chip del progetto.
- **Scopo**: modificare i dati del progetto e vedere in un colpo la salute, i numeri e le prossime cose da fare.
- **Contenuto** (dall'alto):
  - Campo "Obiettivo" (testo libero).
  - Riga di chip a selezione singola per lo stato, a capo se serve: "Attivo", "In pausa", "Completato", "Annullato", "Archiviato".
  - Scheda con i campi: "Priorità" (barra a quattro segmenti "Nessuna", "Bassa", "Media", "Alta"); riga "Inizio" con pulsante data (testo "Nessuna data" o la data) e, se c'è una data, una "x" per toglierla; riga "Scadenza" uguale; riga "Categoria" con pulsante a tendina (pallino colore + nome, "Nessuna", voce per crearne una nuova); selettore "Colore" (cerchietti colorati da 32 dp, quello scelto con anello e segno di spunta); riga "Dentro il progetto" con tendina ("Nessuno" o un altro progetto: serve a fare i sottoprogetti); solo se esiste già: blocco "Tag" con chip dei tag collegati (pallino, nome, "x" per toglierli), chip suggerimento per i tag non collegati (al massimo 8, filtrati mentre scrivi), campo "Aggiungi un tag, nuovo o esistente" (invio per aggiungere).
  - Campo "Note" (3 righe).
  - Solo se esiste già e ci sono campi personalizzati dei progetti: titolo "Campi personalizzati" e scheda con un editor per campo secondo il tipo (testo, numero, interruttore sì/no, data, data e ora, tendina "Scelta", voto con stelle "n su 5", durata in minuti, percentuale, calcolato di sola lettura, collegamento a attività/progetto/obiettivo/routine). Valori non validi: "Valore non valido" sotto il campo; calcolato incompleto: "Manca qualche valore".
  - Solo se esiste già: titolo "Panoramica" e scheda di salute: a sinistra la salute colorata ("Progetto chiuso", "Tutto fatto", "Senza scadenza", "In linea", "A rischio", "In ritardo"; rosso per in ritardo, ambra per a rischio, colore principale per in linea/fatto, grigio per gli altri), a destra "Scadenza tra N giorni" / "Scadenza domani" / "Scadenza oggi" / "Scaduto da N giorni"; righe di motivi (per esempio "La scadenza del progetto è passata e ci sono ancora attività aperte.", "Attività in ritardo: 2.", "Qualche attività scade dopo il progetto.", "Hai fatto meno di quanto il tempo trascorso lascerebbe aspettare."); "3 di 8" con barra di avanzamento; quattro numeri in riga con etichetta sotto: "Aperte", "Fatte", "In ritardo" (rosso se maggiore di zero), "Ferme"; "Tempo registrato: 4 h 30 min (ultimi 7 giorni: 1 h)" se c'è tempo; "Stima rimasta: 6 h" oppure "Stima rimasta: 6 h, 2 attività senza stima"; piccolo titolo "Da cui partire" con una riga attività (titolo, data a destra); piccolo titolo "Prossime scadenze" con righe attività (titolo + data, rossa se passata).
  - Pulsante testuale con bandierina colorata "Prossima tappa: Bozza finale, 20 dic" (o senza data): tocco apre la sezione Tappe. Assente senza tappe aperte.
  - Elenco "Sottoprogetti": righe con pallino, nome, stato se non attivo, "3 di 8" e barra; tocco apre quel sottoprogetto.
- **Azioni**: i campi si salvano con "Salva" in alto; i tag, i valori dei campi personalizzati e le categorie nuove si salvano subito. Tocco su una riga attività della panoramica apre l'attività in Attività.
- **Dialog e fogli collegati**: selettore di data (dialog Material con calendario, "OK"/"Annulla"); "Nuova categoria" (piccolo dialog con campo nome); menu a tendina di categoria e di progetto genitore.
- **Stati**: i blocchi opzionali (campi personalizzati, tag, panoramica, tappa, sottoprogetti) semplicemente non compaiono se vuoti o se il progetto è nuovo.
- **Android e Windows**: identico, cambia solo la larghezza. Su Windows i campi restano nella colonna da 760 dp massimi, quindi a destra resta spazio vuoto nel dettaglio.

### Progetto, sezione "Attività"
- **Dove si trova**: chip "Attività" del progetto.
- **Scopo**: elencare e aggiungere le attività del progetto, raggruppate.
- **Contenuto**:
  - "3 di 8" con barra di avanzamento (se ci sono attività).
  - Pulsante con bordo "Bacheca e timeline" con freccia a destra e sotto il testo piccolo "Apre Attività con il filtro di questo progetto: lì trovi Bacheca, Timeline e gli altri raggruppamenti."
  - Riga "Raggruppa per" con tre chip: "Tappa" (predefinito), "Stato", "Nessuno".
  - Campo di inserimento rapido con segnaposto "Cosa devi fare?" e pulsante "+" a destra (descrizione "Nuova attività"); invio o "+" aggiunge l'attività al progetto e svuota il campo.
  - Sezioni con titolo piccolo: una per tappa (con il suo campo di inserimento sotto che aggancia la nuova attività a quella tappa), "Senza tappa" (se raggruppato per tappa) oppure una per stato (per esempio "In corso", "Bloccata"), oppure "Da fare" (nessun raggruppamento). In fondo "Chiuse" con le attività finite.
  - Riga attività: scheda con casella di spunta a sinistra, titolo (barrato se completata, fino a 2 righe), riga piccola con scadenza o data pianificata ("Scade 12 dic", "Per domani"), avanzamento sotto-attività ("2 di 5"), stato di blocco ("Bloccata: 2 da finire prima") e altri tratti, e a destra l'etichetta "Alta" o "Media" se la priorità è almeno media.
- **Azioni**: la casella completa o riapre l'attività (si può aprire il dialog di completamento descritto più sotto); tocco sulla riga apre l'attività nella sezione Attività; "Bacheca e timeline" va in Attività con filtro su questo progetto. Qui la selezione multipla non è attiva.
- **Dialog e fogli collegati**: "Non è ancora il momento" / "Prima ne consigliava altre", "Completamento del padre", "Motivo: …" (vedi dialog sulle attività).
- **Stati**: vuoto: "Nessuna attività aperta nel progetto."
- **Android e Windows**: identico, cambia solo la larghezza.

### Progetto, sezione "Tappe"
- **Dove si trova**: chip "Tappe" del progetto, oppure tocco sul pulsante "Prossima tappa" della Panoramica.
- **Scopo**: dividere il progetto in passi e segnarli come raggiunti.
- **Contenuto**:
  - "Tappe raggiunte: 1 di 3".
  - Campo di inserimento rapido, segnaposto "Nuova tappa", pulsante "+" (descrizione "Aggiungi").
  - Una scheda per tappa (aperte per data prima, raggiunte dopo): a sinistra pulsante tondo con bandierina (diventa cerchio con segno di spunta quando raggiunta; descrizione "Segna come raggiunta" / "Riapri la tappa"), titolo, riga di stato colorata "Aperta" / "Attività finite, da segnare" / "In ritardo" / "Raggiunta" seguita dalla data; a destra matita ("Modifica la tappa") e cestino ("Elimina la tappa"); sotto "2 di 5" con barra, oppure "Nessuna attività collegata"; sotto le note, se ci sono.
- **Azioni**: bandierina segna/riapre; matita apre il dialog di modifica; cestino apre la conferma. Le attività si collegano a una tappa dal loro editor in Attività.
- **Dialog e fogli collegati**:
  - "Modifica la tappa" (icona bandierina in cima): campo "Nome della tappa", riga data "Entro il" (pulsante data + "x"), campo "Note" (2 righe); pulsanti "Salva" (attivo con nome non vuoto) e "Annulla".
  - "Elimina la tappa": testo "Le attività collegate restano nel progetto, senza tappa."; pulsanti "Elimina" e "Annulla".
- **Stati**: vuoto: "Nessuna tappa. Le tappe dividono il progetto in passi: collega le attività a una tappa dal loro editor." Errore: "Dai un nome alla tappa."
- **Android e Windows**: identico, cambia solo la larghezza.

### Progetto, sezione "Calendario"
- **Dove si trova**: chip "Calendario" del progetto.
- **Scopo**: vedere mese per mese le attività del progetto (pianificate e in scadenza), le tappe e gli eventi collegati, con l'agenda del giorno scelto.
- **Contenuto**:
  - Barra del mese: freccia sinistra ("Mese precedente"), nome mese e anno al centro (per esempio "Dicembre 2026"), freccia destra ("Mese successivo"). Se il mese mostrato non è quello corrente compare sotto il pulsante testuale "Questo mese" (riporta a oggi e seleziona oggi).
  - Griglia del mese: riga delle sigle "lun mar mer gio ven sab dom" e celle quadrate con il numero del giorno; il giorno di oggi ha un bordo del colore principale, il giorno selezionato ha fondo evidenziato, i giorni fuori mese sono sbiaditi; sotto il numero fino a 3 puntini (colore principale per attività ed eventi, colore secondario per le tappe). Descrizione accessibile "12, 2 in programma".
  - Pulsante testuale "Collega un evento".
  - Agenda del giorno: titolo piccolo con la data scelta ("Oggi", "Domani" o data); se vuota "Niente in programma."; altrimenti, in ordine: "Eventi collegati" (righe con titolo, etichetta "Google Calendar" se l'evento viene da Google, pulsante testuale "Scollega"); righe tappa con bandierina "Tappa: Bozza finale"; "Scadenza" con le attività che scadono quel giorno; "Pianificata" con le attività pianificate quel giorno (stesse righe attività della sezione Attività, con casella e tocco per aprirle).
- **Azioni**: tocco su una cella seleziona il giorno e aggiorna l'agenda; frecce cambiano mese; "Collega un evento" apre il dialog; "Scollega" toglie il collegamento (l'evento resta nel calendario).
- **Dialog e fogli collegati**: "Collega un evento": titolo "Collega un evento"; elenco dei eventi del mese non ancora collegati, ognuno come pulsante testuale con titolo e sotto la data e l'ora ("2026-12-10 · 14:30" oppure "… · Tutto il giorno"); vuoto: "Nessun evento disponibile in questo mese."; pulsante "Chiudi". Toccando un evento lo collega e chiude.
- **Stati**: i mesi senza niente mostrano la griglia senza puntini e l'agenda vuota.
- **Android e Windows**: identico, cambia solo la larghezza (le celle quadrate si allargano con la colonna, massimo 760 dp).

### Progetto, sezione "Registro"
- **Dove si trova**: chip "Registro" del progetto.
- **Scopo**: vedere il tempo registrato dal timer sulle attività del progetto.
- **Contenuto**: voci raggruppate per giorno, più recenti in alto; titolo del giorno con totale ("Oggi · 1 h 20 min"); ogni voce ha il titolo, sotto l'ora ("14:30") oppure l'ora e il titolo dell'attività ("14:30 · Scrivere capitolo 2") e a destra la durata ("45 min"). In fondo, se le voci sono al limite, "Ultime N voci".
- **Azioni**: solo lettura.
- **Stati**: vuoto: "Nessun tempo registrato sulle attività del progetto. Avvia il timer da un'attività per vederlo qui."
- **Android e Windows**: identico, cambia solo la larghezza.

### Progetto, sezione "Documenti"
- **Dove si trova**: chip "Documenti" del progetto.
- **Scopo**: raccogliere link a pagine, file e cartelle (anche di Drive), routine collegate, e vedere gli obiettivi che contano il progetto. I file restano dove sono: qui c'è solo il collegamento.
- **Contenuto**:
  - Titolo piccolo "Documenti e collegamenti".
  - Due pulsanti con bordo affiancati (vanno a capo se stretti): "Aggiungi un link" (icona "+") e "Collega una routine" (icona frecce circolari) che apre un menu con le routine non ancora collegate (voce disattivata "Non ci sono routine da collegare." se nessuna).
  - Elenco di schede: icona (catena per un link, cartella per un indirizzo Google Drive, frecce circolari per una routine), titolo, riga piccola (indirizzo, oppure "Google Drive", oppure "Routine", oppure "Routine eliminata"), freccia a destra (apre; descrizione "Apri" o "Vai alle routine"), matita "Modifica il link" (non per le routine), "x" "Togli il collegamento".
  - Titolo piccolo "Obiettivi collegati": righe con bandierina e titolo dell'obiettivo; se nessuno: "Nessun obiettivo conta questo progetto. Lo colleghi dalla scheda di un obiettivo."; pulsante testuale "Vai agli obiettivi".
- **Azioni**: tocco sul link apre l'indirizzo nel browser (se non riesce: avviso "Non riesco ad aprire il link."); sulla routine va alla sezione Routine; "Vai agli obiettivi" va alla sezione Obiettivi.
- **Dialog e fogli collegati**: "Aggiungi un link" / "Modifica il link" (icona catena in cima): campo "Indirizzo" con segnaposto "Per esempio drive.google.com/…" (assente quando si modifica una routine) e campo "Titolo"; "Salva" (attivo se l'indirizzo non è vuoto) e "Annulla"; indirizzo non valido: avviso "Questo indirizzo non sembra valido."
- **Stati**: vuoto: "Nessun documento. Aggiungi il link a una pagina, a un file o a una cartella di Drive: il file resta lì, qui c'è solo il collegamento."
- **Android e Windows**: identico, cambia solo la larghezza; l'apertura dei link usa il browser del sistema.

### Progetto, sezione "Analisi"
- **Dove si trova**: chip "Analisi" del progetto.
- **Scopo**: vedere settimana per settimana tempo registrato e attività completate.
- **Contenuto**: riga "Ultime 8 settimane: 12 h registrati, 14 attività completate" (il numero di settimane è quello mostrato); se ci sono attività fatte con stima, "Stima delle attività fatte: 10 h · tempo registrato sul progetto: 12 h"; titolo piccolo "Tempo per settimana" e scheda con istogramma a barre verticali (una per settimana, colore principale, valore sopra la barra, data "gg/m" sotto); titolo piccolo "Attività completate per settimana" e scheda con istogramma (barre di colore secondario).
- **Azioni**: solo lettura (ogni barra ha una descrizione per i lettori di schermo, "Settimana del …: 2 h").
- **Stati**: vuoto: "Ancora niente da analizzare: registra del tempo o completa qualche attività."
- **Android e Windows**: identico, cambia solo la larghezza.

### Progetto, sezione "Storico"
- **Dove si trova**: chip "Storico" del progetto.
- **Scopo**: vedere cosa è successo al progetto (cambi di stato, date, nome, priorità, tappe, attività completate).
- **Contenuto**: voci raggruppate per giorno (titolo del giorno), ognuna con una frase a sinistra e l'ora a destra, per esempio "Progetto creato", "Progetto creato dal modello Tesi", "Rinominato da X a Y", "Stato da Attivo a In pausa", "Priorità da Bassa a Alta", "Scadenza da nessuna data a 20 dic", "Spostato da nessun progetto a X", "Tappa aggiunta: …", "Tappa raggiunta: …", "Tappa riaperta: …", "Tappa eliminata: …", "Completata: …".
- **Azioni**: solo lettura.
- **Stati**: vuoto: "Ancora niente nello storico."
- **Android e Windows**: identico, cambia solo la larghezza.

### Eliminare il progetto? (dialog)
- **Dove si trova**: cestino nella barra del progetto.
- **Scopo**: confermare l'eliminazione.
- **Contenuto**: titolo "Eliminare il progetto?"; testo "Le sue attività restano, senza progetto."; pulsanti "Elimina" e "Annulla".
- **Azioni**: "Elimina" chiude anche il progetto e torna all'elenco.
- **Android e Windows**: identico, cambia solo la larghezza.

### Salva come modello (dialog del progetto)
- **Dove si trova**: menu a tre puntini della barra del progetto > "Salva come modello".
- **Scopo**: salvare il progetto come modello riutilizzabile.
- **Contenuto**: titolo "Salva come modello"; testo grigio "Copia obiettivo, note, tappe, documenti, tag, campi personalizzati e le attività aperte con le loro checklist. Le date contano dall'inizio del progetto."; campo "Nome del modello" (precompilato col nome del progetto); campo "Descrizione"; pulsanti "Salva" (attivo con nome) e "Annulla". Dopo il salvataggio avviso "Modello salvato".
- **Android e Windows**: identico, cambia solo la larghezza.

### Dialog sulle attività dentro il progetto (completamento da una riga attività)
- **Dove si trova**: compaiono quando si spunta un'attività nelle sezioni Attività o Calendario del progetto.
- **Scopo**: gestire casi particolari di completamento.
- **Contenuto**:
  - "Non è ancora il momento" (se mancano prerequisiti obbligatori) oppure "Prima ne consigliava altre" (consigliati): testo "Restano da finire: A, B. Vuoi segnarla come completata lo stesso?", campo "Perché (facoltativo)", pulsanti "Completa lo stesso" e "Annulla".
  - "Completamento del padre": testo "«Titolo» ha sottoattività aperte. Completo anche quelle?", pulsanti "Completa anche le sottoattività" e "Lascia aperte le sottoattività".
  - "Motivo: Bloccata" (cambio di stato che chiede il motivo): testo di aiuto, campo "Motivo (facoltativo)", pulsanti "Salva" e "Salta".
- **Android e Windows**: dialog centrati, identici, cambia solo la larghezza.

---

## OBIETTIVI

### Obiettivi (elenco)
- **Dove si trova**: Pianificazione > Obiettivi (Android: Menu > Obiettivi). Si arriva anche dalle card "Obiettivi da seguire" della pagina Oggi, da "Vai agli obiettivi" nei Documenti di un progetto e da "Trasforma in Obiettivo" dell'Inbox.
- **Scopo**: vedere tutti gli obiettivi con stato di rischio e avanzamento.
- **Contenuto**:
  - Intestazione: titolo "Obiettivi" e pulsante tonale con "+" "Nuovo obiettivo".
  - Titolo piccolo "In corso" e righe degli obiettivi aperti; titolo "Chiusi" con le righe di quelli chiusi. I sotto-obiettivi non stanno nell'elenco principale: compaiono dentro l'insieme a cui appartengono.
  - Riga di obiettivo: scheda con pallino colore, titolo (una riga) e a destra una pillola colorata di stato; sotto riga grigia "2 h di 5 h · Ogni settimana · dal 1 al 7 dic" (valore raggiunto di obiettivo, periodo, finestra temporale); sotto barra a livelli (solo obiettivi aperti): barra arrotondata che si riempie fino al valore, con tacche verticali per Minimo, Obiettivo, Ideale e Massimo e scala fino al livello più alto.
  - Pillole: "Raggiunto", "In linea" (verdi), "A rischio" (ambra), "Fuori strada" (rosso), "Presto per dirlo", "Senza scadenza", "Niente di collegato" (grigie); negli obiettivi non attivi la pillola mostra lo stato ("In pausa", "Completato", "Abbandonato", "Archiviato"; "Attivo" non compare come pillola ma come rischio).
  - La stessa riga è usata nella pagina Oggi sotto il titolo "Obiettivi da seguire" (solo gli obiettivi che servono attenzione oggi e quelli giornalieri); tocco su una riga porta a Obiettivi.
- **Azioni**: tocco sulla riga apre la scheda dell'obiettivo; "Nuovo obiettivo" apre l'editor vuoto.
- **Dialog e fogli collegati**: nessuno dall'elenco.
- **Stati**: vuoto: "Ancora nessun obiettivo. Creane uno e collegalo a progetti, attività o routine: i progressi arrivano da soli."
- **Android e Windows**: Android: elenco a pagina intera, scheda o editor sostituiscono l'elenco, indietro di sistema chiude l'editor (se si modificava un obiettivo esistente torna alla scheda) o la scheda. Windows largo: elenco a sinistra (45%, massimo 580 dp) e scheda/editor a destra; a destra, finché non scegli, "Scegli un obiettivo per vedere come sta andando."

### Obiettivo (scheda di dettaglio)
- **Dove si trova**: tocco su una riga dell'elenco, su un sotto-obiettivo dentro un insieme, o dopo il salvataggio dell'editor.
- **Scopo**: capire come sta andando un obiettivo, con rischio spiegato in parole, previsione, tappe, collegamenti e storico, e agire (pausa, completamento, proposte, progressi a mano).
- **Contenuto** (colonna scorrevole larga al massimo 760 dp):
  - Barra in alto: freccia indietro; a destra matita "Modifica" e menu a tre puntini verticali "Altre azioni".
  - Menu a tre puntini, voci secondo lo stato: attivo: "Metti in pausa", "Segna come completato", "Abbandona", "Archivia"; in pausa: "Riprendi", "Abbandona", "Archivia"; completato o abbandonato: "Riattiva", "Archivia"; archiviato: "Riattiva". Sempre in fondo: "Personalizza la scheda" ed "Elimina".
  - Titolo grande dell'obiettivo; sotto riga grigia "Tempo · Ogni settimana · dal 1 al 7 dic"; se l'obiettivo è chiuso e ha un motivo: "Motivo: …".
  - Scheda "Progressi" (sempre in cima): in grande "2 h di 5 h" e a destra la pillola di stato; barra a livelli con tacche; riga grigia con i livelli ("Minimo 1 h · Obiettivo 5 h · Ideale 7 h", per i risultati misurati "Da 80 kg a 75 kg · ultima misura 77 kg" o "nessuna misura ancora"); etichetta colorata del livello raggiunto ("Minimo raggiunto", "Obiettivo raggiunto", "Ideale raggiunto", "Bonus raggiunto"); avviso rosso "Hai superato il massimo che volevi non oltrepassare."; "All'inizio: …" se l'obiettivo è stato ridimensionato; frasi che spiegano il rischio (per esempio "A questo ritmo arrivi a 4 h su 5 h.", "Ora vai a 30 min al giorno, ne servono 45 min.", "Nessun progresso da 6 giorni.", "Raggiunto in 3 degli ultimi 5 periodi.", "La scadenza era 3 dic.", "Ce l'hai fatta.", "Collega un progetto, un'attività, una routine o una categoria, oppure aggiungi i progressi a mano.", "Non ha ancora sotto-obiettivi.", "Sotto-obiettivi indietro: 2.", "La serie si è interrotta: l'ultimo giorno buono è stato 3 giorni fa."); in grassetto "Per farcela servono 45 min al giorno."; pulsanti con bordo di proposta (vanno a capo): "Abbassa a 4 h", "Sposta la scadenza a 20 dic", "Segna come completato", "Collega qualcosa".
  - Poi i riquadri (blocchi) nell'ordine scelto dall'utente; ordine predefinito: "Previsione", "Andamento", "Periodi precedenti", "Sotto-obiettivi", "Tappe", "Collegato a", "Aggiunti a mano", "Storico", "Note", "Ritmo", "Livelli". Un riquadro non compare se non serve al tipo di obiettivo o se è vuoto, vedi sotto. Preset "Essenziale" lascia visibili solo Previsione, Sotto-obiettivi e Tappe.
  - Riquadro "Previsione" (non per Insieme né Giorni di fila): riga "12 giorni passati, 18 rimasti" (o "12 giorni dall'inizio" senza scadenza); righe etichetta-valore "Ritmo attuale", "Alla fine arrivi a", "Servono", "Ci arrivi verso il" (o "Al ritmo attuale non ci arrivi"), "Affidabilità" con "bassa, pochi dati" / "media" / "alta". Se l'obiettivo non è attivo: "La previsione riparte quando l'obiettivo torna attivo."
  - Riquadro "Andamento" (non per Insieme): scheda con istogramma a barre verticali giornaliere con linea sottile della quota giornaliera dell'obiettivo (se c'è una scadenza e non è giornaliero) e didascalia "Ultimi 14 giorni" (il numero è quello mostrato); vuoto: "Ancora nessun progresso in questo periodo." Per Completamento senza progressi non compare.
  - Riquadro "Periodi precedenti" (non per Insieme, solo se esiste storico): scheda con una riga per periodo (data o intervallo + valore a destra) e sotto una barra a livelli (verde se l'obiettivo del periodo è stato raggiunto, grigia altrimenti).
  - Riquadro "Sotto-obiettivi" (solo Insieme): righe uguali a quelle dell'elenco, ognuna apre la scheda del sotto-obiettivo; vuoto: "Nessun sotto-obiettivo. Crea un obiettivo e scegli questo in Fa parte di."
  - Riquadro "Tappe": titolo piccolo e a destra pulsante tonale "+ Nuova tappa"; righe con casella di spunta, titolo (barrato se raggiunta), riga piccola ("a 20 h", "raggiunta 5 dic", "raggiunta", "entro 20 dic", "in ritardo" in rosso) e "x" per eliminare ("Tappa eliminata"). La casella è non modificabile nelle tappe con soglia sugli obiettivi senza ripetizione (si raggiungono da sole). Vuoto: "Dividi l'obiettivo in tappe per vedere i passi intermedi." oppure, per obiettivi che si ripetono: "Negli obiettivi che si ripetono le tappe si spuntano a mano."
  - Riquadro "Collegato a" (non per Risultato misurato né Insieme): titolo piccolo e pulsante tonale "+ Collega"; chip a capo del tipo "Progetto: Tesi", "Attività: …", "Routine: …", "Categoria: …", "Tag: …", "Parola: …", ognuno con una "x"; toccare un chip lo scollega (avviso "Collegamento tolto"); elementi cancellati mostrano "elemento eliminato". Vuoto: "Niente di collegato: i progressi arrivano solo da quello che aggiungi a mano."
  - Riquadro "Aggiunti a mano" (non per Insieme): titolo piccolo e pulsante tonale "+ Aggiungi progresso" (per Risultato misurato il pulsante è comunque questo titolo, il dialog si intitola "Registra una misura"); righe fino a 20 con importo ("+30 min", "-2", per le misure il valore) e sotto "giorno · nota" e una "x" per toglierla (avviso "Progresso tolto").
  - Riquadro "Storico": frasi con data e motivo, per esempio "Obiettivo cambiato da … a …", "Scadenza cambiata da … a …", "Messo in pausa", "Ripreso", "Completato", "Abbandonato", "Archiviato", "Riattivato", sotto "oggi · Motivo: …". Vuoto: "Qui trovi i cambi di obiettivo, scadenza e stato."
  - Riquadro "Note" (solo se ci sono note): scheda con titolo "Note" e testo.
  - Riquadro "Ritmo" (non per Insieme né Giorni di fila): scheda con "Tempo trascorso 40%" e "Avanzamento 55%" e una frase "Sei in anticipo o in pari con il tempo." oppure "Sei indietro rispetto al tempo trascorso."; senza scadenza: "Senza scadenza non c'è un tempo da confrontare."
  - Riquadro "Livelli" (non per Risultato misurato né Insieme): scheda con righe "Minimo", "Obiettivo", "Ideale", "Bonus", "Massimo" e il valore, con "(raggiunto)" accanto a quelli raggiunti; avviso se superato il massimo.
- **Azioni**: matita apre l'editor; menu cambia stato (Abbandona e Archivia chiedono un motivo facoltativo, gli altri agiscono subito); proposte aprono dialog di conferma; "+" dei riquadri aprono i dialog; tocco su un sotto-obiettivo apre la sua scheda.
- **Dialog e fogli collegati**: vedere i dialog dell'obiettivo qui sotto.
- **Stati**: avvisi in basso per le azioni ("Obiettivo eliminato", "Tappa eliminata", "Collegamento tolto", "Progresso tolto"; errore di inserimento: "Scrivi un numero diverso da zero.").
- **Android e Windows**: identico, cambia solo la larghezza; Android pagina intera con freccia/indietro, Windows nella colonna destra.

### Obiettivo (editor: nuovo e modifica)
- **Dove si trova**: "Nuovo obiettivo" nell'elenco, matita nella scheda, "Trasforma in Obiettivo" dall'Inbox (titolo dalla prima riga, resto nelle note).
- **Scopo**: definire cosa si misura, ogni quanto, i livelli da raggiungere, le date, il colore e l'appartenenza a un insieme.
- **Contenuto** (colonna scorrevole larga al massimo 760 dp):
  - Barra in alto: freccia indietro e pulsante pieno "Salva".
  - Campo grande "Nome".
  - Titolo "Cosa misuri": solo in creazione una fila di chip a selezione singola con i sette tipi: "Tempo", "Frequenza", "Quantità", "Completamento", "Giorni di fila", "Risultato misurato", "Insieme di obiettivi". Sotto, la frase d'aiuto del tipo scelto (per esempio "Conta il tempo registrato sulle cose collegate.", "Conta i giorni di fila in cui fai qualcosa di collegato, o che segni a mano. Se salti un giorno si riparte da zero.", "Un valore che misuri tu, che può salire o scendere: peso, voto medio, percentuale. Registri le misure e l'app calcola quanto manca.", "Raggruppa altri obiettivi. È raggiunto quando lo sono tutti, o almeno quanti ne scegli.").
  - Solo per Tempo, Frequenza e Quantità: titolo "Quando" e chip "Una volta", "Ogni giorno", "Ogni settimana", "Ogni mese", "Ogni anno" (in modifica solo il testo del periodo scelto).
  - In modifica: frase "Il tipo e la ripetizione non cambiano dopo la creazione, così lo storico resta confrontabile."
  - Per Quantità e Risultato misurato: campo "Unità (es. pagine, km)".
  - Titolo "Livelli": campi numerici con suffisso ("ore" per Tempo, "giorni" per Frequenza e Giorni di fila, l'unità per Quantità e Risultato, "%" per Completamento). Tipi normali: prima riga "Minimo", "Obiettivo", "Ideale"; seconda riga "Bonus", "Massimo"; frase "Il minimo è il livello sotto cui non scendere, l'ideale quello a cui puntare se va tutto bene. Sono facoltativi." Risultato misurato: "Parti da" e "Obiettivo" affiancati e frase "Può anche scendere: da 80 a 75 kg vale come 5 kg da fare. La percentuale è un risultato misurato con unità %." Insieme: campo "Quanti ne servono" e frase "Scrivi quanti sotto-obiettivi devono essere raggiunti: tutti, oppure almeno uno o due. I sotto-obiettivi li aggiungi creando un obiettivo e scegliendo questo in Fa parte di."
  - Solo se non è un Insieme e ci sono insiemi disponibili: titolo "Fa parte di" e chip "Nessuno" più un chip per ogni insieme aperto disponibile.
  - Scheda con: riga "Inizio" (data e pulsante "Scegli"), riga "Scadenza" (data o "Nessuna", pulsanti "Togli" e "Scegli"), selettore "Colore" (cerchietti).
  - In modifica, quando cambiano livelli o scadenza: campo "Perché cambi obiettivo o scadenza? (facoltativo)".
  - Campo "Note" (3 righe).
- **Azioni**: "Salva" salva e apre la scheda dell'obiettivo; freccia scarta.
- **Dialog e fogli collegati**: selettore di data (dialog Material).
- **Stati**: errori in basso: "Dai un nome all'obiettivo.", "Scrivi un obiettivo maggiore di zero.", "Il minimo va sotto l'obiettivo e l'ideale sopra.", "La scadenza non può venire prima dell'inizio.", "Il completamento arriva al massimo al 100%.", "Scrivi da dove parti, diverso dall'obiettivo.", "Si può mettere solo dentro un insieme di obiettivi che non è a sua volta dentro un altro." Conferma: "Obiettivo salvato".
- **Android e Windows**: identico, cambia solo la larghezza. Da verificare: la sezione "Fa parte di" non è mostrata quando il tipo scelto è Insieme, quindi dall'editor non si annida un insieme dentro un altro, anche se il manuale parla di insiemi annidati fino a quattro livelli (incongruenza codice/manuale, da chiarire con Matteo prima di disegnare).

### Obiettivo, dialog della scheda
- **Dove si trova**: aperti dalla scheda dell'obiettivo (menu, proposte, pulsanti dei riquadri). Uno alla volta.
- **Contenuto**:
  - Motivo (Abbandona o Archivia): titolo "Abbandona" o "Archivia", testo "Vuoi annotare il motivo?", campo "Motivo (facoltativo)", pulsanti "Conferma" e "Annulla".
  - "Abbassare l'obiettivo?": testo "Diventa 4 h. Quello iniziale resta nello storico e puoi rialzarlo quando vuoi.", campo "Perché cambi obiettivo o scadenza? (facoltativo)", "Conferma" e "Annulla".
  - "Spostare la scadenza?": testo "La nuova scadenza è 20 dic. Lo spostamento resta nello storico.", stesso campo, "Conferma" e "Annulla".
  - "Eliminare l'obiettivo?": testo "Spariscono anche tappe e progressi aggiunti a mano. Se vuoi conservarli, archivialo."; pulsanti "Elimina" e "Annulla".
  - "Cosa colleghi?": riga di chip tipo "Progetto", "Attività", "Routine", "Categoria", "Tag", "Parola". Per gli altri tipi elenco scorrevole (al massimo 320 dp) di voci a una riga, toccando una voce si collega e il dialog si chiude (propone solo ciò che non è già collegato); vuoto: "Non c'è niente da collegare di questo tipo." Per "Parola": campo "Parola nel titolo", frase "Conta ogni attività e ogni sessione del registro che ha questa parola nel titolo, anche quelle future.", pulsante testuale "Aggiungi la regola" (attivo con parola non vuota). Solo "Annulla" in fondo.
  - "Nuova tappa": campo "Nome della tappa"; solo per obiettivi senza ripetizione campo "Si raggiunge da sola a (facoltativo)" con suffisso (ore, giorni, unità, %) e frase "Lascia vuoto per spuntarla a mano."; riga data "Entro" (Scegli/Togli, "Nessuna"); pulsanti "Aggiungi" (attivo con nome) e "Annulla".
  - "Aggiungi progresso" (per Risultato misurato "Registra una misura"): campo numerico etichettato secondo il tipo ("Minuti", "Giorni", "Quantità", "Punti percentuali", "Misura") con l'unità come suffisso; frase "Usa un numero negativo per correggere un conteggio sbagliato." (per le misure: "Scrivi il valore misurato, non la differenza."); campo "Nota (facoltativa)"; riga data "Giorno" (Scegli, di default oggi); pulsanti "Aggiungi" e "Annulla". Per Giorni di fila il valore parte da 1.
  - "Sezioni della scheda" (Personalizza la scheda): frase "Valgono per tutti gli obiettivi. Progressi resta sempre in cima; una sezione che non serve a un tipo di obiettivo lì non compare." (se l'obiettivo ha un proprio layout, in testa anche "Queste modifiche valgono solo per questo obiettivo."); due chip preset "Completa" e "Essenziale"; undici righe (una per riquadro) con nome, eventuale nota "Non per questo obiettivo", freccia su, freccia giù e interruttore mostra/nascondi; in fondo i pulsanti testuali "Ripristina predefinita" e "Applica a tutti gli obiettivi" (attivi solo se l'obiettivo ha un layout proprio); pulsante "Chiudi". Ogni cambio si applica subito alla scheda dietro.
- **Android e Windows**: dialog centrati su entrambi, identici, cambia solo la larghezza.

---

## STATISTICHE

### Statistiche (schermata)
- **Dove si trova**: Pianificazione > Statistiche (Android: Menu > Statistiche).
- **Scopo**: capire come è andato il periodo: tempo registrato, focus, attività, interruzioni, piano contro realtà, routine, obiettivi e revisioni. Tutto è calcolato sul dispositivo. Pagina in sola lettura, a colonna singola centrata (larghezza massima 920 dp), anche su Windows.
- **Contenuto** (dall'alto):
  - Intestazione: titolo "Statistiche" e a destra pulsante testuale "Personalizza".
  - Barra del periodo: riga di chip a selezione singola "Giorno", "Settimana", "Mese", "Trimestre", "Anno", "Personalizzato" (a capo se stretto); sotto riga con pulsante con bordo "Oggi", freccia sinistra "Periodo precedente", freccia destra "Periodo successivo" (disattivata se non si può andare nel futuro) e a destra l'etichetta del periodo mostrato (per esempio la settimana o il mese). Con "Personalizzato" compaiono due pulsanti testuali "Dal 1 dic" e "al 14 dic" che aprono il selettore di data.
  - Sei riquadri di riepilogo, sempre in cima, in fila che va a capo (larghezza minima 150 dp ciascuno): ogni riquadro ha etichetta piccola, valore grande e nota di confronto. "Tempo registrato", "Focus", "Media al giorno" (nota "mediana 1 h"), "Attività completate", "Interruzioni", "Giorni attivi" (valore "5 su 7"). Le note di confronto sono "2 h in più", "30 min in meno" o "come prima", colorate: verde se migliora, rosso se peggiora, grigio senza direzione (per le interruzioni meno è meglio).
  - Riga grigia "Confronto con la settimana scorsa" (o "Confronto con gli stessi giorni di …" quando il periodo precedente è parziale).
  - Poi le sezioni scelte dall'utente, nell'ordine scelto; ordine predefinito: "Cosa emerge", "Andamento", "Dove va il tempo", "Quando lavori", "Focus e interruzioni", "Piano e realtà", "Routine", "Obiettivi", "Revisioni della giornata". Routine, Obiettivi e Revisioni compaiono solo se nel periodo c'è qualcosa.
  - "Cosa emerge": vedi sotto.
  - "Andamento": scheda con istogramma a barre verticali, una barra per giorno/settimana/mese a seconda del periodo, in due toni (tempo registrato in tono chiaro, parte di Focus in tono pieno), massimo scritto in alto a sinistra, etichette sull'asse in basso, griglia di due righe orizzontali; legenda "Focus" / "Altro tempo".
  - "Dove va il tempo": scheda con briciole di pane "Tutto › Studio › Tesi" e a destra pulsante testuale "Torna su" quando si è scesi di livello; righe per fetta: pallino colore, nome ("Senza categoria"/"Senza progetto" per il resto), "5 sessioni" (a livello sessione la data), "3 h · 42%", barra di quota sotto. Livelli: categoria, progetto, attività, singole sessioni; toccando una riga si scende di un livello (le sessioni non si aprono). Vuoto: "Nessuna attività registrata nel periodo."
  - "Quando lavori": scheda con mappa di calore 7 righe (giorni della settimana, sigla a sinistra) per 24 colonne (ore; etichette ogni poche ore in basso), celle più scure dove c'è più tempo; legenda "meno" con quattro quadratini di intensità crescente e "più".
  - "Focus e interruzioni": scheda con "3 h 20 min · 8 sessioni con il timer", "durata tipica 25 min · la più lunga 50 min", "1,5 interruzioni ogni ora di Focus", elenco "Come sono finite" (Completate, Parziali, Interrotte, Abbandonate con il numero) ed elenco "Cause delle interruzioni" (Persone, Telefono, Notifiche, Pausa personale, Altro, ognuna "3 volte, 10 min" con barra ambra proporzionale). Vuoto: "Nessuna sessione con il timer nel periodo."
  - "Piano e realtà": scheda con "Pianificato 10 h, registrato 8 h in 5 giorni", in grande "Hai fatto il 80% del tempo pianificato" con barra, "Attività pianificate fatte: 6 su 8", "Rimaste indietro: 2", "Finite dopo la scadenza: 1", "Stime: in mediana ci metti il 120% del previsto (6 attività)" e, sotto "Dove hai sforato di più", righe titolo + "stimate 30 min, fatte in 1 h". Vuoto: "Niente di pianificato nel periodo. Usa il Planner per confrontare piano e realtà."
  - "Routine": scheda con una riga per routine (nome e "4 su 5", barra verde di completamento, e sotto "parziali 1, saltate 0").
  - "Obiettivi": scheda con "Attivi 3, raggiunti nel periodo 1, lasciati 0", righe "Titolo — raggiunto", "Ridimensionati 1, messi in pausa 0", righe delle tappe raggiunte (titolo tappa e nome obiettivo).
  - "Revisioni della giornata": scheda con "Giornate chiuse 5, saltate 2" e, se c'è, "Voto medio 3,8 su 5".
- **Azioni**: chip e frecce cambiano periodo (le frecce a destra sono disattivate sul presente); "Oggi" riporta al periodo corrente; tocco su una fetta di "Dove va il tempo" scende di livello; "Personalizza" apre il dialog; nessuna scorciatoia da tastiera propria (da verificare le scorciatoie globali dell'app su Windows).
- **Dialog e fogli collegati**: "Sezioni delle statistiche" (sotto), selettore di data per il periodo personalizzato.
- **Stati**: pagina vuota se non c'è niente nel periodo: "Non c'è ancora niente in questo periodo. Le statistiche si riempiono man mano che usi timer, attività e routine." (restano barra del periodo e "Personalizza"). Prima che i dati siano pronti la pagina mostra solo il titolo. Sezioni senza dati non compaiono.
- **Android e Windows**: identico, cambia solo la larghezza (colonna centrata fino a 920 dp, i riquadri si dispongono in più colonne). Android: pagina intera, i riquadri a capo su due colonne circa; Windows: più riquadri per riga.

### Cosa emerge (sezione suggerimenti)
- **Dove si trova**: prima sezione sotto i riquadri di Statistiche (spostabile con Personalizza).
- **Scopo**: frasi di commento automatico sul periodo, con natura dichiarata e affidabilità, che l'utente può spiegare, nascondere o disattivare.
- **Contenuto**: titolo piccolo "Cosa emerge"; una scheda per suggerimento con icona "i" (informazione) colorata, frase (per esempio "Hai registrato il 20% di tempo in più rispetto al periodo prima.", "Sembra che tu ti concentri meglio tra le 9 e le 11: lì cade il 55% del tuo Focus.", "Le tue stime sono strette: in mediana ci metti il 30% in più del previsto. Prova a lasciare un margine.", "Ti interrompe soprattutto: Telefono, 5 volte su 12.", "Nei giorni pianificati hai fatto il 60% del tempo previsto. Prova a pianificare meno.", "Yoga: completata 2 volte su 5."), riga piccola "Dato · affidabilità media" (le nature sono "Dato", "Ipotesi", "Suggerimento"; affidabilità bassa/media/alta), "x" a destra ("Nascondi per questo periodo"), e due pulsanti testuali "Perché" (apre una spiegazione di come è calcolato) e "Non mostrare più questo tipo". In fondo riga con, se ci sono tipi nascosti, "2 tipi nascosti" e pulsante "Mostrali di nuovo", e a destra la scritta "Nascondi i suggerimenti" con interruttore acceso.
- **Azioni**: "Perché" apre/chiude la spiegazione; "x" nasconde per il periodo; "Non mostrare più" silenzia il tipo; interruttore spegne tutti.
- **Stati**: senza dati: "Per ora niente da segnalare: servono un po' più di dati." Con i suggerimenti spenti: "Hai nascosto i suggerimenti." con pulsante "Mostra i suggerimenti".
- **Android e Windows**: identico, cambia solo la larghezza.

### Sezioni delle statistiche (dialog Personalizza)
- **Dove si trova**: pulsante "Personalizza" in alto a destra di Statistiche.
- **Scopo**: scegliere quali sezioni vedere sotto i riquadri e in che ordine; la scelta si sincronizza con gli altri dispositivi.
- **Contenuto**: titolo "Sezioni delle statistiche"; frase "I riquadri del riepilogo restano sempre in cima; una sezione senza dati nel periodo non compare comunque."; due chip preset "Completa" (tutte) ed "Essenziale" (solo Cosa emerge, Dove va il tempo, Piano e realtà, Obiettivi); nove righe (una per sezione) con nome, freccia su ("Sposta su"), freccia giù ("Sposta giù") e interruttore mostra/nascondi; pulsante "Chiudi".
- **Azioni**: ogni modifica si applica subito alla pagina dietro.
- **Android e Windows**: dialog centrato su entrambi, identico, cambia solo la larghezza.

## Strumenti, impostazioni e funzioni Windows

### Notifiche (centro notifiche)
- **Dove si trova**: Windows, barra laterale gruppo "Strumenti" > Notifiche; Android, Menu > Notifiche. Si apre anche toccando una notifica di sistema che non punta a un elemento preciso.
- **Scopo**: vedere promemoria e avvisi del timer ricevuti e quelli in arrivo, e rispondere.
- **Contenuto** (colonna unica, larga al massimo 720 dp, scorre):
  - Titolo "Notifiche" a sinistra; a destra due pulsanti icona: spunta ("Segna tutte come lette", disattivato se non c'è nulla da leggere) e cestino ("Elimina le lette", disattivato se non ci sono lette).
  - Chip di filtro: "Tutte", "Da leggere", "Rinviate".
  - Se i promemoria sono spenti su questo dispositivo, riga grigia "I promemoria sono disattivati su questo dispositivo: li riattivi in Impostazioni."
  - Solo con filtro "Tutte" e se ci sono promemoria programmati: sezione "In arrivo", righe con icona campanella (triangolo di avviso se importante), titolo e a destra giorno e ora ("%1$s, %2$s").
  - Poi le notifiche raggruppate per giorno, ogni giorno con intestazione (Oggi, Ieri, data). Ogni notifica è una scheda arrotondata: icona a sinistra (campanella, play per timer, avviso se importante, spunta in cerchio se completata; nel colore principale se non letta), titolo (grassetto e pallino colorato se non letta), testo, riga grigia con ora, "Rinviata a …", "Fatto", "Senza suono"; a destra menu a tre puntini.
  - Sotto il testo, pulsanti testuali: "Completa" (solo per attività), "Rinvia" (solo promemoria non completati), "Apri" (se l'elemento esiste).
- **Azioni**:
  - Tocco sulla scheda: apre l'attività, evento, routine o timer collegato (o la sezione).
  - Tre puntini: "Segna come letta" (solo se non letta), "Elimina".
  - "Rinvia" apre un menu: "Tra 5 minuti" (o la durata scelta nelle impostazioni), "Tra 1 ora", "Tra 3 ore", "Domani alle hh:mm".
  - "Completa" spunta l'attività dall'avviso.
- **Dialog e fogli collegati**: nessun dialog; menu a tendina per Rinvia e per i tre puntini.
- **Stati**:
  - Vuoto: "Qui arrivano i promemoria e gli avvisi del timer. Per ora non c'è niente."
  - Vuoto con filtro: "Nessuna notifica qui."
  - Messaggi di errore/riscontro come avvisi in basso.
- **Android e Windows**: identico, cambia solo la larghezza (su Windows la colonna resta a 720 dp centrata nella finestra). Windows: le notifiche di sistema escono come avvisi dal tray; Android: dalla notifica di sistema si può completare o rinviare senza aprire l'app (azioni della notifica, fuori dall'interfaccia dell'app).

### Aggiungi promemoria (dialog dentro gli editor)
- **Dove si trova**: nel riquadro "Promemoria" dei dettagli di un'attività, di un evento e di una routine, con il pulsante "Aggiungi promemoria". Non si apre dal centro notifiche.
- **Scopo**: aggiungere un promemoria relativo a una data dell'elemento.
- **Contenuto**:
  - Nel riquadro "Promemoria" nell'editor: elenco di righe (icona campanella, avviso se importante; testo come "10 minuti prima" o "Il giorno prima alle 09:00", con prefisso "Scadenza:", "Giorno pianificato:" o "Inizio:" quando le date sono più d'una; eventuale "· si ripete ogni 15 min, 3 volte al massimo"; X "Togli promemoria"), poi il pulsante con più "Aggiungi promemoria".
  - Se manca la data: suggerimento "Aggiungi una scadenza o un giorno pianificato per impostare un promemoria." (per le routine: "Scegli almeno un giorno per ricevere un promemoria."); un promemoria senza data mostra "(senza data, per ora non suona)". Se i promemoria sono spenti: "I promemoria sono disattivati su questo dispositivo: li riattivi in Impostazioni."
  - Dialog "Nuovo promemoria", scorre in verticale:
    - se ci sono più date: bottoni a segmenti "Scadenza" / "Giorno pianificato" / "Inizio";
    - chip dell'anticipo. Per elementi con orario: "All'inizio", "5 minuti prima", "10 minuti prima", "15 minuti prima", "30 minuti prima", "1 ora prima", "2 ore prima", "1 giorno prima"; per elementi di tutto il giorno: "Il giorno stesso", "Il giorno prima", "2 giorni prima", "Una settimana prima"; sempre in fondo il chip "Altro";
    - con "Altro": campo numerico "Quanto prima" (per elementi di tutto il giorno "Giorni prima", massimo 4 cifre, rosso se non valido) e, se c'è orario, bottoni a segmenti "Minuti" / "Ore" / "Giorni";
    - per elementi di tutto il giorno: pulsante testuale "Alle hh:mm" che apre il selettore dell'ora;
    - riga con interruttore "Importante" con sottotitolo "Suona anche nelle ore di silenzio";
    - blocco "Ripeti se non rispondo": chip "No", "Ogni 5 min", "Ogni 15 min", "Ogni 30 min", "Ogni ora"; se attivo, chip "1 volte", "3 volte", "5 volte" e interruttore "L'ultima suona anche nelle ore di silenzio";
    - pulsanti "Annulla" e "Aggiungi" (disattivato finché la durata non è valida).
- **Azioni**: tocco sui chip; X per togliere un promemoria (si salva subito).
- **Dialog e fogli collegati**: selettore dell'ora (finestra con campo ora 24 ore, "OK" / "Annulla").
- **Stati**: durata non valida in rosso; già presente = non si duplica.
- **Android e Windows**: identico, cambia solo la larghezza del dialog.

### Impostazioni (hub)
- **Dove si trova**: Windows, barra laterale gruppo "Strumenti" > Impostazioni; Android, Menu > Impostazioni.
- **Scopo**: raccogliere tutte le impostazioni in categorie e permettere di cercarle.
- **Contenuto** (colonna unica, larga al massimo 720 dp; titolo "Impostazioni"):
  - Campo di ricerca con lente e placeholder "Cerca nelle impostazioni" (X "Cancella la ricerca" quando c'è testo).
  - Elenco di schede categoria, ognuna con titolo, riga di descrizione grigia e freccia a destra. Nell'ordine:
    - "Account e sincronizzazione" – "Accedi con Google e sincronizza tra i tuoi dispositivi."
    - "Google Calendar" – "Collega Google Calendar e gestisci i conflitti di orario."
    - "Google Tasks" – "Liste di Google e attività senza durata"
    - "Aspetto" – "Tema, colori, densità e movimento."
    - "Home" – "Pagina iniziale e sezioni di Oggi."
    - "Attività in ritardo" – "Attività in ritardo e come gestirle."
    - "Planner" – "Piano del mattino, stile del punteggio e pesi dei fattori."
    - "Promemoria e notifiche" – "Promemoria, suoni e ore di silenzio." (contiene anche le Automazioni)
    - "Windows" – "Scorciatoie, avvio col sistema e chiusura." (solo Windows)
    - "Categorie e tag" – "Categorie e tag per organizzare."
    - "Modelli e campi" – "Modelli di attività e progetti, campi su misura."
    - "Backup e esportazione" – "Copie dei dati, ripristino ed esportazione."
    - "Cestino" – "Elementi eliminati da ripristinare o cancellare"
    - "Diagnostica" – "Log e informazioni per l'assistenza."
    - "Info" – "Versione dell'app."
  - In fondo, riga con interruttore "Mostra le impostazioni avanzate" – "Opzioni in più, utili quando vuoi rifinire." (nascoste di default: Sezioni di Oggi, Mini finestra, Voci del menu nella tray; le categorie senza voci visibili non compaiono).
- **Azioni**:
  - Tocco su una scheda: apre la categoria nella stessa pagina, con in alto il pulsante testuale con freccia indietro "Tutte le impostazioni".
  - Scrivere nella ricerca mostra, al posto delle schede, le sole voci che corrispondono (tutte le parole devono comparire, accenti e maiuscole ignorati; la ricerca raggiunge anche le voci avanzate), raggruppate per categoria.
  - Indietro del sistema o Esc: torna alla sezione precedente dell'app (non alla lista delle categorie).
- **Dialog e fogli collegati**: i dialog delle singole categorie (sotto).
- **Stati**: nessun risultato: "Nessuna impostazione corrisponde." Le sezioni con effetto limitato riportano accanto al titolo "· solo questo dispositivo" o "· uguale su tutti i dispositivi" (es. Aspetto e Windows: solo questo dispositivo; Home: uguale su tutti).
- **Android e Windows**: identico, cambia solo la larghezza; la categoria "Windows" esiste solo su Windows; la riga Wi-Fi in Account e sincronizzazione solo su Android; il colore menta tra gli accenti solo su Windows. Nessuna disposizione a due colonne per le impostazioni.

### Account e sincronizzazione
- **Dove si trova**: Impostazioni > "Account e sincronizzazione".
- **Scopo**: accedere con Google, vedere lo stato della sincronizzazione, gestire le versioni messe da parte e i dispositivi collegati.
- **Contenuto**:
  - Titolo piccolo "Account e sincronizzazione", poi scheda dell'account:
    - Cloud non configurato: "Questa versione dell'app non ha la configurazione del cloud. I dati restano su questo dispositivo."
    - Non collegato: suggerimento "Accedi con Google per avere gli stessi dati sul telefono e sul PC. Senza accesso l'app funziona lo stesso, solo su questo dispositivo." e pulsante pieno con icona persona "Accedi con Google" (durante l'accesso "Accesso in corso…", disattivato).
    - Sessione scaduta o dispositivo revocato: riga rossa con avviso "La sessione è scaduta o questo dispositivo è stato revocato da un altro. Accedi di nuovo per riprendere la sincronizzazione: i dati su questo dispositivo sono al sicuro." più il pulsante di accesso.
    - Collegato: "Accesso con indirizzo email", righe di stato: "Sincronizzazione in corso…" / "Non ancora sincronizzato" / "Ultima sincronizzazione: gg/mm hh:mm", poi "Modifiche da inviare: N" oppure "Tutte le modifiche sono nel cloud"; eventuale problema in rosso con icona avviso: "Nessuna connessione. Riprovo da solo appena torna la rete.", "Per oggi è finita la quota gratuita del cloud. Riprende da sola alle …; intanto lavori in locale come sempre.", "Il cloud ha risposto con un errore. Riprovo tra poco.", "Non sono riuscito a unire i dati scaricati. Riprovo tra poco; i dati locali non sono cambiati."; pulsanti "Sincronizza ora" (pieno, con frecce circolari; rotellina mentre lavora) e "Esci" (con bordo, icona uscita).
    - Solo Android, in fondo alla scheda: interruttore "Sincronizza in background solo con Wi-Fi" con spiegazione "Spento, i lavori in background usano anche i dati mobili. La sync manuale e quella all'apertura funzionano sempre. Vale solo su questo dispositivo."
  - Se ci sono conflitti: sezione "Versioni messe da parte" con scheda: testo "Quando lo stesso elemento cambia su due dispositivi vince la modifica più recente. L'altra versione resta qui: puoi ripristinarla o ignorarla." e per ogni elemento titolo (o "Senza titolo"), riga grigia "tipo · motivo · data" (motivi: "La tua modifica su questo dispositivo", "La modifica arrivata da un altro dispositivo", "Non applicata: esiste già un elemento uguale", "Non applicata: manca l'elemento a cui appartiene"), pulsanti "Ripristina" (solo per le modifiche concorrenti) e "Ignora"; con più di un elemento anche "Ignora tutte".
  - Solo se collegato: sezione "Dispositivi collegati" con scheda: pulsante testuale "Mostra i dispositivi" (poi rotellina); elenco: nome del dispositivo (con " (questo dispositivo)" per quello in uso), riga grigia "piattaforma · ultima sincronizzazione gg/mm hh:mm", "ID xxxxxx" se più dispositivi hanno lo stesso nome, e per gli altri dispositivi il pulsante testuale "Revoca accesso" (con rotellina durante la revoca).
- **Azioni**: tocco sui pulsanti; su Windows l'accesso apre il browser per l'autorizzazione Google (da verificare il dettaglio grafico).
- **Dialog e fogli collegati**:
  - "Uscire dall'account?": "La sincronizzazione si ferma su questo dispositivo. I dati restano qui; quando accedi di nuovo vengono uniti a quelli nel cloud. Le modifiche non ancora inviate partono al prossimo accesso." Pulsanti "Annulla" e "Esci".
  - "Collega Google Calendar?" (subito dopo un primo accesso): "Hai appena fatto l'accesso. Vuoi sincronizzare anche il calendario, così vedi gli appuntamenti su tutti i dispositivi?" Pulsanti "Non ora" e "Collega ora".
  - "Revocare l'accesso a [nome]?": "Il dispositivo non potrà più leggere né scrivere nel cloud finché non accede di nuovo con Google. I dati già salvati sul dispositivo non vengono cancellati. Il blocco funziona solo se le regole di Firestore del progetto sono aggiornate." più riga grigia "ID xxxxxx"; pulsanti "Annulla" e "Revoca accesso" (disattivati mentre lavora).
- **Stati**: avvisi in basso dopo la revoca: "Accesso revocato: il dispositivo non può più sincronizzare"; se non è bloccabile: "Tolto dalla lista, ma non bloccato: usa una versione dell'app senza revoca. Aggiornala lì o esci da quel dispositivo."; errore: "Non riesco a revocare il dispositivo. Controlla la connessione e riprova."; elenco non leggibile: "Non riesco a leggere l'elenco dei dispositivi adesso."; esci senza rimozione: "Sei uscito, ma non sono riuscito a rimuovere il dispositivo dall'elenco. Puoi rimuoverlo da un altro dispositivo collegato."; "Versione ripristinata"; "Sincronizzazione completata".
- **Android e Windows**: identico; Android ha in più l'interruttore "solo Wi-Fi" e l'accesso con il selettore account di sistema; Windows ha anche il pulsante "Sincronizza" nella barra laterale.

### Google Calendar (impostazioni)
- **Dove si trova**: Impostazioni > "Google Calendar" (la categoria mostra prima "Conferma per sovrapposizioni", poi il collegamento).
- **Scopo**: collegare Google Calendar a questo dispositivo, scegliere quali calendari vedere e copiare gli eventi di MyRoutines su Google.
- **Contenuto**:
  - Titolo "Google Calendar" e scheda del collegamento:
    - non configurato: "Questa versione dell'app non ha il collegamento a Google configurato.";
    - non collegato: "Collega Google Calendar per vedere i tuoi appuntamenti nel calendario, in Oggi e nel Planner, e per creare eventi su Google dall'app. Il collegamento vale solo per questo dispositivo." e pulsante pieno con icona calendario "Collega Google Calendar" ("Collegamento in corso…");
    - collegato: "Collegato come email", stato (stessi testi di sincronizzazione; "Modifiche da mandare a Google: N" oppure "Tutto allineato con Google"; problema in rosso, o "L'accesso a Google Calendar è scaduto o è stato tolto. Collegalo di nuovo." con pulsante "Collega Google Calendar"), pulsanti "Aggiorna ora" (pieno) e "Scollega" (con bordo, icona uscita).
  - Se collegato: sezione "Calendari", scheda con una voce per calendario: pallino colorato, titolo, riga grigia "Principale · Solo lettura", chip "Mostra"; se mostrato anche chip "Nel Planner" e, se scrivibile, "Modificabile dall'app"; poi tre chip esclusivi di privacy "Tutti i dettagli", "Solo il titolo", "Solo "Occupato"". Elenco vuoto: "Nessun calendario per ora: arrivano al primo aggiornamento."
  - Sezione "Copia su Google": testo "Gli eventi di MyRoutines compaiono anche nel calendario Google scelto. Puoi regolare blocchi, routine programmate e regole per categorie e progetti. La copia va in un solo verso: se la cambi su Google, al passaggio successivo torna com'era. La scelta vale per tutti i tuoi dispositivi."; chip "Non copiare" più un chip per ogni calendario scrivibile; se ne è scelto uno: interruttori "Copia anche i blocchi" e "Copia le routine programmate, con ora preferita e durata stimata", pulsante testuale "Regole per categorie e progetti"; "Copie su Google: N"; durante la pulizia "Sto togliendo le copie da Google…"; pulsante "Togli le copie da Google".
  - Sezione "Chi copia" (se c'è una copia attiva e dispositivi noti): testo "Copia il primo dispositivo dell'elenco. Se non si fa sentire per il tempo scelto, copia il successivo, e così via; quando il primo torna, riprende lui."; righe per dispositivo con nome (" (questo dispositivo)"), "piattaforma · Copia adesso / Di riserva / Non vede il calendario scelto / Non si fa sentire da più di N ore (ultima volta: …)" e due frecce su/giù; "Passa al successivo dopo" con chip "6 ore", "12 ore", "24 ore", "48 ore".
  - Se presenti: sezione "Modifiche messe da parte" ("Queste modifiche non sono arrivate su Google. Puoi riapplicarle oppure lasciar stare e tenere la versione di Google."; per elemento titolo, "calendario · Nel frattempo è cambiato su Google / è stato eliminato su Google / Google non ha accettato la modifica", pulsanti "Riapplica la mia" e "Lascia stare"); sezione "Copie importate da aggiornare" (spiegazione, "Google Calendar: … · Nell'app: …", pulsanti "Usa versione Google" e "Tieni versione app").
- **Azioni**: tocco sui chip e sui pulsanti; frecce per ordinare i dispositivi.
- **Dialog e fogli collegati**:
  - "Scollegare Google Calendar?": "Gli eventi di Google spariscono da questo dispositivo e l'app perde l'accesso. Su Google non cambia niente." (più "Ci sono modifiche non ancora arrivate su Google (N): scollegando le perdi." se ce ne sono); pulsanti "Annulla" e "Scollega".
  - "Togliere le copie da Google?": "La copia si spegne e le N copie spariscono da Google Calendar. In MyRoutines non cambia niente." Pulsanti "Annulla" e "Togli le copie da Google".
  - "Regole di copia" (finestra che scorre): spiegazione su precedenza (progetto prevale su categoria; con più regole uguali prevale "Non copiare"), intestazioni "Categorie" e "Progetti"; per ogni categoria o progetto (nome, "progetto · categoria") tre chip: "Impostazioni globali" (per i progetti "Eredita categoria o impostazioni globali"), "Copia", "Non copiare"; vuoti: "Non ci sono categorie da configurare." / "Non ci sono progetti da configurare."; pulsante "Chiudi".
- **Stati**: errori: "Non sono riuscito a collegare Google Calendar: …", "Google non ha dato l'accesso al calendario. Riprova e, nella pagina di Google, lascia spuntate le caselle del calendario.", "Nel progetto Google dell'app la Google Calendar API non è attiva: va abilitata nella console di Google Cloud.", "Google non riconosce questa installazione dell'app: …", "Non riesco a raggiungere Google. Controlla la connessione e riprova."; avviso "Alcune modifiche aspettano: il loro calendario non è più modificabile dall'app."
- **Android e Windows**: identico nell'interfaccia; cambia solo il modo di dare il consenso (schermata di sistema su Android, browser su Windows: da verificare).

### Google Tasks (impostazioni)
- **Dove si trova**: Impostazioni > "Google Tasks".
- **Scopo**: scambiare con Google le attività senza durata di alcune liste.
- **Contenuto**:
  - Scheda collegamento: non configurato come per il Calendario; non collegato: "Collega Google Tasks: le attività senza durata delle liste che scegli vanno su Google con titolo, note e scadenza, e i task di Google entrano nell'app." e, se un altro dispositivo fa lo scambio, "Lo scambio con Google lo fa «nome». Qui vedi i risultati con la sincronizzazione.", pulsante pieno con spunta "Collega Google Tasks"; collegato: "Google Tasks collegato", stato (ultima sincronizzazione, "Ultimo passaggio: N verso Google, N da Google", problemi come per Calendar, "L'accesso a Google Tasks è scaduto o è stato tolto. Collegalo di nuovo."), riga "È questo dispositivo a scambiare le attività con Google." oppure "Nessun dispositivo sta scambiando le attività con Google." con pulsante "Fallo da questo dispositivo", pulsanti "Aggiorna ora" e "Scollega".
  - Se collegato: sezione "Liste" con testo "Un'attività nuova va nella lista del suo progetto, poi della sua categoria, poi in quella predefinita. Senza nessuna delle tre resta solo nell'app." (vuoto: "Nessuna lista per ora: arrivano al primo aggiornamento."); per lista: titolo con interruttore; se acceso un pulsante a menu ("Nessun legame", "Progetto: nome", "Categoria: nome") e chip "Predefinita"; in fondo interruttore "Chiedi conferma per le attività importate".
  - Sezione "Da confermare": per ogni task trovato su Google: titolo, "Dalla lista nome" (o "Sotto-attività, dalla lista nome") con scadenza, chip priorità "Nessuna priorità", "Bassa", "Media", "Alta", pulsanti "Accetta" (pieno) e "Scarta".
  - Sezione "Valori messi da parte": titolo, spiegazione ("Cambiata in due posti: vale Google, questi erano i valori dell'app." o l'inverso), righe "Titolo: …", "Note: …", "Scadenza: … / nessuna", "Era completata/Era aperta", pulsanti "Usa questi" e "Lascia com'è".
- **Azioni**: tocco su interruttori, chip e pulsanti.
- **Dialog e fogli collegati**: "Scollegare Google Tasks?": "L'app perde l'accesso. Le attività restano nell'app e su Google, e le scelte sulle liste vengono conservate." Pulsanti "Annulla" e "Scollega".
- **Stati**: "Google Tasks collegato" (avviso), "Operazione su Google Tasks non riuscita: …", errori di consenso come per il Calendario.
- **Android e Windows**: identico.

### Aspetto
- **Dove si trova**: Impostazioni > "Aspetto".
- **Scopo**: scegliere tema, colore principale, densità, dimensione del testo e movimento (solo su questo dispositivo).
- **Contenuto**: titolo "Aspetto · solo questo dispositivo" e una scheda con:
  - "Tema": bottoni a segmenti "Sistema", "Chiaro", "Scuro", "Programmato". Con "Programmato" compaiono due righe "Chiaro dalle" e "Chiaro fino alle" con l'orario grigio (di serie 07:00 e 20:00) e il pulsante testuale "Cambia" che apre il selettore dell'ora; fuori da quella fascia il tema è scuro e passa da solo, anche con l'app aperta.
  - "Densità" – "Quanto spazio c'è tra elenchi e schede." – segmentati "Compatta", "Standard", "Comoda".
  - "Dimensione del testo": segmentati "Normale", "Grande", "Molto grande".
  - "Colore principale": fila di cerchi da 32 dp (area di tocco 48 dp), quello scelto con anello e spunta: Menta (solo Windows, predefinito su Windows), Blu (predefinito su Android), Verde, Rosso, Marrone, Ambra, Petrolio, Ardesia.
  - Interruttore "Nero pieno (AMOLED)" – "Solo lo sfondo diventa nero, le schede restano grigie."
  - Interruttore "Riduci movimento" – "Le liste non scorrono più per mettersi a posto: le righe saltano direttamente al loro posto."
  - Pulsante testuale "Ripristina i valori predefiniti".
- **Azioni**: ogni scelta si applica subito a tutta l'app.
- **Dialog e fogli collegati**: selettore dell'ora (OK / Annulla).
- **Stati**: nessuno.
- **Android e Windows**: identico; cambia l'elenco colori (Menta solo Windows) e il colore di partenza.

### Home (impostazioni)
- **Dove si trova**: Impostazioni > "Home".
- **Scopo**: scegliere con quale pagina si apre l'app e cosa mostrare in Oggi.
- **Contenuto**: titolo "Home · uguale su tutti i dispositivi", scheda con "Pagina iniziale" (segmentati "Oggi" / "Planner"); [avanzata] "Sezioni di Oggi" – "Scegli cosa vedere e in che ordine." con cinque righe ("Inbox da smistare", "Eventi", "Routine", "Obiettivi", "Attività"), ognuna con frecce su ("Sposta su") e giù ("Sposta giù") e un interruttore; pulsante "Ripristina i valori predefiniti".
- **Azioni**: tocco su frecce e interruttori.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: la sezione avanzata compare solo con "Mostra le impostazioni avanzate" o cercandola.
- **Android e Windows**: identico.

### Attività in ritardo e completamento del padre (impostazioni)
- **Dove si trova**: Impostazioni > "Attività in ritardo" (categoria con due blocchi).
- **Scopo**: decidere cosa fa l'app con le scadenze superate e con le sotto-attività aperte.
- **Contenuto**: due blocchi con titolo piccolo e scheda di scelte a pallino (radio) con titolo e spiegazione:
  - "Attività in ritardo": "Solo segnate" (Restano nella sezione In ritardo, in cima alla lista.), "Proponi di spostarle" (In Oggi trovi un riquadro per spostarle a oggi o a domani.), "Spostale da sole" (Ogni mattina le scadenze flessibili passano a oggi. Quelle rigide te le propone e basta.).
  - "Quando completi un'attività con sottoattività aperte": "Chiedi" (Mostra un dialogo per scegliere se completare anche le sottoattività.), "Completa anche le sottoattività" (Completa il padre e tutte le sottoattività aperte in un colpo solo.), "Lascia aperte le sottoattività" (Completa solo il padre; le sottoattività restano aperte.).
- **Azioni**: tocco su una riga la seleziona.
- **Dialog e fogli collegati**: nessuno qui (il dialog di domanda sta nelle Attività).
- **Stati**: nessuno.
- **Android e Windows**: identico.

### Planner (impostazioni)
- **Dove si trova**: Impostazioni > "Planner".
- **Scopo**: regolare il piano del mattino e quanto pesa ogni gruppo di fattori nel punteggio.
- **Contenuto**: interruttore "Proponi il piano ogni mattina" – "Una volta al giorno il Planner ti mostra il piano di oggi da confermare. Vale solo su questo dispositivo."; titolo "Stile del punteggio" con testo "Scegli quanto pesa ogni gruppo di fattori nel punteggio del Planner."; segmentati "Bilanciato", "Prima le scadenze", "Prima gli obiettivi" (se i pesi sono stati toccati compare la nota "Personalizzato"); pulsante testuale "Avanzate" / "Nascondi avanzate" che mostra quattro cursori da 0 a 200% a passi del 10%, con il valore a destra: "Scadenze", "Priorità", "Obiettivi", "Contesto ed energia".
- **Azioni**: scegliere uno stile imposta i cursori; muovere un cursore passa a "Personalizzato".
- **Dialog e fogli collegati**: nessuno.
- **Stati**: nessuno.
- **Android e Windows**: identico.

### Conferma per sovrapposizioni (impostazioni del Calendario)
- **Dove si trova**: Impostazioni > "Google Calendar", in cima alla pagina, prima del collegamento.
- **Scopo**: decidere quando l'app chiede conferma salvando un evento che si sovrappone a un altro.
- **Contenuto**: titolo piccolo "Conferma per sovrapposizioni"; tre voci a pallino: "Solo gravi" (Chiede conferma per eventi, eventi Google e spostamenti che si sovrappongono per più di 15 minuti.), "Tutte" (Chiede conferma anche per sovrapposizioni lievi, per esempio con blocchi o routine.), "Nessuna" (Non chiede conferma. Gli avvisi e gli orari liberi restano visibili.); nota "La scelta si sincronizza con gli altri dispositivi collegati."
- **Azioni**: tocco su una voce.
- **Dialog e fogli collegati**: nessuno qui (la domanda "Salvo con sovrapposizioni?" compare nell'editor eventi).
- **Stati**: nessuno.
- **Android e Windows**: identico.

### Promemoria e notifiche (impostazioni)
- **Dove si trova**: Impostazioni > "Promemoria e notifiche" (sotto compaiono anche le Automazioni).
- **Scopo**: scegliere cosa suona su questo dispositivo e le ore di silenzio.
- **Contenuto**:
  - Titolo piccolo "Promemoria e notifiche" e scheda:
    - "Promemoria attivi" – "Vale per questo dispositivo" (interruttore);
    - "Ora dei promemoria senza orario" – "Per scadenze ed eventi di tutto il giorno": pulsante testuale con l'ora (apre il selettore);
    - "Attività in ritardo" – "Solo se qualcosa è in ritardo, all'ora che scegli": ora (se attivo) e interruttore;
    - "Come riceverle": chip "Un riepilogo" / "Una per attività";
    - "Durata del rinvio": chip "5 minuti", "10 minuti", "15 minuti", "30 minuti";
    - "Promemoria per i nuovi eventi": chip "Nessuno", "All'inizio", "5 minuti prima", "10 minuti prima", "15 minuti prima", "30 minuti prima", "1 ora prima".
  - Titolo piccolo "Ore di silenzio" e scheda: "In queste fasce i promemoria arrivano senza suono, tranne quelli importanti."; per ogni fascia riga cliccabile con intervallo ("22:00 - 07:00, fino al giorno dopo"), giorni ("Tutti i giorni" o "Lun, Mar…") e interruttore; pulsante testuale con più "Aggiungi fascia" (di serie 22:00-07:00).
- **Azioni**: tocco su interruttori e chip; tocco su una fascia la modifica.
- **Dialog e fogli collegati**:
  - "Fascia di silenzio": "Dalle [ora]" "Alle [ora]" (pulsanti che aprono il selettore dell'ora); se la fascia passa la mezzanotte, nota "Fino al giorno dopo"; "Giorni" con sette chip L M M G V S D (selezionabili); pulsanti "Elimina" (solo se esiste), "Annulla", "Salva". Errore possibile: "Scegli almeno un giorno."
  - Selettori dell'ora per ora predefinita e ora dei ritardi.
- **Stati**: i promemoria spenti mostrano l'avviso nel centro notifiche e negli editor.
- **Android e Windows**: identico.

### Automazioni (elenco regole)
- **Dove si trova**: Impostazioni > "Promemoria e notifiche", sotto le ore di silenzio.
- **Scopo**: regole che fanno qualcosa al posto dell'utente quando succede un evento.
- **Contenuto**: titolo "Automazioni" con sottotitolo "Regole che fanno qualcosa al posto tuo quando succede qualcosa"; se ci sono regole in attesa, blocco "Aspettano il tuo ok" con righe (nome regola, "In attesa · dettaglio") e pulsanti "Esegui" e "Ignora"; elenco regole: nome, riga grigia (per esempio "Alle 08:00 · 2 azioni" o "Completo un'attività · 1 azioni"), pulsanti testuali "Modifica" ed "Elimina" e interruttore di attivazione; pulsante con bordo "Nuova regola"; blocco "Ultime esecuzioni" (fino a 5 righe, nome, stato "Fatta" / "In attesa" / "Ignorata" / "Saltata" / "Non riuscita" e dettaglio).
- **Azioni**: tocco su Modifica o Nuova regola apre l'editor; interruttore attiva/disattiva.
- **Dialog e fogli collegati**: editor della regola (sotto).
- **Stati**: vuoto: "Nessuna regola. Una regola parte da un evento, controlla le condizioni e poi fa le azioni che scegli."; "Regola salvata"; errore "Manca qualcosa: il nome, almeno un'azione completa o l'orario."
- **Android e Windows**: identico.

### Editor di una regola (dialog)
- **Dove si trova**: "Nuova regola" o "Modifica" nelle Automazioni.
- **Scopo**: definire evento, condizioni e azioni.
- **Contenuto**: dialog scorrevole con titolo "Nome della regola"; campo "Nome della regola"; tre sezioni con titolo colorato:
  - "Quando": chip esclusivi "A un orario", "Completo un'attività", "Completo una routine", "Finisce un timer". Con "A un orario": pulsante con l'ora (apre il selettore) e sette chip "Lun" … "Dom". Con "Completo una routine": chip "Qualsiasi routine" più un chip per ogni routine.
  - "Solo se": se ci sono più condizioni chip "Tutte vere" / "Almeno una vera"; per ogni condizione chip di tipo "Tipo di giornata" / "Energia" / "Dopo le ore" e "Togli"; sotto i valori (chip dei tipi di giornata Normale, Studio, Allenamento, Libera, Recupero, Poco tempo, In viaggio, selezionabili più d'uno; chip "Poca", "Media", "Molta"; pulsante con l'ora); pulsante con bordo "Aggiungi condizione".
  - "Allora": per ogni azione chip di tipo "Avvisami", "Crea un'attività per oggi", "Metti un'attività nel piano di oggi", "Avvia una routine", "Imposta il tipo di giornata" più "Togli"; campo "Messaggio" (per Avvisami) o "Titolo" (per Crea attività), chip "Importante" (solo per Avvisami), elenco a chip dell'elemento da scegliere (attività, routine o tipo) oppure "Non c'è niente da scegliere."; pulsante con bordo "Aggiungi azione".
  - Se la regola cambia dati: interruttore "Chiedi prima di eseguire" con testo "Vale per le regole che cambiano dei dati; le sole notifiche partono subito. Una regola che cambia dei dati gira solo su questo dispositivo."
  - Pulsanti "Annulla" e "Salva".
- **Azioni**: tocco sui chip; "Salva" valida e chiude.
- **Dialog e fogli collegati**: selettore dell'ora.
- **Stati**: errore di validazione come avviso in basso.
- **Android e Windows**: identico, il dialog su Android occupa quasi tutta la larghezza.

### Categorie e tag (impostazioni)
- **Dove si trova**: Impostazioni > "Categorie e tag".
- **Scopo**: gestire le etichette usate in attività e progetti.
- **Contenuto**: sezione "Categorie" con testo "Una per attività o progetto, con un colore che resta lo stesso anche nei grafici."; righe con pallino colorato, nome e pulsante "Modifica"; campo di cattura con placeholder "Nuova categoria" e azione "Aggiungi"; sezione "Tag" con testo "Quanti ne vuoi per attività. Si creano anche dall'editor dell'attività.", righe e campo "Nuovo tag" con "Aggiungi".
- **Azioni**: tocco sulla riga o su "Modifica" apre il dialog.
- **Dialog e fogli collegati**: dialog "Modifica": campo "Nome", selettore del colore, icona cestino (il primo tocco mostra in rosso "Tocca di nuovo per eliminare. Le attività restano, senza questa etichetta."), pulsanti "Annulla" e "Salva" (disattivato con nome vuoto).
- **Stati**: nessun testo vuoto dedicato.
- **Android e Windows**: identico.

### Modelli e campi (impostazioni)
- **Dove si trova**: Impostazioni > "Modelli e campi".
- **Scopo**: campi personalizzati per attività e progetti e modelli riutilizzabili.
- **Contenuto**: se non c'è nulla "Nessun campo. Aggiungine uno per annotare quello che ti serve su ogni attività o progetto." e "Non ci sono modelli salvati. Puoi crearne uno da zero qui o salvare un'attività o un progetto esistente."; sezioni "Campi delle attività" e "Campi dei progetti" con righe (modificabili, con frecce "Sposta su" / "Sposta giù") e pulsante "Aggiungi campo"; sezioni "Modelli di attività" e "Modelli di progetto" con pulsante "Crea da zero" e righe con conteggi (attività, sotto-attività, voci di checklist, tappe, documenti, campi, promemoria), rinomina ed elimina.
- **Azioni**: tocco per modificare, frecce per riordinare.
- **Dialog e fogli collegati** (dettagli dei campi da verificare nella schermata del modulo Attività): "Nuovo campo" / "Modifica campo" con "Nome", "Tipo" (Testo, Numero, Sì o no, Data, Data e ora, Scelta, Voto, Durata, Percentuale, Calcolato, Collegamento; il tipo non si cambia dopo la creazione), "Scelte, una per riga", "Formula" (suggerimento con graffe, es. {Ore} * {Costo orario}), "Collega a"; "Eliminare il campo X?" ("Spariscono anche i valori già scritti su attività e progetti."); "Nuovo modello di attività" / "Nuovo modello di progetto" (nome, descrizione, titolo, scadenza e pianificazione in giorni, checklist e sotto-attività una per riga, tappe); "Modifica modello"; "Eliminare il modello X?" ("Le attività e i progetti già creati restano come sono.").
- **Stati**: errori di campo ("Dai un nome al campo, senza graffe.", "C'è già un campo con questo nome.", "Scrivi almeno una scelta.", "La formula non torna: controlla i nomi tra graffe e i segni.").
- **Android e Windows**: identico.

### Backup e esportazione
- **Dove si trova**: Impostazioni > "Backup e esportazione".
- **Scopo**: salvare e ripristinare copie dei dati, esportare in CSV, scambiare il registro attività.
- **Contenuto** (colonna unica):
  - Titolo "Backup e esportazione" e scheda: "Ogni giorno l'app salva da sola una copia dei tuoi dati e tiene le più recenti. Prima di un aggiornamento che cambia il database ne fa una in più."; pulsanti "Salva un backup su file" (pieno) e "Salva una copia nell'app" (con bordo); "Ripristina da file"; se ci sono copie interne, elenco "Copie salvate nell'app": data e ora, tipo ("Fatta da te", "Automatica", "Prima di un aggiornamento", "Prima di un ripristino") e pulsante testuale "Ripristina".
  - Scheda "Google Drive": "Una copia del backup completo nella cartella MyRoutines del tuo Google Drive. Ogni dispositivo si collega da sé e tiene le sue ultime N copie. L'app vede solo i file che ha creato." Non collegato: "Collega Google Drive"; collegato: "Ultima copia da questo dispositivo: …" (o "Nessuna copia ancora da questo dispositivo"), interruttore "Copia automatica ogni giorno", pulsanti "Salva ora su Drive" e "Scollega", "Backup su Drive" che mostra l'elenco ("data · questo dispositivo / altro dispositivo" con "Ripristina"; vuoto: "Nessun backup su Drive."). Non disponibile: "Google Drive non è disponibile in questa versione dell'app."
  - Sezione "Registro delle attività": "Esporta il registro in CSV o JSON, oppure importalo da un file con le stesse colonne. Prima di scrivere vedi cosa verrà aggiunto."; pulsanti "Importa registro" (pieno), "Esporta CSV", "Esporta JSON".
  - Sezione "Esporta in CSV": "Scegli cosa esportare. Il file si apre direttamente in Excel. Le voci eliminate non sono incluse."; pulsante testuale "Seleziona tutto"; una riga con casella per tabella ("Inbox", "Attività", "Progetti", "Eventi del calendario", "Routine", "Sessioni del timer", "Registro delle attività", "Promemoria", ecc., con a destra il numero di righe); pulsante "Esporta" (disattivato senza selezione).
- **Azioni**: i salvataggi e le scelte di file aprono il selettore di file del sistema.
- **Dialog e fogli collegati**:
  - "Ripristinare il backup del [data]?": "N righe in N elenchi." e per tabella "nome: righe", "Questo backup arriva da un altro dispositivo.", avviso in rosso "Tutti i dati di adesso vengono sostituiti. Prima ne salvo una copia nell'app, così puoi tornare indietro."; pulsanti "Annulla" e "Ripristina".
  - "Backup non utilizzabile": "Il file non è un backup di MyRoutines." / "Il file è danneggiato o è stato modificato. Non lo uso: i tuoi dati restano com'erano." / "Il backup viene da una versione più recente dell'app. Aggiorna l'app e riprova." / "I dati nel file sono incoerenti. Non lo uso: i tuoi dati restano com'erano."; pulsante "Ok".
  - "Importare il registro?": "Voci da aggiungere: N", "Già presenti, saltate: N", "Righe scartate: N" con fino a 20 righe "Riga N: non si legge / manca il titolo / orario mancante o non valido / la fine non è dopo l'inizio / durata o pausa non valide / esito sconosciuto / quantità, qualità o energia non valide"; pulsanti "Annulla" e "Importa" (disattivato senza voci da aggiungere).
- **Stati**: avvisi "Fatto.", "Non è andata a buon fine. I tuoi dati non sono stati toccati.", "Dati ripristinati.", "Registro esportato", "Voci importate: N", "Operazione sul registro non riuscita", "Il file non è un CSV o un JSON leggibile", "Backup salvato su Drive", "Non sono riuscito a salvare su Drive: …"; pulsanti disattivati durante un'operazione.
- **Android e Windows**: identico nell'interfaccia; il selettore file è quello del sistema (Android: documenti; Windows: finestra Salva/Apri file).

### Cestino
- **Dove si trova**: Impostazioni > "Cestino".
- **Scopo**: recuperare o cancellare per sempre ciò che è stato eliminato.
- **Contenuto**: titolo "Cestino"; testo "Quello che elimini resta qui N giorni, poi viene cancellato. Puoi ripristinarlo o cancellarlo subito."; pulsante con bordo "Svuota cestino"; elenco di schede arrotondate: titolo (due righe al massimo), riga grigia "Tipo · eliminato [data]" (tipi: Attività, Progetto, Evento, Routine, Obiettivo, Inbox), icona frecce circolari "Ripristina" e icona cestino "Elimina definitivamente".
- **Azioni**: tocco sulle due icone.
- **Dialog e fogli collegati**: "Eliminare definitivamente?" ("[titolo] sparisce su tutti i dispositivi e non si può recuperare. Le voci del registro attività restano.") e "Svuotare il cestino?" ("N elementi spariscono su tutti i dispositivi e non si possono recuperare. Le voci del registro attività restano."); pulsanti "Annulla" e "Elimina definitivamente" (in rosso).
- **Stati**: vuoto "Il cestino è vuoto."; avvisi "Ripristinato", "Eliminato definitivamente", "Cestino svuotato".
- **Android e Windows**: identico.

### Diagnostica
- **Dove si trova**: Impostazioni > "Diagnostica".
- **Scopo**: salvare il registro locale dell'app da allegare a una richiesta di aiuto.
- **Contenuto**: titolo "Diagnostica"; scheda con "Se qualcosa non va, salva il registro dell'app e allegalo quando chiedi aiuto. Contiene versioni, orari ed errori, non i tuoi dati. L'app non lo manda a nessuno." e pulsante con bordo "Esporta diagnostica".
- **Azioni**: apre il selettore file per scegliere dove salvare.
- **Dialog e fogli collegati**: selettore file di sistema.
- **Stati**: avviso "Diagnostica salvata".
- **Android e Windows**: identico.

### Info
- **Dove si trova**: Impostazioni > "Info".
- **Scopo**: mostrare la versione.
- **Contenuto**: una sola riga grigia "Versione x.y.z" (sulle build di sviluppo "Versione dev").
- **Azioni**: nessuna. **Dialog e fogli collegati**: nessuno. **Stati**: nessuno.
- **Android e Windows**: identico.

### Windows (impostazioni)
- **Dove si trova**: Impostazioni > "Windows"; esiste solo nell'app Windows.
- **Scopo**: scorciatoie globali, avvio col sistema, comportamento del pulsante di chiusura, mini finestra e menu del tray.
- **Contenuto**: titolo "Windows · solo questo dispositivo" e una scheda unica:
  - "Scorciatoie globali" – "Funzionano anche con MyRoutines in secondo piano. Servono Ctrl, Alt o Win più un tasto." Sei righe, ognuna con nome a sinistra e pulsante con bordo a destra che mostra la combinazione: "Annota al volo" (Ctrl+Alt+Spazio), "Timer" (Ctrl+Alt+T), "Focus" (Ctrl+Alt+F), "Oggi" (Ctrl+Alt+D), "Planner" (Ctrl+Alt+P), "Cerca e comandi" (Ctrl+Alt+K). Pulsante testuale "Scorciatoie predefinite".
  - "Avvio con Windows" – "Cosa succede quando accendi il PC." – segmentati "Non avviare", "Solo nel tray", "Finestra aperta".
  - "Pulsante di chiusura" – "Nel tray il timer e le scorciatoie restano attivi." – segmentati "Resta nel tray", "Chiudi l'app".
  - [avanzata] "Mini finestra" con interruttore – "Annota e timer si aprono in una finestrella sopra le altre, senza portare in primo piano l'app."
  - [avanzata] "Voci del menu nella tray" – "Apri MyRoutines ed Esci ci sono sempre." – sei caselle: "Annota al volo", "Timer", "Focus", "Oggi", "Planner", "Mini finestra: Oggi".
  - Pulsante testuale "Ripristina i valori predefiniti".
- **Azioni**: clic sul pulsante di una scorciatoia lo mette in registrazione (testo "Premi i tasti…"); si preme la nuova combinazione; Esc o perdere il focus annulla.
- **Dialog e fogli collegati**: nessuno (registrazione in linea).
- **Stati**: errori in rosso sotto la riga o l'elenco: "Un altro programma usa già questa combinazione. Scegline un'altra.", "Le scorciatoie globali non sono disponibili.", "Questa combinazione è già usata da «nome».", "Serve almeno Ctrl, Alt o Win insieme a una lettera, un numero, F1-F12 o Spazio."
- **Android e Windows**: solo Windows. Su Android la categoria non compare.

### Icona nella barra di sistema (tray)
- **Dove si trova**: area di notifica di Windows, sempre presente quando il sistema supporta il tray. Se non c'è il tray la X chiude l'app.
- **Scopo**: tenere l'app e il timer attivi con la finestra chiusa e dare accesso rapido.
- **Contenuto**:
  - Icona disegnata nell'app: anello con una lancetta e un puntino al centro; menta quando un timer gira, grigia quando è fermo, puntino vuoto in pausa.
  - Descrizione al passaggio del mouse: "MyRoutines · Nessun timer attivo", oppure "MyRoutines · titolo e stato del timer in corso".
  - Menu al clic destro, dall'alto: "Apri MyRoutines"; poi, secondo le voci attive in Impostazioni > Windows, "Annota al volo"; con timer fermo "Avvia cronometro" (con timer attivo, tra due separatori: "Pausa" o "Riprendi", "Inizia la pausa" per il Pomodoro di lavoro, "Ferma"); "Focus"; "Oggi"; "Planner"; "Mini finestra: Oggi"; separatore; "Esci".
  - Notifiche: gli avvisi dei promemoria e del timer escono come avvisi di Windows dal tray.
- **Azioni**: clic sull'icona: apre e porta in primo piano la finestra; voci Annota/Focus/Oggi/Planner eseguono la stessa azione delle scorciatoie globali (Annota apre la mini finestra se attiva; Focus apre il Timer in modalità Focus; Oggi e Planner aprono la sezione); "Esci" chiude davvero l'app.
- **Dialog e fogli collegati**: la prima volta che la finestra si nasconde dalla X compare un avviso "MyRoutines resta nella tray" – "Il timer continua. Per chiudere davvero, usa Esci dal menu della tray."
- **Stati**: avvio con "Solo nel tray": la finestra non si apre; una seconda esecuzione dell'app riporta in primo piano la finestra già aperta (anche se nascosta o ridotta a icona).
- **Android e Windows**: solo Windows. La finestra parte a 1280x820 dp con minimo 480x560.

### Mini finestra (Windows)
- **Dove si trova**: si apre con la scorciatoia globale Annota o Timer (se "Mini finestra" è attiva in Impostazioni > Windows, di serie sì) e dalla voce "Mini finestra: Oggi" del tray.
- **Scopo**: annotare, controllare il timer o spuntare le attività di oggi senza aprire l'app.
- **Contenuto**: finestrella senza bordo né barra del titolo, 380 dp di larghezza, centrata nello schermo, sempre sopra le altre, con il tema scelto dall'utente. Tre versioni:
  - Annota (altezza 150 dp): titolo "Annota al volo", campo "Annota qualcosa…" e suggerimento "Finisce nell'Inbox. Lo sistemi quando hai tempo."; Invio salva e chiude.
  - Timer (altezza 230 dp): se non c'è timer, pulsante a tutta larghezza "Avvia" (usa l'ultima impostazione del Timer); se c'è un timer: etichetta del tipo nel colore principale, titolo, tempo molto grande (con "+" davanti se in extra-tempo, in colore di avviso), pulsanti "Pausa" o "Riprendi" e "Ferma" (non per le pause).
  - Oggi (altezza 360 dp): titolo "Oggi" e elenco che scorre di attività di oggi, ognuna con casella e titolo su una riga; la spunta completa l'attività.
- **Azioni**: Esc chiude; cliccare fuori (perdere il focus) la chiude.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: Oggi vuoto: "Niente da fare per oggi."; errore: "Non si può completare da qui: apri MyRoutines."
- **Android e Windows**: solo Windows. Se la mini finestra è disattivata, le scorciatoie Annota e Timer portano in primo piano la finestra principale (dialog di annotazione e sezione Timer).

### Scorciatoie globali di sistema e avvio con Windows (comportamento)
- **Dove si trova**: configurate in Impostazioni > Windows; agiscono da qualunque programma.
- **Scopo**: aprire azioni di MyRoutines senza avere la finestra in primo piano; far partire l'app all'accensione.
- **Contenuto**: sei combinazioni modificabili (vedi sopra). Avvio con Windows: "Non avviare" (nessuna voce all'avvio), "Solo nel tray" (parte nascosta, solo icona), "Finestra aperta" (parte con la finestra).
- **Azioni**: la scorciatoia "Oggi" o "Planner" porta la finestra in primo piano nella sezione; "Cerca e comandi" apre la tavolozza; "Focus" apre il Timer in modalità Focus.
- **Dialog e fogli collegati**: nessuno.
- **Stati**: avvisi di combinazione occupata o non valida nella pagina Windows.
- **Android e Windows**: solo Windows.

### Widget, riquadri, scorciatoie e condivisione (Android)
- **Dove si trova**: fuori dall'app: tieni premuta la schermata Home > Widget > MyRoutines; riquadri delle Impostazioni rapide (scorri dall'alto, modifica, aggiungi); tocco prolungato sull'icona dell'app; menu Condividi di altre app. Nessuna impostazione dentro l'app.
- **Scopo**: usare le funzioni principali senza aprire l'app.
- **Contenuto**:
  - Widget "Oggi" (min 250x110 dp, ridimensionabile): titolo "Oggi", sotto "N da fare", icona più (annota) a destra; righe con cerchio da spuntare ("Segna come fatta") e titolo; vuoto: "Niente in programma oggi". Il numero di righe segue l'altezza.
  - Widget "Timer" (min 110x110): icona timer e titolo, cronometro molto grande, stato; pulsanti "Pausa"/"Riprendi" e "Ferma"; senza timer: "Nessun timer", "Avvia un Focus o un cronometro", pulsanti "Avvia Focus" e "Cronometro".
  - Widget "Annota" (min 110x40): icona matita e scritta "Annota"; un tocco apre il dialog "Annota" (titolo "Annota", campo "Cosa vuoi ricordare?", "Annulla" / "Salva") sopra la schermata attuale, senza caricare l'app.
  - Widget "Routine di oggi" (250x110): titolo, righe con nome e dettaglio (ora preferita o "In corso"); vuoto: "Niente da fare per oggi"; un tocco apre le Routine.
  - Widget "In arrivo" (250x110): titolo, righe con evento e quando ("oggi" o data); vuoto: "Niente in calendario nei prossimi giorni"; un tocco apre il Calendario. Aggiornamento automatico ogni 30 minuti; tutti con sfondo e colori che seguono tema chiaro/scuro.
  - Riquadri rapidi: "Timer" (sottotitolo Avvia / In corso / In pausa), "Focus" (Ferma / In pausa / "Altro timer in corso"), "Annota" ("Nell'Inbox"), "Sincronizza" ("Tocca per sincronizzare", "Sincronizzazione…", "Tutto aggiornato", "Offline", "Limite di oggi raggiunto", "Non collegato", "Errore del server", "Errore locale"), "Attività" ("Apri le attività").
  - Scorciatoie dall'icona: "Annota" ("Annota nell'Inbox"), "Cronometro" ("Avvia o metti in pausa il cronometro") e un "Focus [nome preset]" per ogni preset, l'ultimo usato per primo.
  - Condivisione: voce "Annota in MyRoutines" nel menu Condividi per testo semplice; salva nell'Inbox senza aprire una schermata, con messaggio "Salvato nell'Inbox" (oppure "Niente da salvare" / "Non sono riuscito a salvare").
- **Azioni**: tocco sui widget e sui riquadri, tocco prolungato sull'icona, scelta "Annota in MyRoutines" dalla condivisione. Messaggi a comparsa: "Focus avviato", "C'è già un timer attivo".
- **Dialog e fogli collegati**: dialog "Annota" già descritto (stile mobile, senza barra di navigazione).
- **Stati**: widget vuoti come sopra; riquadro Sincronizza disattivato con "Non collegato" senza account.
- **Android e Windows**: solo Android. Su Windows non esistono widget; l'equivalente è la mini finestra e il tray.

# Manuale d'uso di MyRoutines

Versione descritta: 0.13.3-alpha.5, più le funzioni già integrate su `main` e non ancora rilasciate (le trovi in `changelog.d/`). Piattaforme: Android 15 o successivo, Windows 10 o successivo.

Il manuale segue l'app: prima l'installazione e la struttura della navigazione, poi le sezioni nello stesso ordine del menu, infine le funzioni che stanno fuori dalle sezioni (widget Android, scorciatoie Windows). I percorsi si leggono così: Impostazioni > Promemoria e notifiche vuol dire aprire Impostazioni e cercare la sezione Promemoria e notifiche.

Indicazioni sulle piattaforme: dove non c'è scritto niente, la funzione è uguale su Android e Windows. Le differenze sono segnate con "Android:" e "Windows:".

## Indice

1. [Installazione e primo avvio](#1-installazione-e-primo-avvio)
2. [Come è fatta l'app](#2-come-è-fatta-lapp)
3. [Principale](#3-principale)
   - [Oggi](#31-oggi)
   - [Inbox](#32-inbox)
4. [Pianificazione](#4-pianificazione)
   - [Planner](#41-planner)
   - [Settimana](#42-settimana)
   - [Revisione](#43-revisione)
   - [Attività](#44-attività)
   - [Progetti](#45-progetti)
   - [Obiettivi](#46-obiettivi)
   - [Calendario](#47-calendario)
   - [Timer](#48-timer)
   - [Routine](#49-routine)
   - [Statistiche](#410-statistiche)
   - [Checklist](#411-checklist)
   - [Luoghi e spostamenti](#412-luoghi-e-spostamenti)
5. [Strumenti](#5-strumenti)
   - [Notifiche](#51-notifiche)
   - [Impostazioni](#52-impostazioni)
6. [Annotare, cercare, comandi](#6-annotare-cercare-comandi)
7. [Android: widget, riquadri e condivisione](#7-android-widget-riquadri-e-condivisione)
8. [Windows: tray, scorciatoie e mini finestra](#8-windows-tray-scorciatoie-e-mini-finestra)
9. [Scorciatoie da tastiera](#9-scorciatoie-da-tastiera)
10. [Dati, backup e privacy](#10-dati-backup-e-privacy)
11. [Funzioni non ancora disponibili](#11-funzioni-non-ancora-disponibili)

---

## 1. Installazione e primo avvio

Le versioni si scaricano dalla pagina Releases della repository GitHub. Ogni release contiene l'APK per Android, l'MSI e lo zip portatile per Windows, più le somme SHA-256 per controllare i file.

Android:
1. Scarica l'APK sul telefono e aprilo. Se il sistema lo chiede, consenti l'installazione da questa origine.
2. Alla prima apertura concedi il permesso per le notifiche, altrimenti i promemoria non arrivano. I promemoria usano anche gli allarmi esatti e ripartono da soli dopo il riavvio del telefono.
3. Gli aggiornamenti si installano sopra la versione precedente e conservano i dati.

Windows:
1. Esegui l'MSI. Windows chiede l'autorizzazione di amministratore perché l'app si installa insieme alle altre app, in `C:\Program Files\MyRoutines`; puoi scegliere un'altra cartella. Aggiorna sul posto e conserva i dati. In alternativa decomprimi lo zip portatile.
2. L'installer non è firmato, quindi SmartScreen mostra un avviso. Scegli Maggiori informazioni, poi Esegui comunque.

Non serve nessun account: l'app funziona subito, senza registrazione e senza connessione. Se vuoi gli stessi dati sul telefono e sul PC, accedi con Google da Impostazioni > Account e sincronizzazione (vedi [sezione 10](#10-dati-backup-e-privacy)).

## 2. Come è fatta l'app

Le sezioni hanno gli stessi nomi e lo stesso ordine su telefono e computer, divise in tre gruppi.

| Gruppo | Sezioni, in ordine |
|---|---|
| Principale | Oggi, Inbox, Calendario |
| Pianificazione | Planner, Settimana, Revisione |
| Lavoro | Attività, Progetti, Obiettivi, Checklist |
| Tempo e abitudini | Routine, Timer, Statistiche |
| Strumenti | Luoghi, Notifiche, Impostazioni |

Questo è l'ordine di serie. Per cambiarlo: Impostazioni > Home > Ordine del menu. Le frecce spostano una sezione intera o una singola voce; in fondo (o in cima) a una sezione la voce passa in quella accanto. L'ordine vale per la barra laterale, il Menu del telefono, la ricerca e le scorciatoie Ctrl+1 ... 9, ed è lo stesso su tutti i dispositivi collegati. Con "Ripristina il menu" torni a quello di serie.

Android:
- La barra in basso ha cinque voci: Oggi, Inbox, Attività, Timer, Menu.
- Menu elenca tutte le sezioni nell'ordine della tabella. Quando sei in una sezione che non sta nella barra, la voce Menu resta evidenziata.
- Due pulsanti fluttuanti sono sempre a portata: Cerca (la lente, piccola) e Annota (il più, grande). Spariscono durante un Focus.
- Il gesto o il tasto indietro torna alla sezione precedente invece di chiudere l'app.

Windows:
- La barra laterale a sinistra elenca tutte le sezioni con le icone, divise per gruppo. Sotto i 1200 pixel di larghezza si restringe e mostra solo le icone.
- In alto nella barra restano sempre fissi il titolo, Annota, Cerca (con Ctrl+K) e il gruppo Principale; il resto scorre.
- Esc torna alla sezione precedente.
- Ctrl+1 ... Ctrl+9 aprono le prime nove sezioni nell'ordine della barra (di serie da Oggi a Obiettivi).

Durante un Focus (vedi [Timer](#48-timer)) la navigazione sparisce, così sullo schermo resta solo la sessione.

Le azioni distruttive di gruppo (eliminare, completare, spostare più attività insieme) mostrano un avviso con la possibilità di annullare con un tocco. Su Windows vale anche Ctrl+Z.

Quando cambi lo stato di un'attività in Annullata, In pausa o Archiviata compare un piccolo dialogo per scrivere un motivo facoltativo: lo ritrovi nello storico degli stati: menu con i tre puntini dell'attività > **Visualizza storico**. Puoi anche saltarlo con «Salta»: il cambio di stato avviene comunque. Il motivo resta solo su questo dispositivo, non viene sincronizzato.

---

### Guardare e modificare

Toccando un'attività, un evento, una routine, un progetto o un obiettivo vedi i suoi dettagli. Per cambiarli tocca **Modifica**, poi **Salva**. **Annulla**, la freccia in alto e il tasto Indietro (Esc sul PC) chiudono il modulo: se hai cambiato qualcosa, l'app chiede prima di buttare le modifiche. Un elemento nuovo si apre già nel modulo.

Come sono fatti i moduli. Attività, routine, progetti e obiettivi hanno in alto la freccia, il titolo, **Annulla** e **Salva**; sotto, i campi sono raccolti in riquadri con un titolo. Con una finestra larga i riquadri stanno su due colonne, sul telefono uno sotto l'altro. Quando le scelte sono poche stanno tutte in una barra, quando sono tante si aprono da un menu.

Alcune cose si fanno direttamente dalla pagina dei dettagli e si salvano subito: lo stato, la checklist, le sotto-attività, la ripetizione, i prerequisiti, i promemoria delle attività, il completamento e, per i progetti, tutto ciò che sta nelle sezioni (attività, tappe, documenti).

Creare dal selettore. Nel modulo di un'attività, i menu Progetto, Categoria e Luogo hanno in fondo la voce per crearne uno nuovo; scrivendo un tag che non esiste compare **Aggiungi**. Anche il menu Progetto di un evento ha **Nuovo progetto**. L'elemento nuovo viene salvato subito, anche se poi annulli il modulo.

Durate e controlli. Il tempo rimanente di un'attività e la durata di uno spostamento si scrivono in ore e minuti. Negli obiettivi di tempo i livelli si scrivono come h:mm (0:30) oppure in ore (0,5); una registrazione a mano come h:mm o in minuti. Se i livelli o le date di un obiettivo non tornano, il motivo compare sotto i campi mentre scrivi.

Solo quello che serve. Nella scheda di un'attività checklist, prerequisiti e sottoattività compaiono se ci sono; altrimenti c'è un pulsante per aggiungerli. Nell'elenco, sotto il titolo, vedi tempo stimato e tempo registrato.

Campi personalizzati di un solo elemento. In fondo al modulo di un'attività o di un progetto già salvato, **Aggiungi campo** crea un campo (testo, numero, sì o no, data) che ha solo quell'elemento; **Togli campo** lo elimina con il suo valore. I campi definiti per tutti compaiono solo dove hanno già un valore.

## 3. Principale

### 3.1 Oggi

In alto la barra **ADESSO** dice cosa è previsto in questo momento (o il prossimo impegno). Nella scaletta una linea segna l'ora attuale. Toccando un evento o un'attività compare il riepilogo a lato (sul telefono dal basso); un secondo tocco o **Dettaglio** apre l'attività in Attività o l'evento nel Calendario. Sotto, **Attività completate** raccoglie quelle finite oggi.

Percorso: Principale > Oggi. È la pagina iniziale, se non la cambi (Impostazioni > Home > Pagina iniziale).

Mostra la giornata in blocchi, che puoi accendere, spegnere e riordinare:

| Blocco | Cosa contiene |
|---|---|
| Inbox da smistare | Quante voci aspettano nell'Inbox, con accesso diretto |
| Eventi | Gli eventi del calendario che si svolgono oggi, con il pulsante Apri il calendario. Un evento che termina esattamente a mezzanotte non compare anche nel giorno successivo. |
| Routine | Le routine in programma oggi, con Avvia, Riprendi e Salta oggi |
| Obiettivi | Gli obiettivi da seguire, con lo stato di avanzamento |
| Attività | Da fare oggi: le attività in ritardo, quelle che scadono oggi e quelle segnate Appena possibile |

Vista di Oggi: Impostazioni > Home > Vista di Oggi sceglie tra "Giornata a fascia oraria" (di serie) e "A blocchi". Nella giornata a fascia oraria, in alto compare la routine in corso con Riprendi; poi la scaletta della giornata mette in ordine di orario gli eventi (prima quelli di tutto il giorno), le routine al loro orario abituale (quelle senza orario in fondo) e le attività con un orario fissato; sotto restano le attività senza orario. Su una finestra larga o un tablet, a destra ci sono l'Inbox da sistemare, le attività in ritardo e gli obiettivi. Un'attività non fatta resta in «Da riprogrammare» con l'ora a cui era programmata; una che si ripete con «Si salta» resta ferma sul suo orario come un evento passato. **Giorni scorsi** elenca gli ultimi sette giorni: ognuno apre la vista Giorno del Calendario su quella data, dove eventi, attività (fatte, non fatte, saltate) e routine stanno al loro orario.

Come cambiare i blocchi (vista a blocchi): Impostazioni > Home > Sezioni di Oggi. Per ogni blocco puoi spegnerlo e spostarlo su o giù.

Con una finestra larga (sul computer, o su un tablet in orizzontale) la pagina si divide in due colonne: a sinistra Inbox da smistare e Attività, a destra Eventi, Routine e Obiettivi, nell'ordine che hai scelto.

Toccare un'attività apre i suoi dettagli (vedi [Attività](#44-attività)). Se hai attività in ritardo e la gestione è impostata su Proponi di spostarle, in cima compare un riquadro con i pulsanti Sposta a oggi, A domani e Non ora.

### 3.2 Inbox

Percorso: Principale > Inbox.

L'Inbox raccoglie tutto quello che annoti al volo. Serve a non perdere un'idea senza dover decidere subito dove metterla.

- Per ogni voce: il pulsante Trasforma in (Attività, Progetto, Evento, Routine, Obiettivo) oppure Elimina. Trasformando in Attività si apre subito la sua pagina di modifica, per aggiungere il resto: l'attività esiste già, quindi Annulla scarta solo le aggiunte. Toccando il testo di una voce si apre la modifica: cambi il testo e premi Salva, oppure Annulla per lasciarla com'era.
- Attività: la voce si sposta subito tra le Attività e si apre l'editor per completarla (data, durata, progetto…).
- Progetto, Evento, Routine e Obiettivo: si apre il modulo nuovo di quella sezione, con la prima riga come titolo (nome, per i progetti) e il resto nelle note. La voce lascia l'Inbox solo quando premi Salva; se chiudi o cambi sezione senza salvare resta dov'era. Dopo il salvataggio compare un avviso con Annulla, che elimina l'elemento creato e riporta la voce nell'Inbox. Un evento nato dall'Inbox resta nel calendario interno: la scelta di un calendario Google non compare.
- Quando nel testo c'è un giorno ("oggi", "domani", "dopodomani", "venerdì", "tra 2 settimane", "15/12") o il nome di un progetto aperto, sotto la voce compare una proposta, per esempio "Proposta: Evento domani alle 15:00". Con un giorno e un'ora ("alle 15", "alle 9.45") propone un evento, altrimenti un'attività con giorno pianificato e progetto. Non succede niente finché non la tocchi; il testo della voce non cambia.
- Applicando la proposta, quello che diventa un campo esce dal titolo: "Chiamare Marco domani al telefono" crea "Chiamare Marco". Il testo che avevi scritto resta nella voce dell'Inbox.
- Tieni come (Idea, Nota, Link, Riferimento) toglie la voce dall'Inbox e la mette negli Appunti, con Annulla. Il titolo è la prima riga senza la parola iniziale ("idea:", "nota:", "rif."), il resto è il testo; per un link l'indirizzo è il primo http(s):// del testo. In Appunti, Nuova nota scrive un appunto direttamente, senza passare dall'Inbox. Su ogni appunto, la busta lo rimette nell'Inbox da sistemare (con Annulla) e la spunta lo trasforma in un'attività con titolo e testo dell'appunto (con Annulla); per gli altri tipi (progetto, evento…) rimettilo prima nell'Inbox e usa Trasforma in. La scheda Appunti, in cima all'Inbox, li elenca con un filtro per tipo; toccane uno per cambiare tipo, titolo, testo o indirizzo, il cestino lo elimina (con Annulla) e per i link Apri apre l'indirizzo. Con un indirizzo web o una parola iniziale come "idea:", "nota:", "rif." la proposta è tenerla come quel tipo.
- Altre proposte, sempre locali e con un tocco: priorità ("urgente", "importante", "subito": alta; "quando puoi", "senza fretta": bassa), durata ("per 30 minuti", "per 2 ore", "per un'ora", "per mezz'ora"), categoria (il suo nome nel testo), tag (#nome di un tag che esiste) e posto ("a casa", "in palestra", "in biblioteca", "all'università", "al computer", "al telefono", "online"). Toccando la proposta l'attività nasce con quei valori.
- Dopo un'eliminazione compare un avviso con Annulla.
- Dopo la trasformazione in attività, l'editor si apre automaticamente nella sezione Attività. Il pulsante Indietro riporta alla sezione precedente.
- Si riempie con Annota al volo (vedi [sezione 6](#6-annotare-cercare-comandi)), con il widget e i riquadri Android, con la condivisione da altre app e con la mini finestra su Windows.

---

## 4. Pianificazione

### 4.1 Planner

Percorso: Pianificazione > Planner. Si può impostare come pagina iniziale (Impostazioni > Home > Pagina iniziale).

Il Planner propone come riempire una giornata con le attività aperte, tenendo conto del tempo libero.

Sullo schermo stretto accanto al titolo ci sono l'aggiornamento e l'ingranaggio; sotto la barra del giorno scegli tra **In programma (N)**, le cose già fissate nella giornata, e **Da inserire (N)**, quelle che il Planner deve ancora far entrare (senza nulla da inserire la scheda si chiama Priorità), e, nel Piano, tra Elenco e Griglia. Avvisi, suggerimenti di spostamento e domanda sugli orari stanno dietro una sola riga, **Avvisi e suggerimenti**, che si apre toccandola. Su schermo largo piano e priorità stanno affiancati. In alto c'è una sola barra: il giorno, l'orario da programmare, il tempo libero e quello in piano, **Metti nel calendario**, l'aggiornamento e l'ingranaggio. Avvisi (scadenze, giornata troppo piena) e suggerimenti compaiono sotto solo quando ci sono. L'ingranaggio apre le impostazioni del giorno: orario da programmare, riposo, disponibilità, Conferma piano da ora, Parti da, sveglia e spostamenti, energia e posti, orari senza proposte e routine.

- Orario da programmare: la prima volta che guardi un giorno (oggi o più avanti) il Planner chiede **Da che ora a che ora programmo le attività?**, proponendo l'orario scelto l'ultima volta. Con **Va bene** vale per quel giorno; lo cambi dal pulsante nella barra.
- Riposo: l'ora in cui vai a letto e quella in cui ti alzi (all'inizio 23:00 e 07:00). Nella giornata del Planner è disegnato a righe con la scritta Riposo e lì non viene proposto nulla; puoi sempre metterci cose a mano. Quando lo cambi scegli se vale per tutti i giorni, per quel giorno della settimana o solo per quella data. Resta su questo dispositivo.
- Spostamenti: se in giornata ci sono impegni in luoghi diversi e il tempo del tragitto è noto, il Planner non propone nulla sopra il tragitto e lascia il tempo di andare e tornare. Se invece è qualcosa che hai fissato tu a coprire un tragitto, o tra due impegni non c'è il tempo di spostarsi, lo scrive negli avvisi in alto senza spostare nulla da solo. Sotto un avviso, **Sposta ... alle ...** porta quello che è di troppo al primo orario che funziona (con Annulla) e **Inserisci il tragitto** mette nel calendario il tragitto proposto.
- È ora di partire: arriva una notifica quando serve mettersi in viaggio per il prossimo impegno in un altro luogo (se il calendario ha già il tragitto, vale la sua ora). Si spegne in Impostazioni > Planner, su ogni dispositivo.

- Quali attività entrano: quelle con un giorno di inizio non ancora arrivato restano fuori, anche dalle proposte di spostamento e dalla Settimana. Il giorno preferito aggiunge punti solo in quel giorno. Le attività opportunistiche entrano solo nel tempo che avanza, tranne quelle Essenziali. Con una stima a intervallo il blocco dura il valore a metà. Un'attività già proposta e messa nel calendario in un altro giorno non viene riproposta.
- Ordine: prima le essenziali; le attività che ne sbloccano altre salgono; quelle dello stesso luogo restano vicine.
- Colori: un orario solo suggerito è azzurro chiaro e trasparente; un orario confermato prende il colore della categoria. Gli impegni di Google si vedono secondo le impostazioni di visibilità e da qui non si spostano.
- Completare: la casella in Priorità e nel Piano segna l'attività come fatta (con Annulla). Se serve rispondere a qualcosa (dipendenze, criteri, sottoattività aperte, attività prevista per un giorno futuro) si apre l'attività.
- Riordinare: in Priorità trascina la maniglia a sinistra, anche da Da pianificare alle priorità di oggi. Il piano si ricalcola seguendo il tuo ordine, che vale per quel giorno su tutti i dispositivi; le scadenze rigide del giorno restano davanti. **Ordine automatico** torna al punteggio.
- Mettere le cose a mano: tieni premuta un'attività della fila sopra la giornata e trascinala sull'ora; oppure tocca un'ora libera e scegli l'attività; oppure Scegli ora. Trascinando un blocco lo confermi al nuovo orario. Conferma e Conferma tutto fissano gli orari proposti: il Planner non li sposta più. Nel passato vanno solo le cose già fatte.
- Toccando un'attività o un evento si apre il riquadro di modifica rapida, lo stesso del Calendario (a destra sullo schermo largo). **Altre opzioni** apre la pagina completa, da cui puoi anche togliere l'attività dalla programmazione; sullo schermo largo i pulsanti per l'orario stanno anche sopra il riquadro. Gli impegni di Google si modificano così ma si trascinano solo dal Calendario.
- Priorità: le attività sono in due gruppi, Priorità di oggi (quelle che stanno nel piano, con il tempo totale) e Da pianificare. Ogni attività ha un livello (da Non classificata a Critica) con il suo colore; toccandolo leggi i motivi. Sotto trovi, quando ci sono, Si possono anticipare (attività segnate Anticipabile in programma più avanti, o previste in origine per questo giorno) e Bloccate da altre attività, con il nome di ciò che va finito prima.
- Sovrapposizioni segnalate: sotto gli avvisi del Planner (e in Avvisi sugli spostamenti del Calendario) ogni sovrapposizione con un tragitto, o senza il tempo per spostarsi, ha **Approva sovrapposizione**. L'avviso sparisce per quel giorno e per quelle due cose (se cambi il titolo di una delle due, o il giorno, torna); compare «Sovrapposizione approvata» con Annulla. L'approvazione passa sugli altri dispositivi e si dimentica da sola dopo due settimane.
- Scadenze rigide: il giorno della scadenza (o se è già passata) l'attività viene messa per prima, in modo da finire entro l'Ora di scadenza (senza ora, entro la giornata), anche oltre la quota di tempo da riempire. Se non c'è modo, in alto compare **Finisce dopo la scadenza** con l'elenco, la riga dell'attività lo ripete in rosso e il blocco ha il segno ⚠. L'avviso vale anche per un giorno o un'ora che hai fissato tu oltre la scadenza. Lo ritrovi in Oggi e in Attività (riga rossa sotto il titolo) e nel Calendario (segno ⚠ davanti al titolo), anche quando la scadenza è già passata o non resta abbastanza tempo.
- **Ricalcolo e suggerimenti.** Le proposte si ricalcolano a ogni modifica; il pulsante **Aggiorna pianificazione** (freccia circolare, accanto alle impostazioni del giorno) rifà tutto da adesso. Se un'attività che hai già posizionato starebbe meglio altrove (finisce entro la scadenza, sei già in zona per un impegno, lascia posto a una che resta fuori) compare un suggerimento con **Sposta**: non viene mai spostata da sola. I blocchi già applicati al Calendario cambiano quando premi di nuovo Applica; solo con il livello **Automatico** si aggiornano da soli, mentre sei nel Planner (i blocchi che hai spostato a mano restano dove sono).
- Attività in ritardo che non ci stanno: il Planner propone un giorno per ciascuna nei 7 giorni successivi, il primo in cui entra senza scalzare quello che c'è già. Sposta così le pianifica in quei giorni e, se la scadenza è flessibile, sposta anche quella; le scadenze rigide restano. Non ora nasconde la proposta fino al cambio di giorno.
- Orari senza proposte (pranzo, pause): disegnati a righe oblique, valgono per ogni giorno, per quel giorno della settimana o solo per quella data. Il Planner non ci propone nulla, tu puoi metterci cose a mano. Ogni orario può avere un nome e un luogo. Compaiono anche nel Calendario (etichettati) e si modificano da lì; il Planner ne tiene conto: se un orario è in un luogo, e un impegno dopo è nello stesso luogo, le attività dello stesso luogo vengono proposte subito prima di quell'impegno (se non c'è posto, subito dopo). Il luogo dell'impegno è riconosciuto dal nome o dall'indirizzo salvato in Luoghi; valgono anche i luoghi a non più di 20 minuti, lasciando il tempo del tragitto, quando il tragitto è già noto (calcolato o scritto in Luoghi). Il menu **Parti da**, nelle impostazioni del giorno, dice da dove inizi la giornata.
- Se completi un'attività prevista per un giorno successivo, l'app chiede quando l'hai fatta e la riporta su quel momento, calendario compreso. Dalla pagina di un'attività completata puoi correggere giorno e ora (Fatta il ...).
- Obiettivi indietro senza attività aperte: un obiettivo di tempo, di frequenza o di giorni di fila che è A rischio o Fuori strada e non ha attività da fare entra nel piano come blocco con il suo nome, lungo quanto la durata da usare se manca la stima. Con Metti nel calendario diventa un blocco legato all'obiettivo (vedi [Calendario](#47-calendario)).

Comandi principali (i primi due nelle impostazioni del giorno):
- Come stai e dove sei: l'energia che hai oggi (Poca, Media, Molta; un secondo tocco la toglie) e, da Dove sei, uno o più posti in cui puoi stare (Casa, Università, Palestra, Biblioteca, Al computer, Al telefono, Online, Senza rete). Vale solo per il giorno scelto. Finché non indichi nulla il Planner non ne tiene conto.
- Disponibilità: quanto riempire il tempo libero in percentuale, margine tra un impegno e l'altro, durata da usare se manca la stima.
- Il Planner non cambia il giorno che hai scelto. Alle attività con un giorno ma senza ora propone un orario in quel giorno e le segna con **Previsto per questo giorno**; finché non confermi restano "tutto il giorno". Quelle con giorno e ora non le ripropone. In cima all'elenco, **Da riprogrammare** raccoglie le attività programmate il cui momento è passato.
- Routine del giorno: se hai routine in programma (o già avviate oggi), il Planner mostra la sezione **Routine del giorno** e può suggerire una variante diversa da quella predefinita (**Breve**, **Standard** o **Completa**) spiegando il motivo (per esempio giornata in sovraccarico, poca energia, oppure tempo libero a disposizione). Le durate usano la durata abituale quando ci sono abbastanza esecuzioni passate, altrimenti la stima dei passi. Scegliendo una variante diversa per quel giorno, la durata della routine nella timeline del Planner si aggiorna subito per liberare o riservare tempo senza cambiare il modello della routine; nel Planner di oggi puoi anche avviare o riprendere la routine nella variante scelta.
- Non oggi lascia fuori un'attività dal piano del giorno (compare sotto Lasciate fuori oggi), Rimetti la riporta dentro.
- Metti nel calendario trasforma il piano in blocchi del calendario. Se è già stato fatto lo stato diventa Già nel calendario.
- Un giorno passato non si ripianifica: il piano resta com'era.
- Proponi il piano ogni mattina (da Impostazioni > Planner, spento all'inizio): quando guardi il piano di oggi e c'è qualcosa da mettere in calendario, nella barra accanto a Metti nel calendario compare Non ora. Entrambi lo chiudono fino a domani. Nel calendario non entra niente senza la tua conferma. Se l'app resta aperta oltre la mezzanotte, tocca Oggi per passare al giorno nuovo.

### Quanto fa da solo

In Impostazioni > Planner scegli: Manuale (applichi tu), Assistito (una volta al giorno ti propone il piano di oggi), Semiautomatico (lo mette nel calendario da solo se tutto ci sta, altrimenti te lo chiede), Automatico (lo mette sempre). Agisce alla prima apertura del Planner nella giornata, solo se oggi non ci sono già suoi blocchi, non sposta mai scadenze o eventi e puoi annullare. Vale per il dispositivo.

### Stile del punteggio

In Impostazioni > Planner scegli quanto pesa ogni gruppo di fattori nel punteggio che ordina le attività. Tre stili pronti:
- Bilanciato (predefinito): ogni fattore vale come sempre.
- Prima le scadenze: le scadenze pesano di più (150%), gli obiettivi meno (60%).
- Prima gli obiettivi: gli obiettivi pesano di più (200%), le scadenze meno (80%).

In Avanzate puoi regolare quattro cursori, uno per gruppo (Scadenze, Priorità, Obiettivi, Contesto ed energia), da 0% a 200% a passi di 10%. Scegliere uno stile imposta i cursori; muovere un cursore porta lo stile a Personalizzato. Il pulsante Perché nel Planner mostra i punti pesati di ogni fattore.

Contesto ed energia: se hai indicato come stai e dove sei, le attività che si fanno in uno dei posti scelti salgono di 10 punti (Si fa dove sei), quelle per un altro posto scendono di 30 (Si fa altrove) ma restano nella lista. Un'attività che chiede la stessa energia che hai sale di 10 (Adatta alla tua energia); una che ne chiede di più scende di 15 per ogni livello (Chiede più energia di quella che hai). Un'attività leggera in una giornata piena di energia non cambia. Le attività senza contesto o senza energia non cambiano. Contesto ed energia si impostano nell'editor dell'attività.

Livelli delle attività: ogni attività ha un livello nel piano della giornata (Essenziale, Normale, Facoltativa). Se la giornata è troppo piena il Planner lascia fuori prima le Facoltative e non tocca le Essenziali. Le attività bloccate da una dipendenza obbligatoria non entrano nel piano.

### 4.2 Settimana

Percorso: Pianificazione > Settimana.

Serve a distribuire le attività sui giorni della settimana.

- Schede: Giorni e Da pianificare (le attività aperte senza un giorno).
- Per ogni giorno vedi gli impegni, le attività e il tempo disponibile, al netto di riposo e orari senza proposte. Se manca tempo compare Mancano ...
- Sotto il carico di ogni giorno non passato ci sono gli orari di riposo e senza proposte impostati, e gli avvisi sugli spostamenti (per risolverli apri il giorno nel Planner).
- In ogni giorno non passato, **Riposo e blocchi** imposta gli orari di riposo e quelli senza proposte (per tutti i giorni, per quel giorno della settimana o solo per quella data) e **Apri nel Planner** apre il Planner su quel giorno.
- **Distribuisci le attività**, in alto a destra, non mette niente prima del suo giorno di inizio, lascia per ultime le attività opportunistiche e produce una proposta nei giorni con più spazio. La rivedi e scegli Metti nei giorni oppure Scarta la proposta.
- Per una singola attività: Sposta, Scegli il giorno, Togli dalla settimana.
- Non ci stanno questa settimana elenca ciò che non entra.
- Obiettivi e note della settimana è un campo libero. Settimana pianificata chiude la pianificazione; puoi sempre cambiare i giorni dopo.
- Le frecce passano alla settimana precedente o successiva. Una settimana passata si può solo guardare.

### 4.3 Revisione

Percorso: Pianificazione > Revisione.

La revisione della giornata, da fare in genere la sera.

- Com'è andata, in numeri: attività del piano fatte, tempo registrato, tempo in Focus, interruzioni, routine, tempo registrato rispetto ai blocchi del piano, tempo effettivo rispetto alle stime.
- Elenchi: Nel piano, Fatte fuori dal piano, Fuori programma, Rimaste indietro, Stime.
- Per le attività rimaste indietro: **Scegli** apre un menu con Fatta (la segna completata; se serve la sua pagina la apre), Domani, Salta (la chiude come saltata e non viene più riproposta) e Togli la data; Fatta e Salta mostrano Annulla. Sposta tutte a domani sposta l'intero elenco.
- Domani: Apri il Planner per sistemare la giornata dopo.
- Com'è andata: un voto da 1 a 5 e una nota personale.
- Chiudi la revisione la salva. Salta la lascia da parte: puoi farla comunque quando vuoi.

### 4.4 Attività

Percorso: Lavoro > Attività. Su Android è anche nella barra in basso.

Elenco di tutte le attività, diviso in sezioni: In ritardo, Oggi, Appena possibile, Prossime, Senza data, Completate.

Le completate sono divise in Completate nelle ultime 24 ore, Completate negli ultimi 7 giorni e Completate in precedenza, con il numero accanto al titolo. Toccando il titolo la sezione si chiude o si apre; quella delle precedenti parte chiusa. Mentre cerchi o selezioni sono tutte aperte. Sotto il nome di ogni attività completata c'è quando è stata fatta.

In alto restano sempre la ricerca, la scelta Elenco, Bacheca o Timeline e il pulsante **Filtri**: tutto il resto (viste salvate, viste, progetti e tag, contesto, energia, campi personalizzati, Raggruppa per) si apre da lì, e il numero sul pulsante dice quante scelte sono attive.

Viste, dentro Filtri:
- Tutte: ogni attività, anche quelle completate.
- Pronte: quello che puoi fare adesso. Escluse le attività In attesa, Delegate, Bloccate, Sospese e quelle che aspettano un'attività obbligatoria non ancora finita.
- In attesa: attività In attesa o Delegate.
- Bloccate: attività segnate come Bloccata oppure ferme su un'attività obbligatoria non ancora finita.

Le viste si combinano con i filtri per progetto, tag e campi personalizzati. Le sezioni restano le stesse.

Raggruppa per: sotto i filtri, il menu sceglie come dividere le attività. Data è la divisione di sempre (In ritardo, Oggi, Appena possibile...). Priorità va da Alta a Senza priorità. Progetto segue l'ordine dei progetti e mette in fondo Nessun progetto. Durata usa la stima (per un intervallo il valore a metà): Fino a 15 minuti, Fino a un'ora, Più di un'ora, Senza stima. Stato ha un gruppo per ogni stato (Da fare, In corso, In attesa...). Puoi scegliere anche un campo personalizzato: le attività si dividono per valore, con una corsia Nessun valore per quelle vuote. Con Priorità, Progetto, Durata e Campo personalizzato le attività chiuse finiscono in Chiuse. Compaiono solo i gruppi con qualcosa dentro.

Elenco o Bacheca: accanto al menu. La bacheca mostra gli stessi gruppi in colonne affiancate, da scorrere di lato. Con Priorità, Progetto o Stato ogni scheda ha il pulsante con i tre puntini, Sposta in: scegli la colonna e cambia solo quel campo, con Annulla. Spostare in Chiuse o in Completata completa l'attività come la spunta, quindi chiede conferma se aspetta un'altra attività e crea la volta successiva se si ripete. Spostare un'attività chiusa in un'altra colonna la riapre. Per selezionare più attività dalla bacheca usa Seleziona nel menu con i tre puntini. Puoi anche tenere premuta una scheda e trascinarla su un'altra colonna, che si evidenzia: lasci e l'attività si sposta, come con Sposta in; avvicinandoti al bordo la bacheca scorre da sola. Con Data, Durata e Campo personalizzato le colonne dipendono da valori o date, quindi non c'è Sposta in né trascinamento: cambia l'attività dall'editor. Aprendo un'attività si apre la sua pagina a schermo intero, con la freccia per tornare alla bacheca. Raggruppamento ed Elenco o Bacheca restano come li hai lasciati, su ogni dispositivo per conto suo.

Timeline: la terza scelta accanto a Elenco e Bacheca. I giorni stanno in colonna, da oggi in avanti: sette sul telefono, fino a quattordici su una finestra larga. Ogni attività aperta con una data è una barra che va dal giorno pianificato alla scadenza; con una sola data occupa quel giorno. Le barre stanno nei gruppi scelti con Raggruppa per, la colonna di oggi è evidenziata e le scadenze già passate sono in rosso. Una barra che continua prima o dopo i giorni mostrati ha una freccia al lato. Con le frecce in alto vai ai giorni prima o dopo, Oggi riporta a oggi. In fondo trovi quante attività restano fuori: prima, dopo o senza data. Tocca una barra per aprire l'attività. In Timeline non c'è la selezione multipla: torna a Elenco o Bacheca per le azioni di gruppo. Per spostare le date trascina una barra di lato: giorno pianificato, scadenza, inizio e giorno preferito si muovono insieme di tanti giorni quanti ne attraversi, con Annulla. Le scadenze rigide non si trascinano, e nemmeno le attività chiuse: usa l'editor. Con Raggruppa per Priorità, Progetto o Stato, tieni premuta una barra e trascinala su un'altra corsia visibile, in corrispondenza di una barra o dell'intestazione: la corsia si evidenzia e l'attività si sposta con Annulla. Le corsie derivate da Data, Durata e Campo personalizzato non si possono spostare.

Viste salvate: sopra le viste c'è Salva vista. Dai un nome e la combinazione che vedi resta salvata: vista, filtri per progetto, tag e campi personalizzati, posto, energia, opportunistiche, non ancora iniziate, difficoltà, raggruppamento e disposizione. Compare come chip: toccalo per rimettere tutto com'era. Il chip della vista che stai guardando è evidenziato e ha la crocetta per eliminarla, con Annulla. Salvando con un nome già usato, quella vista prende le scelte nuove. Le viste salvate passano su tutti i dispositivi con la sincronizzazione; se intanto un progetto, un tag o un valore personalizzato non c'è più, il filtro non resta attivo.

Contesto ed energia: sotto i filtri compaiono i posti (per esempio Casa, Palestra) e i livelli di energia (Poca, Media, Molta energia) usati da almeno un'attività. Toccane uno per vedere solo quelle attività, toccalo di nuovo per toglierlo. Si possono scegliere un posto e un livello insieme, e si combinano con le viste e con il filtro per progetto o tag. Nella riga dell'attività il posto e l'energia compaiono accanto ai tag.

Opportunistiche, inizio e difficoltà: sotto posti ed energia compaiono i chip Opportunistiche, Non ancora iniziate (attività aperte con l'inizio nel futuro) e Difficoltà N, solo se almeno un'attività li soddisfa. Si combinano tra loro e con gli altri filtri.

Campi personalizzati: sotto i filtri compaiono i campi che hanno almeno un valore nelle attività. Tocca il campo e scegli un valore per vedere solo le attività che lo hanno; scegli Tutti i valori per togliere quel filtro. Puoi filtrare per più campi insieme: devono corrispondere tutti. I filtri funzionano anche con i valori calcolati e si salvano nelle viste salvate.

Aggiungere: scrivi nel campo in alto (Cosa devi fare?) e conferma.

Aprire i dettagli: tocca l'attività. Su Windows (finestra larga) e sui tablet i dettagli compaiono a destra dell'elenco, in sola visualizzazione; «Modifica» apre il modulo in una pagina a schermo intero. Sul telefono il dettaglio è una pagina, e l'elenco torna con la freccia indietro. «Nuova attività», in alto, apre un modulo di creazione: mostra subito titolo e note, il riquadro «Quando e durata» e il riquadro «Organizzazione» (progetto, categoria, etichette, priorità, luogo); «Aggiungi altro» apre contesto, energia, altre date, stato e il resto (Annulla scarta l'attività appena creata). Il campo «Cosa devi fare?» resta per aggiungere al volo. L'editor ha questi campi:

| Campo | Note |
|---|---|
| Titolo, Note | |
| Stato | Da fare, Pianificata, In corso, In attesa, Bloccata, Delegata, Sospesa, Completata, Annullata, Archiviata |
| Priorità | Nessuna, Bassa, Media, Alta |
| Nel piano della giornata | Essenziale, Normale, Facoltativa (vedi [Planner](#41-planner)) |
| Dove si fa | Ovunque (nessun posto), Casa, Università, Palestra, Biblioteca, Al computer, Al telefono, Online, Senza rete |
| Luogo | Dove si svolge l'attività, scelto tra i tuoi luoghi, oppure Nessuno (vedi [Luoghi e spostamenti](#412-luoghi-e-spostamenti)) |
| Energia che serve | Non so, Poca, Media, Molta. Insieme al posto la usa il Planner (vedi [Planner](#41-planner)); le attività che si ripetono la passano alla volta successiva |
| Appena possibile | Mette l'attività in cima alle priorità, senza occupare spazio nel calendario |
| Scadenza, Scadenza rigida | La scadenza rigida non viene spostata da sola |
| Pianificata per | Il giorno in cui vuoi farla |
| Tipo | Rapida (2-5 minuti), Normale (10-15) o Con durata. Una durata di 15 minuti o più rende l'attività Con durata; scegliendo Rapida o Normale la durata lunga viene tolta, scegliendo Con durata parte da 30 minuti |
| Ora di scadenza, Ora fissata | Compaiono quando c'è il giorno. L'ora fissata è la tua: il Planner non la sposta e non ripropone l'attività; nel Calendario occupa il suo orario |
| Stima | Fissa (ore e minuti) oppure Intervallo (Minima e Massima), mai tutte e due. Passando da Fissa a Intervallo il valore diventa la minima; tornando a Fissa resta il valore a metà. Se la massima è sotto la minima compare un avviso e la stima non si salva. Con Fissa, quando l'app conosce la durata abituale, sotto compare Di solito ci metti N min con il pulsante Usa (vedi sotto) |
| Tempo registrato, Rimanente | Compaiono quando c'è una stima, del tempo nel Registro o un valore scritto. Il rimanente è la stima meno il tempo registrato; Rimanente scritto a mano la sostituisce e cala con il tempo registrato da quel momento. Il Planner usa il rimanente come durata e, se è a zero su un'attività aperta, tiene 15 minuti. La volta successiva di un'attività che si ripete, le copie e i modelli ripartono dalla stima |
| Avanzate | Sezione chiusa: Non prima del (il primo giorno in cui si può fare: il Planner non la propone prima; non può essere dopo la scadenza; se la pianifichi prima compare un avviso), Inizio (il Planner non la propone prima; non può essere dopo la scadenza, altrimenti compare un avviso e le date non si salvano), Giorno preferito, Opportunistica (da fare solo se avanza tempo), Difficoltà da 1 a 5 (un secondo tocco la toglie). Le attività che si ripetono passano tutto alla volta successiva, con le due date spostate come la scadenza; anche i modelli le conservano |
| Progetto, Categoria, Tag | I tag si creano anche da qui |
| Tappa | Compare quando il progetto ha delle tappe; cambiando progetto la tappa si toglie |
| Campi personalizzati | Compaiono quando ne hai creati in Impostazioni > Modelli e campi (vedi sotto) |
| Checklist | Voci da spuntare, con livelli e sezioni, contesto, note e ripristino automatico delle spunte (vedi 4.11) |
| Sotto-attività | Attività annidate |
| Ripetizione | Vedi sotto |
| Dipendenze | Vedi sotto |
| Promemoria | Vedi [Notifiche](#51-notifiche) |
| Avvia timer | Apre il Timer già collegato all'attività |

Durata abituale. Con almeno due voci completate nel Registro, della stessa attività o di attività con lo stesso titolo, l'editor mostra la durata tipica (la mediana dei tempi registrati, almeno un minuto). Usa la copia nella stima; finché non la tocchi la stima resta com'è. La riga sparisce quando la stima è già uguale.

Sotto-attività e attività. Dal menu con i tre puntini dell'editor puoi trasformare una sotto-attività in attività indipendente (Rendi attività indipendente) oppure spostare un'attività senza figli sotto un'altra (Sposta sotto un'altra attività). Identità, storico, checklist e tempo nel Registro restano invariati; Annulla ripristina il padre di prima. Restano un solo livello di sotto-attività: un'attività che è già sotto un'altra non può farne a sua volta.

Completamento del padre. In Impostazioni > Attività in ritardo scegli cosa succede quando completi un'attività con sottoattività aperte: Chiedi (predefinito, mostra un dialogo con Completa anche le sottoattività, Lascia aperte le sottoattività e Annulla), Completa anche le sottoattività (padre e figli in un colpo solo), oppure Lascia aperte le sottoattività. La scelta vale su tutti i dispositivi. Annulla riapre insieme il padre e i figli completati.

Ripetizione. Ogni giorno, settimana (anche in giorni scelti), mese o anno, ogni N. Opzioni:
- Ogni mese, Quale giorno: lo stesso numero (Il giorno 14), lo stesso giorno della settimana (Il secondo giovedì) oppure, se la data cade nell'ultima settimana del mese, l'ultimo (L'ultimo venerdì). Le scelte dipendono dalla data dell'attività. Se un mese non ha il quinto giovedì vale l'ultimo.
- La prossima volta conta: dal calendario (torna nei giorni stabiliti anche se la finisci in ritardo) oppure da quando la finisci.
- Fine: mai, a una data, dopo N volte.
- Altre opzioni: se resta indietro (resta in ritardo oppure si salta); quante volte completate tenere. Con Resta in ritardo, una volta non fatta entro il suo giorno ti viene riproposta nei giorni successivi; con Si salta, finito il suo giorno viene chiusa come saltata e non entra più nella pianificazione. In tutti e due i casi non sparisce: resta nel Calendario nel suo giorno e la puoi segnare come fatta anche dopo (un'attività delle 23:45 si spunta dal Calendario anche a mezzanotte passata). Il numero di volte da tenere riguarda solo quelle completate. Non si sceglie più quanti giorni creare in anticipo: tutte le volte di una serie si vedono in Calendario e nel Planner finché c'è una fine (altrimenti per almeno sei mesi), e su Google Calendar una serie con ora è un solo evento ricorrente (una o due chiamate, non una per giorno). Quando chiudi una volta, le occorrenze future non modificate si riallineano alla data di chiusura; quelle che hai ritoccato restano.
- Nell'editor: Salta questa volta e Non ripetere più.
- Cambiando giorni o frequenza da una volta qualsiasi, le volte aperte dopo di quella e non ancora arrivate vengono tolte e ricreate con la nuova regola; quelle passate restano. Uno stesso giorno non riceve mai due volte della stessa ripetizione, anche se la creano due dispositivi: un doppione rimasto da prima va nel Cestino e resta la volta completata.
- Modificando con Salva un'attività che si ripete, scegli Solo questa (le prossime restano come prima), Questa e le successive (vale anche per quelle già create dopo) oppure Tutte; la checklist e le sotto-attività si salvano subito e non chiedono.
- In Calendario, Planner e Settimana vedi anche le volte future, in qualunque periodo: hanno il giorno, l’ora e la durata della serie e occupano tempo nel piano. Toccandone, spostandone o allungandone una, diventa un’attività a sé che puoi cambiare o completare senza toccare le altre. Per le ripetizioni contate dal completamento le date sono una previsione: si assume che ogni volta sia fatta nel suo giorno.
- Quando cambi il giorno con Questa e le successive o Tutte, cambia il giorno della ripetizione. Eliminando dalla pagina un’attività che si ripete scegli Solo questa (viene saltata), Questa e le successive (la serie finisce il giorno prima) oppure Tutte (spariscono le volte ancora da venire, le completate restano). In entrambi i casi le volte dei giorni già passati e non fatte restano nel Calendario come saltate, senza spunta. Eliminandola invece dagli elenchi, si ferma tutta la ripetizione.
- **In Google Calendar** un'attività che si ripete con giorno e ora è un solo evento ricorrente: le volte future le disegna Google e l'app scrive solo quello che cambia (Solo questa, quella volta; Questa e le successive o Tutte, la serie da quel giorno, lasciando il passato com'era). Restano un evento per ogni volta creata le ripetizioni contate dal completamento, con una condizione o basate sulla scadenza. La copia va in un solo verso: cambiare o eliminare in Google un evento di una serie non cambia l'attività. Una volta completata, la sua volta ha "✓ " davanti al titolo (una chiamata a Google per volta completata, le ultime di una settimana). Salvare dalla pagina di una serie (Solo questa, Questa e le successive, Tutte) mostra **Annulla**; non si annulla una divisione della serie su Google.
- Ogni volta è un'attività a sé. Le sotto-attività non si ripetono: imposta la ripetizione sull'attività principale.

Campi personalizzati. Sono informazioni tue da aggiungere a ogni attività o a ogni progetto, per esempio Ore previste, Cliente o Voto. Si creano in Impostazioni > Modelli e campi e compaiono nell'editor sotto Campi personalizzati; i valori si salvano con Salva, insieme al resto. I tipi:
- Testo, Numero (anche con la virgola), Sì o no, Data, Data e ora (prima il giorno, poi l'ora: parte dalle 9:00).
- Scelta: una voce da un elenco che scrivi tu, una per riga.
- Voto: da una a cinque stelle; toccando di nuovo la stella scelta si toglie.
- Durata in minuti e Percentuale da 0 a 100.
- Calcolato: una formula con i numeri degli altri campi, per esempio {Ore} * {Costo orario}. Usa + - * / e le parentesi; se manca un valore o si divide per zero mostra Manca qualche valore. Non si scrive a mano.
- Collegamento: un'attività, un progetto, un obiettivo o una routine, scelta dall'elenco.
- Un valore non valido (per esempio lettere in un numero) resta segnato in rosso e non si salva. Il tipo di un campo si sceglie quando lo crei e poi non si cambia; nome, scelte e formula sì. Eliminando un campo spariscono anche i suoi valori.

Modelli. Un modello copia un'attività per rifarla uguale quando serve. Nell'editor dell'attività tocca i tre puntini, Salva come modello, e dagli un nome. Il modello tiene priorità, durata, posto ed energia, categoria, progetto, tag, checklist, sotto-attività ancora aperte, ripetizione, promemoria e campi personalizzati. Le date diventano giorni da oggi: un'attività con scadenza tra tre giorni dà, ogni volta che usi il modello, una scadenza tre giorni dopo quel giorno; una data già passata diventa il giorno stesso. In Impostazioni > Modelli e campi puoi creare da zero un modello di attività senza crearne prima una: imposta titolo, note, priorità, importanza, urgenza, contesto, energia, stima, date relative, checklist, sotto-attività e valori dei campi personalizzati. I campi calcolati si aggiornano in base ai valori inseriti. Le date partono dal giorno in cui usi il modello. In Attività, Da modello (compare quando hai almeno un modello) crea l'attività e la apre; se stai guardando un progetto, l'attività entra in quel progetto. Cambiare l'attività dopo non cambia il modello, e le attività create restano indipendenti. Se il modello si ripete, prima di creare l'attività l'app chiede la data di fine delle ripetizioni (proposta: una settimana) e prepara in anticipo al massimo una settimana di volte; lo stesso vale per i progetti. I modelli si rinominano e si eliminano in Impostazioni > Modelli e campi.

Dipendenze. Un'attività può aspettarne altre: Obbligatoria (il Planner aspetta che sia finita), Consigliata (te lo ricorda), Facoltativa (solo un promemoria). Con più dipendenze obbligatorie scegli Tutte (AND), come impostazione iniziale, oppure Almeno una (OR). Le consigliate continuano a mostrare l'avviso anche con OR. Le attività bloccate lo dicono nell'elenco; con OR viene indicato che basta finirne una. Completarle in anticipo chiede conferma, con un motivo facoltativo. Le dipendenze circolari vengono rifiutate. Le nuove occorrenze di un'attività ricorrente riprendono le stesse dipendenze e la scelta AND/OR. Puoi anche creare **gruppi annidati** (per esempio "A e (B o C)") con **Trasforma in gruppi**, e **regole condizionali** ("Se un'altra attività è in un certo stato") con **Aggiungi regola**; il Planner esclude l'attività quando il gruppo non è soddisfatto.

Attività in ritardo. Come comportarsi lo scegli in Impostazioni > Attività in ritardo: Solo segnate, Proponi di spostarle, Spostale da sole.

Selezione multipla:
- Android: tieni premuta un'attività per iniziare la selezione.
- Windows: Ctrl+A seleziona tutto, Canc elimina la selezione, Esc chiude la selezione.
- Azioni di gruppo: Completa, Riapri, Scadenza (Oggi, Domani, Senza scadenza), Priorità, Nel piano della giornata, Progetto, Elimina. Prima dell'azione vedi quante attività toccherà e puoi annullare dopo.

Scorrimento rapido (Android): trascina una riga per completarla o riaprirla, nell'altro verso per eliminarla.

In Oggi, **Da riprogrammare** raccoglie le attività con un giorno passato, o con l'ora fissata di oggi già trascorsa, ancora aperte: non si spostano da sole. Aprile per scegliere un nuovo giorno, completarle o eliminarle; la Revisione di fine giornata le elenca tra quelle non fatte.

Con Google Tasks collegato, le attività aperte senza giorno programmato si trovano anche su Google; quelle con un giorno programmato passano a Google Calendar come eventi (di giornata intera se non hanno un'ora). La scadenza resta separata dalla programmazione. L'app sincronizza prima le modifiche tra i dispositivi e poi con Google; il dispositivo che ha fatto la modifica prova per primo e un altro collegato subentra se il writer non è disponibile. Per Tasks non viene creato o importato un altro task con lo stesso titolo (ignorando maiuscole e spazi ripetuti) e la stessa scadenza esplicita; le note non cambiano il confronto e senza scadenza non basta il titolo. I doppioni Google già collegati a due attività si vedono in Impostazioni > Google Tasks: puoi lasciare la copia su Google oppure rimuoverla esplicitamente.

In Impostazioni > Google Calendar > Dispositivi per la copia, oppure in Impostazioni > Google Tasks quando Tasks è collegato, puoi escludere un dispositivo dalle scritture Google senza interrompere la sincronizzazione cloud. **Riattiva** lo rende di nuovo eleggibile; **Revoca** in Account e sincronizzazione resta l'azione che blocca l'accesso cloud del dispositivo.

### Criteri di completamento delle attività e regole per modello

Nell'editor di un'attività, in Per completarla serve, scegli Checklist finita, Sotto-attività chiuse o Tempo stimato raggiunto (tutti oppure ne basta uno). Se la completi prima, l'app chiede conferma. I criteri restano nei modelli salvati da quell'attività e nelle volte successive di una serie.

Nelle automazioni, quando l'inizio è un'attività completata, puoi scegliere un modello: la regola scatta solo per le attività create da quel modello.

### Duplicare con nuove date

Dal menu di un'attività o di un progetto scegli "Duplica con nuove date", dai un nome e un giorno: la prima data cade lì e le altre mantengono le distanze. Checklist e sottoattività ripartono da fare; di un progetto si copiano solo le attività ancora aperte. Un'attività senza date viene pianificata nel giorno scelto.

### 4.5 Progetti

Percorso: Lavoro > Progetti.

Un progetto raccoglie le attività con un obiettivo comune, come la tesi o un trasloco.

- Nuovo progetto: nome, obiettivo, inizio, scadenza, colore.
- Stato: Attivo, In pausa, Completato, Annullato, Archiviato. I progetti chiusi si vedono sotto Chiusi.
- Sezioni: un progetto salvato ha in alto Panoramica, Attività, Tappe, Calendario, Registro, Documenti e Analisi. Un progetto nuovo mostra solo i campi: le altre sezioni compaiono dopo Salva.
- Panoramica: lo stato, il riepilogo dei campi del progetto e, sotto, il punto della situazione. Lo stato è In linea, A rischio, In ritardo, Tutto fatto, Senza scadenza o Progetto chiuso, e se è A rischio o In ritardo l'app dice perché: scadenza del progetto passata, attività in ritardo, un'attività che scade dopo il progetto, oppure meno lavoro fatto di quanto il tempo trascorso farebbe aspettare (serve l'inizio e la scadenza). Sotto: quante attività sono aperte, fatte, in ritardo e ferme (in attesa, delegate, bloccate o con un'altra attività da finire prima), il tempo registrato sul progetto con gli ultimi 7 giorni, la stima rimasta delle attività aperte (con quante non hanno una stima), le prossime tre scadenze e Da cui partire, la prima attività che si può fare adesso. Toccando un'attività si apre. Annullate e archiviate non contano. La panoramica segue il progetto salvato, non le modifiche ancora da salvare. In fondo c'è la prossima tappa da raggiungere: toccala per aprire le Tappe.
- Attività: le attività del progetto con Raggruppa per Tappa (una sezione per tappa, poi Senza tappa), Stato o Nessuno. Il campo in alto aggiunge un'attività senza tappa; quello sotto ogni tappa la aggiunge già dentro quella tappa. Le chiuse stanno in fondo, sotto Chiuse. Bacheca e timeline apre la schermata Attività già filtrata su questo progetto, con Bacheca, Timeline e gli altri raggruppamenti.
- Tappe: i passi del progetto, per esempio Bozza e Consegna. Scrivi il nome e tocca Aggiungi. Ogni tappa mostra lo stato (Aperta, In ritardo se la data è passata, Attività finite da segnare, Raggiunta), la data e quante attività collegate sono fatte. L'icona a sinistra la segna come raggiunta o la riapre; la matita cambia nome, data e note; il cestino la elimina e le sue attività restano nel progetto senza tappa. Un'attività entra in una tappa dal suo editor, alla voce Tappa.
- Calendario: il mese del progetto. Sotto ogni giorno i puntini dicono quante cose ci sono; toccando un giorno vedi le tappe con quella data, le attività che scadono e quelle pianificate e gli eventi collegati. Puoi collegare un evento MyRoutines o una singola occorrenza Google tra quelli visibili nel mese, dal pulsante degli eventi o dall'editor. Scollegare toglie solo il legame col progetto: l'evento resta nel calendario. Le frecce cambiano mese, Questo mese torna a oggi.
- Registro: il tempo registrato sulle attività del progetto e sulle loro sotto-attività, dal più recente, diviso per giorno con il totale. Si vedono le ultime 50 voci.
- Documenti: link a pagine web, file e cartelle di Google Drive (il file resta su Drive, nell'app c'è solo il collegamento) e routine e checklist collegate al progetto. Aggiungi un link chiede indirizzo e titolo: senza titolo usa il nome del sito, senza https:// lo aggiunge da sola. Toccando un link si apre nel browser; un link a Drive ha l'icona della cartella. Collega una routine sceglie tra le routine esistenti; toccandola si va alle Routine. Collega una checklist fa lo stesso con le checklist: toccandola si apre quella checklist. Sotto ci sono gli obiettivi che contano il progetto: si collegano dalla scheda dell'obiettivo.
- Analisi: le ultime 8 settimane, da lunedì a domenica, con il tempo registrato e le attività completate per settimana, e il confronto tra la stima delle attività fatte e il tempo registrato sul progetto.
- Storico (menu con i tre puntini > Visualizza storico): cosa è successo al progetto, dal più recente e diviso per giorno: creato (e da quale modello), rinominato, cambi di stato, priorità, inizio e scadenza, spostato dentro un altro progetto, tappe aggiunte, raggiunte, riaperte o eliminate, attività completate. Lo storico non si modifica.
- Sottoprogetto di: nella Panoramica scegli un altro progetto aperto per metterci dentro questo, e premi Salva (il campo è nel modulo che si apre con Modifica). Non si può mettere un progetto dentro sé stesso o dentro un suo sottoprogetto. Nell'elenco i progetti interni stanno sotto il loro, rientrati; nella Panoramica del progetto più grande c'è Sottoprogetti, con l'avanzamento di ciascuno: toccalo per aprirlo. Eliminando un progetto, i suoi sottoprogetti salgono di un livello.
- Tag: nella Panoramica di un progetto salvato puoi aggiungere tag come per le attività; si salvano con Salva, come gli altri campi, e compaiono nell'elenco dei progetti.
- Campi personalizzati del progetto: nella Panoramica, sotto i campi, se ne hai creati per i progetti in Impostazioni > Modelli e campi.
- Con i sottoprogetti: se il progetto ne ha, nella Panoramica vedi quanti sono chiusi, l'avanzamento complessivo e, con Mostra tutte le attività, quelle fatte e da fare di tutta la famiglia.
- Chiusura: aprendo un progetto in cui non resta niente da fare (nemmeno sottoprogetti aperti) l'app chiede se chiuderlo.
- Obiettivi: hanno una scheda propria, separata dai Documenti.
- File: in Documenti, Carica un file su Drive mette il file (fino a 50 MB) nella cartella "MyRoutines - nome del progetto" e aggiunge il collegamento che lo apre. Serve Drive collegato (Impostazioni > Backup). Togliendo il collegamento il file resta su Drive.
- Modello di progetto: dai tre puntini in alto, Salva come modello copia obiettivo, note, priorità, categoria, colore, tag, campi personalizzati, tappe, documenti e le attività aperte con checklist, sotto-attività, ripetizione e promemoria. Le date contano dall'inizio del progetto (o da oggi se non c'è). In Impostazioni > Modelli e campi puoi creare da zero un modello con obiettivo, note, priorità, valori dei campi personalizzati, scadenza relativa, tappe e attività iniziali; la scadenza si calcola dalla data scelta quando usi il modello. Nell'elenco dei progetti, Da modello chiede il modello, il nome e il giorno di inizio; se il modello ha ripetizioni chiede anche quando finiscono. Il nuovo progetto è indipendente dal modello.
- Tappe, documenti, collegamenti, tag, storico, campi personalizzati e modelli passano sugli altri dispositivi con la sincronizzazione e finiscono nel backup. Per un evento Google si sincronizza solo il riferimento necessario a riconoscerlo: titolo, orari e note arrivano dalla cache locale, che resta fuori dalla sync e dal backup.
- Eliminare un progetto non elimina le sue attività: restano, senza progetto e senza tappa. Tappe e documenti del progetto vengono eliminati; gli eventi del calendario vengono solo scollegati e restano nel calendario.
- Categorie e tag si gestiscono in Impostazioni > Categorie e tag.

### 4.6 Obiettivi

Percorso: Lavoro > Obiettivi.

Un obiettivo misura un risultato nel tempo. I progressi arrivano dalle cose collegate, senza doverli aggiornare a mano.

Tipi:
- Tempo: conta il tempo registrato sulle cose collegate.
- Frequenza: conta i giorni in cui hai fatto qualcosa di collegato.
- Quantità: conta le attività collegate completate più quello che aggiungi a mano (con un'unità tua, per esempio pagine o km).
- Completamento: percentuale di attività collegate già completate.
- Giorni di fila: quanti giorni consecutivi hai fatto qualcosa di collegato, o li hai segnati a mano. La serie vale fino alla fine della giornata; se salti un giorno riparte da zero e lo dice.
- Risultato misurato: un valore che misuri tu e che può salire o scendere, per esempio il peso da 80 a 75 kg o una percentuale da 40 a 60 %. Scegli Parti da e Obiettivo, poi registri le misure (Registra una misura). Il progresso è la strada fatta: da 80 a 77 kg sono 3 kg su 5.
- A condizioni (quello proposto per i nuovi): scrivi nella stessa schermata cosa lo rende riuscito. Ogni condizione misura Tempo (ore e minuti), Volte o Giorni attivi, Almeno o Meno di un valore, Al giorno, A settimana, Al mese o negli ultimi 7, 14 o 30 giorni. Le condizioni si uniscono con Tutte (E) o Almeno una (O), anche con un sottogruppo. Quelle al giorno dicono quando un giorno conta come attivo: per esempio almeno 20 minuti al giorno, 4 giorni a settimana e 20 al mese. La scheda mostra a che punto è ogni condizione; più registrazioni nello stesso giorno si sommano.
- Insieme di obiettivi (solo per quelli già creati, non è più proposto): raggruppa altri obiettivi. In Quanti ne servono scrivi se devono essere raggiunti tutti o almeno alcuni. I sotto-obiettivi si creano come obiettivi normali scegliendo l'insieme in Fa parte di; compaiono dentro l'insieme e non nell'elenco principale. Un sotto-obiettivo non può contenerne altri.

Ripetizione: una volta, ogni giorno, settimana, mese o anno. Giorni di fila, Risultato misurato, Completamento e Insieme non si ripetono. Tipo e ripetizione si possono cambiare anche dopo (tranne per gli insiemi): lo storico viene ricalcolato con le nuove regole.

Livelli: Minimo, Obiettivo, Ideale, Bonus e Massimo. Tutti tranne l'Obiettivo sono facoltativi; Risultato misurato e Insieme hanno solo l'Obiettivo. Il Bonus sta sopra l'Ideale (o l'Obiettivo) e si raggiunge come gli altri livelli; il Massimo è un tetto da non superare: se lo superi la scheda te lo dice, senza cambiare il rischio.

Insiemi dentro insiemi: un insieme può stare dentro un altro (fino a quattro livelli); non puoi mettere un insieme dentro sé stesso o dentro uno dei suoi sotto-obiettivi.

Nella scheda di un obiettivo:
- Registra tempo (obiettivi a tempo e a condizioni): scegli giorno, inizio e fine. Il tempo va sull'obiettivo e l'app crea anche un'attività completata e un evento nel calendario, che arriva su Google Calendar come gli altri. +1 volta (a condizioni) segna una volta senza durata.
- Collegando un Tag puoi crearne uno nuovo lì.
- Progressi, con l'andamento degli ultimi giorni e i periodi precedenti.
- Previsione: ritmo attuale, dove arrivi, cosa serve, data stimata, affidabilità. Il rischio è spiegato in parole (In linea, A rischio, Fuori strada, Presto per dirlo, Raggiunto).
- Proposte quando sei indietro: abbassare l'obiettivo, spostare la scadenza, segnarlo come completato, collegare qualcosa. Il valore iniziale e ogni cambio restano nello storico.
- Tappe: passi intermedi, che si raggiungono da soli a una soglia oppure si spuntano a mano. Negli obiettivi che si ripetono si spuntano a mano.
- Collegato a: progetti, attività, routine, categorie, tag (contano le attività con quel tag e il tempo registrato su di esse) e Parola: conta ogni attività e ogni sessione del registro con quella parola nel titolo (senza maiuscole), anche quelle future.
- Puoi collegare anche un Modello: contano le attività create da quel modello (anche dentro un progetto creato da un modello di progetto) e il tempo registrato su di esse. Valgono quelle create da questa versione in poi.
- Una nuova tappa può avere Si apre dopo: finché la tappa scelta non è raggiunta, questa non si spunta e non risulta raggiunta nemmeno per soglia.
- Riquadri Ritmo (tempo trascorso contro avanzamento) e Livelli (ogni livello con quello raggiunto), da accendere e riordinare dal pulsante dei riquadri.
- Obiettivi a rischio e Planner: Quando l'obiettivo è A rischio o Fuori strada, il Planner dà più spazio alle attività aperte collegate; se non ce ne sono e l'obiettivo si misura in tempo, volte o giorni di fila, gli riserva un blocco. Il tempo dei blocchi segnati come fatti conta per l'obiettivo.
- Sotto-obiettivi (solo negli insiemi): ognuno con il suo stato; toccarlo apre la sua scheda. L'insieme è A rischio se uno dei sotto-obiettivi lo è.
- Aggiunti a mano: progressi che inserisci tu (numero diverso da zero, anche negativo per correggere).
- Storico (menu con i tre puntini > Visualizza storico): cambi di obiettivo, scadenza e stato.
- Altre azioni: Metti in pausa, Riprendi, Segna come completato, Abbandona, Archivia, Riattiva, Personalizza la scheda, Elimina. Eliminare toglie anche tappe e progressi; per conservarli usa Archivia.

Personalizza la scheda sceglie quali sezioni vedere sotto Progressi e in che ordine: frecce per spostarle, interruttore per mostrarle o nasconderle. Completa mostra tutto; Essenziale lascia solo Previsione, Sotto-obiettivi e Tappe. La scelta vale per tutti gli obiettivi e arriva anche sugli altri dispositivi collegati. Progressi resta sempre in cima, e una sezione che non serve a un tipo di obiettivo lì non compare comunque (per esempio Previsione negli insiemi). La sezione Note mostra le note dell'obiettivo, se ci sono. Le modifiche valgono per il singolo obiettivo; con **Applica a tutti gli obiettivi** diventano la base per tutti, e **Ripristina predefinita** riporta questo obiettivo alla base.

### 4.7 Calendario

Percorso: Principale > Calendario.

Il calendario dell'app. Mostra anche gli eventi di Google Calendar, se lo colleghi da Impostazioni > Google Calendar (vedi [Google Calendar](#google-calendar)).

Allungando un evento dell'app (non di Google) che ne sovrappone altri dello stesso giorno, un avviso chiede se spostarli a catena: **Sposta** li fa scorrere in avanti uno dopo l'altro (con Annulla), ignorando il tragitto, le ripetizioni e il tutto il giorno; se non rispondi non cambia nulla.

Nelle viste Giorno, 3 giorni e Settimana, se nei giorni mostrati c'è qualcosa che non lascia il tempo di spostarsi, compare **Avvisi sugli spostamenti**: aprilo per leggerli e spostare ciò che è di troppo.

- Viste: Giorno, 3 giorni, Settimana, Mese, Agenda. Con Oggi e le frecce ti sposti nel tempo.
- Testi nelle celle piccole: il titolo si riduce gradualmente per adattarsi alla larghezza; nei blocchi molto bassi l'orario viene nascosto per lasciare leggibile il nome. Se non c'è spazio sufficiente, il titolo termina con i puntini.
- Filtri: accendi o spegni i livelli Eventi, Blocchi, Attività, Routine, Fatto davvero (quello che hai registrato con il timer).
- Inserimento rapido: tocca un'ora libera (o trascina su uno spazio libero per scegliere la durata) e compare un riquadro a destra della griglia (sul telefono, nelle finestre strette e quando a destra è aperta la pagina di un evento è una piccola finestra sopra il calendario): scegli **Attività**, **Evento** o **Blocco** e scrivi il titolo. Per un'attività ci sono giorno, inizio, tipologia (Breve, Normale, Con durata, con il pulsante della durata) e luogo; per eventi e blocchi giorno, inizio, fine, la durata calcolata, colore e luogo. Gli eventi nuovi vanno nel **calendario predefinito**, che scegli nelle Impostazioni del Calendario. Il calendario si cambia anche dal riquadro (anche di un evento Google già presente, non di una singola volta di una serie). **Altre opzioni** apre la pagina completa con quello che hai scritto.
- Dal Calendario non si esce: la pagina di un'attività si apre sopra il Calendario, e Indietro, Salva o Annulla riportano lì. Per cancellare un'attività (nel Cestino, compresa la sua copia su Google Calendar) tocca **Elimina** nel riquadro rapido, oppure il cestino nella sua pagina; per una ripetizione ti chiede quali volte. **Togli dal calendario** invece le lascia l'attività e le toglie solo giorno e ora.
- Tragitto libero: nello stesso riquadro scegli **Tragitto** e indica Da e A tra i tuoi luoghi ("torna a casa" o "vai a..."). Da parte dal luogo dell'ultima cosa finita prima di quell'ora (altrimenti Casa), A propone Casa; la durata si calcola dal tempo del tragitto con il margine, e se non è noto la scrivi tu. Su un evento, un blocco o un'attività con un luogo e un orario, **Tragitto dopo** apre un nuovo tragitto che parte da lì quando finisce, diretto a Casa. Vale nel Calendario e nel Planner.
- Tragitti che seguono l'impegno: quando sposti o allunghi un impegno con un luogo (trascinandolo, dal riquadro rapido o dalla sua pagina), il tragitto che ci arriva (finito al massimo 15 minuti prima dell'inizio) e quello che parte da lì (iniziato al massimo 15 minuti dopo la fine) si spostano con lui; il messaggio lo dice e **Annulla** rimette a posto sia l'impegno sia i tragitti. Non si spostano i tragitti che si ripetono, e uno spostamento non trascina a catena gli impegni successivi.
- Completare: le attività completate hanno il titolo barrato e una spunta davanti; su Google Calendar la copia ha "✓ " davanti al titolo, che sparisce se riapri l'attività (Google non permette di barrarlo). Le attività hanno una casella nella griglia, nella fascia del tutto il giorno, nel Mese e nell'Agenda (con Annulla). Dove la cella è troppo stretta, come nel Mese sul telefono, non compare.
- Modifica rapida: toccando un evento o un'attività, lo stesso riquadro ne cambia titolo, giorno e orari, luogo, tipologia (attività) e colore (eventi). Se intanto trascini o allunghi la stessa cosa sulla griglia, il riquadro si aggiorna. Si salva con **Salva** e la freccia lo chiude senza salvare. Eventi con invitati, non modificabili o proposti dal Planner, e le attività completate o le scadenze, aprono direttamente la loro pagina.
- Cose che si ripetono: qualunque modifica, dal riquadro rapido o trascinando e allungando, chiede se vale **solo per questa**, **per questa e le successive** o **per tutte**; chiudendo la domanda non cambia nulla. Per le attività la domanda c’è anche spostando solo il giorno, quando è il giorno che si ripete: spostare il giorno pianificato di un’attività che si ripete sulla scadenza non chiede nulla. Compare un avviso con **Annulla**, tranne per Questo e i successivi di una serie di Google Calendar, che si divide in due e non si può ricomporre.
- Nuovo crea un elemento. Tipi: Evento, Blocco (riserva tempo per un'attività senza cambiarne la scadenza), Margine (tempo libero, senza titolo), Spostamento (scegli Da e A tra i tuoi luoghi: l'app calcola la durata con il 20% in più). Campi: titolo, tutto il giorno, inizio e fine, attività collegata, luogo, note, colore, ripetizione.
- Con una finestra larga l'editor di un evento mostra due colonne: a sinistra titolo, tipo, orari, sovrapposizioni e ripetizione; a destra promemoria, luogo, colore, note e progetto.
- Partecipi (per gli eventi di MyRoutines di tipo Evento; per quelli di Google vedi la sezione di Google Calendar): Presente, Non presente o Non sicuro. Un evento segnato Non presente si vede più chiaro e non occupa tempo nel Planner, nella Settimana e nelle sovrapposizioni; con Non sicuro lo occupa come gli altri.
- Ripetizione: mai, ogni giorno, settimana, mese, anno, con intervallo da 1 a 99 e data di fine facoltativa. Quando modifichi o elimini un evento che si ripete scegli: Solo questo, Questo e i successivi, Tutti. Se togli la ripetizione con Tutti a una serie già iniziata, le volte dei giorni passati restano: la serie finisce ieri e la volta che stavi modificando diventa un evento singolo.
- Sovrapposizioni: mentre scegli gli orari, l'app ti dice con cosa si sovrappone l'evento, contando anche gli eventi Google, i blocchi e le routine. In rosso gli impegni veri (eventi, eventi Google, spostamenti) quando si accavallano per più di 15 minuti; in giallo il resto, che di solito puoi spostare. Sotto trovi fino a tre orari liberi della stessa durata: il primo più tardi nella giornata, il più vicino prima e lo stesso orario il giorno dopo (o il primo libero di quel giorno). Toccane uno per spostarci l'evento. Gli orari proposti stanno nelle ore disponibili del Planner per quel giorno. Se salvi sopra un impegno, l'app chiede conferma con Salva lo stesso. Le attività rapide senza luogo non contano: puoi metterle sopra un evento, dal Planner o dal Calendario, e nella griglia si vedono sopra di esso senza stringerlo. Il Planner, da solo, non propone mai nulla sopra un impegno.
- Conferma delle sovrapposizioni: la descrizione qui sopra vale con Solo gravi, la modalità predefinita. In Impostazioni > Google Calendar, alla voce Conferma per sovrapposizioni, puoi scegliere anche Tutte (conferma pure blocchi e routine) o Nessuna (senza dialogo). La scelta vale per gli editor degli eventi MyRoutines e Google ed è condivisa con gli altri dispositivi collegati. Gli avvisi restano visibili anche con Nessuna; il trascinamento continua a mostrare Annulla.
- Blocchi per un obiettivo: li crea il Planner (vedi [Planner](#41-planner)). Nella scheda del blocco, Segna come fatto registra il tempo del blocco tra le cose fatte e lo conta per l'obiettivo; per ogni volta del blocco vale una sola volta. Se cambi il tipo del blocco il legame con l'obiettivo si perde.
- Creare trascinando: su uno spazio libero di un giorno (Giorno, 3 giorni, Settimana) trascina con il mouse, o tieni premuto e trascina con il dito, per scegliere l'orario a scatti di 15 minuti; al rilascio compare l'inserimento rapido con quell'orario. Mentre compili il modulo di un nuovo evento, sulla griglia vedi un riquadro che segue data, ora e durata.
- Cambiare la durata: con il mouse trascina il bordo inferiore di un evento (di MyRoutines, oppure di Google se puoi modificarlo) o di un'attività con orario, che diventa Con durata; sul bordo il puntatore diventa una freccia verticale. Compare un avviso con Annulla. Con il dito il bordo non si trascina, così scorrendo la griglia non allunghi nulla per sbaglio: cambia la fine dal riquadro di modifica rapida.
- Orari passati: puoi creare un evento o fissare un'attività nel Planner anche a un orario già trascorso oggi o in un giorno passato, per scrivere ciò che hai già fatto.
- Spostare: trascina con il dito (tieni premuto finché il telefono vibra; vicino al bordo alto o basso le ore scorrono) o con il mouse, che sposta appena trascini, senza tenere premuto. Con la tastiera, su Windows, Alt+frecce sposta l'evento selezionato. Compare un avviso con Annulla; se l'hai messo sopra un impegno (un evento, un evento Google o uno spostamento) l'avviso lo dice, per esempio "Spostato sopra un impegno: Esame", così puoi annullare subito.
- Le attività con scadenza e le attività pianificate compaiono nel calendario come scadenza, scadenza rigida e pianificata. Un'attività pianificata con un orario nel giorno della sua scadenza lascia la riga «tutto il giorno»: resta solo il blocco con l'ora (con il segno di scadenza rigida, se lo è). Pianificata in un giorno prima della scadenza, o senza orario, mantiene anche la scadenza nel suo giorno.
- Eventi di Google Calendar: hanno il colore del loro calendario e stanno nel livello Eventi. Compaiono anche in Oggi, nel Planner e nella Settimana, dove occupano tempo come gli altri impegni. Gli eventi segnati "libero" su Google, e quelli dei calendari che tieni fuori dal Planner, si vedono più chiari e non tolgono tempo.
- La scheda di un evento Google si apre con **Altre opzioni** del riquadro rapido, o subito se il riquadro non può modificarlo. Se il calendario è modificabile dall'app e l'evento è tuo puoi cambiare titolo, orari, tutto il giorno, luogo e note, oppure eliminarlo; se ci sono invitati l'app chiede conferma, perché Google manda loro l'aggiornamento. Di un evento che si ripete fai prima le modifiche e, come in Google Calendar, al salvataggio scegli **Solo questo**, **Questo e i successivi** oppure **Tutti** (tutte le volte, tranne quelle già modificate a parte). Con Questo e i successivi, come in Google Calendar, la serie si divide in due: quella di prima finisce prima di quel giorno e ne parte una nuova con le tue modifiche, con gli stessi invitati e promemoria; le volte già eliminate restano eliminate, mentre le modifiche fatte a singole volte successive si perdono. Sulla prima volta della serie equivale a Tutti. Le volte successive si aggiornano del tutto dopo il passaggio con Google. Se sposti la data e scegli Tutti, si spostano anche il primo giorno e le altre occorrenze dello stesso numero di giorni. Puoi scegliere ogni giorno, settimana con i giorni, mese o anno, ogni quante volte, quante occorrenze e fino a quando: una nuova ripetizione si può salvare per Tutti o per Questo e i successivi e le volte nuove arrivano dopo il passaggio con Google. Cambiare "tutto il giorno" vale solo per quella volta. Per le serie mensili puoi scegliere, per esempio, il secondo giovedì, l'ultimo venerdì o una posizione tra più giorni della settimana. Se la serie usa una combinazione che l'app non riconosce, la regola resta da cambiare in Google Calendar, e anche la data si può spostare solo per quella volta. Dalla scheda puoi scegliere **Copia in MyRoutines**, che crea un evento singolo e indipendente, oppure **Importa e mantieni aggiornata**, che collega l'evento interno alla sola occorrenza scelta e ne segue le modifiche da Google. L'evento importato è un normale evento MyRoutines e segue backup e sincronizzazione dell'app; il collegamento alla sorgente Google resta su questo dispositivo. Se modifichi localmente un evento importato mentre cambia anche su Google, l'app conserva entrambe le versioni e mostra il conflitto in Impostazioni > Google Calendar: puoi usare la versione Google oppure tenere quella dell'app, scollegandola definitivamente. Se Google elimina l'evento sorgente, l'evento interno resta e viene scollegato. Se hai più calendari modificabili, in Calendario puoi spostare l'evento in un altro: cambia subito nell'app e su Google al passaggio successivo (non per le singole volte di una serie). Se Google rifiuta lo spostamento, l'evento torna dov'era e la modifica resta da parte in Impostazioni > Google Calendar. Gli altri eventi si aprono in sola lettura, con Apri in Google Calendar. Su un impegno tuo con un orario e senza invitati, **Trasforma in attività** crea un'attività con lo stesso giorno e ora (con durata se dura almeno 15 minuti): nel Calendario compare una volta sola, come attività. Spostandola si sposta anche l'impegno su Google; se le togli l'ora o la elimini, l'impegno viene tolto da Google. Serve il passaggio con Google, e le modifiche fatte all'impegno direttamente in Google Calendar non tornano nell'attività. Se in seguito all'impegno vengono aggiunti invitati, l'app non lo modifica più.
- **Impegni** (in alto nel Calendario) elenca in ordine gli impegni Google dei prossimi 30 giorni: aprendone uno lo trasformi in attività o lo colleghi a un progetto; se non fai nulla resta un impegno.
- Eliminare un impegno Google chiede una conferma (che avvisa se ci sono invitati). **Solo dall'app** lo toglie da questo dispositivo e lo lascia su Google. Con **Elimina** finisce nel Cestino del dispositivo da cui l'hai eliminato, per 30 giorni; **Ripristina** lo riattiva su Google al passaggio successivo. Se Google non lo conserva più, viene ricreato senza invitati e senza il collegamento al progetto.
- **Calendario Google** (nell'editor di un evento, o di un'attività con giorno e ora): scegli dove va la copia. Questa scelta vale più di quella della categoria, che vale più del calendario predefinito. Gli eventi Google che puoi cambiare senza conferma (calendario modificabile, evento tuo, nessun invitato) si trascinano come gli altri nel Calendario (non nel Planner), con Annulla; di un evento che si ripete l'app chiede a quali volte vale. Quelli con invitati si spostano dalla scheda, che chiede conferma. Anche nella scheda di un evento Google vedi con cosa si sovrappone e gli orari liberi della stessa durata, come per gli eventi dell'app, e se salvi sopra un impegno l'app chiede conferma con Salva lo stesso.
- Nuovo: in cima scegli **Calendario**, Solo MyRoutines oppure uno dei tuoi calendari Google. Se il calendario principale del tuo account è «Modificabile dall’app», un nuovo evento parte da lì; scegliendo un altro calendario ciò che hai già scritto resta. Un evento creato su Google ha titolo, orari, luogo, note e colore; tipi (blocchi, spostamenti), attività collegata, ripetizione e promemoria restano per gli eventi di MyRoutines, scegliendo Solo MyRoutines. Se non vedi la scelta dei calendari Google, accendi «Modificabile dall’app» in Impostazioni.
- Nell'editor di un evento MyRoutines o di un evento Google già presente nell'app puoi scegliere il progetto a cui collegarlo. Un evento Google creato adesso si può collegare dopo che è comparso nel calendario dell'app.

### 4.8 Timer

Percorso: Tempo e abitudini > Timer. Su Android è nella barra in basso.

Quattro modalità:
- Cronometro: conta il tempo che passa.
- Countdown: conta alla rovescia da una durata scelta (con Meno 5 minuti e Più 5 minuti).
- Pomodoro: lavoro e pausa a cicli, con una pausa lunga ogni N giri.
- Intervalli: giri di lavoro e riposo da scegliere tra gli schemi pronti o da creare. Gli schemi sono due: Intervalli (lavoro e riposo sempre uguali, per esempio 40 secondi e 20 secondi per 8 giri) e Progressivo (il lavoro di ogni giro dura un po' di più del precedente, per esempio 60 secondi e poi 30 secondi in più a ogni giro). Il riposo c'è tra un giro e l'altro, non dopo l'ultimo. Di serie ci sono Intervalli 40/20, Tabata e Progressivo.

Come si usa:
1. Scegli un preset (per esempio Studio, Programmazione, Lettura, Scrittura, Lavoro, Palestra, Routine) oppure la modalità.
2. Scrivi su cosa lavori, oppure collega un'attività con Collega a un'attività.
3. Avvia. Puoi mettere in Pausa, Riprendere, Fermare o Scartare.
4. Fermando, il tempo finisce nel registro. Scartando, no.

Preset: si creano e si modificano con Nuovo preset e Modifica. Campi del Pomodoro: nome, tipo di attività, durata del lavoro, pausa breve, pausa lunga, quanti Pomodori prima della pausa lunga, Pausa automatica (parte da sola alla fine del lavoro), Ripresa automatica (il Pomodoro successivo parte da solo). Campi di un preset a Intervalli: nome, tipo di attività, Intervalli o Progressivo, lavoro (con Aumento a ogni giro nel Progressivo), riposo (anche zero), giri e, sotto, il tempo totale; i valori vanno da 5 secondi a 2 ore di lavoro, fino a 60 giri e 12 ore in tutto. Serve sempre almeno un preset Pomodoro; quelli a Intervalli si possono eliminare tutti.

Intervalli e Progressivo sono una sola sessione: l'orologio mostra il tempo che manca alla fine della fase (Lavoro: giro 3 di 8, Riposo), la barra mostra l'avanzamento dell'intero schema, e la Pausa ferma tutto. Alla fine dello schema il timer si ferma da solo e nel registro entra una voce con la durata totale; se lo fermi prima, entra il tempo fatto. Una fase già iniziata non si salta: si ferma il timer e se ne avvia un altro.

Suono. Ogni preset (e il Countdown, nella scheda di avvio) ha un Suono per gli avvisi: Standard, Delicato (solo suono), Deciso (suono da sveglia e vibrazione lunga), Solo vibrazione e Silenzioso. Su Android ogni suono è un canale di notifica, quindi in Impostazioni di sistema puoi cambiare melodia e volume di ciascuno; su Windows il segnale è un breve tono (uno, più basso o ripetuto tre volte).

Un solo timer alla volta. Se ne avvii uno mentre un altro è in corso, l'app ti propone di fermare il primo (il tempo fatto finisce nel registro).

Focus. Il pulsante Focus nasconde la navigazione e lascia sullo schermo solo la sessione, con un campo per annotare idee e cose da fare dopo. Si esce con Esci dal Focus. Durante il Pomodoro puoi indicare cosa ti ha interrotto: Persone, Telefono, Notifiche, Pausa personale, Altro. A fine sessione un riepilogo chiede Com'è andata; con Non chiedermelo più lo togli.

Timer dimenticato. Se un timer resta acceso troppo a lungo, l'app lo nota e ti chiede quando hai smesso davvero (Scegli quando ho finito oppure Va bene così).

Su più dispositivi. Il timer avviato sul telefono si vede e si comanda dal PC, e viceversa. Se due dispositivi danno comandi diversi mentre non si vedono, conta il primo Ferma: un comando arrivato dopo non riapre la sessione e il tempo finisce nel registro una volta sola. Se hai avviato due timer su due dispositivi senza connessione, quando si ritrovano resta in primo piano quello avviato per ultimo e compare l'avviso C'è un altro timer acceso: Fermalo all'ultima azione (non aggiunge tempo), Fermalo adesso oppure Scartalo. Finché non scegli, quel timer non va nel registro.

Registro. Sotto il timer c'è il Registro del giorno, con le sessioni e il totale. Puoi sfogliare i giorni, aggiungere una sessione a mano (Aggiungi sessione), modificarla o eliminarla. Una sessione ha inizio, fine, pausa, esito (Completata, Parziale, Interrotta, Abbandonata) e note. Le sessioni corrette a mano sono segnate come tali, e puoi lasciare il motivo della correzione.

Dettagli di una sessione. In Dettagli puoi aggiungere, se vuoi, quantità con unità (per esempio 20 pagine), qualità da 1 a 5, energia da 1 a 3 e Conta per: una o più attività, progetti, routine o obiettivi, ognuno con la sua percentuale (Dividi in parti uguali le calcola; devono fare 100). Senza scelte il tempo va all'attività collegata; con delle scelte conta solo per quelle, in parti, nelle suddivisioni delle statistiche e nel tempo di attività, progetti e obiettivi. I totali contano sempre la sessione una volta sola.

Avvisi. Alla fine del lavoro o della pausa arriva una notifica (Obiettivo raggiunto, Pausa finita, Tempo scaduto). Il prossimo Pomodoro parte quando vuoi tu, a meno che tu non abbia attivato Ripresa automatica. Con Intervalli e Progressivo l'avviso arriva a ogni cambio di fase (Lavoro, Riposo) e uno finale (Schema finito): solo quello finale resta nel centro notifiche.

Android: il timer in corso ha una notifica con i comandi. Windows: il timer continua anche con la finestra chiusa, se il pulsante di chiusura è impostato su Resta nel tray (vedi [sezione 8](#8-windows-tray-scorciatoie-e-mini-finestra)).

### Audio del timer

In Impostazioni > Audio del timer scegli il volume degli avvisi, rispetto a quello di sistema, e se vuoi un tuo file al posto del suono (meno di 5 MB; su Windows WAV o AIFF). Vale solo per quel dispositivo e si sentono al massimo i primi 8 secondi.

### Suono ambientale

Sempre in Impostazioni > Audio del timer puoi scegliere un sottofondo (rumore bianco, marrone o pioggia) che suona mentre il timer è in corso. Sul telefono parte quando l'app è aperta.

### 4.9 Routine

Percorso: Tempo e abitudini > Routine.

Una routine è una sequenza di passi che ripeti, per esempio la mattina, lo studio o l'allenamento.

Creare e modificare (Nuova routine):
- Nome, Tipo (Mattina, Sera, Studio, Allenamento, Preparazione, Revisione, Lavoro, Abitudine, Checklist, Altro).
- Quando: Giorni della settimana (scegli i giorni e ogni quante settimane: ogni settimana, ogni 2 settimane e così via, contate dalla data che indichi), Ogni tot giorni (per esempio ogni 3 giorni a partire da una data) oppure Solo a mano. Se una routine che si ripeteva passa a Solo a mano, i giorni in cui era in programma fino al giorno prima restano nel Calendario come storico, anche nella copia su Google Calendar, che finisce quel giorno invece di sparire. Eccezioni: «Scegli sul calendario» apre il mese; ogni giorno che tocchi diventa rosso e la routine lo salta (toccalo di nuovo per rimetterlo). I giorni di fila compaiono come un periodo, che si toglie toccandolo. Orario indicativo facoltativo.
- Varianti: Breve, Standard, Completa. Per ogni passo scegli in quali varianti compare e se è Obbligatorio, Consigliato o Facoltativo. Un passo consigliato non impedisce di completare la routine, ma l'app lo mette in evidenza. Il nome della variante compare solo se le varianti sono davvero diverse. Un passo Condizionale ha una o più condizioni in Serve quando (le stesse dei trigger): quando avvii la routine, se valgono il passo è obbligatorio, altrimenti entra già saltato con la scritta Non serve oggi, non blocca il completamento e puoi comunque spuntarlo. Variante di solito imposta quella predefinita.
- Altre varianti: con Aggiungi una variante ne crei fino a quattro con il nome che vuoi (per esempio Viaggio). La nuova variante parte con tutti i passi: togli quelli che non servono. Si scelgono quando avvii la routine o mentre è in corso; la variante di solito resta una delle tre.
- Quando conta come fatta: scegli uno o più criteri tra Passi obbligatori, Tempo (almeno i minuti che scegli, pause escluse), Quantità (un numero con la sua unità) e Risultato (scritto con parole tue); con più criteri decidi se Servono tutti o Ne basta uno. Oppure Quando la termino. Quantità e risultato li indichi quando termini; la quantità finisce anche nel Registro.
- Serie: Giorni saltati tollerati di fila (con 1, un giorno in programma mancato non interrompe la serie; due di fila sì) e Volte a settimana, se vuoi contare le settimane di fila in cui la fai almeno quel numero di volte, anche fuori programma.
- Trigger: oltre ai giorni, la routine può essere dovuta quando una condizione è vera. Aggiungi un trigger e scegli come combinare le condizioni (Tutte/AND oppure Almeno una/OR): Energia (Poca, Media, Molta), Orario (dalle ore che scegli in poi) Completamento di un'altra routine, Luogo (dove sei oggi, come scelto in "Come stai e dove sei" del Planner) oppure Evento in calendario in un giorno scelto. Un evento conta in ogni giorno in cui c'è: anche le volte di un evento che si ripete, gli eventi di più giorni e quelli di Google Calendar; i blocchi messi dal Planner non contano. Nel Planner la routine compare quando la condizione è vera; nel Calendario e nei promemori contano l'orario e il completamento (l'energia la valuta il Planner). Il modello della routine non cambia.
- Passi e fasi: le fasi raggruppano i passi che le seguono. Si riordinano con Sposta su e Sposta giù.
- Se cambi i giorni di una routine salvata, scegli da quale giorno partono i nuovi: i giorni prima restano come erano, nello storico e nella serie.
- Le modifiche valgono per le prossime esecuzioni, non per quelle già fatte. Se una routine è in corso quando cambi il modello, l'esecuzione te lo dice e ti chiede se aggiornare i passi ancora da fare o tenerla com'è.
- Duplica crea una copia indipendente, con gli stessi passi e le stesse impostazioni ma senza storico né promemoria. Visualizza storico e Duplica stanno nel menu con i tre puntini.
- Copie collegate: in fondo all'editor di una routine salvata, Crea una copia collegata ne fa una che segue i suoi passi, con nome, orario, programmazione e regole proprie. Nella copia scegli Chiedi prima (quando i passi di origine cambiano compare La routine di origine è cambiata, con Aggiorna i passi o Tieni com'è) oppure Aggiorna da sola; le scelte valgono quando salvi. I passi aggiunti nella copia restano, quelli tolti non ritornano, quelli ereditati e modificati tornano come nella routine di origine. Scollega la rende indipendente; se elimini la routine di origine la copia resta com'è. Lo storico non cambia.

Eseguire:
- Avvia (con la scelta della variante), oppure Riprendi se è già in corso: si apre una pagina dedicata all'esecuzione, e indietro torna all'elenco. In Oggi trovi le routine del giorno.
- Toccando una routine vedi la sua panoramica (su schermo largo accanto all'elenco), con le cifre; **Modifica** apre il modulo.
- Una routine avviata senza nessun passo segnato (fatto o saltato) non conta come avviata: non compare tra quelle in corso né nello storico.
- Modalità Guidata (un passo alla volta) o Lista (tutti i passi insieme).
- Per ogni passo: Fatto o Salta (si può saltare qualunque passo). Se sfori la stima l'app ti dice di prenderti il tempo che serve.
- Durante l'esecuzione non si aggiungono, spostano o tolgono passi: la routine si cambia dal suo editor. Sotto il nome puoi cambiare variante anche a metà: i passi già fatti o saltati restano, gli altri seguono la nuova variante.
- Routine rapida (un solo passo): nell'elenco ha una casella; spuntala per segnarla fatta, toglila per annullare le esecuzioni completate di oggi.
- Pausa e Riprendi fermano il tempo.
- Termina: l'app ti dice se la routine conta come completata o fatta in parte secondo la regola scelta, cosa manca (passi obbligatori, tempo) e quali passi non facoltativi restano non fatti. Interrompi chiude l'esecuzione e il tempo già speso va nel registro come interrotto, senza contare per la serie.
- Salta oggi toglie la routine dal programma della giornata.

Statistiche in scheda: Serie (giorni in programma consecutivi, con la tolleranza scelta), record, quante volte negli ultimi 7 giorni oppure, con un obiettivo settimanale, le volte di questa settimana e le settimane di fila. Dopo almeno tre esecuzioni completate compare anche quanto dura di solito.

Storico (menu con i tre puntini > **Visualizza storico**): una finestra che scorre con le esecuzioni, dalla più recente, con data, ora ed esito. Toccane una per vedere i passi. Eliminare una routine non cancella lo storico. Puoi correggerlo: Aggiungi un giorno fatto registra un giorno dimenticato; aprendo un'esecuzione cambi l'esito, spunti o togli i passi oppure la elimini (sparisce anche dal Registro).

### 4.10 Statistiche

Percorso: Tempo e abitudini > Statistiche.

Sono calcolate su quello che hai registrato: timer, attività, routine, revisioni. Se manca il dato, la sezione lo dice.

- Periodo: Giorno, Settimana, Mese, Trimestre, Anno, Personalizzato. Le frecce e Oggi spostano il periodo. In alto il confronto con il periodo prima (per esempio "3 h in più").
- Riquadri: Tempo registrato, Focus, Media al giorno (con la mediana), Attività completate, Interruzioni, Giorni attivi.
- Cosa emerge: suggerimenti con una natura dichiarata (Dato, Ipotesi, Suggerimento) e un livello di affidabilità. Il pulsante Perché mostra come è stato calcolato. Puoi nasconderne uno per il periodo o non mostrare più quel tipo, e riattivarli dopo. Si possono nascondere tutti.
- Andamento: tempo registrato nel periodo.
- Dove va il tempo: per categoria e progetto, con approfondimento toccando una voce.
- Quando lavori: mappa per giorno della settimana e ora.
- Focus e interruzioni: sessioni, durata tipica, la più lunga, interruzioni all'ora, cause, come sono finite.
- Piano e realtà: tempo pianificato contro registrato, attività pianificate fatte, rimaste indietro, finite dopo la scadenza, precisione delle stime e dove hai sforato di più.
- Routine, Obiettivi, Revisioni della giornata: riepiloghi del periodo.

Personalizza, in alto a destra, sceglie quali sezioni vedere sotto i riquadri e in che ordine: frecce per spostarle, interruttore per mostrarle o nasconderle. Completa mostra tutto; Essenziale lascia Cosa emerge, Dove va il tempo, Piano e realtà e Obiettivi. La scelta arriva anche sugli altri dispositivi collegati. I riquadri restano sempre in cima, e una sezione senza dati nel periodo non compare comunque.

### 4.11 Checklist

Percorso: Lavoro > Checklist. Su Android si apre da Menu.

Le checklist di questa sezione stanno per conto loro: non sono attività, non hanno date e non entrano nel Planner. Sono diverse dalla checklist che trovi nell'editor di un'attività.

- L'elenco mostra ogni checklist con il contesto e l'avanzamento ("2/4"). Per crearne una tocca Nuova checklist: nel modulo scegli nome, Contesto (Studio, Lavoro, Viaggi, Casa, Generale), Note e Ripristina spunte, poi aggiungi le prime voci e tocca Salva checklist.
- Toccando una checklist si aprono le sue voci. Scrivi in Aggiungi voce e conferma; la casella segna la voce come fatta o la riapre. Modifica apre il modulo per cambiare nome, contesto, note e ripristino.
- Esegui apre una pagina dedicata con tutte le voci da spuntare, l'avanzamento e Svuota le spunte; lì le voci non si cambiano.
- Ripristina spunte: Solo manuale (le spunte restano finché non le togli), Ogni giorno o Ogni settimana (dal lunedì): aprendo l'app in un nuovo giorno o settimana le voci tornano da fare.
- Il resto vale anche per la checklist di un'attività (sezione "Voci, livelli e sezioni" qui sotto).
- Eliminare una voce o l'intera checklist da questa sezione chiede conferma.
- Le checklist passano sugli altri dispositivi con la sincronizzazione.

#### Voci, livelli e sezioni

- Riordino: trascina la voce dalle tre righe a sinistra; prende il posto e il livello della voce su cui la lasci, con i suoi sotto-passaggi.
- Menu della voce (tre puntini): aggiungi un sotto-passaggio, rinomina, rientra o porta su di un livello, sposta su o giù, sposta in una sezione, rimuovi. Rimuovendo una voce i suoi sotto-passaggi salgono di un livello.
- Spuntando una voce si spuntano anche i suoi sotto-passaggi; spuntarli tutti non spunta la voce sopra, e togliere la spunta sopra non tocca quelle sotto.
- Sezioni: Nuova sezione, dai un nome e aggiungi la prima voce (una sezione senza voci non resta). Accanto al titolo ci sono Aggiungi voce e Rinomina sezione.
- Svuota le spunte, dopo conferma, rimette tutte le voci da fare.

### 4.12 Luoghi e spostamenti

Percorso: Strumenti > Luoghi. Su Android si apre da Menu.

Un luogo è un posto tuo, con un nome e un indirizzo, per esempio la sede di un corso. È una cosa diversa da Dove si fa e da Dove sei, che usano un elenco fisso di posti e contano nel Planner.

- Un luogo ha sempre un indirizzo. Aggiungendone uno dal menu Luogo di un'attività o di un evento, l'app cerca subito il nome: se trova un solo risultato lo usa, se ne trova diversi scegli, se non trova nulla te lo dice e scrivi l'indirizzo a mano. Un luogo nuovo trovato con la ricerca prende il nome che Google Maps dà all'attività (per esempio «Palestra Fitness Jesi»): resta una casella che puoi cambiare prima di salvare; un semplice indirizzo non ha un nome e non cambia quello che hai scritto. In Luoghi compili nome e indirizzo (Via o piazza, Civico, CAP, Comune, Prov., Paese) e tocchi Aggiungi luogo. I luoghi salvati in passato senza indirizzo hanno un avviso e il pulsante per cercarlo.
- Elenco: i luoghi sono divisi per Paese, Provincia e Comune, in ordine alfabetico; quelli di cui l'indirizzo non dice un livello stanno in fondo sotto «Non indicato». La casella **Cerca un luogo** in cima all'elenco filtra per nome o indirizzo.
- La matita accanto a un luogo lo carica nel modulo: cambialo e tocca Salva.
- Il cestino lo elimina, dopo una conferma: le attività che lo usano restano senza quel luogo e gli spostamenti che lo toccano vengono eliminati.
- Luoghi da Google Calendar: dopo la sincronizzazione, il luogo scritto sugli eventi ancora da venire diventa un luogo dell'app. Se hai già un luogo con quell'indirizzo usa quello, altrimenti lo crea. In Calendario, Oggi e Planner l'evento mostra il nome del luogo, mentre su Google e nella pagina dell'evento il testo resta com'era. Quando la ricerca non trova un indirizzo sicuro, il testo compare in cima a Luoghi, in **Da Google Calendar, senza indirizzo**: **Aggiungi** per cercare o scrivere l'indirizzo (anche qui il nome proposto è quello di Google Maps, che puoi cambiare), **Unisci a un luogo** per dire che è un luogo già salvato (scegli dall'elenco, con ricerca): da quel momento il testo dell'evento vale per quel luogo, **Ignora** se non è un luogo. Valgono solo i calendari con dettagli completi; l'app cerca al massimo 40 testi nuovi al giorno.
- Spostamenti: scegli Da, A e la durata in minuti, poi Aggiungi spostamento. Servono almeno due luoghi diversi. Il cestino elimina uno spostamento. I tempi si calcolano da soli dagli indirizzi (serve la chiave, vedi sotto) solo quando servono: due luoghi uno dopo l'altro nella giornata, o la partenza e il luogo di un evento. Una volta calcolati restano salvati. Se cambi un indirizzo, i tempi in auto di quel luogo spariscono dall'elenco e si ricalcolano la volta che servono; quelli in bici e a piedi si rifanno subito. Gli spostamenti già nel calendario non cambiano.
- Nel Planner, Sveglia e spostamenti: scegli a che ora ti svegli e dove parti (di solito Casa). Per ogni impegno con un luogo salvato elenca il tragitto da inserire, con il 20% in più e almeno 5 minuti; si inserisce nel calendario se lo confermi, oppure da solo quando confermi l'attività a cui porta (vedi sotto), e da quel momento il Planner non mette altro in quel tempo. Gli spostamenti vanno anche su Google con i blocchi. Per ogni tragitto puoi scegliere Auto, Bici o A piedi e il tempo si ricalcola. Sotto, Vicino a… elenca le attività con un luogo che si trovano entro 20 minuti in auto dal luogo di un impegno e più vicine che tornando a Casa, le più vicine per prime: sono solo suggerimenti. Considerano soltanto le attività ancora da pianificare quel giorno; usano i tempi già salvati e chiedono a Maps solo quelli che mancano (fino a 12 per volta), poi li ricordano.
- Confermando nel Planner un'attività che si fa in un altro luogo (anche con Conferma piano da ora, scegliendo tu l'ora o accettando uno spostamento consigliato), il suo tragitto entra da solo nel calendario. Non entra se cadrebbe su un altro impegno, sul riposo o su un orario senza proposte: in quel caso resta proposto. Se il tragitto non ti serve, eliminalo: non viene riproposto. Se dal Planner togli l'orario all'attività o la sposti, anche quel tragitto viene tolto o rifatto. Quali tragitti sono stati inseriti così lo sa solo il dispositivo su cui hai confermato.
- In Luoghi, nel modulo dei tragitti scegli il mezzo: Auto, Bici e A piedi si calcolano dagli indirizzi; Treno, Aereo e Nave li scrivi tu con la durata e non si ricalcolano se cambia un indirizzo. Il tragitto salvato per una coppia di luoghi è uno solo e il Planner usa quello.

Nell'editor di un'attività scegli il Luogo dal menu (il luogo successivo non si imposta più: lo ricava il Planner dalla giornata); Nessuno toglie la scelta senza eliminare il luogo. La scelta resta nelle volte successive di un'attività che si ripete e nei modelli. I luoghi e gli spostamenti passano sugli altri dispositivi con la sincronizzazione, e il Planner li usa come descritto sopra.

---

### Tempo di tragitto

In Luoghi, quando aggiungi uno spostamento fra due luoghi che hanno un indirizzo, puoi far calcolare i minuti (Auto, Bici o A piedi) con Calcola il tempo. Con la chiave di Google Maps (setup-account.md §4) calcola Google; openrouteservice resta la riserva, con la sua chiave gratuita:

1. apri account.heigit.org e registrati con la tua email, poi conferma dal messaggio che ricevi (guarda anche lo spam);
2. entra e copia la chiave API dalla tua pagina;
3. in MyRoutines apri Luoghi, incolla la chiave in Chiave openrouteservice e tocca Salva la chiave.

La chiave incollata resta su quel dispositivo. In alternativa si mette una volta sola in `local.properties` come `MYROUTINES_OPENROUTESERVICE_KEY` (setup-account.md): le app compilate da lì la hanno già. Al calcolo vengono inviati solo i due indirizzi.

Con una delle due chiavi, in cima al modulo del luogo c'è Cerca un indirizzo o un'attività: scrivi, tocca Cerca e scegli un risultato per compilare le caselle (se il risultato è un'attività il nome diventa quello di Google Maps, che puoi cambiare). Sotto i risultati è indicato chi ha risposto, Google Maps oppure OpenStreetMap.

## 5. Strumenti

### 5.1 Notifiche

Percorso: Strumenti > Notifiche.

È il centro dei promemoria e degli avvisi del timer.

- Filtri: Tutte, Da leggere, Rinviate.
- In arrivo elenca i promemoria programmati.
- Per ogni notifica: Completa (se riguarda un'attività), Rinvia (tra un tempo scelto o a domani), Apri, Segna come letta. In alto Segna tutte come lette ed Elimina le lette.
- Toccare una notifica, dal sistema o dal centro, apre l'attività, l'evento, la routine o il timer a cui si riferisce.
- Android: dalla notifica del sistema si può anche Completare o Rinviare senza aprire l'app.
- Le notifiche seguono l'elemento: se completi l'attività, la elimini, ne cambi la data o togli il promemoria, o se l'evento finisce o viene eliminato, la notifica sparisce da sola dal telefono e dal centro. Un promemoria che arriverebbe dopo la fine dell'evento non suona.
- Android: il permesso per le notifiche viene chiesto al primo avvio. Se lo rifiuti, in Impostazioni > Promemoria e notifiche > Sistema compare un avviso con **Consenti le notifiche**, che apre le impostazioni del telefono.
- Windows: le notifiche arrivano come avvisi di Windows dal tray.

Impostare un promemoria. Si fa dai dettagli di un'attività, di un evento o di una routine con Aggiungi promemoria: quanto prima (minuti, ore, giorni), a che ora, e se è Importante (suona anche nelle ore di silenzio). Per un'attività serve una scadenza o un giorno pianificato, per una routine almeno un giorno, altrimenti il promemoria non suona.

Promemoria automatici (Impostazioni > Promemoria e notifiche). Per ogni categoria di attività (e per «Senza categoria») e per ogni calendario (gli eventi di MyRoutines e ciascun calendario Google mostrato) scegli uno o più anticipi: All'inizio, 5, 10, 30, 60 minuti o 1 giorno prima. Valgono per tutti gli elementi di quella categoria o calendario senza impostarli uno per uno, anche per gli eventi di Google Calendar; per le attività contano la scadenza e il giorno programmato (con l'ora se c'è). Un promemoria messo a mano su un elemento sostituisce quelli automatici per quell'elemento. Se un'attività scade ed è in programma lo stesso giorno, o ha lo stesso nome di un impegno di quel giorno, arriva una sola notifica. Come per gli altri, valgono solo su questo dispositivo e seguono l'elemento: se lo sposti, lo completi o lo elimini, o spegni la regola, la notifica sparisce.

Ripetizione. Nella finestra del promemoria, Ripeti se non rispondo lo fa suonare di nuovo ogni 5, 15, 30 o 60 minuti, fino a 1, 3 o 5 volte in più. Si ferma se leggi, completi, rinvii o elimini la notifica, o se l'elemento non c'è più; la risposta vale per il dispositivo su cui la dai. Con L'ultima suona anche nelle ore di silenzio l'ultima ripetizione è importante.

Automazioni (Impostazioni > Promemoria e notifiche). Una regola ha un innesco (a un orario nei giorni scelti, quando completi un'attività, quando completi una routine, quando finisce un timer), condizioni facoltative (energia, dopo un'ora; tutte vere o almeno una) e una o più azioni: Avvisami, Crea un'attività per oggi, Metti un'attività nel piano di oggi, Avvia una routine. Le azioni non completano né eliminano niente. Una regola scatta una volta per evento, guarda gli eventi delle ultime 24 ore da quando l'hai salvata e al massimo 20 volte al giorno. Se cambia dei dati, con Chiedi prima di eseguire (acceso all'inizio) arriva un avviso e la regola aspetta Esegui o Ignora nella lista; gira solo sul dispositivo dove la salvi. Le regole di sole notifiche girano su tutti i dispositivi. Sotto la lista vedi le ultime esecuzioni. Su Android a processo fermo una regola parte al controllo successivo.

Le impostazioni dei promemoria sono in Impostazioni > Promemoria e notifiche (vedi sotto).

Il numero di notifiche non lette si vede accanto a Notifiche (sul telefono anche sulla voce Menu).

Solo Android: in Impostazioni > Promemoria e notifiche, il riquadro Sistema dice se la batteria limita l'app e apre le impostazioni per toglierlo. Da lì puoi anche attivare Non disturbare mentre il timer è in corso (serve consentire l'accesso); durante le pause si spegne. Sotto ci sono Suono dei promemoria e Suono del timer: aprono le impostazioni di sistema del canale, dove scegli uno dei suoni del telefono (Android non lascia cambiarlo dall'app). Il promemoria di fine timer si toglie da solo dopo un minuto.

Sul Timer, se la sessione in corso è stata avviata da un altro dispositivo compare "Avviato su un altro dispositivo".
Di un timer in corso suona un solo dispositivo: di solito quello che lo ha avviato. Aprendo il Timer su un altro dispositivo, il timer passa lì; il pulsante "Passa a questo dispositivo" lo riporta dove sei. Se il dispositivo che suona è chiuso o non raggiungibile, l'altro suona con 30 secondi di ritardo. Le modifiche arrivano agli altri dispositivi circa un secondo dopo averle fatte (se le regole del segnale immediato sono pubblicate).

Le automazioni possono partire anche quando inizia un evento del calendario (con una parola del titolo, se vuoi filtrare) e quando nel Planner segni un luogo per oggi: in questo caso non si usa il GPS.

### 5.2 Impostazioni

Percorso: Strumenti > Impostazioni.

Le impostazioni sono raccolte in categorie: all'ingresso vedi un elenco di schede (Account e sincronizzazione, Google Calendar, Google Tasks, Aspetto, Home, Attività in ritardo, Planner, Promemoria e notifiche, Windows, Categorie e tag, Modelli e campi, Backup e esportazione, Cestino, Diagnostica, Info). Tocca una categoria per aprire le sue opzioni; in alto "Tutte le impostazioni" ti riporta all'elenco. In cima il campo Cerca nelle impostazioni trova qualunque voce per nome o parola chiave; in fondo all'elenco l'interruttore Mostra le impostazioni avanzate accende le opzioni in più. Ogni categoria ha un pulsante per Ripristinare i valori predefiniti. Accanto al titolo di una categoria è indicato se vale solo per questo dispositivo o se è uguale su tutti i dispositivi.

Le categorie, nell'ordine in cui compaiono:

1. Account e sincronizzazione
   - Senza accesso: Accedi con Google. Su Android si apre la scelta dell'account; su Windows si apre il browser, scegli l'account e torna all'app quando la pagina dice Fatto.
   - Con accesso: l'account, l'ultima sincronizzazione, quante modifiche aspettano di partire e gli eventuali problemi (niente rete, quota gratuita finita, sessione scaduta).
   - Sincronizza ora: non serve di solito, l'app sincronizza da sola.
   - Esci: ferma la sincronizzazione su questo dispositivo e prova a toglierlo dall'elenco dei dispositivi collegati. I dati restano. Se non c'è rete, il logout si completa ma la voce può restare: la togli con Revoca accesso da un altro dispositivo.
   - Versioni messe da parte: compare solo se lo stesso elemento è cambiato su due dispositivi. Ripristina riporta la versione scartata, Ignora la toglie dall'elenco.
   - Dispositivi collegati: Mostra i dispositivi elenca le installazioni con l'ultima sincronizzazione. Revoca accesso, su un altro dispositivo, lo toglie dall'elenco e gli impedisce di leggere e scrivere nel cloud: alla prossima sincronizzazione chiude l'accesso e chiede di accedere di nuovo con Google, e i suoi dati locali non si cancellano. Un nuovo accesso Google lo riabilita. Il blocco funziona solo se le regole di Firestore del progetto sono aggiornate (vedi la guida all'account); un dispositivo che usa una versione dell'app precedente a questa viene solo tolto dall'elenco, e l'app lo dice. Se due dispositivi hanno lo stesso nome, compare anche una parte del loro ID.
2. Google Calendar (solo questo dispositivo, tranne dove indicato)
   - Conferma per sovrapposizioni (uguale su tutti i dispositivi): Solo gravi, Tutte o Nessuna (vedi [Calendario](#47-calendario)).
   - Collega Google Calendar: su Android si apre la richiesta di permesso di Google; su Windows si apre il browser, scegli l'account, accetta e torna all'app quando la pagina dice Fatto. Non serve l'accesso di Account e sincronizzazione.
   - Collegato: l'account, l'ultimo aggiornamento, le modifiche da mandare a Google e gli eventuali problemi. Se l'accesso scade o lo togli da Google compare di nuovo Collega Google Calendar.
   - Aggiorna ora: non serve di solito, l'app controlla da sola.
   - Calendari: per ognuno Mostra (lo scarica e lo fa vedere), Nel Planner (i suoi impegni occupano tempo), Modificabile dall'app (solo per i calendari dove puoi scrivere) e cosa far vedere: Tutti i dettagli, Solo il titolo, Solo "Occupato". All'inizio sono accesi i calendari che vedi già su Google e nessuno è modificabile: per creare o cambiare eventi Google dall'app accendi Modificabile dall'app sul calendario che ti serve.
   - Calendario generale (uguale su tutti i dispositivi): destinazione per gli eventi di MyRoutines, i blocchi e le routine. Le attività programmate hanno una scelta dedicata e, se la lasci vuota, usano il calendario generale. Per la destinazione prevalgono la scelta del singolo elemento, poi la categoria, poi il calendario dedicato o generale. Regole per categorie e progetti permette di includere o escludere gli eventi collegati. Togli le copie da Google spegne la copia e rimuove gli eventi copiati.
   - Dispositivi per la copia: l'app sceglie automaticamente un dispositivo che può scrivere in tutti i calendari selezionati. Ne copia uno alla volta; gli altri subentrano se quello attivo non si fa sentire entro il tempo scelto (6, 12, 24 o 48 ore). La schermata mostra quale dispositivo copia, quali sono pronti come riserva e quali non hanno accesso o sono offline.
   - Modifiche messe da parte: compare se una tua modifica non è arrivata su Google perché nel frattempo l'evento è cambiato o è stato eliminato lì, o perché Google l'ha rifiutata. Riapplica la mia la manda di nuovo, Lascia stare tiene la versione di Google.
   - Scollega: toglie l'accesso e cancella gli eventi Google da questo dispositivo. Su Google non cambia niente. Se ci sono modifiche non ancora inviate l'app lo dice prima.
3. Aspetto (uguale su tutti i dispositivi)
   - Dimensione del testo: Normale, Grande o Molto grande. Si aggiunge alla dimensione del carattere scelta nel sistema.
   - Tema: Sistema, Chiaro, Scuro, Programmato. Con Programmato il tema è chiaro tra due orari (predefiniti dalle 7 alle 20) e scuro nel resto del giorno; scegli gli orari con "Chiaro dalle" e "Chiaro fino alle". Il tema cambia da solo quando arriva l'orario, anche con l'app aperta. Per chi usa Sistema non cambia nulla.
   - Nero pieno (AMOLED): solo lo sfondo diventa nero, le schede restano grigie.
   - Densità: Compatta, Standard, Comoda. Cambia lo spazio tra righe, pulsanti e schede in tutte le pagine.
   - Colore principale: il colore di pulsanti, voce attiva del menu e grafici. Menta (predefinito), Blu, Verde, Rosso, Marrone, Ambra, Petrolio, Ardesia, uguali su Windows e Android. I colori con un significato (ritardo, avviso, errore) non cambiano. Ripristina lo riporta al predefinito.
   - Riduci movimento: le liste non scorrono più per mettersi a posto, le righe saltano direttamente al loro posto.
4. Home (uguale su tutti i dispositivi)
   - Pagina iniziale: Oggi o Planner.
   - Sezioni di Oggi: cosa vedere e in che ordine (vedi [Oggi](#31-oggi)).
5. Attività in ritardo (uguale su tutti i dispositivi)
   - Attività in ritardo: Solo segnate (restano nella sezione In ritardo), Proponi di spostarle (in Oggi un riquadro per spostarle a oggi o a domani), oppure Spostale da sole (ogni mattina le scadenze flessibili passano a oggi; quelle rigide te le propone e basta). Le scadenze di partenza restano nella storia dell'attività.
   - Quando completi un'attività con sottoattività aperte: Chiedi (predefinito, mostra un dialogo), Completa anche le sottoattività, oppure Lascia aperte le sottoattività. Vale su tutti i dispositivi.
6. Planner (uguale su tutti i dispositivi, tranne la notifica È ora di partire): Proponi il piano ogni mattina (vedi [Planner](#41-planner)), lo stile del punteggio e i pesi dei fattori (vedi [Stile del punteggio](#stile-del-punteggio)).
7. Promemoria e notifiche
   - Promemoria attivi (vale per questo dispositivo).
   - Ora dei promemoria senza orario (per scadenze ed eventi di tutto il giorno).
   - Durata del rinvio.
   - Promemoria per i nuovi eventi.
   - Attività in ritardo: scegli una notifica al giorno, all'ora che preferisci, e il formato: un riepilogo con il numero e i primi titoli oppure una notifica per ogni attività. Il formato singolo apre direttamente l'attività e su Android permette di completarla dalla notifica. Spento all'inizio; se non ci sono attività in ritardo non arriva niente.
   - Ore di silenzio: fasce con ora di inizio e fine, giorni della settimana, anche oltre la mezzanotte. In queste fasce i promemoria arrivano senza suono, tranne quelli segnati Importante.
8. Windows (compare solo su Windows)
   - Scorciatoie globali: Annota al volo, Timer, Focus, Oggi, Planner, Cerca e comandi. Servono Ctrl, Alt o Win più una lettera, un numero, F1-F12 o Spazio. Se un altro programma usa già la combinazione l'app lo dice. Scorciatoie predefinite le ripristina.
   - Avvio con Windows: Non avviare, Solo nel tray, Finestra aperta.
   - Pulsante di chiusura: Resta nel tray oppure Chiudi l'app.
   - Mini finestra: annota e timer si aprono in una finestrella sopra le altre.
9. Categorie e tag: crea, modifica ed elimina categorie (una per attività o progetto, con un colore che resta lo stesso anche nei grafici) e tag (quanti ne vuoi per attività e progetto). Eliminando, le attività restano senza quell'etichetta. Per eliminare tocca due volte.
10. Modelli e campi: i campi personalizzati delle attività e dei progetti (Aggiungi campo, tocca un campo per cambiarlo o eliminarlo, frecce per l'ordine) e i modelli salvati, con quello che contengono (tocca per cambiare nome e descrizione, cestino per eliminare: le attività e i progetti già creati restano).
11. Backup e esportazione (vedi [sezione 10](#10-dati-backup-e-privacy)).
12. Cestino (vedi [sezione 10](#cestino)).
13. Diagnostica: Esporta diagnostica salva un file di testo con il registro dell'app (vedi [sezione 10](#10-dati-backup-e-privacy)).
14. Info: la versione dell'app.

---

Suggerimenti: in cima alle Impostazioni l'app può proporre il Planner assistito (se usi spesso il suo piano) o di nascondere Obiettivi, Routine o Progetti se dopo due settimane non li hai mai usati. Niente cambia senza il tuo sì e un no viene ricordato.

Sotto-attività per categoria: nella pagina delle Impostazioni sul completamento del padre puoi dare a una categoria una scelta sua; la scelta del progetto vince.

## 6. Annotare, cercare, comandi

Annota al volo
- Android: il pulsante più (Annota) in basso a destra, sempre visibile.
- Windows: il pulsante Annota nella barra laterale, Ctrl+N dentro l'app, la scorciatoia globale (di serie Ctrl+Alt+Spazio) da qualunque programma.
- Si scrive il testo e si salva con Salva. Finisce nell'Inbox, da smistare quando hai tempo.

Cerca e comandi
- Android: il pulsante con la lente in basso a destra.
- Windows: Cerca nella barra laterale o Ctrl+K.
- Scrivi almeno due lettere per cercare in Attività (anche nei passi delle checklist), Progetti, Routine, Eventi, Obiettivi, Registro, Inbox e Appunti. Il filtro Anche archivio include quello che hai archiviato.
- Scrivendo il nome di una sezione o di un comando (per esempio Annota al volo) lo esegui direttamente: la palette serve anche a spostarsi.
- Windows: frecce per scegliere, Invio per aprire, Esc per chiudere.

---

## 7. Android: widget, riquadri e condivisione

Funzioni solo Android: widget e riquadri si aggiungono dal sistema.

Widget (tieni premuta la schermata Home, Widget, MyRoutines):
- Oggi: le attività di oggi, spuntabili con un tocco. Il numero di righe segue l'altezza del widget.
- Timer: tempo che scorre, Pausa, Riprendi, Ferma, e se non c'è nulla in corso Avvia Focus e Cronometro.
- Annota: un tocco per aprire la finestra di annotazione.
- Routine di oggi: le routine di oggi ancora da fare, con l'ora preferita o In corso; un tocco apre le Routine.
- In arrivo: i prossimi impegni del calendario nei sette giorni successivi; un tocco apre il Calendario.
I widget si aggiornano da soli ogni 30 minuti e seguono i dati finché l'app è in vita.

Opzioni dei widget (tieni premuto il widget e scegli di configurarlo; ogni copia ha le sue, solo su quel telefono):
- Oggi: Tutto, Solo in ritardo, Senza quelle in ritardo.
- In arrivo: Solo oggi, 3 giorni, 7 giorni.
- Routine di oggi: Solo da fare o Anche quelle fatte.
- Timer: quale preset avvia il pulsante Avvia Focus (di serie l'ultimo usato).

Riquadri delle Impostazioni rapide (scorri dall'alto, modifica i riquadri e aggiungili):
- Timer: avvia, mette in pausa o riprende il timer.
- Focus: ferma il Pomodoro o lo schema a intervalli in corso, altrimenti avvia il preset scelto per il riquadro (tenendolo premuto), di serie l'ultimo usato. Se c'è un altro timer lo segnala.
- Annota: apre la finestra di annotazione.
- Sincronizza: avvia un passaggio di sync e mostra l'esito nel sottotitolo (In corso, Tutto aggiornato, Offline, Errore). Senza account collegato il riquadro è disattivato e mostra "Non collegato".
- Attività: apre la sezione Attività.

Scorciatoie dall'icona dell'app (tocco prolungato):
- Annota e Cronometro, sempre presenti.
- Un Focus per ogni preset, con l'ultimo usato per primo.

Scorciatoie tue sulla schermata Home: Impostazioni > Scorciatoie > Nuova scorciatoia (oppure dall'elenco di widget e scorciatoie del telefono). Scegli cosa fa (avviare un preset, un countdown da 5 a 60 minuti, il cronometro, annotare, aprire Attività, Routine o Calendario), dalle un nome e premi Aggiungi. Per toglierla la elimini dalla Home.

Condividere verso l'Inbox: da un'altra app, Condividi e scegli Annota in MyRoutines. Il testo o il link finisce nell'Inbox, con l'oggetto prima del link. Anche un file di testo (per esempio .txt o .csv) si può condividere: nell'Inbox entrano il nome e il testo, fino a 2000 caratteri. Foto, PDF e gli altri file (fino a 25 MB) vengono caricati sul tuo Google Drive, nella cartella MyRoutines Inbox: nell'Inbox compare subito il nome del file e, a caricamento finito, il collegamento (per aprirlo, Tieni come e poi Link). Serve Drive collegato da Impostazioni > Backup; senza rete il file aspetta sul telefono e parte da solo. Le didascalie mandate insieme al file diventano una voce a parte.

## 8. Windows: tray, scorciatoie e mini finestra

Funzioni solo Windows. Le opzioni si impostano in Impostazioni > Windows.

- Tray: l'icona nell'area di notifica. Il menu ha Apri MyRoutines, Annota al volo, Avvia cronometro (a timer attivo: pausa, ripresa, pausa Pomodoro e Ferma), Focus, Oggi, Planner, Mini finestra: Oggi, Mini finestra: completa ed Esci. In Impostazioni > Windows > Voci del menu nella tray (tra le opzioni avanzate) scegli quali tenere; Apri ed Esci ci sono sempre. Con l'icona nel tray, il timer e le scorciatoie restano attivi anche con la finestra chiusa.
- Chiusura: Impostazioni > Windows > Pulsante di chiusura. Con Resta nel tray la X nasconde l'app e una notifica ricorda che resta nel tray; per chiuderla davvero usa Esci dal menu del tray.
- Avvio con Windows: Impostazioni > Windows > Avvio con Windows.
- Una sola istanza: se l'app è già aperta, un secondo avvio non apre una copia ma riporta in primo piano la finestra esistente, anche se era minimizzata o nascosta nel tray.
- Mini finestra: una finestrella sempre sopra le altre per annotare, usare il timer o spuntare le attività di oggi (dal menu nella tray), senza portare in primo piano l'app. Mini finestra: completa mette insieme annotazione, timer e attività di oggi, e dopo un'annotazione resta aperta. Se avevi già scelto le voci della tray, la nuova voce va accesa in Impostazioni > Windows > Voci del menu nella tray.
- Sincronizzazione rapida: nella barra laterale c'è il pulsante Sincronizza. Parte subito una sincronizzazione e il pulsante dice com'è finita (tutto sincronizzato, senza rete, quota del giorno esaurita, sessione scaduta, cloud non raggiungibile, errore). Per i dettagli resta Impostazioni > Account e sincronizzazione.
- Cambiare una scorciatoia globale: in Impostazioni > Windows > Scorciatoie globali tocca la combinazione dell'azione; si apre una finestra «Nuova scorciatoia» e, finché è aperta, le scorciatoie globali sono sospese, così anche premendo la combinazione di prima (o Ctrl+N, Ctrl+K...) la finestra la riceve invece di eseguirla. Premi la nuova combinazione (serve Ctrl, Alt o Win più una lettera, un numero, F1-F12 o Spazio); Esc o Annulla chiudono senza cambiare.
- Scorciatoie globali di serie (si cambiano in Impostazioni > Windows > Scorciatoie globali):

| Combinazione | Azione |
|---|---|
| Ctrl+Alt+Spazio | Annota al volo |
| Ctrl+Alt+T | Timer |
| Ctrl+Alt+F | Focus |
| Ctrl+Alt+D | Oggi |
| Ctrl+Alt+P | Planner |
| Ctrl+Alt+K | Cerca e comandi |

Nota: la parte Windows non è ancora stata provata su un computer Windows reale (vedi le prove pendenti in `docs/QA-manuale.md`). Se qualcosa non funziona come descritto, segnalalo.

## 9. Scorciatoie da tastiera

Solo Windows. L'elenco completo si apre con Ctrl+/.

| Combinazione | Azione |
|---|---|
| Ctrl+N | Annota al volo |
| Ctrl+K | Cerca e comandi |
| Ctrl+1 ... 9 | Vai alla sezione (nell'ordine della barra laterale) |
| Ctrl+Z | Annulla l'ultima azione offerta da un avviso |
| Ctrl+/ | Questo elenco |
| Ctrl+A | Nella schermata Attività seleziona tutte le attività; in un campo di testo seleziona il testo |
| Canc | Elimina le attività selezionate |
| Esc | Chiude la selezione o torna indietro |
| Alt+frecce | Sposta l'evento selezionato nel calendario |

## 10. Dati, backup e privacy

I dati stanno prima di tutto sul dispositivo, in un database locale. Ogni modifica viene salvata subito e l'app funziona senza connessione.

### Funzioni, file delle impostazioni e punti

In Impostazioni > Funzioni:

- spegni le aree che non usi (Planner, Progetti, Obiettivi, Calendario, Timer, Routine, Statistiche, Checklist, Luoghi): escono dai menu, i dati restano;
- accendi Punti e livelli per vedere in Statistiche livello, punti e giorni di fila (10 punti per attività, 15 per routine completata, 5 se in parte, 5 ogni 25 minuti di Focus);
- Esporta o Importa impostazioni salva e ripristina le tue scelte in un file (senza dati e senza blocco dell'app).

In un progetto, in Panoramica, scegli cosa succede alle sotto-attività quando completi un'attività: se non scegli, vale l'impostazione generale.

### Privacy

Su Android, Impostazioni > Permessi mostra se notifiche, allarmi precisi e uso della batteria sono a posto e apre la schermata di sistema giusta; da quella delle notifiche scegli anche il suono di ogni tipo di avviso. Al primo avvio, se le notifiche mancano, l'app lo spiega. Il tasto indietro di Android torna sempre al passo precedente: da una categoria delle Impostazioni alle Impostazioni, da una sotto-attività all'attività, dallo storico di una routine alla routine.

Impostazioni > Privacy riassume dove stanno i dati, i servizi collegati, quanti elementi ci sono e per quanto restano. Da lì si arriva a backup ed esportazione, cestino, blocco dell'app, diagnostica e, su Android, ai permessi di sistema.

### Cancellare e ricominciare

In Impostazioni > Privacy puoi cancellare i dati nel cloud, azzerare il dispositivo o entrambe le cose. Servono due conferme, e prima viene salvata una copia nell'app. Google Calendar, Google Tasks e i backup su Drive non vengono toccati. Gli altri dispositivi si scollegano e tengono i loro dati: aggiornali tutti prima di cancellare.

### Lingua

L'app è in italiano, inglese e spagnolo e segue la lingua del sistema. In Impostazioni > Aspetto puoi sceglierne un'altra per quel dispositivo: sul telefono vale subito, sul PC dopo aver chiuso e riaperto MyRoutines. Le date scritte a parole nell'Inbox si riconoscono solo in italiano.

### Blocco dell'app

In Impostazioni > Sicurezza puoi chiedere la protezione del dispositivo per entrare in MyRoutines: impronta, volto o codice sul telefono, Windows Hello sul PC. Vale solo per il dispositivo su cui lo accendi. L'app si blocca all'avvio e quando resti fuori per il tempo che scegli (1, 5, 15 o 60 minuti).

Con il blocco acceso gli avvisi possono non mostrare il contenuto: sul telefono a schermo bloccato, se in Android hai scelto di nascondere le notifiche sensibili; sul PC quando Windows è bloccato. Il blocco non cifra i dati salvati sul dispositivo. Cattura rapida e condivisione verso l'app restano disponibili.

### Sincronizzazione

Percorso: Impostazioni > Account e sincronizzazione.

- Facoltativa. Senza accesso niente esce dal dispositivo e ogni dispositivo ha dati propri.
- Con l'accesso Google le modifiche locali partono pochi secondi dopo. Se il Realtime Database è configurato, i dispositivi con l'app attiva ricevono un segnale dopo gli upload Firestore e avviano subito il pull; senza URL resta il controllo ogni 10 minuti. Su Android l'app controlla anche quando torna in primo piano.
- Android, app chiusa: ogni mezz'ora circa il telefono sincronizza da solo, se c'è rete e la batteria non è in riserva. Le modifiche fatte con i widget partono appena torna la rete, senza riaprire l'app. Il sistema può spostare i controlli quando il telefono è fermo o in risparmio energetico.
- Solo su Android, per dispositivo: "Sincronizza in background solo con Wi-Fi" (in Account e sincronizzazione) fa aspettare il Wi-Fi ai lavori in background; con i soli dati mobili la sync automatica ad app chiusa si ferma. La sync manuale e quella all'apertura dell'app funzionano comunque. Spento, tutto resta come sopra.
- Se la sessione Google scade o il dispositivo viene revocato, un avviso resta in cima a tutte le schermate; toccandolo apri le Impostazioni e puoi accedere di nuovo.
- Offline lavori come sempre: le modifiche restano in coda e partono quando torna la rete.
- Se il cloud rifiuta una singola modifica (contenuto non valido o troppo grande), le altre partono lo stesso. In Account e sincronizzazione compare quante ne sono state messe da parte; «Sincronizza ora» le riprova. Modificare di nuovo l'elemento sostituisce la versione messa da parte.
- Al primo accesso i dati già presenti si uniscono a quelli del cloud, senza cancellare niente.
- Se lo stesso elemento cambia su due dispositivi vince la modifica più recente. L'altra finisce in Versioni messe da parte, da dove puoi ripristinarla.
- Viaggiano attività, progetti, routine, eventi, obiettivi, timer, promemoria e le impostazioni: aspetto, Home, Planner (orari, riposo e orari senza proposte compresi), Calendario, copia su Google, promemoria (ora, rinvio, ore di silenzio), attività. Restano su ogni dispositivo ciò che riguarda quella macchina: lingua, blocco dell'app, impostazioni di Windows, volume e suoni del timer, promemoria attivi, la notifica È ora di partire, gli account collegati, la vista scelta in Calendario e in Attività, gli eventi Google tolti solo dall'app, il centro notifiche e lo storico degli stati delle attività. Se una stessa impostazione è diversa su due dispositivi, vale l'ultima cambiata.
- Il cloud è un progetto Firebase gratuito (piano Spark). Se la quota giornaliera finisce, la sincronizzazione si ferma fino alla mezzanotte del Pacifico (le 9 del mattino in Italia) e riprende da sola; intanto tutto funziona in locale.
- I dati nel cloud sono protetti dall'accesso Google: ogni account vede solo i suoi. Non sono cifrati end-to-end.
- Android: l'accesso funziona con l'APK delle release. Gli APK di prova costruiti dalla CI hanno una firma diversa e Google li rifiuta.
- Dopo un ripristino da backup, alla sincronizzazione successiva i dati ripristinati vengono inviati di nuovo; dove il cloud ha una versione più recente vince quella.
- Dispositivi con versioni diverse: i campi che una versione non conosce vengono conservati e rimandati insieme al resto. La protezione vale da questa versione in poi: aggiorna tutti i dispositivi e, dopo il primo aggiornamento, sincronizza prima di modificare.

### Offline e modifiche in attesa

Con l'account collegato, quando non c'è rete compare in alto, sopra ogni pagina, un banner: dice che sei offline e quante modifiche aspettano di partire; non c'è bisogno di fare nulla, partono da sole al ritorno della rete. Lo stesso banner compare se il server o la quota gratuita bloccano l'invio e ci sono modifiche in coda. Toccandolo si apre Impostazioni. In Impostazioni > Account e sincronizzazione > **Cosa finisce dove** trovi le regole tra attività, Google Calendar e Google Tasks.

### Modifiche fatte su due dispositivi

Se prima di sincronizzare cambi cose diverse della stessa attività, progetto, obiettivo, appunto o luogo su due dispositivi (per esempio il titolo sul telefono e la data sul PC), restano entrambe. Se cambi la stessa cosa, vince la modifica più recente e l'altra resta tra i conflitti.

### Google Calendar

Percorso: Impostazioni > Google Calendar.

- Facoltativo e per dispositivo: lo colleghi sul telefono, sul PC o su entrambi. Non dipende dall'account di sincronizzazione e gli eventi Google non passano dal cloud di MyRoutines: ogni dispositivo li prende direttamente da Google.
- L'app chiede a Google tre permessi: vedere l'elenco dei tuoi calendari, leggere e scrivere gli eventi, e gestire i calendari per le etichette. Scrive solo nei calendari che hai segnato Modificabile dall'app e in quello scelto per la copia degli eventi di MyRoutines.
- Gli eventi stanno in una copia sul dispositivo: si vedono anche offline, e le modifiche fatte offline partono quando torna la rete. L'app controlla Google all'apertura, ogni 10 minuti mentre è aperta, pochi secondi dopo una tua modifica e, su Android, quando la riapri. Su Android controlla anche ad app chiusa, ogni mezz'ora circa, e manda appena torna la rete le modifiche rimaste da inviare; solo con rete e batteria non in riserva, e il sistema può spostare i controlli quando il telefono è fermo o in risparmio energetico. Così Oggi, il Planner e i widget mostrano gli eventi aggiornati e la copia su Google parte anche senza aprire l'app. Su Windows controlla finché l'app resta aperta o nel tray.
- Scarica gli ultimi tre mesi e poco più di un anno in avanti.
- Se un evento cambia sia nell'app sia su Google prima che l'app riesca a mandarlo, vince Google e la tua versione resta in Modifiche messe da parte.
- La cache degli eventi Google e i collegamenti alle sorgenti importate restano locali e non entrano nei backup o nella sincronizzazione. L'evento importato in MyRoutines, invece, è un normale evento interno: si sincronizza e si salva nei backup come gli altri.
- Se elimini un evento interno importato, viene rimosso solo il collegamento: l'evento sorgente su Google non cambia.
- Le API di Google Calendar sono gratuite: nessun costo.
- Copia su Google: gli eventi di MyRoutines (tipo Evento, e i blocchi se lo scegli) compaiono anche nel calendario Google scelto, con titolo, orari, luogo, note e ripetizione; i promemoria restano quelli dell'app. I margini non si copiano; blocchi e spostamenti solo con Copia anche blocchi e spostamenti. In Regole per categorie e progetti puoi scegliere Copia o Non copiare per ogni categoria e progetto: valgono per eventi collegati a un progetto o a un'attività; la regola del progetto prevale su quella di categoria. Se più regole dello stesso livello corrispondono, prevale Non copiare; senza regole specifiche resta il comportamento attuale. Le regole sono condivise tra dispositivi. I blocchi non legati a un'attività restano soggetti al loro interruttore e le routine programmate non cambiano. La copia va in un solo verso: se la cambi su Google, alla modifica successiva nell'app torna come nell'app; se la cancelli su Google, torna alla modifica successiva. Nell'app le copie non compaiono due volte. Copia un dispositivo pronto scelto automaticamente, uno alla volta; gli altri subentrano se quello attivo non si fa sentire. Senza sincronizzazione cloud copia il dispositivo stesso.
- Copia routine programmate: attiva l'opzione per pubblicare su Google una serie settimanale per ogni routine con giorni, ora preferita e stime complete dei passi della variante predefinita. Se mancano orario o stime, la routine non viene copiata. Le modifiche e le eliminazioni si riflettono al passaggio successivo; la copia è unidirezionale.
- Finché il progetto Google dell'app è in modalità di prova, Google fa scadere il permesso dopo sette giorni e bisogna ricollegare. Su Android serve l'APK delle release, come per l'accesso.
- Se il collegamento non riesce, l'app dice perché quando lo riconosce: nella pagina di Google hai tolto la spunta all'accesso al calendario (riprova e lasciale spuntate), Google non riconosce questa installazione (su Android succede con gli APK di prova, serve quello delle release), la Google Calendar API non è attiva nel progetto Google dell'app, oppure manca la connessione. Lo stesso vale per Accedi con Google in Account e sincronizzazione. Se togli l'accesso al calendario dopo il collegamento, Impostazioni > Google Calendar chiede di collegarlo di nuovo invece di riprovare all'infinito.

- Colori: un evento Google ha uno degli undici colori della tavolozza di Google (Pomodoro, Fenicottero, Mandarino, Banana, Salvia, Basilico, Pavone, Mirtillo, Lavanda, Uva, Grafite) oppure il colore del suo calendario. L'app li legge da Google e li rimanda quando cambi il colore nell'editor dell'evento. I colori liberi del sito di Google Calendar non passano dalle API: restano visibili solo come colore del calendario. In Impostazioni > Calendario > Colori dei calendari, voce «Colori classici di Google e categorie», dai un nome a ogni colore e, se vuoi, una categoria: le copie su Google di eventi e attività di quella categoria prendono quel colore, e un impegno di quel colore trasformato in attività prende la categoria.
- Etichette: in Impostazioni > Calendario > Colori dei calendari scegli in alto il calendario (tra quelli di tua proprietà che hai mostrato). Prima vedi i colori con etichetta, poi gli altri: tocca un colore per dargli un nome, oppure «Aggiungi etichetta» e scrivi il codice del colore che vuoi; toccando un’etichetta la cambi o la elimini. Con molte etichette compare la ricerca. Ogni modifica va subito su Google: serve la rete, e se non riesce puoi riprovare. Quando il calendario dell'evento ha etichette, l'editor mostra quelle al posto degli undici colori; Colore del calendario toglie l'etichetta. Le etichette sono le stesse del sito di Google Calendar. Se avevi collegato Calendar prima di questa versione, scollegalo e collegalo di nuovo per dare il nuovo permesso. Spostando un evento in un calendario che non ha la stessa etichetta, l'etichetta si perde.
- Progetti sulle etichette: toccando un’etichetta con nome scegli i progetti (anche più d’uno); il loro nome compare accanto. Le copie su Google di eventi e attività del progetto in quel calendario prendono l’etichetta, e così gli eventi Google collegati al progetto che non hanno già un colore (al passaggio successivo con Google). Un colore scelto a mano resta; un’etichetta appena creata va salvata e riaperta prima di assegnare i progetti.
- Attività programmate: in Impostazioni > Google Calendar, «Calendario attività programmate», scegli dove inviare a Google Calendar le attività con un giorno, con o senza ora. Se scegli «Usa il calendario generale», usa la destinazione generale. La scelta del singolo elemento prevale su quella della categoria. Le attività non programmate restano in Google Tasks. Nella stessa scheda puoi far scrivere «Attività: » davanti al loro titolo e dare loro un colore di Google, usato quando il progetto non ne ha uno: tutti e due sono spenti finché non li scegli.
- Partecipo / non partecipo: gli eventi di Google Calendar valgono come «partecipo», qualunque risposta tu abbia dato all’invito. Aprendo un evento scegli tu; la scelta resta in MyRoutines (e sui tuoi dispositivi), non arriva su Google e vale per quella singola data se l’evento si ripete. Con «non partecipo» l’evento non occupa tempo nel Planner e non genera spostamenti.

Se un calendario non è più modificabile dall'app, in Impostazioni > Google Calendar un avviso dice che alcune modifiche stanno aspettando.

### Google Tasks

Percorso: Impostazioni > Google Tasks.

- Facoltativo. Collega Google Tasks chiede a Google il permesso di vedere e modificare le tue attività; non serve l'accesso di Account e sincronizzazione.
- Scambia le attività un dispositivo alla volta: il primo che colleghi. Gli altri vedono i risultati con la sincronizzazione; se colleghi anche loro, Fallo da questo dispositivo sposta il compito. Se quel dispositivo è spento, Google si aggiorna quando torna.
- Liste: sono tutte accese, anche quelle che crei dopo; una che spegni resta spenta. Se vuoi, legale a un progetto o a una categoria e scegline una Predefinita.
   - Vanno su Google Tasks le attività aperte senza giorno programmato, con titolo, note ed eventuale scadenza esplicita. La lista è quella del progetto, poi della categoria, poi quella predefinita scelta nell'app. Senza progetto, categoria e lista predefinita vanno in "Le mie attività" di Google, se è attiva. Le attività con un giorno programmato passano a Google Calendar come descritto sotto. Le sotto-attività seguono l'attività principale, un solo livello.
- Ogni progetto con attività aperte ha su Google Tasks una lista con il suo nome (se c'è già una lista con quel nome e senza altro uso si usa quella, altrimenti la crea l'app). Un'attività senza giorno programmato resta su Google Tasks, con note e scadenza esplicita, nella lista del progetto quando ne ha uno. Con il solo giorno diventa un evento di giornata intera su Google Calendar; con giorno e ora diventa un evento a prescindere dalla durata. In entrambi i casi lascia Tasks. Il calendario predefinito è quello scelto in «Calendario attività programmate»; se scegli «Usa il calendario generale», usa la destinazione generale. La scelta del singolo elemento prevale su quella della categoria. Togliere l'ora mantiene l'evento di giornata intera; togliere il giorno la riporta su Tasks. Se a fine giornata è ancora aperta, torna su Tasks senza giorno di programmazione: l'evento con l'ora non completato resta nel calendario come storico. Fa eccezione l'evento di giornata intera di un'attività con scadenza nello stesso giorno: sparisce da Calendar, perché la scadenza su Tasks la mostra già e Google Calendar la farebbe comparire due volte. Se aveva una scadenza esplicita (impostata nell'app o importata da Tasks), la conserva e Google la mostra come scaduta quando è passata; senza scadenza resta senza data. **Sincronizza** aggiorna subito anche Google Calendar e Google Tasks; l'app li legge comunque ogni 10 minuti e invia le tue modifiche appena le fai.
- Ripetizioni: quelle con il solo giorno sono un singolo evento ricorrente di giornata intera; quelle con giorno e ora sono un singolo evento ricorrente con orario. Le volte saltate restano in calendario senza spunta e non tornano tra le attività; se poi le segni completate compare la spunta. Completare una volta mostra "✓" davanti al titolo su Google Calendar.
- Importazione: un task aperto da Google entra tra le attività con la sua data come scadenza ed è segnato da programmare; la data importata non diventa automaticamente un giorno pianificato. Senza data resta un'attività non programmata e senza scadenza. Google Tasks non trasferisce l'ora.
- Liste dei progetti: legando una lista a un progetto (Impostazioni > Google Tasks), i task di quella lista entrano in quel progetto, e le attività del progetto vanno in quella lista. Anche un'attività già su Google ci si sposta quando le dai il progetto, tranne se ha sotto-attività su Google.
- Le modifiche passano nei due versi, anche il completamento (le attività ricorrenti vanno avanti come se le completassi nell'app; su Google non c'è la ripetizione). Annullata e archiviata risultano completate su Google.
- Eliminata nell'app: sparisce da Google. Eliminata su Google: va nel Cestino dell'app, da cui puoi ripristinarla (se è una ricorrente, la serie si ferma finché non la ripristini).
- Importazione: i task aperti di Google entrano subito come attività normali, in cima ad Attività nel gruppo Da sistemare finché non le modifichi (in Oggi stanno comunque nel loro giorno). Il giorno entra come scadenza. L'ora non arriva: Google non la passa alle altre app. Con Chiedi conferma per le attività importate acceso aspettano invece in Da confermare, dove scegli la priorità e premi Accetta, oppure Scarta. Se nell'app c'è già la stessa attività (titolo, note e scadenza uguali), vengono collegate invece di raddoppiare. I task già completati non si importano.
- Se lo stesso campo cambia nell'app e su Google, vale la modifica più recente e l'altra resta in Valori messi da parte: Usa questi o Lascia com'è.
- Quando: all'apertura, pochi secondi dopo una modifica, ogni 10 minuti ad app aperta, con Aggiorna ora e, su Android, ogni mezz'ora circa ad app chiusa (rispetta solo Wi-Fi). La Tasks API è gratuita.
- Scollega toglie l'accesso: attività e scelte restano nell'app, e su Google non cambia niente. I limiti del permesso in modalità di prova sono gli stessi di Google Calendar.

### Backup

Percorso: Impostazioni > Backup e esportazione.

- Copie automatiche: ogni giorno l'app salva da sola una copia e tiene le più recenti. Ne fa una in più prima di un aggiornamento che cambia il database e una prima di ogni ripristino.
- Salva un backup su file: crea un file JSON che conservi dove vuoi. Senza sincronizzazione è il modo per spostare i dati su un altro dispositivo.
- Salva una copia nell'app: una copia manuale, tenuta dentro l'app.
- Ripristina da file e Copie salvate nell'app: ripristinare sostituisce tutti i dati di adesso. Prima di sostituirli l'app mostra la data e il numero di righe del backup, avvisa se arriva da un altro dispositivo e salva una copia dei dati attuali, così puoi tornare indietro.
- Un backup viene rifiutato, senza toccare niente, se non è un file di MyRoutines, se è danneggiato o modificato, se viene da una versione più recente dell'app o se i dati sono incoerenti.
- Esporta in CSV: scegli cosa esportare (Seleziona tutto per tutto). Il file si apre direttamente in Excel. Le voci eliminate non sono incluse.
- Google Drive: Collega Google Drive chiede il permesso a Google su questo dispositivo (ogni dispositivo si collega da sé, anche senza account di sincronizzazione). L'app vede solo i file che crea lei, nella cartella MyRoutines del tuo Drive. Salva ora su Drive carica subito una copia completa; con Copia automatica ogni giorno l'app ne carica una all'avvio, al massimo una al giorno. Su Drive restano le ultime 10 copie di ogni dispositivo. Backup su Drive mostra le copie di tutti i dispositivi: Ripristina passa dalla stessa anteprima e conferma di un file. Scollega toglie il permesso e lascia i file su Drive. I file non sono cifrati dall'app: li protegge il tuo account Google.

Prima di reinstallare l'app o cambiare telefono o computer, salva un backup su file.

### Recuperare solo alcune parti ed esportare

Quando apri un backup puoi scegliere "Solo alcune parti" invece di ripristinare tutto. Scegli le aree (attività, progetti, calendario e così via): gli elementi mancanti tornano e quelli cambiati riprendono la versione del backup, senza cancellare niente. Quelli eliminati definitivamente restano eliminati.

In "Esporta i dati" puoi salvare le tabelle scelte in CSV, Excel o PDF. "Calendario in ICS" salva gli eventi in un file che le altre app di calendario sanno leggere.

### Esportare e importare il registro

Percorso: Impostazioni > Backup e esportazione > Registro delle attività.

- Esporta CSV o Esporta JSON salva le voci con inizio, fine (ora universale), titolo, durata e pausa in millisecondi, esito, note, quantità, unità, qualità ed energia. Conta per e il legame con le attività non vengono esportati.
- Importa registro legge un CSV (virgola o punto e virgola) o un JSON con quei nomi di colonna. Bastano inizio, fine e titolo. Per un CSV con altri nomi, nell'anteprima scegli quale colonna è Titolo, Inizio, Fine, Note e Quantità (date e ore restano nel formato 2026-01-31T09:00:00Z).
- In Statistiche, Tempo sovrapposto contato una volta evita di sommare due volte i momenti coperti da due attività: li tiene quella iniziata per prima. Spento, si somma tutto. Prima di scrivere vedi quante voci si aggiungono, quante ci sono già (stessi inizio, fine e titolo) e le righe scartate con il motivo. Le voci importate sono sessioni aggiunte a mano; subito dopo puoi annullare l'importazione.

### Cestino

Percorso: Impostazioni > Cestino.

- Qui finisce quello che elimini: attività, progetti, eventi, routine, obiettivi e voci dell'Inbox. Le sotto-attività seguono l'attività a cui appartengono. I blocchi che il Planner rifà quando ripianifica non compaiono.
- Ogni voce dice cos'è e quando l'hai eliminata. Ripristina la rimette dov'era, anche sugli altri dispositivi.
- Ripristinare un progetto non ricollega le attività, le tappe e i link che l'eliminazione aveva tolto: le attività restano senza progetto.
- Elimina definitivamente e Svuota cestino (nella Zona pericolosa) chiedono conferma, poi cancellano l'elemento con quello che gli appartiene (checklist, tappe, passi, storico). L'elemento sparisce su tutti i dispositivi e non torna nemmeno dal cloud. Le voci del Registro attività restano, senza il collegamento.
- Dopo 30 giorni nel cestino un elemento viene cancellato da solo.
- Se un altro dispositivo elimina definitivamente un elemento che qui hai appena ripristinato, vince l'eliminazione.

### Diagnostica ed errori

Percorso: Impostazioni > Diagnostica.

- L'app tiene sul dispositivo un registro con orari, avvisi ed errori, compresi gli arresti improvvisi. Occupa al massimo circa mezzo megabyte: i messaggi più vecchi lasciano il posto ai nuovi.
- Esporta diagnostica salva un file di testo dove scegli tu, con la versione dell'app e del database, il fuso orario e il registro. Non contiene attività, eventi o note, e l'app non lo manda a nessuno: lo alleghi tu quando chiedi aiuto.
- Quando una modifica non si può salvare, il messaggio in basso dice perché: manca il titolo o il nome, la fine viene prima dell'inizio, un valore è fuori dai limiti, si creerebbe un giro chiuso, il nome è già usato, l'elemento non c'è più oppure è cambiato nel frattempo. Se il problema è del database il messaggio chiede di riprovare.

## 11. Funzioni non ancora disponibili

- Google Tasks: cambiare il padre di un'attività già su Google non si riporta su Google, e un'attività con sotto-attività non cambia lista.
- Intelligenza artificiale: il Planner funziona solo con le sue regole, senza assistente.
- Timer: l'audio personale vale per il dispositivo, non per singolo preset.
- Lingue: le date scritte a parole nell'Inbox si riconoscono solo in italiano.
- Gli spostamenti entrano nel calendario dalla scheda Sveglia e spostamenti, toccando quello proposto o confermando l'attività a cui portano. Le attività vicine sono suggerimenti: non si inseriscono da sole, e la posizione durante il giorno si ricava dagli impegni con un luogo salvato, non dalla posizione del telefono.
- Google Calendar: il primo giorno e la ripetizione di una serie si cambiano nell'app solo quando la regola è riconosciuta; combinazioni non supportate si cambiano in Google Calendar. Su Windows, con l'app chiusa del tutto (non nel tray), Google Calendar non si aggiorna e la copia non parte.
- Modelli: cambiare un modello di attività o di progetto non aggiorna ciò che è già stato creato.
- Integrazioni con GitHub, Notion e Health Connect: non ci sono.
- Timer su più dispositivi: l'altro dispositivo si aggiorna subito solo con l'app aperta; altrimenti alla sincronizzazione successiva.
- Revoca di un dispositivo: blocca l'accesso al cloud di quell'accesso Google, ma chi sa rifare l'accesso con il tuo account rientra; se l'account è compromesso cambia la password Google.

Lo stato aggiornato del progetto è in `docs/STATO.md`.

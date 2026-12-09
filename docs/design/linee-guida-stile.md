# Linee guida di stile di MyBudget

Le regole grafiche di MyBudget 2.0, con i valori del codice. La prima parte è la grafica Windows "Cruscotto" (`desktopApp/.../ui/Tema.kt`). La seconda parte è Android (`ui/Tema.kt`, `androidApp/`). In fondo ci sono le regole comuni alle due app. I nomi dei ruoli sono quelli di Material 3, quindi le regole si possono riusare in Compose come in HTML/CSS.

> **Aggiornamento del 2026-12-09 (ri-design dai mockup Stitch).** Lo stile è uno solo per Windows e Android: valgono i colori, i font e le superfici di "Cruscotto" (sezione Windows) su entrambe le piattaforme, con Menta come colore principale di serie e tutti gli otto colori disponibili ovunque. Font: Commissioner per testi e controlli, Space Grotesk per titoli e numeri grandi, Space Mono per scorciatoie e codici, cifre sempre tabellari. Resta diverso solo lo spazio (margini 28 dp su Windows e 16 dp su Android, tra schede 12 e 8). Temi: Chiaro, Scuro, con l'opzione AMOLED (sfondo nero puro, schede grigie). Android tablet: da 840 dp di larghezza le pagine passano a due pannelli come su Windows, con la barra in basso al posto di quella laterale. Dove la sezione Android sotto dice altro (grigi neutri, Roboto, niente menta), vale questo avviso. Il colore di sistema (Material You) resta da riportare nelle impostazioni.

# Windows: "Cruscotto"

## Idea di fondo

La pagina è quasi nera, le schede sono un tono più chiare. Si usa un solo accento di colore, e i numeri importanti sono grandi. Gli altri colori portano un significato (entrata, uscita, avviso) e non fanno da decorazione. La versione chiara è lo stesso disegno con le superfici invertite, non un tema a parte.

## Colori

### Superfici e testo

| Ruolo | Scuro | Chiaro | Uso |
|---|---|---|---|
| background / surface | `#0E1116` | `#F3F5F8` | sfondo della pagina |
| surfaceContainerLow | `#171B22` | `#FFFFFF` | schede, riquadri |
| surfaceContainer | `#1C222B` | `#F8F9FB` | pannelli secondari |
| surfaceContainerHigh / secondaryContainer | `#222832` | `#EDEFF3` / `#E6E9EE` | voce selezionata, hover |
| surfaceVariant | `#252C36` | `#E6E9EE` | barre di avanzamento vuote, campi |
| outlineVariant | `#2A313C` | `#D5D9DF` | divisori |
| outline | `#5C6672` | `#7A828E` | bordi dei campi |
| onSurface | `#E8EAED` | `#121417` | testo principale |
| onSurfaceVariant | `#9AA3AE` | `#4A5260` | etichette, note, date |

Nota di MyRoutines: nel codice `outline` scuro di Windows è `#707B88` invece di `#5C6672`, perché i bordi dei campi devono restare a contrasto 3:1 sulle schede (`ContrastTest` in `designsystem`).

AMOLED: va a `#000000` solo lo sfondo. Le schede restano grigie, altrimenti sparirebbero dentro la pagina.

### Accento

Ce n'è uno solo, scelto dall'utente. Il predefinito è il menta `#7BE0B0`; in alternativa c'è il colore di sistema di Windows. L'accento si adatta alla luminosità dello sfondo:
- su sfondo scuro un accento chiaro (luminanza > 0,45) resta com'è, uno scuro si mescola al 38% con il bianco;
- su sfondo chiaro un accento chiaro si mescola al 50% con il nero, così il menta diventa un verde leggibile;
- `primaryContainer` è l'accento mescolato al 72% con lo sfondo (scuro) o all'84% con il bianco (chiaro).

Nota di MyRoutines: la scelta è in Impostazioni > Aspetto > Colore principale (`Accent` nel design system). Su Windows ci sono il menta e i sette colori di Android; il colore di sistema di Windows non è ancora disponibile. Su Android il menta non c'è, perché sul tema chiaro non raggiunge il contrasto richiesto. Il test `ContrastTest` controlla ogni colore su ogni tema.

L'accento va su pulsanti principali, voce attiva del menu, linee dei grafici, link. Non va sui titoli né sulle cifre.

### Colori con un significato

| Significato | Scuro | Chiaro |
|---|---|---|
| Entrata, positivo | `#7BE0B0` | `#127A55` |
| Uscita, negativo | `#FFAA6B` | `#B4441B` |
| Giroconto, neutro | `#9AB0CC` | `#4F6B8F` |
| Avviso, scadenza | `#FFD36B` | `#9A6A00` |

Per le uscite si usa l'arancio e non il rosso: il rosso (`error`) è riservato agli errori veri, come un saldo da fissare o un'operazione fallita. Uno stesso importo ha sempre lo stesso colore in tutte le schermate.

## Tipografia

- **Titoli e cifre grandi**: Space Grotesk (licenza OFL), peso 700, spaziatura -0,5 sp. Si usa negli stili display, headline e titleLarge: titolo di pagina, numero principale, importi nelle schede.
- **Tutto il resto**: il font di sistema, con i pesi Medium per le etichette importanti e SemiBold per le intestazioni di sezione.
- **Cifre a larghezza fissa** (`font-feature-settings: "tnum"`) in tutti gli stili. Così le virgole di una colonna di importi restano allineate, e un saldo che cambia non fa ballare il testo intorno.
- Niente monospace per gli importi: il tnum basta e si legge meglio.
- Gerarchia:
  - titolo di pagina headlineSmall/Large;
  - numero eroe displayMedium;
  - cifre delle schede titleLarge;
  - testo bodyMedium;
  - note e date bodySmall in onSurfaceVariant;
  - etichette di colonna labelMedium SemiBold.

## Forme e spaziature

- Raggi: 6 dp per chip e piccoli elementi, 10 dp per campi e pulsanti, 14 dp per le schede, 18 dp per i riquadri grandi, 28 dp per i dialoghi.
- Schede senza ombra (elevazione 0). La separazione la fa il tono della superficie, non l'ombra.
- Margini di pagina 24–28 dp. Spazio fra schede 12 dp, fra sezioni 20–24 dp, dentro una scheda 14–16 dp.
- Divisori sottili in outlineVariant, a metà opacità dentro le tabelle.

## Struttura delle pagine

- **Barra laterale** a sinistra, larga 232 dp, con i gruppi del menu (Principale, Pianificazione, Archivio, Strumenti). In alto c'è il pulsante "Nuovo movimento", sempre visibile. Sotto i 1200 dp si stringe alle sole icone.
- **Testata di pagina**: il titolo a sinistra e l'indicatore di sincronizzazione discreto a destra. Le pagine non hanno il pulsante "indietro": ci si sposta dal menu.
- **Navigazione del periodo**: frecce rotonde ‹ › attorno al nome del periodo in headline. "Oggi" compare solo quando si è lontani dal presente.
- **Schermo orizzontale prima di tutto**. Una pagina non deve mai essere una colonna da telefono con metà finestra vuota. Le disposizioni ricorrenti sono quattro:
  - *elenco e dettaglio*: elenco a sinistra (fino al 46% della larghezza, massimo 580 dp) e scheda della voce scelta a destra. Va bene per conti, categorie, tag, crediti;
  - *modulo su due colonne*: a sinistra i campi che servono sempre, a destra quelli occasionali e il contesto, come i movimenti simili. Le azioni Salva e Annulla stanno fisse nella testata;
  - *griglia adattiva* di schede larghe almeno 320 dp, per budget e obiettivi;
  - *tabella* con colonne allineate e intestazioni labelMedium, per i movimenti e i ricorrenti.
- Sotto i 900–1000 dp ogni pagina torna a una colonna sola (larghezza massima 620–720 dp). Lo stesso codice serve entrambe le misure.
- Nota di MyRoutines: le misure sono in `LayoutWidths` (due colonne da 1000 dp, elenco fino a 580 dp, colonna di testo 720 dp, colonna laterale 460 dp) e `TwoColumnForm` fa il modulo su due colonne. Gli spazi ricorrenti usano i token `tight` (4), `item` (8), `group` (12) e `denseRowGap` (6) di `AppTheme.spacing`, che seguono la densità scelta.

## Componenti

- **Scheda numero**: etichetta piccola in onSurfaceVariant, sotto la cifra in Space Grotesk, eventualmente una riga di confronto ("−12% allo stesso giorno"). Nella home una scheda "eroe" più grande porta il numero che conta: quanto resta nel periodo.
- **Pulsanti**: uno solo pieno per pagina (l'azione principale), gli altri contornati o di testo. Le etichette sono in minuscolo all'italiana: "Nuovo pagamento ricorrente", non "Nuovo Pagamento Ricorrente".
- **Chip filtro** per le scelte rapide (periodo, tipo, giroconti inclusi), segmentati quando le opzioni si escludono a vicenda.
- **Interruttori** per le preferenze sì/no. Per ordinare si usano frecce su/giù accanto all'interruttore.
- **Caselle di spunta** Material, mai i caratteri ☐ ☑.
- **Icone**: Material Rounded. Niente emoji nell'interfaccia.
- **Stati vuoti**: una frase che dice cosa manca e a cosa serve la sezione, in onSurfaceVariant, senza illustrazioni né emoji. Il pulsante per creare resta dov'è sempre, in alto.
- **Barre di avanzamento** sottili (4 dp), vuoto in surfaceVariant e pieno nel colore del significato.

## Interazione

- Si lavora da tastiera:
  - Invio salva, Esc chiude chiedendo conferma se c'è qualcosa da perdere;
  - Ctrl+N apre un nuovo movimento;
  - l'importo accetta espressioni ("12,50+8").
- Un clic su una voce dell'elenco la seleziona e la mostra a destra. La modifica si apre dal tasto Modifica della scheda. Nella disposizione stretta il clic apre direttamente il dialogo.
- Prima di ogni import c'è sempre un'anteprima. I doppioni sospetti arrivano senza spunta, e quello che si vede è quello che verrà salvato.
- Le letture lente vanno fuori dal thread dell'interfaccia, e i dati si leggono da una fotografia in memoria del registro. Una schermata non deve mai bloccarsi per caricare.

## Testi

- Italiano parlato, frasi brevi, seconda persona: "Ti restano nel periodo", "Chi ti deve indietro questa spesa, e quanto".
- Le spiegazioni dicono a cosa serve una cosa, non come è fatta.
- Date per esteso ("25 novembre 2026") nei moduli, brevi ("25 nov 2026") negli elenchi. Importi con il simbolo della valuta e il segno solo dove serve.

# Android

Su Android la sobrietà conta più dell'effetto. Il telefono si apre di corsa per segnare una spesa: grigi neutri, un accento scelto dall'utente, angoli morbidi. Il tema è lo stesso codice del desktop (`TemaBase` in `:ui`), con uno schema di colori suo.

## Colori

### Superfici e testo

| Ruolo | Scuro | Chiaro | Uso |
|---|---|---|---|
| background / surface | `#1C1C1C` | `#EDEDED` | sfondo della pagina |
| surfaceContainerLowest | `#141414` | `#FFFFFF` | schede in primo piano |
| surfaceContainerLow | `#222222` | `#F5F5F5` | schede |
| surfaceContainer | `#262626` | `#F1F1F1` | barre, fogli |
| surfaceContainerHigh | `#2C2C2C` | `#EAEAEA` | elementi premuti, selezionati |
| surfaceVariant | `#2E2E2E` | `#E0E0E0` | campi, barre vuote |
| outlineVariant | `#464646` | `#C8C8C8` | divisori |
| outline | `#8C8C8C` | `#7A7A7A` | bordi dei campi |
| onSurface | `#E6E6E6` | `#1C1C1C` | testo principale |
| onSurfaceVariant | `#C4C4C4` | `#4A4A4A` | etichette, note |

Sfondo e schede sono grigi puri, senza tinta. Lo schema va definito per intero: se si danno solo primario e contenitori, Material riempie gli altri ruoli con il suo viola e l'app diventa lilla.

### Accento

- Il predefinito è il blu `#3F5BA9`. Nella tavolozza ci sono anche Verde `#2F7A4F`, Rosso `#B03A47`, Marrone `#7A5A3A`, Ambra `#B4762B`, Petrolio `#2C6E8F` e Ardesia `#4A5D75`.
- **Chiaro**: primary è l'accento pieno, primaryContainer l'accento mescolato all'82% con il bianco, secondaryContainer all'86%.
- **Scuro**: primary è l'accento mescolato al 38% con il bianco, perché un blu che sul bianco si legge, sul nero diventa una macchia. primaryContainer è mescolato al 48% con il nero, secondaryContainer al 58%.
- **Material You** (colore di sistema) si può scegliere ma è spento di partenza. Se lo si accende, del sistema si tiene solo l'accento e si rimettono i grigi dell'app (`conSfondiGrigi`): con uno sfondo del telefono viola, altrimenti, tutta l'app diventava lilla.
- **AMOLED**: solo lo sfondo va a nero pieno, le schede restano grigie.

### Colori con un significato

| Significato | Scuro | Chiaro |
|---|---|---|
| Entrata | `#5CBF8E` | `#1E8E5A` |
| Uscita | `#F07A70` | `#D93B3B` |
| Giroconto | `#9AB0CC` | `#4F6B8F` |
| Avviso | `#F0B54A` | `#B7791F` |

Su Android l'uscita è rossa, come nelle app bancarie che si usano ogni giorno. Su Windows invece è arancio, perché sul nero del Cruscotto il rosso si confondeva con gli errori. I colori dei soldi non dipendono dall'accento scelto, e seguono il tema dell'app, non quello del telefono.

## Tipografia e forme

- Il font è quello di sistema (Roboto), con la scala Material 3 di base e le cifre a larghezza fissa (tnum) in tutti gli stili. Niente font di titolo: sul telefono conta la leggibilità.
- Titolo della pagina titleLarge, importi delle schede titleMedium SemiBold o headlineSmall, note bodySmall in onSurfaceVariant.
- Raggi (`FormeMyBudget`): 6 dp chip, 10 dp campi e pulsanti, 14 dp schede, 20 dp riquadri grandi e fogli, 28 dp dialoghi.

## Struttura

- **Barra in basso** con quattro schede: Home, Movimenti, Statistiche, Menu. Al centro c'è il pulsante +, che apre un movimento nuovo da qualunque scheda senza tornare alla home. Il Menu elenca tutte le sezioni nello stesso ordine e con gli stessi nomi della barra laterale di Windows (`SezioneMenu` in `:ui`). Non c'è il drawer laterale.
- **Barra in alto** (`BarraSuperiore`): freccia indietro se serve, titolo titleLarge, a destra l'indicatore di sincronizzazione discreto e le azioni della pagina. Margine superiore 24 dp.
- **Margini**: 16 dp ai lati, 8 dp fra le schede di un elenco, 6 dp fra le righe fitte. In fondo si aggiunge l'altezza della barra in basso più 16–24 dp, così l'ultima riga non finisce sotto il +.
- **Home componibile**: i riquadri (saldo, obiettivi, confronto con il periodo prima, grafico per categoria, barra per tipo di spesa) si accendono e spengono in Impostazioni. Le aggiunte nuove arrivano spente, per non cambiare la home a chi l'ha già sistemata.

## Interazione

- **Tocco** apre, **pressione lunga** avvia la selezione multipla negli elenchi (movimenti, ricerca, crediti) per spostare o eliminare in blocco.
- Nel calendario si cambia mese scorrendo a destra o a sinistra sulla griglia.
- L'editor di un movimento è una pagina intera. Il tasto indietro chiede conferma se c'è qualcosa da perdere. L'importo si scrive in un dialogo apposito e accetta espressioni.
- Scelte brevi in menu a tendina dentro una riga (`RigaTendina`: etichetta a sinistra, valore a destra), scelte lunghe in dialoghi con ricerca. Conferme distruttive sempre in un AlertDialog che dice cosa si perde.
- Le scelte del telefono (riquadri della home, colore, tema) restano del dispositivo e non si sincronizzano.

# Regole comuni alle due app

- **Colori dei grafici** (`COLORI_GRAFICO`, uguali sulle due app): `#3B82F6` blu, `#10B981` smeraldo, `#F59E0B` ambra, `#EF4444` corallo, `#A16207` bronzo, `#EC4899` rosa, `#06B6D4` ciano, `#84CC16` lime, `#F97316` arancio, `#0369A1` blu profondo, `#14B8A6` turchese, `#64748B` ardesia. Una categoria ha lo stesso colore ovunque.
- **Stessi nomi, stesso ordine**: menu, sezioni e funzioni si chiamano allo stesso modo su telefono e computer. Chi passa dall'uno all'altro non deve cercare.
- **Un solo accento** scelto dall'utente. Il significato dei soldi passa sempre dai colori entrata, uscita, giroconto e avviso, mai dall'accento.
- **Componenti condivisi** in `:ui` (Compose Multiplatform): tema, formati di date e importi, righe a tendina, anteprima dell'import, regole della home. Una schermata scritta due volte si tiene allineata male.
- Niente emoji. Icone Material Rounded. Testi in italiano parlato con le maiuscole all'italiana.

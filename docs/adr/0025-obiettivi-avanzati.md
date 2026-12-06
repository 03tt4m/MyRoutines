# ADR 0025: Obiettivi avanzati

Stato: proposto (2026-12-06, Claude). Matteo ha delegato le scelte di dettaglio; diventa accettato con il suo ok al merge della PR.

Completa la spec §9: criteri annidati, livelli bonus e massimo, collegamenti con regole, altri riquadri della dashboard. Le tappe condizionali e i collegamenti per modelli restano rimandati (le attività non ricordano da quale modello vengono).

## 1. Insiemi annidati

- Un insieme di obiettivi (AND/OR con "quanti ne servono") può stare dentro un altro insieme, fino a 4 livelli di insiemi più gli obiettivi semplici in fondo.
- Si rifiuta un obiettivo che finirebbe dentro sé stesso o dentro un proprio discendente, e un annidamento oltre il limite. Il controllo vale alla creazione e alla modifica di "Fa parte di".
- Il calcolo è quello di prima, ricorsivo: un insieme conta i suoi sotto-obiettivi raggiunti, qualunque sia il loro tipo.

## 2. Bonus e massimo

- `Levels` ha due valori facoltativi in più: **Bonus**, uguale o sopra l'ideale (o l'obiettivo), per andare oltre; **Massimo**, uguale o sopra tutti gli altri, un tetto da non superare (per esempio le ore di svago).
- Il bonus è un livello raggiunto come gli altri ("Bonus raggiunto"). Il massimo non è un traguardo: superato, la scheda lo dice (`GoalStatus.overMaximum`) e non cambia il rischio.
- Si salvano su `goal` (`bonus_value`, `maximum_value`). Lo storico dei cambi di livello (ridimensionamenti) continua a registrare minimo, obiettivo e ideale; i livelli originali restano questi tre.

## 3. Collegamenti con regola

- Nuovo tipo di collegamento **Parola**: conta ogni attività e ogni sessione del registro che ha quella parola nel titolo (senza maiuscole), anche quelle create dopo. Si scrive in Collegato a. Nessuna tabella nuova: `goal_link.target_type = 'KEYWORD'` e la parola in `target_id`.
- Funziona con tutti i tipi che si alimentano dai collegamenti; per le routine non c'è una parola (si collega la routine).

## 4. Riquadri

Due riquadri nuovi nella scheda di un obiettivo, spenti dal preset Essenziale e riordinabili come gli altri: **Ritmo** (tempo trascorso contro avanzamento) e **Livelli** (ogni livello con quello raggiunto e il massimo superato). Si calcolano dai dati che la scheda ha già.

## Schema e compatibilità

- `42.sqm` (database 43): due colonne su `goal`. Payload di sync dell'obiettivo con due campi in più.
- Dispositivi non aggiornati: ignorano bonus e massimo; un collegamento Parola è letto come un collegamento senza elemento (non conta niente); un insieme dentro un insieme compare come obiettivo qualunque.

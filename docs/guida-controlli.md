# Guida ai controlli di MyRoutines

Guida semplice per orientarti nell'app. Non serve imparare tutto: puoi provare liberamente. Le modifiche si salvano subito e, se sbagli, c'è quasi sempre "Annulla" o il ripristino nelle Impostazioni.

## Come è fatta la schermata

- In alto trovi le sezioni principali (Oggi, Inbox, Planner, ecc.).
- Il pulsante "+" aggiunge quello che ti serve (attività, evento, ecc.).
- Su ogni riga: un tocco apre i dettagli, la spunta a sinistra completa un'attività.
- "Impostazioni" è in fondo al menu (Strumenti).

## Impostazioni: ora a categorie

Le impostazioni non sono più un elenco lunghissimo: all'ingresso vedi delle **schede-categoria**. Tocca una scheda per entrare, e in alto "Tutte le impostazioni" per tornare indietro.

Le categorie sono:

| Categoria | A cosa serve |
|---|---|
| Account e sincronizzazione | Accedi con Google, sincronizza tra PC e telefono, gestisci i dispositivi. |
| Google Calendar | Collega il calendario, scegli quali calendari sono modificabili, copia gli eventi. |
| Aspetto | Tema chiaro/scuro, colore principale, densità, Riduci movimento. |
| Home | Pagina iniziale (Oggi o Planner) e quali sezioni mostrare in Oggi. |
| Attività in ritardo | Come gestire le scadenze passate. |
| Promemoria | Promemoria, suoni e ore di silenzio. |
| Windows | Scorciatoie globali, avvio col sistema, chiusura nel vassoio. |
| Categorie e tag | Etichette e colori per organizzare. |
| Modelli e campi | Modelli di attività e progetti, campi personalizzati. |
| Backup | Copie dei dati, ripristino, esportazione CSV. |
| Diagnostica | Esporta il registro per l'assistenza (non contiene dati personali). |
| Info | Versione dell'app. |

Suggerimenti:
- **Cerca nelle impostazioni**: in alto, trova qualsiasi voce anche senza sapere in quale categoria sia.
- **Mostra le impostazioni avanzate**: in fondo all'elenco, accende le opzioni in più.
- **Ripristina i valori predefiniti**: dentro ogni categoria riporta quella categoria ai valori iniziali.

## Provare senza paura

Stai usando un account secondario: puoi sperimentare. Le cose utili da sapere:
- Quasi ogni modifica ha **Annulla** subito dopo, oppure si ripristina dalle Impostazioni.
- I dati stanno sul dispositivo e restano anche se chiudi l'app.
- Il **Backup** (categoria Backup) esporta una copia JSON: tienila da parte prima di esperimenti importanti.
- Se colleghi Google Calendar, all'inizio nessun calendario è "Modificabile dall'app": lo attivi tu per quello che vuoi scrivere.

## Quando qualcosa non va

- **Non si sincronizza**: controlla di aver eseguito l'accesso Google e che le regole Firestore siano pubblicate (la sync dà "Il cloud ha risposto con un errore" se mancano).
- **Login Google strano su Windows**: serve la porta `http://127.0.0.1:8770` registrata nel client Web di Google.
- **Diagnostica**: esporta il registro e cerca la riga che inizia con `E/` o `W/Sync` per capire l'errore.
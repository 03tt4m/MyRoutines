# 0056. Attività programmate: evento su Google Calendar, ritorno su Tasks

Data: 2026-12-11. Stato: accettata (decisione di Matteo; accettata con il merge #348). Sostituisce la parte dell'ADR 0048 per cui le attività brevi restano su Google Tasks.

## Regola

Un'attività di qualunque durata, rapide e brevi incluse, sta su Google Tasks finché non è programmata. Appena ha giorno e ora diventa un evento su Google Calendar e lascia Tasks. Torna su Tasks, con il suo giorno e senza ora, se perde giorno o ora, oppure se a fine giornata è ancora aperta (l'evento resta nel calendario come storico). Se viene riprogrammata torna evento.

## Cosa cambia

- Le brevi non dipendono più da una scelta in Impostazioni: senza un calendario dedicato vanno nel calendario delle copie, con il testo davanti al titolo. Senza copie accese resta tutto su Tasks, come prima.
- `TaskPlacement` decide dove vive l'attività: la copia su Calendar la toglie da Tasks solo finché è del giorno o futura, o chiusa.
- Vale anche per le serie: l'evento ricorrente segue la stessa scelta del calendario.

## Aggiunte (2026-12-11, seconda richiesta di Matteo)

- Ogni progetto con attività aperte ha una lista su Google Tasks con il suo nome: se ne esiste una con lo stesso nome e senza altro uso viene legata, altrimenti si crea (`ProjectLists`). Vale per tutte le attività del progetto, con o senza giorno.
- Un'attività aperta, scaduta e non programmata per un giorno successivo compare su Tasks con la scadenza impostata (`TaskPlacement.snapshot`), così Google la segna scaduta da quel giorno.
- Dal Calendario, la scheda rapida di un'attività ha «Togli dal calendario»: giorno e ora si tolgono e l'attività torna tra le non programmate (con Annulla).
- Non cambiano: cancellare l'evento su Google toglie giorno e ora; ripetizioni solo giorno = una task per giorno, giorno e ora = evento ricorrente; eliminare dalle attività = Cestino; Google Tasks non porta l'ora, quindi un'importazione ha al massimo il giorno.

## Aggiunte (2026-12-11, serie con giorno e ora)

- Una serie con un'ora pianifica ogni occorrenza sul suo giorno (giorno e ora), non solo come scadenza: così sta su Calendar e non su Tasks (regola 6). La manutenzione giornaliera sistema le occorrenze già create con la sola scadenza.
- Alla creazione di una serie, se si sceglie il giorno nello stesso salvataggio la serie riparte da quel giorno e non si chiede «solo questa / successive / tutte»: la domanda esiste solo per modificare una serie con storia. «Nuova» = serie creata da meno di due ore, solo la prima occorrenza, nessuna chiusa.

## Aggiunte (2026-12-11, niente «crea in anticipo»)

La scelta «Crea in anticipo» delle ripetizioni è tolta dall'editor: le volte future non servono come attività vere, perché Calendario e Planner le mostrano dalla previsione della serie e Google riceve una serie con ora come un solo evento ricorrente (una o due chiamate, provato da `GoogleCopierSeriesTest`). Le serie già salvate con un valore diverso lo tengono; quelle nuove creano solo la prossima volta.

## Aggiunte (2026-12-11, ripetizioni con il solo giorno)

Decisione di Matteo (scelta tra «una sola occorrenza su Tasks» e «evento ricorrente»): le ripetizioni con il solo giorno non sono una task per ogni volta ma un solo evento ricorrente di giornata intera su Google Calendar (`SeriesContent.allDay`, `ALL_DAY_MINUTE`): una chiamata per la serie, «✓ » sulle volte completate, nessuna chiamata per le volte nuove. Perché Google Tasks non ha ripetizioni, una task per volta costerebbe una chiamata al giorno. Le task già create per queste serie escono da Tasks da sole, perché le loro occorrenze hanno la copia su Calendar; quelle non completate a fine giornata tornano su Tasks come scadute (stessa regola di prima). Le attività singole con il solo giorno restano su Tasks. Limite: l'evento di giornata intera appare in cima al giorno.

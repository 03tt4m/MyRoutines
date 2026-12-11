# 0056. Attività programmate: evento su Google Calendar, ritorno su Tasks

Data: 2026-12-11. Stato: proposta (decisione di Matteo; accettata con il merge). Sostituisce la parte dell'ADR 0048 per cui le attività brevi restano su Google Tasks.

## Regola

Un'attività di qualunque durata, rapide e brevi incluse, sta su Google Tasks finché non è programmata. Appena ha giorno e ora diventa un evento su Google Calendar e lascia Tasks. Torna su Tasks, con il suo giorno e senza ora, se perde giorno o ora, oppure se a fine giornata è ancora aperta (l'evento resta nel calendario come storico). Se viene riprogrammata torna evento.

## Cosa cambia

- Le brevi non dipendono più da una scelta in Impostazioni: senza un calendario dedicato vanno nel calendario delle copie, con il testo davanti al titolo. Senza copie accese resta tutto su Tasks, come prima.
- `TaskPlacement` decide dove vive l'attività: la copia su Calendar la toglie da Tasks solo finché è del giorno o futura, o chiusa.
- Vale anche per le serie: l'evento ricorrente segue la stessa scelta del calendario.

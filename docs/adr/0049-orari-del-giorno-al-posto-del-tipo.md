# ADR 0049: orari del giorno e riposo al posto del tipo di giornata

Data: 2026-12-10. Stato: accettata (richiesta di Matteo).

## Contesto
Il Planner chiedeva un tipo di giornata (Normale, Studio, ...) a cui erano legati orario, capacità e margini. Matteo preferisce dire ogni giorno da che ora a che ora programmare, e indicare il riposo con l'ora in cui va a letto e quella in cui si alza.

## Decisione
Il tipo di giornata non si sceglie più: ogni giorno vale come Normale, anche se prima ne era stato salvato un altro. L'orario è per giorno (`planner.hours.<giorno>`, in mancanza l'ultimo scelto, poi quello di Disponibilità); il riposo è uno solo (`planner.rest`, all'inizio 23:00-07:00) e conta come tempo occupato. Sono impostazioni del dispositivo, nessuna migrazione.

Spariscono dalle scelte la condizione «Tipo di giornata» (routine e automazioni) e l'azione «Imposta il tipo di giornata»; quelle già salvate restano visibili e il motore non cambia.

## Conseguenze
Una regola già scritta con un tipo diverso da Normale non scatta più. Il codice di `DayProfile` resta per le disponibilità salvate e si può togliere in una pulizia successiva.

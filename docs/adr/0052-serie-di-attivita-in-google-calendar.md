# 0052. Le attività ripetute sono un evento ricorrente in Google Calendar

Data: 2026-12-11. Stato: accettata (richiesta di Matteo: come in Calendar, una, tutte o le successive, con meno chiamate possibili, in automatico).

## Contesto

La copia (ADR 0046) mandava un evento per ogni volta creata, quindi le volte future non si vedevano su Google.

## Decisione

- Una serie che segue il calendario, senza condizione, sul giorno pianificato e con un'ora è **un solo evento ricorrente**.
- Una volta uguale alla serie non costa chiamate; diversa o saltata, una (l'istanza).
- Un cambio della serie da oggi in poi chiude l'evento a ieri e ne crea uno nuovo (due chiamate); da un giorno futuro la serie si divide lì. Il passato resta com'era, anche con «Tutte», come nell'app, che non tocca le volte chiuse.
- Lo stato sta nelle righe `google_copy` (`series:<serie>:<inizio>`; le attività coperte hanno un hash che inizia per `s|`). Nessun cambio di schema.
- La lettura delle serie passa dal contratto `TaskSeriesCalendar` in core (ADR 0002).
- Il resto delle serie si copia come prima. Il verso resta uno solo (ADR 0008).

## Conseguenze

- Cancellando in Google un evento di una serie l'attività non perde giorno e ora, a differenza delle attività singole.
- Un dispositivo con una versione precedente che faccia la copia ignorerebbe le righe `series:`: tutti i dispositivi vanno aggiornati insieme.

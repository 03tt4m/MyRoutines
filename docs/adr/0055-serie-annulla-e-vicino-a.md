# 0055. Spunta sulle volte delle serie, Annulla sulle serie, Vicino a su richiesta

Data: 2026-12-11. Stato: accettata (richiesta di Matteo; accettata con il merge #345).

## Decisione

- Spunta: `SeriesDate.done` porta il completamento al passaggio delle copie. Una volta completata (le ultime sette giorni o già disegnata) è un'istanza modificata come eccezione con "✓ " davanti: una sola chiamata, dentro la quota gratuita. Riaperta, torna come la serie.
- Annulla: il salvataggio dalla pagina di un evento dell'app, di un evento Google e di un'attività che si ripete offre Annulla come le modifiche dalla scheda rapida. La divisione di una serie su Google (Questa e le successive) non si annulla.
- Vicino a: le distanze dei luoghi delle sole attività ancora da pianificare quel giorno; si usa quanto è già salvato e si chiede a Maps solo il resto, fino a 12 percorsi per volta. Il risultato resta nei tragitti salvati.
